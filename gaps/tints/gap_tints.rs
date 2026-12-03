// SPDX-License-Identifier: MIT
// horizon-gaps `tints`: a block's grass, foliage, dry foliage or water tint by its position, from outside Horizon.
//
// Horizon's mesher tints a block by the biome blend around it (`Tints::get`, `ClientLevel.calculateBlockTint`), with
// each biome's colour as `native_biome_colors` set it: per biome, never per position. A mod that gives the game's
// `BiomeColors` resolvers of its own (`(biome, x, z) -> colour`, noise over the position) has nowhere to go. This
// module keeps, by chunk column, what such a resolver answered for each block column, and the RETURN of
// `Tints::get` (gap_tints_hook.rs) puts it on Horizon's blended colour.
//
// The answers come from outside, a column at a time: the hook notes each column the mesher tints without one
// (`take_wanted`, with Horizon's own colour of each block it met), whoever holds the resolver answers it
// (`set_column`, Horizon's colour and the resolver's for each of the column's 256 blocks), and remeshes the
// column's sections (`World::dirty_sections`). Nothing changes, and the hook costs one atomic load, while no kind is
// turned on (`set_kinds`).

use std::collections::{HashMap, HashSet, VecDeque};
use std::sync::atomic::{AtomicU8, Ordering};
use std::sync::{Mutex, RwLock};

/// The kinds of tint, as `BiomeColors`' resolvers (and the mesher's `Resolver`, in its order).
pub const GRASS: u8 = 0;
pub const FOLIAGE: u8 = 1;
pub const DRY_FOLIAGE: u8 = 2;
pub const WATER: u8 = 3;
/// A block column the mesher has not met yet, in `Wanted::base`.
pub const UNSET: u32 = u32::MAX;
/// The most columns kept waiting for an answer: the oldest go first (the mesher asks again when it remeshes them).
const MOST_WANTED: usize = 4096;

/// The kinds turned on, one bit each (`1 << GRASS`...).
static KINDS: AtomicU8 = AtomicU8::new(0);
static ANSWERS: RwLock<Option<HashMap<(u8, i32, i32), Box<Column>>>> = RwLock::new(None);
static WANTED: Mutex<Option<Asked>> = Mutex::new(None);

/// One column's answer, by block (`z * 16 + x`): Horizon's colour and the resolver's, each 0xRRGGBB.
struct Column {
    base: [u32; 256],
    tint: [u32; 256],
}

#[derive(Default)]
struct Asked {
    /// Columns met without an answer, with Horizon's colour of each block met (`UNSET` for the rest).
    wanted: HashMap<(u8, i32, i32), Box<[u32; 256]>>,
    order: VecDeque<(u8, i32, i32)>,
    /// Columns taken by `take_wanted` and not answered yet: not noted again.
    taken: HashSet<(u8, i32, i32)>,
}

/// A column the mesher tinted without an answer.
#[derive(Clone, Debug, PartialEq, Eq)]
pub struct Wanted {
    pub kind: u8,
    /// Chunk x and z.
    pub chunk: [i32; 2],
    /// Horizon's blended colour of each block (`z * 16 + x`) the mesher met, `UNSET` for the others.
    pub base: Box<[u32; 256]>,
}

/// Turns the kinds on (bits `1 << GRASS`...): only those are noted and changed. A change of kinds forgets every
/// answer and every column asked: the meshes built so far stay as they are until they are built again.
pub fn set_kinds(kinds: u8) {
    let kinds = kinds & 0b1111;
    if KINDS.swap(kinds, Ordering::SeqCst) != kinds {
        clear();
    }
}

/// The kinds turned on.
pub fn kinds() -> u8 {
    KINDS.load(Ordering::Relaxed)
}

/// Forgets every answer and every column asked (another world or dimension, other resolvers).
pub fn clear() {
    if let Ok(mut answers) = ANSWERS.write() {
        *answers = None;
    }
    if let Ok(mut asked) = WANTED.lock() {
        *asked = None;
    }
}

/// Up to `most` columns the mesher tinted without an answer, the first met first. Each is taken once: it is noted
/// again only after `set_column` or `forget` for it.
pub fn take_wanted(most: usize) -> Vec<Wanted> {
    let Ok(mut guard) = WANTED.lock() else {
        return Vec::new();
    };
    let Some(asked) = guard.as_mut() else {
        return Vec::new();
    };
    let mut out = Vec::new();
    while out.len() < most {
        let Some(key) = asked.order.pop_front() else {
            break;
        };
        if let Some(base) = asked.wanted.remove(&key) {
            asked.taken.insert(key);
            out.push(Wanted {
                kind: key.0,
                chunk: [key.1, key.2],
                base,
            });
        }
    }
    out
}

/// A column's answer: Horizon's colour and the resolver's for each block (`z * 16 + x`), 0xRRGGBB. The caller
/// remeshes the column's sections for it to show.
pub fn set_column(kind: u8, chunk: [i32; 2], base: &[u32; 256], tint: &[u32; 256]) {
    let key = (kind, chunk[0], chunk[1]);
    if let Ok(mut answers) = ANSWERS.write() {
        answers.get_or_insert_with(HashMap::new).insert(
            key,
            Box::new(Column {
                base: base.map(|c| c & 0xFF_FFFF),
                tint: tint.map(|c| c & 0xFF_FFFF),
            }),
        );
    }
    if let Ok(mut asked) = WANTED.lock()
        && let Some(asked) = asked.as_mut()
    {
        asked.taken.remove(&key);
    }
}

/// Forgets a column's answers (the column unloaded): it is asked again when it is meshed again.
pub fn forget(chunk: [i32; 2]) {
    for kind in 0..4 {
        let key = (kind, chunk[0], chunk[1]);
        if let Ok(mut answers) = ANSWERS.write()
            && let Some(answers) = answers.as_mut()
        {
            answers.remove(&key);
        }
        if let Ok(mut asked) = WANTED.lock()
            && let Some(asked) = asked.as_mut()
        {
            asked.taken.remove(&key);
            asked.wanted.remove(&key);
        }
    }
}

/// The RETURN of `Tints::get`: Horizon's blended colour `value` of block (`x`, `z`) (section-local) of chunk
/// `chunk`, with the column's answer on it. Where the blend gives Horizon's colour of the answer, the resolver's
/// colour; elsewhere (another biome's colour blended in, another height) each channel scaled as the resolver scaled
/// Horizon's colour there. Without an answer, `value`, and the column is noted for `take_wanted`.
pub fn apply(kind: u8, chunk: [i32; 2], x: i32, z: i32, value: u32) -> u32 {
    if kind > WATER || KINDS.load(Ordering::Relaxed) & (1 << kind) == 0 {
        return value;
    }
    let key = (kind, chunk[0], chunk[1]);
    let cell = ((z & 15) * 16 + (x & 15)) as usize;
    if let Ok(answers) = ANSWERS.read()
        && let Some(column) = answers.as_ref().and_then(|a| a.get(&key))
    {
        return shade(value, column.base[cell], column.tint[cell]);
    }
    if let Ok(mut guard) = WANTED.lock() {
        let asked = guard.get_or_insert_with(Asked::default);
        if !asked.taken.contains(&key) {
            let new = !asked.wanted.contains_key(&key);
            let base = asked.wanted.entry(key).or_insert_with(|| Box::new([UNSET; 256]));
            if base[cell] == UNSET {
                base[cell] = value & 0xFF_FFFF;
            }
            if new {
                asked.order.push_back(key);
                while asked.order.len() > MOST_WANTED {
                    if let Some(old) = asked.order.pop_front() {
                        asked.wanted.remove(&old);
                    }
                }
            }
        }
    }
    value
}

/// `value` changed as `base` became `tint`: `tint` itself when `value` is `base`, else each channel times the
/// channel's change (or plus it, where `base` has none of the channel).
fn shade(value: u32, base: u32, tint: u32) -> u32 {
    let value = value & 0xFF_FFFF;
    if value == base {
        return tint;
    }
    [16, 8, 0].into_iter().fold(0, |out, shift| {
        let (v, b, t) = (value >> shift & 255, base >> shift & 255, tint >> shift & 255);
        let c = if b == 0 { v + t } else { v * t / b };
        out | c.min(255) << shift
    })
}

#[cfg(test)]
mod gap_tints_tests {
    use super::*;

    // The module's state is global: one test walks every case in order.
    #[test]
    fn a_column_is_asked_answered_and_shaded() {
        clear();
        set_kinds(0);
        assert_eq!(apply(GRASS, [2, -3], 1, 4, 0x80_A040), 0x80_A040, "nothing while no kind is on");
        assert!(take_wanted(8).is_empty());

        set_kinds(1 << GRASS);
        assert_eq!(apply(WATER, [2, -3], 1, 4, 0x3F_76E4), 0x3F_76E4, "water is not on");
        assert_eq!(apply(GRASS, [2, -3], 1, 4, 0x80_A040), 0x80_A040, "no answer yet");
        apply(GRASS, [2, -3], 5, 0, 0x7F_A040);
        let wanted = take_wanted(8);
        assert_eq!(wanted.len(), 1);
        assert_eq!((wanted[0].kind, wanted[0].chunk), (GRASS, [2, -3]));
        assert_eq!(wanted[0].base[4 * 16 + 1], 0x80_A040);
        assert_eq!(wanted[0].base[5], 0x7F_A040);
        assert_eq!(wanted[0].base[0], UNSET);
        apply(GRASS, [2, -3], 1, 4, 0x80_A040);
        assert!(take_wanted(8).is_empty(), "a column taken is not noted again before its answer");

        let base = [0x80_A040; 256];
        let mut tint = [0x40_5020; 256];
        tint[4 * 16 + 1] = 0x60_7830;
        set_column(GRASS, [2, -3], &base, &tint);
        assert_eq!(apply(GRASS, [2, -3], 1, 4, 0x80_A040), 0x60_7830, "Horizon's colour: the resolver's");
        assert_eq!(apply(GRASS, [2, -3], 0, 0, 0x40_6080), 0x20_3040, "another colour, halved as the answer");
        assert_eq!(apply(GRASS, [2, -2], 0, 0, 0x40_6080), 0x40_6080, "another column has no answer");

        forget([2, -3]);
        assert_eq!(apply(GRASS, [2, -3], 1, 4, 0x80_A040), 0x80_A040);
        assert_eq!(take_wanted(1).len(), 1, "forgotten, it is asked again");

        set_kinds(1 << WATER);
        assert!(take_wanted(8).is_empty(), "other kinds forget what was asked");
        set_kinds(0);
    }

    #[test]
    fn shading_keeps_channels_in_range() {
        assert_eq!(shade(0x10_2030, 0x10_2030, 0xAB_CDEF), 0xAB_CDEF);
        assert_eq!(shade(0xFF_FFFF, 0x80_8080, 0xFF_FFFF), 0xFF_FFFF);
        assert_eq!(shade(0x10_1010, 0x00_8080, 0x20_4040), 0x30_0808);
    }
}
