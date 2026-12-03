// SPDX-License-Identifier: MIT
// RETURN of `datapack::discover_folder` (horizon-gaps, `packs`; Global Packs' `PackRepository.discoverAvailable`): a
// world's packs, and the Create World screen's, get the packs a native mod adds from outside the world's folder
// (gap_packs.rs), after the folder's own; a world's own pack of the same name wins.
fn gap_global_packs(mut packs: Vec<DataPack>) -> Vec<DataPack> {
    let present: Vec<String> = packs.iter().map(|p| p.id.clone()).collect();
    for (id, path) in self::gap_packs::missing(&present) {
        if path.is_dir() {
            packs.push(DataPack {
                id,
                source: Source::Dir(path),
            });
        } else if let Ok(zip) = Zip::open(&path)
            && zip.contains("pack.mcmeta")
        {
            packs.push(DataPack {
                id,
                source: Source::Zip(Box::new(zip)),
            });
        }
    }
    packs
}
