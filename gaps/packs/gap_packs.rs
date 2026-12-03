// SPDX-License-Identifier: MIT
// horizon-gaps `packs`: data packs from outside a world's own folder (a modpack's global packs), which a native mod
// names and every world gets. A public child module of `horizon_client_render::datapack`; README.md says what Horizon
// lacks.
use std::path::{Path, PathBuf};
use std::sync::Mutex;

/// A data pack a native mod adds to every world: its folder (with a `pack.mcmeta`) or zip, and whether it is required
/// (on in every world, even one whose saved list turned it off) or only available (on until a world turns it off, as a
/// world's own new packs are).
#[derive(Clone, Debug, PartialEq, Eq)]
pub struct GlobalPack {
    pub path: PathBuf,
    pub required: bool,
}

static PACKS: Mutex<Vec<GlobalPack>> = Mutex::new(Vec::new());

/// The packs a native mod adds; each later call replaces them all.
pub fn set(packs: Vec<GlobalPack>) {
    if let Ok(mut p) = PACKS.lock() {
        *p = packs;
    }
}

pub fn packs() -> Vec<GlobalPack> {
    PACKS.lock().map(|p| p.clone()).unwrap_or_default()
}

/// The id a pack gets in a world: `file/<its file name>`, as a world's own `datapacks` folder names its packs.
pub fn id(path: &Path) -> Option<String> {
    path.file_name()
        .map(|name| format!("file/{}", name.to_string_lossy()))
}

/// The packs as `{"data_packs": [{"path": "...", "required": true}]}`; an entry without a path is left out, one
/// without `required` is only available. A native mod that lists them elsewhere (another process) hands them over so.
pub fn parse(json: &str) -> Vec<GlobalPack> {
    let Ok(v) = serde_json::from_str::<serde_json::Value>(json) else {
        return Vec::new();
    };
    v.get("data_packs")
        .and_then(serde_json::Value::as_array)
        .map(|list| {
            list.iter()
                .filter_map(|e| {
                    Some(GlobalPack {
                        path: PathBuf::from(e.get("path")?.as_str()?),
                        required: e.get("required").and_then(serde_json::Value::as_bool) == Some(true),
                    })
                })
                .collect()
        })
        .unwrap_or_default()
}

/// `parse` of a file; none when it can't be read.
pub fn read(file: &Path) -> Vec<GlobalPack> {
    std::fs::read_to_string(file)
        .map(|json| parse(&json))
        .unwrap_or_default()
}

/// The packs to add to a folder's: `(id, path)` of each set pack whose id isn't `present` already (a world's own pack
/// of the same name wins) and which is still there (a folder with a `pack.mcmeta`, or a `.zip`, which the hook opens),
/// each once.
pub fn missing(present: &[String]) -> Vec<(String, PathBuf)> {
    let mut out: Vec<(String, PathBuf)> = Vec::new();
    for pack in packs() {
        let Some(id) = id(&pack.path) else {
            continue;
        };
        let there = if pack.path.is_dir() {
            pack.path.join("pack.mcmeta").is_file()
        } else {
            pack.path.is_file()
                && pack
                    .path
                    .extension()
                    .is_some_and(|e| e.eq_ignore_ascii_case("zip"))
        };
        if there && !present.contains(&id) && !out.iter().any(|(i, _)| *i == id) {
            out.push((id, pack.path));
        }
    }
    out
}

/// The required packs' ids a world's enabled list lacks, among the ids of the packs it has (`available`).
pub fn required_to_enable(enabled: &[String], available: &[String]) -> Vec<String> {
    let mut out: Vec<String> = Vec::new();
    for pack in packs().into_iter().filter(|p| p.required) {
        if let Some(id) = id(&pack.path)
            && available.contains(&id)
            && !enabled.contains(&id)
            && !out.contains(&id)
        {
            out.push(id);
        }
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;

    // One test: the packs are one static, and tests run in parallel.
    #[test]
    fn set_packs_are_added_once_and_the_required_ones_turned_on() {
        let dir = std::env::temp_dir().join(format!("gap-packs-{}", std::process::id()));
        let _ = std::fs::remove_dir_all(&dir);
        let folder = dir.join("Required Pack");
        std::fs::create_dir_all(&folder).unwrap();
        std::fs::write(folder.join("pack.mcmeta"), "{}").unwrap();
        let not_a_pack = dir.join("notes");
        std::fs::create_dir_all(&not_a_pack).unwrap();
        let zip = dir.join("optional.zip");
        std::fs::write(&zip, b"PK").unwrap();

        let json = serde_json::json!({ "data_packs": [
            { "path": folder, "required": true },
            { "path": zip },
            { "path": not_a_pack, "required": true },
            { "path": dir.join("gone.zip") },
            { "required": true },
        ]})
        .to_string();
        let packs = parse(&json);
        assert_eq!(packs.len(), 4, "an entry without a path is left out");
        assert!(packs[0].required && !packs[1].required);
        set(packs);

        let all = missing(&[]);
        assert_eq!(
            all,
            vec![
                ("file/Required Pack".to_owned(), folder.clone()),
                ("file/optional.zip".to_owned(), zip.clone()),
            ],
            "a folder without pack.mcmeta and a missing zip are left out"
        );
        let world_has_its_own = missing(&["file/optional.zip".to_owned()]);
        assert_eq!(world_has_its_own, vec![("file/Required Pack".to_owned(), folder.clone())]);

        let available: Vec<String> = all.iter().map(|(id, _)| id.clone()).collect();
        assert_eq!(required_to_enable(&[], &available), vec!["file/Required Pack".to_owned()]);
        assert!(required_to_enable(&["file/Required Pack".to_owned()], &available).is_empty());
        assert!(required_to_enable(&[], &[]).is_empty(), "only a pack the world has");

        assert!(parse("not json").is_empty());
        assert!(read(&dir.join("none.json")).is_empty());
        set(Vec::new());
        assert!(missing(&[]).is_empty());
        let _ = std::fs::remove_dir_all(dir);
    }

    #[test]
    fn a_packs_id_is_its_file_name_under_file() {
        assert_eq!(id(Path::new("/a/b/My Pack.zip")).as_deref(), Some("file/My Pack.zip"));
        assert_eq!(id(Path::new("/a/folder/")).as_deref(), Some("file/folder"));
        assert_eq!(id(Path::new("/")), None);
    }
}
