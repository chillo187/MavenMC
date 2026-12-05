//! Instances ("Modpacks" in the UI): isolated game folders with their own True mods.
//!
//! Layout under the launcher's data folder:
//! ```text
//! instances/<id>/instance.json      name, Minecraft version, installed mods (with hashes)
//! instances/<id>/minecraft/          game directory of this instance (saves, options, mods, ...)
//! instances/<id>/minecraft/mods/     mod jars, verified against the signed catalog
//! ```
//! Nothing outside `instances/` is ever written or deleted, in particular not the official launcher's
//! `.minecraft` folder.

use crate::catalog::{verify_file, Catalog, CatalogMod, CatalogVersion};
use crate::catalog_client::Fetch;
use crate::companions::{self, Companion};
use crate::time::{format_utc, now_unix};
use serde::{Deserialize, Serialize};
use std::collections::{BTreeMap, BTreeSet};
use std::fs;
use std::path::{Path, PathBuf};

/// Minecraft version of the current development target (CLAUDE.md, ADR-0003).
pub const DEFAULT_MINECRAFT: &str = "26.3";
const MAX_MOD_BYTES: u64 = 256 * 1024 * 1024;

/// Dependencies that the game installation itself provides (package 4.5 installs Minecraft, Java,
/// Fabric Loader and Fabric API), so they are not looked up in the catalog.
const PROVIDED_BY_GAME: &[&str] = &["minecraft", "java", "fabricloader", "fabric-api", "fabric"];
/// Libraries bundled inside every True mod (jar-in-jar), never installed separately.
const BUNDLED_IN_MODS: &[&str] = &["true_core"];

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct Instance {
    pub id: String,
    pub name: String,
    pub minecraft: String,
    pub loader: String,
    pub created_at: String,
    pub mods: Vec<InstalledMod>,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct InstalledMod {
    pub id: String,
    pub name: String,
    pub version: String,
    pub file_name: String,
    pub size: u64,
    pub sha512: String,
    /// Chosen by the player (`false`: added automatically as a dependency).
    pub explicit: bool,
}

/// One mod version selected for an instance.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct PlannedMod<'a> {
    pub m: &'a CatalogMod,
    pub version: &'a CatalogVersion,
    pub explicit: bool,
}

pub struct InstanceStore {
    root: PathBuf,
}

impl InstanceStore {
    pub fn new(root: impl Into<PathBuf>) -> Self {
        Self { root: root.into() }
    }

    pub fn list(&self) -> Vec<Instance> {
        let mut list: Vec<Instance> = fs::read_dir(&self.root)
            .into_iter()
            .flatten()
            .flatten()
            .filter_map(|entry| read_instance(&entry.path().join("instance.json")))
            .collect();
        list.sort_by(|a, b| a.name.to_lowercase().cmp(&b.name.to_lowercase()));
        list
    }

    pub fn get(&self, id: &str) -> Result<Instance, String> {
        read_instance(&self.dir(id)?.join("instance.json")).ok_or_else(|| "Modpack nicht gefunden.".to_string())
    }

    pub fn create(&self, name: &str) -> Result<Instance, String> {
        let name = validate_name(name)?;
        let base = slug(&name);
        let id = (1..1000)
            .map(|n| if n == 1 { base.clone() } else { format!("{base}-{n}") })
            .find(|candidate| !self.root.join(candidate).exists())
            .ok_or("Zu viele Modpacks mit diesem Namen.")?;
        let instance = Instance {
            id: id.clone(),
            name,
            minecraft: DEFAULT_MINECRAFT.to_string(),
            loader: "fabric".to_string(),
            created_at: format_utc(now_unix()),
            mods: Vec::new(),
        };
        fs::create_dir_all(self.root.join(&id).join("minecraft").join("mods")).map_err(io)?;
        self.save(&instance)?;
        Ok(instance)
    }

    pub fn rename(&self, id: &str, name: &str) -> Result<Instance, String> {
        let mut instance = self.get(id)?;
        instance.name = validate_name(name)?;
        self.save(&instance)?;
        Ok(instance)
    }

    /// Deletes the instance folder (worlds included). Only folders directly inside `instances/`.
    pub fn delete(&self, id: &str) -> Result<(), String> {
        let dir = self.dir(id)?;
        if !dir.join("instance.json").is_file() {
            return Err("Modpack nicht gefunden.".into());
        }
        fs::remove_dir_all(dir).map_err(io)
    }

    /// Game directory of an instance (used when the game is started, package 4.6).
    pub fn game_dir(&self, id: &str) -> Result<PathBuf, String> {
        Ok(self.dir(id)?.join("minecraft"))
    }

    /// Installs exactly the chosen mods plus their True dependencies and companion mods: downloads missing or
    /// changed jars, verifies each against the catalog (companions: against the pinned hash) and removes jars of
    /// mods that are no longer wanted. `external` fetches companion mods from their own addresses.
    pub fn set_mods(&self, id: &str, catalog: &Catalog, wanted: &[String], fetch: &dyn Fetch, external: &dyn Fetch) -> Result<Instance, String> {
        let mut instance = self.get(id)?;
        let plan = plan_mods(catalog, &instance.minecraft, wanted)?;
        let extra = companions_for(&plan, &instance.minecraft);
        let mods_dir = self.dir(id)?.join("minecraft").join("mods");
        fs::create_dir_all(&mods_dir).map_err(io)?;

        let mut installed = Vec::new();
        for planned in &plan {
            let file = &planned.version.file;
            let file_name = file.path.rsplit('/').next().unwrap_or_default().to_string();
            let target = mods_dir.join(&file_name);
            let present = fs::read(&target).map(|data| verify_file(&data, file).is_ok()).unwrap_or(false);
            if !present {
                let data = fetch.get(&file.path, MAX_MOD_BYTES.min(file.size))?;
                verify_file(&data, file).map_err(|e| e.to_string())?;
                write_atomic(&target, &data).map_err(io)?;
            }
            installed.push(InstalledMod {
                id: planned.m.id.clone(),
                name: planned.m.name.clone(),
                version: planned.version.version.clone(),
                file_name,
                size: file.size,
                sha512: file.sha512.clone(),
                explicit: planned.explicit,
            });
        }
        for companion in extra {
            let target = mods_dir.join(companion.file_name);
            let present = fs::read(&target).map(|data| verify_file(&data, &companion.file()).is_ok()).unwrap_or(false);
            if !present {
                let data = companions::download(companion, external)?;
                write_atomic(&target, &data).map_err(io)?;
            }
            installed.push(InstalledMod {
                id: companion.id.to_string(),
                name: companion.name.to_string(),
                version: companion.version.to_string(),
                file_name: companion.file_name.to_string(),
                size: companion.size,
                sha512: companion.sha512.to_string(),
                explicit: false,
            });
        }
        // Remove jars this launcher installed before and that are no longer part of the instance.
        let keep: BTreeSet<&str> = installed.iter().map(|m| m.file_name.as_str()).collect();
        for old in &instance.mods {
            if !keep.contains(old.file_name.as_str()) && is_plain_file_name(&old.file_name) {
                let _ = fs::remove_file(mods_dir.join(&old.file_name));
            }
        }
        instance.mods = installed;
        self.save(&instance)?;
        Ok(instance)
    }

    fn save(&self, instance: &Instance) -> Result<(), String> {
        let json = serde_json::to_vec_pretty(instance).map_err(|e| e.to_string())?;
        write_atomic(&self.dir(&instance.id)?.join("instance.json"), &json).map_err(io)
    }

    fn dir(&self, id: &str) -> Result<PathBuf, String> {
        let valid = !id.is_empty()
            && id.len() <= 48
            && id.chars().all(|c| c.is_ascii_lowercase() || c.is_ascii_digit() || c == '-')
            && !id.starts_with('-');
        if !valid {
            return Err("Ungültige Modpack-Kennung.".into());
        }
        Ok(self.root.join(id))
    }
}

/// Chooses a version for every wanted mod and adds required True mods (recursively). Per mod the newest
/// version for the instance's Minecraft version that is not withdrawn is used.
/// Simplification (documented in PHASE_04): version ranges of dependencies are not evaluated yet – every
/// catalog version of a True mod is built against the current True Core and Minecraft version.
pub fn plan_mods<'a>(catalog: &'a Catalog, minecraft: &str, wanted: &[String]) -> Result<Vec<PlannedMod<'a>>, String> {
    let by_id: BTreeMap<&str, &CatalogMod> = catalog.mods.iter().map(|m| (m.id.as_str(), m)).collect();
    let mut chosen: BTreeMap<&str, PlannedMod<'a>> = BTreeMap::new();
    let mut queue: Vec<(String, bool)> = wanted.iter().map(|id| (id.clone(), true)).collect();
    while let Some((id, explicit)) = queue.pop() {
        if let Some(existing) = chosen.get_mut(id.as_str()) {
            existing.explicit |= explicit;
            continue;
        }
        let Some(m) = by_id.get(id.as_str()) else {
            return Err(format!("Mod „{id}“ ist nicht im Katalog."));
        };
        let version = m
            .versions
            .iter()
            .rev()
            .find(|v| v.minecraft == minecraft && !v.yanked && v.loader == "fabric")
            .ok_or_else(|| format!("{} gibt es nicht für Minecraft {minecraft}.", m.name))?;
        for dep in version.dependencies.iter().filter(|d| is_required(&d.kind)) {
            let dep_id = dep.id.as_str();
            if PROVIDED_BY_GAME.contains(&dep_id) || BUNDLED_IN_MODS.contains(&dep_id) || companions::find(dep_id, minecraft).is_some() {
                continue;
            }
            if !by_id.contains_key(dep_id) {
                return Err(format!("{} benötigt „{dep_id}“, das nicht im Katalog ist.", m.name));
            }
            queue.push((dep.id.clone(), false));
        }
        chosen.insert(m.id.as_str(), PlannedMod { m, version, explicit });
    }
    for planned in chosen.values() {
        for dep in planned.version.dependencies.iter().filter(|d| d.kind == "conflicts" || d.kind == "breaks") {
            if let Some(other) = chosen.get(dep.id.as_str()) {
                return Err(format!("{} verträgt sich nicht mit {}.", planned.m.name, other.m.name));
            }
        }
    }
    Ok(chosen.into_values().collect())
}

/// Required dependency: `depends` in fabric.mod.json, `required` in the catalog (backend/distribution/src/modmeta.ts).
fn is_required(kind: &str) -> bool {
    kind == "depends" || kind == "required"
}

/// Companion mods the planned mods require or recommend (e.g. Bendable Cuboids for True Combat), each once.
pub fn companions_for(plan: &[PlannedMod<'_>], minecraft: &str) -> Vec<&'static Companion> {
    let mut out: Vec<&'static Companion> = Vec::new();
    for planned in plan {
        for dep in &planned.version.dependencies {
            let wanted = is_required(&dep.kind) || dep.kind == "recommends" || dep.kind == "recommended";
            if let Some(companion) = companions::find(&dep.id, minecraft).filter(|_| wanted) {
                if !out.contains(&companion) {
                    out.push(companion);
                }
            }
        }
    }
    out
}

fn validate_name(name: &str) -> Result<String, String> {
    let name = name.trim();
    if name.is_empty() {
        return Err("Bitte einen Namen eingeben.".into());
    }
    if name.chars().count() > 40 {
        return Err("Der Name ist zu lang (höchstens 40 Zeichen).".into());
    }
    if name.chars().any(char::is_control) {
        return Err("Der Name enthält ungültige Zeichen.".into());
    }
    Ok(name.to_string())
}

/// Folder name from a display name: lower-case ASCII letters and digits, other characters become `-`.
fn slug(name: &str) -> String {
    let mut out = String::new();
    for c in name.chars().flat_map(char::to_lowercase) {
        let mapped = match c {
            'ä' => "ae".to_string(),
            'ö' => "oe".to_string(),
            'ü' => "ue".to_string(),
            'ß' => "ss".to_string(),
            c if c.is_ascii_alphanumeric() => c.to_string(),
            _ => "-".to_string(),
        };
        out.push_str(&mapped);
    }
    let collapsed: Vec<&str> = out.split('-').filter(|s| !s.is_empty()).collect();
    let slug: String = collapsed.join("-").chars().take(40).collect();
    let slug = slug.trim_end_matches('-').to_string();
    if slug.is_empty() { "modpack".into() } else { slug }
}

fn is_plain_file_name(name: &str) -> bool {
    !name.is_empty() && !name.contains(['/', '\\']) && name != "." && name != ".."
}

fn read_instance(file: &Path) -> Option<Instance> {
    serde_json::from_str(&fs::read_to_string(file).ok()?).ok()
}

fn write_atomic(file: &Path, data: &[u8]) -> std::io::Result<()> {
    let tmp = file.with_extension("part");
    fs::write(&tmp, data)?;
    fs::rename(tmp, file)
}

fn io(e: std::io::Error) -> String {
    format!("Dateifehler: {e}")
}

#[cfg(test)]
mod tests {
    use super::*;
    use crate::catalog::{CatalogDependency, CatalogFile};
    use crate::catalog_client::DirFetch;

    fn version(v: &str, deps: &[(&str, &str)], yanked: bool) -> CatalogVersion {
        CatalogVersion {
            version: v.into(),
            minecraft: "26.3".into(),
            loader: "fabric".into(),
            channel: "internal".into(),
            released_at: "2026-12-01T00:00:00Z".into(),
            file: CatalogFile { path: format!("files/x/{v}/x.jar"), size: 1, sha512: "0".repeat(128) },
            dependencies: deps.iter().map(|(id, kind)| CatalogDependency { id: id.to_string(), kind: kind.to_string(), range: "*".into() }).collect(),
            yanked,
        }
    }

    fn catalog(mods: Vec<(&str, Vec<CatalogVersion>)>) -> Catalog {
        Catalog {
            schema_version: 1,
            sequence: 1,
            generated_at: "2026-12-01T00:00:00Z".into(),
            expires_at: "2027-01-01T00:00:00Z".into(),
            mods: mods
                .into_iter()
                .map(|(id, versions)| CatalogMod { id: id.into(), name: id.into(), description: String::new(), icon: None, versions })
                .collect(),
        }
    }

    #[test]
    fn picks_newest_not_withdrawn_version_and_adds_dependencies() {
        let c = catalog(vec![
            ("true_hud", vec![version("1.0", &[("true_core", "depends"), ("fabric-api", "depends")], false)]),
            ("true_dodge", vec![version("1.0", &[("true_hud", "depends")], false), version("1.1", &[("true_hud", "depends")], true)]),
        ]);
        let plan = plan_mods(&c, "26.3", &["true_dodge".into()]).unwrap();
        let ids: Vec<(&str, &str, bool)> = plan.iter().map(|p| (p.m.id.as_str(), p.version.version.as_str(), p.explicit)).collect();
        assert_eq!(ids, vec![("true_dodge", "1.0", true), ("true_hud", "1.0", false)]);
    }

    #[test]
    fn reports_conflicts_unknown_mods_and_missing_dependencies() {
        let c = catalog(vec![
            ("true_a", vec![version("1", &[("true_b", "conflicts")], false)]),
            ("true_b", vec![version("1", &[], false)]),
            ("true_c", vec![version("1", &[("someone_else", "depends")], false)]),
        ]);
        assert!(plan_mods(&c, "26.3", &["true_a".into(), "true_b".into()]).unwrap_err().contains("verträgt sich nicht"));
        assert!(plan_mods(&c, "26.3", &["nope".into()]).unwrap_err().contains("nicht im Katalog"));
        assert!(plan_mods(&c, "26.3", &["true_c".into()]).unwrap_err().contains("someone_else"));
        assert!(plan_mods(&c, "1.21", &["true_b".into()]).unwrap_err().contains("Minecraft 1.21"));
    }

    #[test]
    fn recommended_companions_are_planned_once_and_catalog_kinds_work() {
        let c = catalog(vec![
            ("true_combat", vec![version("1.0", &[("true_core", "required"), ("bendable_cuboids", "recommended")], false)]),
            ("true_other", vec![version("1.0", &[("bendable_cuboids", "depends"), ("true_combat", "required")], false)]),
        ]);
        let plan = plan_mods(&c, "26.3", &["true_other".into()]).unwrap();
        assert_eq!(plan.len(), 2, "the required True mod is added, the companion is not a catalog mod");
        let extra = companions_for(&plan, "26.3");
        assert_eq!(extra.iter().map(|c| c.id).collect::<Vec<_>>(), vec!["bendable_cuboids"]);
        assert!(companions_for(&plan, "1.21").is_empty(), "companions are pinned per Minecraft version");
    }

    #[test]
    fn slugs_and_names() {
        assert_eq!(slug("Abenteuer-Start"), "abenteuer-start");
        assert_eq!(slug("Magie & Technik"), "magie-technik");
        assert_eq!(slug("Größe Übung"), "groesse-uebung");
        assert_eq!(slug("!!!"), "modpack");
        assert!(validate_name("   ").is_err());
        assert!(validate_name(&"x".repeat(41)).is_err());
    }

    fn temp_root(name: &str) -> PathBuf {
        let dir = std::env::temp_dir().join(format!("mavenmc-inst-{name}-{}", std::process::id()));
        let _ = fs::remove_dir_all(&dir);
        dir
    }

    #[test]
    fn create_rename_delete_and_unique_ids() {
        let root = temp_root("crud");
        let store = InstanceStore::new(&root);
        let a = store.create("Bau-Projekt").unwrap();
        let b = store.create("Bau Projekt").unwrap();
        assert_eq!((a.id.as_str(), b.id.as_str()), ("bau-projekt", "bau-projekt-2"));
        assert!(root.join("bau-projekt/minecraft/mods").is_dir());
        assert_eq!(store.rename(&a.id, "Zweiter Name").unwrap().name, "Zweiter Name");
        assert_eq!(store.list().len(), 2);
        store.delete(&a.id).unwrap();
        assert_eq!(store.list().len(), 1);
        assert!(store.delete("../evil").is_err());
        assert!(store.delete("does-not-exist").is_err());
        fs::remove_dir_all(root).unwrap();
    }

    #[test]
    fn installs_verified_mods_and_removes_unwanted_ones() {
        let bundle = PathBuf::from(concat!(env!("CARGO_MANIFEST_DIR"), "/tests/fixtures/bundle"));
        let bytes = fs::read(bundle.join(crate::catalog::CATALOG_PATH)).unwrap();
        let c: Catalog = serde_json::from_slice(&bytes).unwrap();
        let root = temp_root("install");
        let store = InstanceStore::new(&root);
        let inst = store.create("Test").unwrap();
        let after = store.set_mods(&inst.id, &c, &["true_example".into()], &DirFetch(bundle.clone()), &DirFetch(bundle.clone())).unwrap();
        assert_eq!(after.mods.len(), 1);
        let jar = root.join("test/minecraft/mods").join(&after.mods[0].file_name);
        assert!(jar.is_file());
        // A manipulated jar on disk is replaced by the verified one.
        fs::write(&jar, b"broken").unwrap();
        store.set_mods(&inst.id, &c, &["true_example".into()], &DirFetch(bundle.clone()), &DirFetch(bundle.clone())).unwrap();
        assert_ne!(fs::read(&jar).unwrap(), b"broken");
        // Deselecting removes the jar.
        let empty = store.set_mods(&inst.id, &c, &[], &DirFetch(bundle.clone()), &DirFetch(bundle)).unwrap();
        assert!(empty.mods.is_empty() && !jar.exists());
        fs::remove_dir_all(root).unwrap();
    }
}
