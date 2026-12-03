// SPDX-License-Identifier: MIT
// horizon-gaps `particles`: a mod's own particle type, drawn by Horizon's particle engine with sprites the mod placed
// in the GUI atlas at run time (a native mod's mod image), as the game's `ParticleEngine` draws a mod's
// `SimpleParticleType` with the sprite set of its `particles/<name>.json`.
//
// A child of `horizon_client_render::particles` (`horizon_client::particles::gap_particles`). Horizon reads a mod's
// sprite sets only from `assets/<ns>/particles/*.json` of the resource root, once, with their textures packed into
// the GUI atlas when the game starts: a mod that brings its particles at run time (a Java mod's jar) has none there.
// [`add_set`] gives the engine such a set after the fact: each sprite by its name and its place in the atlas (a part
// of the mod image), then the set under the particle's name, so `ParticleOptions::named` draws it. The engine forgets
// them when the atlas is built again (a resource pack's change): [`has_set`] says so, and the mod adds them again.

use super::{ParticleEngine, Rect};

/// Whether the engine draws particle `name` (`<ns>:<path>`): a set of the resource root's or one [`add_set`] gave.
pub fn has_set(engine: &ParticleEngine, name: &str) -> bool {
    engine.mod_sets.contains_key(name)
}

/// Gives the engine particle `name`'s sprite set: `sprites`, each a name and its place in the GUI atlas (the frames
/// in the order of the mod's `textures` list; translucent when any texel is neither clear nor opaque, as the game's
/// `SingleQuadParticle.Layer.bySprite`). Drawn as the engine draws a native mod's set with no behaviour of its own:
/// a billboard, 20 to 40 ticks, a random frame. False when there is no sprite, or the name is the game's own type
/// or a set the engine has already (that one stays).
pub fn add_set(engine: &mut ParticleEngine, name: &str, sprites: &[(String, Rect, bool)]) -> bool {
    if sprites.is_empty() || engine.mod_sets.contains_key(name) || super::ParticleType::from_name(name).is_some() {
        return false;
    }
    let mut indices = Vec::with_capacity(sprites.len());
    for (sprite, rect, translucent) in sprites {
        engine.atlas.insert(sprite.clone(), (*rect, *translucent));
        let index = engine.intern(sprite);
        // A name interned before its place was known (asked for and missing) gets it now.
        engine.rects[index as usize] = Some(*rect);
        indices.push(index);
    }
    let set = engine.set_sprites.len() as u32;
    engine.set_sprites.push(indices);
    engine.mod_sets.insert(name.to_owned(), (set, None));
    true
}
