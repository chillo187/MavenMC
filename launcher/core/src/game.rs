//! Installation of Minecraft, its Java runtime, Fabric Loader and Fabric API (package 4.5).
//!
//! Everything comes directly from the official sources – nothing of Minecraft is redistributed by us:
//! - Mojang: version manifest → version JSON → client jar, libraries, assets, logging config, Java runtime.
//!   Every file is checked against the SHA-1 Mojang publishes.
//! - Fabric: loader profile from meta.fabricmc.net, libraries and Fabric API from maven.fabricmc.net,
//!   checked against the SHA-1 published with them.
//! Versions are the ones pinned for the mods in `minecraft/gradle.properties` (single source of truth).
//!
//! Shared layout in the launcher's data folder (`game/`), used by all instances:
//! `versions/<id>/`, `libraries/`, `assets/{indexes,objects,log_configs}/`, `runtime/<component>/`,
//! `profiles/<minecraft>-fabric-<loader>.json` (everything package 4.6 needs to start the game).

use crate::download::{download_all, get_bytes, http_agent, is_valid_file, write_file, Checksum, Download, Progress};
use serde::{Deserialize, Serialize};
use serde_json::Value;
use std::collections::{BTreeMap, BTreeSet};
use std::fs;
use std::path::{Path, PathBuf};

const VERSION_MANIFEST_URL: &str = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
const JAVA_RUNTIMES_URL: &str =
    "https://launchermeta.mojang.com/v1/products/java-runtime/2ec0cc96c44e5a76b9c8b7c39df7210883d12871/all.json";
const ASSETS_URL: &str = "https://resources.download.minecraft.net";
const FABRIC_META_URL: &str = "https://meta.fabricmc.net/v2";
const FABRIC_MAVEN_URL: &str = "https://maven.fabricmc.net";
const MAX_METADATA_BYTES: u64 = 64 * 1024 * 1024;

const PINNED_PROPERTIES: &str = include_str!("../../../minecraft/gradle.properties");

/// Versions the True mods are built against (from `minecraft/gradle.properties`).
#[derive(Debug, Clone, PartialEq, Eq, Serialize)]
#[serde(rename_all = "camelCase")]
pub struct PinnedVersions {
    pub minecraft: String,
    pub fabric_loader: String,
    pub fabric_api: String,
    pub java: u32,
}

pub fn pinned_versions() -> PinnedVersions {
    let get = |key: &str| {
        PINNED_PROPERTIES
            .lines()
            .filter_map(|line| line.split_once('='))
            .find(|(k, _)| k.trim() == key)
            .map(|(_, v)| v.trim().to_string())
            .unwrap_or_else(|| panic!("{key} missing in minecraft/gradle.properties"))
    };
    PinnedVersions {
        minecraft: get("minecraft_version"),
        fabric_loader: get("loader_version"),
        fabric_api: get("fabric_api_version"),
        java: get("java_version").parse().expect("java_version is a number"),
    }
}

/// Everything needed to start the game; written after a complete installation.
#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct LaunchProfile {
    pub minecraft: String,
    pub fabric_loader: String,
    pub fabric_api: String,
    pub main_class: String,
    /// Absolute paths, in order (libraries, Fabric libraries, client jar).
    pub classpath: Vec<PathBuf>,
    pub java_executable: PathBuf,
    pub assets_dir: PathBuf,
    pub asset_index: String,
    pub logging_config: Option<PathBuf>,
    pub logging_argument: Option<String>,
    /// Raw Mojang + Fabric argument lists (rules and `${placeholders}` are resolved when starting).
    pub game_arguments: Vec<Value>,
    pub jvm_arguments: Vec<Value>,
    /// Fabric API jar, copied into each instance's mods folder before start.
    pub fabric_api_jar: PathBuf,
}

/// Current operating system in Mojang's naming, and the platform key of Mojang's Java runtime list.
pub fn os_name() -> &'static str {
    if cfg!(target_os = "windows") {
        "windows"
    } else if cfg!(target_os = "macos") {
        "osx"
    } else {
        "linux"
    }
}

pub fn java_platform() -> &'static str {
    match (os_name(), std::env::consts::ARCH) {
        ("windows", "aarch64") => "windows-arm64",
        ("windows", "x86") => "windows-x86",
        ("windows", _) => "windows-x64",
        ("osx", "aarch64") => "mac-os-arm64",
        ("osx", _) => "mac-os",
        (_, "x86") => "linux-i386",
        _ => "linux",
    }
}

/// Evaluates Mojang's `rules` (allow/disallow by OS). Rules with `features` never match: optional features
/// (demo mode, custom resolution, quick play …) are off.
pub fn rules_allow(rules: Option<&Value>, os: &str, arch: &str) -> bool {
    let Some(rules) = rules.and_then(Value::as_array) else { return true };
    let mut allowed = false;
    for rule in rules {
        let os_matches = match rule.get("os") {
            None => true,
            Some(o) => {
                o.get("name").and_then(Value::as_str).is_none_or(|n| n == os)
                    && o.get("arch").and_then(Value::as_str).is_none_or(|a| (a == "x86") == (arch == "x86"))
            }
        };
        if rule.get("features").is_some() || !os_matches {
            continue;
        }
        allowed = rule.get("action").and_then(Value::as_str) == Some("allow");
    }
    allowed
}

/// Maven coordinates `group:artifact:version[:classifier]` → relative path of the jar.
pub fn maven_path(name: &str) -> Option<String> {
    let parts: Vec<&str> = name.split(':').collect();
    let (group, artifact, version) = (parts.first()?, parts.get(1)?, parts.get(2)?);
    let classifier = parts.get(3).map(|c| format!("-{c}")).unwrap_or_default();
    if [group, artifact, version].iter().any(|p| p.is_empty() || p.contains("..")) {
        return None;
    }
    Some(format!("{}/{artifact}/{version}/{artifact}-{version}{classifier}.jar", group.replace('.', "/")))
}

/// Relative path from Mojang metadata: must stay inside its folder.
fn safe_relative(path: &str) -> Option<PathBuf> {
    let p = Path::new(path);
    let ok = !path.is_empty()
        && !path.contains('\\')
        && p.components().all(|c| matches!(c, std::path::Component::Normal(_)));
    ok.then(|| p.to_path_buf())
}

fn str_field<'a>(v: &'a Value, key: &str) -> Result<&'a str, String> {
    v.get(key).and_then(Value::as_str).ok_or_else(|| format!("Feld „{key}“ fehlt in den Mojang-Daten"))
}

fn sha1_download(v: &Value, target: PathBuf) -> Result<Download, String> {
    Ok(Download {
        url: str_field(v, "url")?.to_string(),
        target,
        size: v.get("size").and_then(Value::as_u64),
        checksum: Checksum::Sha1(str_field(v, "sha1")?.to_string()),
        executable: false,
    })
}

/// Libraries of a Mojang version JSON for this OS: (classpath jars as downloads).
pub fn mojang_libraries(version: &Value, libraries_dir: &Path, os: &str, arch: &str) -> Result<Vec<Download>, String> {
    let mut out = Vec::new();
    for lib in version.get("libraries").and_then(Value::as_array).into_iter().flatten() {
        if !rules_allow(lib.get("rules"), os, arch) {
            continue;
        }
        let Some(artifact) = lib.pointer("/downloads/artifact") else { continue };
        let path = safe_relative(str_field(artifact, "path")?).ok_or("unsicherer Bibliothekspfad")?;
        out.push(sha1_download(artifact, libraries_dir.join(path))?);
    }
    Ok(out)
}

/// Asset objects of an asset index (deduplicated by hash).
pub fn asset_downloads(index: &Value, objects_dir: &Path) -> Result<Vec<Download>, String> {
    let objects = index.get("objects").and_then(Value::as_object).ok_or("Asset-Index ohne Inhalte")?;
    let mut seen = BTreeSet::new();
    let mut out = Vec::new();
    for object in objects.values() {
        let hash = str_field(object, "hash")?;
        if hash.len() != 40 || !hash.chars().all(|c| c.is_ascii_hexdigit()) {
            return Err("ungültiger Asset-Hash".into());
        }
        if !seen.insert(hash.to_string()) {
            continue;
        }
        out.push(Download {
            url: format!("{ASSETS_URL}/{}/{hash}", &hash[..2]),
            target: objects_dir.join(&hash[..2]).join(hash),
            size: object.get("size").and_then(Value::as_u64),
            checksum: Checksum::Sha1(hash.to_string()),
            executable: false,
        });
    }
    Ok(out)
}

/// Files of a Mojang Java runtime manifest (directories are created implicitly; links are not used on
/// Windows and are skipped elsewhere – the runtimes do not need them to start).
pub fn runtime_downloads(manifest: &Value, runtime_dir: &Path) -> Result<Vec<Download>, String> {
    let files = manifest.get("files").and_then(Value::as_object).ok_or("Java-Runtime ohne Dateiliste")?;
    let mut out = Vec::new();
    for (path, entry) in files {
        if entry.get("type").and_then(Value::as_str) != Some("file") {
            continue;
        }
        let raw = entry.pointer("/downloads/raw").ok_or("Java-Runtime-Datei ohne Download")?;
        let relative = safe_relative(path).ok_or("unsicherer Pfad in der Java-Runtime")?;
        let mut download = sha1_download(raw, runtime_dir.join(relative))?;
        download.executable = entry.get("executable").and_then(Value::as_bool).unwrap_or(false);
        out.push(download);
    }
    Ok(out)
}

/// Shared game folder of the launcher.
pub struct GameInstaller {
    root: PathBuf,
    agent: ureq::Agent,
}

impl GameInstaller {
    pub fn new(root: impl Into<PathBuf>) -> Self {
        Self { root: root.into(), agent: http_agent() }
    }

    pub fn profile_path(&self, pinned: &PinnedVersions) -> PathBuf {
        self.root.join("profiles").join(format!("{}-fabric-{}.json", pinned.minecraft, pinned.fabric_loader))
    }

    /// The launch profile if the installation for these versions is complete.
    pub fn installed_profile(&self, pinned: &PinnedVersions) -> Option<LaunchProfile> {
        let profile: LaunchProfile = serde_json::from_str(&fs::read_to_string(self.profile_path(pinned)).ok()?).ok()?;
        (profile.java_executable.is_file() && profile.classpath.iter().all(|p| p.is_file()) && profile.fabric_api_jar.is_file())
            .then_some(profile)
    }

    /// Downloads and verifies everything; files already present are checked and kept.
    /// `asset_limit` restricts the number of asset objects (only for tests).
    pub fn install(&self, pinned: &PinnedVersions, progress: &Progress, asset_limit: Option<usize>) -> Result<LaunchProfile, String> {
        let (os, arch) = (os_name(), std::env::consts::ARCH);
        let versions_dir = self.root.join("versions");
        let libraries_dir = self.root.join("libraries");
        let assets_dir = self.root.join("assets");

        // 1. Mojang version JSON (verified against the SHA-1 in the official manifest).
        let manifest = self.json(VERSION_MANIFEST_URL)?;
        let entry = manifest
            .get("versions")
            .and_then(Value::as_array)
            .and_then(|list| list.iter().find(|v| v.get("id").and_then(Value::as_str) == Some(pinned.minecraft.as_str())))
            .ok_or_else(|| format!("Minecraft {} ist bei Mojang nicht gelistet.", pinned.minecraft))?;
        let version = self.verified_json(entry, &versions_dir.join(&pinned.minecraft).join(format!("{}.json", pinned.minecraft)))?;

        let mut jobs = Vec::new();
        let client = version.pointer("/downloads/client").ok_or("Client-Download fehlt")?;
        let client_jar = versions_dir.join(&pinned.minecraft).join(format!("{}.jar", pinned.minecraft));
        jobs.push(sha1_download(client, client_jar.clone())?);
        let libraries = mojang_libraries(&version, &libraries_dir, os, arch)?;
        let mut classpath: Vec<PathBuf> = libraries.iter().map(|d| d.target.clone()).collect();
        jobs.extend(libraries);

        // 2. Assets.
        let asset_ref = version.get("assetIndex").ok_or("Asset-Index fehlt")?;
        let asset_index_id = str_field(asset_ref, "id")?.to_string();
        let index = self.verified_json(asset_ref, &assets_dir.join("indexes").join(format!("{asset_index_id}.json")))?;
        let mut assets = asset_downloads(&index, &assets_dir.join("objects"))?;
        if let Some(limit) = asset_limit {
            assets.truncate(limit);
        }
        jobs.extend(assets);

        // 3. Logging configuration (log4j file Mojang ships for the client).
        let mut logging_config = None;
        let mut logging_argument = None;
        if let Some(file) = version.pointer("/logging/client/file") {
            let target = assets_dir.join("log_configs").join(safe_relative(str_field(file, "id")?).ok_or("unsicherer Name")?);
            jobs.push(sha1_download(file, target.clone())?);
            logging_config = Some(target);
            logging_argument = version.pointer("/logging/client/argument").and_then(Value::as_str).map(String::from);
        }

        // 4. Java runtime from Mojang (the component the version asks for).
        let component = version.pointer("/javaVersion/component").and_then(Value::as_str).ok_or("Java-Version fehlt")?;
        let runtimes = self.json(JAVA_RUNTIMES_URL)?;
        let runtime_ref = runtimes
            .pointer(&format!("/{}/{component}/0/manifest", java_platform()))
            .ok_or_else(|| format!("Keine Java-Runtime „{component}“ für {} bei Mojang.", java_platform()))?;
        let runtime_dir = self.root.join("runtime").join(component).join(java_platform());
        let runtime_manifest = self.verified_json(runtime_ref, &runtime_dir.with_extension("manifest.json"))?;
        jobs.extend(runtime_downloads(&runtime_manifest, &runtime_dir)?);
        let java_executable = runtime_dir.join("bin").join(if os == "windows" { "javaw.exe" } else { "java" });

        // 5. Fabric Loader profile and libraries, Fabric API.
        let fabric_url = format!("{FABRIC_META_URL}/versions/loader/{}/{}/profile/json", pinned.minecraft, pinned.fabric_loader);
        let fabric = self.json(&fabric_url)?;
        for lib in fabric.get("libraries").and_then(Value::as_array).into_iter().flatten() {
            let name = str_field(lib, "name")?;
            let path = maven_path(name).ok_or_else(|| format!("ungültige Fabric-Bibliothek {name}"))?;
            let repo = lib.get("url").and_then(Value::as_str).unwrap_or(FABRIC_MAVEN_URL).trim_end_matches('/').to_string();
            let target = libraries_dir.join(&path);
            // Fabric's version of a library replaces Mojang's (e.g. ASM): drop other versions of the same artifact.
            if let Some(artifact_dir) = target.parent().and_then(Path::parent) {
                classpath.retain(|p| !p.starts_with(artifact_dir));
            }
            let checksum = match lib.get("sha1").and_then(Value::as_str) {
                Some(sha1) => sha1.to_string(),
                None => self.maven_sha1(&repo, &path)?,
            };
            jobs.push(Download { url: format!("{repo}/{path}"), target: target.clone(), size: lib.get("size").and_then(Value::as_u64), checksum: Checksum::Sha1(checksum), executable: false });
            classpath.push(target);
        }
        let api_path = maven_path(&format!("net.fabricmc.fabric-api:fabric-api:{}", pinned.fabric_api)).ok_or("ungültige Fabric-API-Version")?;
        let fabric_api_jar = libraries_dir.join(&api_path);
        let api_sha1 = self.maven_sha1(FABRIC_MAVEN_URL, &api_path)?;
        jobs.push(Download { url: format!("{FABRIC_MAVEN_URL}/{api_path}"), target: fabric_api_jar.clone(), size: None, checksum: Checksum::Sha1(api_sha1), executable: false });
        classpath.push(client_jar);

        download_all(&self.agent, dedupe(jobs), 8, progress)?;

        let args = |source: &Value, kind: &str| -> Vec<Value> {
            source.pointer(&format!("/arguments/{kind}")).and_then(Value::as_array).cloned().unwrap_or_default()
        };
        let profile = LaunchProfile {
            minecraft: pinned.minecraft.clone(),
            fabric_loader: pinned.fabric_loader.clone(),
            fabric_api: pinned.fabric_api.clone(),
            main_class: str_field(&fabric, "mainClass")?.to_string(),
            classpath,
            java_executable,
            assets_dir,
            asset_index: asset_index_id,
            logging_config,
            logging_argument,
            game_arguments: [args(&version, "game"), args(&fabric, "game")].concat(),
            jvm_arguments: [args(&version, "jvm"), args(&fabric, "jvm")].concat(),
            fabric_api_jar,
        };
        let json = serde_json::to_vec_pretty(&profile).map_err(|e| e.to_string())?;
        write_file(&self.profile_path(pinned), &json, false).map_err(|e| e.to_string())?;
        Ok(profile)
    }

    fn json(&self, url: &str) -> Result<Value, String> {
        let bytes = get_bytes(&self.agent, url, MAX_METADATA_BYTES)?;
        serde_json::from_slice(&bytes).map_err(|e| format!("{url}: {e}"))
    }

    /// Downloads a JSON referenced with `url` + `sha1` (+ `size`), verifies and caches it.
    fn verified_json(&self, reference: &Value, cache: &Path) -> Result<Value, String> {
        let download = sha1_download(reference, cache.to_path_buf())?;
        if !is_valid_file(cache, download.size, &download.checksum) {
            let bytes = get_bytes(&self.agent, &download.url, MAX_METADATA_BYTES)?;
            if !crate::download::matches(&bytes, download.size, &download.checksum) {
                return Err(format!("{}: Prüfsumme stimmt nicht – abgelehnt", download.url));
            }
            write_file(cache, &bytes, false).map_err(|e| e.to_string())?;
        }
        serde_json::from_slice(&fs::read(cache).map_err(|e| e.to_string())?).map_err(|e| e.to_string())
    }

    /// SHA-1 published next to a Maven artifact (`<file>.sha1`).
    fn maven_sha1(&self, repo: &str, path: &str) -> Result<String, String> {
        let text = String::from_utf8(get_bytes(&self.agent, &format!("{repo}/{path}.sha1"), 1024)?).map_err(|e| e.to_string())?;
        let sha1 = text.split_whitespace().next().unwrap_or_default().to_lowercase();
        if sha1.len() != 40 || !sha1.chars().all(|c| c.is_ascii_hexdigit()) {
            return Err(format!("{path}: keine gültige Prüfsumme veröffentlicht"));
        }
        Ok(sha1)
    }
}

fn dedupe(jobs: Vec<Download>) -> Vec<Download> {
    let mut by_target: BTreeMap<PathBuf, Download> = BTreeMap::new();
    for job in jobs {
        by_target.entry(job.target.clone()).or_insert(job);
    }
    by_target.into_values().collect()
}

#[cfg(test)]
mod tests {
    use super::*;
    use serde_json::json;

    #[test]
    fn pinned_versions_come_from_gradle_properties() {
        let p = pinned_versions();
        assert!(!p.minecraft.is_empty() && !p.fabric_loader.is_empty() && p.fabric_api.contains(&p.minecraft));
        assert!(p.java >= 21);
    }

    #[test]
    fn rules() {
        let windows_only = json!([{ "action": "allow", "os": { "name": "windows" } }]);
        assert!(rules_allow(Some(&windows_only), "windows", "x86_64"));
        assert!(!rules_allow(Some(&windows_only), "linux", "x86_64"));
        let not_osx = json!([{ "action": "allow" }, { "action": "disallow", "os": { "name": "osx" } }]);
        assert!(rules_allow(Some(&not_osx), "linux", "x86_64"));
        assert!(!rules_allow(Some(&not_osx), "osx", "aarch64"));
        let feature = json!([{ "action": "allow", "features": { "is_demo_user": true } }]);
        assert!(!rules_allow(Some(&feature), "windows", "x86_64"));
        assert!(rules_allow(None, "linux", "x86_64"));
    }

    #[test]
    fn maven_paths() {
        assert_eq!(maven_path("net.fabricmc:fabric-loader:0.20.1").unwrap(), "net/fabricmc/fabric-loader/0.20.1/fabric-loader-0.20.1.jar");
        assert_eq!(maven_path("org.lwjgl:lwjgl:3.3.3:natives-windows").unwrap(), "org/lwjgl/lwjgl/3.3.3/lwjgl-3.3.3-natives-windows.jar");
        assert!(maven_path("a:b").is_none());
        assert!(maven_path("a:..:1").is_none());
    }

    #[test]
    fn libraries_follow_rules_and_stay_inside_their_folder() {
        let version = json!({ "libraries": [
            { "name": "a:b:1", "downloads": { "artifact": { "path": "a/b/1/b-1.jar", "sha1": "0000000000000000000000000000000000000000", "size": 1, "url": "https://libraries.minecraft.net/a/b/1/b-1.jar" } } },
            { "name": "a:n:1:natives-windows", "rules": [{ "action": "allow", "os": { "name": "windows" } }],
              "downloads": { "artifact": { "path": "a/n/1/n-1-natives-windows.jar", "sha1": "1111111111111111111111111111111111111111", "size": 2, "url": "https://x/y" } } }
        ]});
        let root = Path::new("/lib");
        assert_eq!(mojang_libraries(&version, root, "linux", "x86_64").unwrap().len(), 1);
        assert_eq!(mojang_libraries(&version, root, "windows", "x86_64").unwrap().len(), 2);
        let evil = json!({ "libraries": [{ "downloads": { "artifact": { "path": "../../evil.jar", "sha1": "0", "url": "https://x" } } }] });
        assert!(mojang_libraries(&evil, root, "linux", "x86_64").is_err());
    }

    #[test]
    fn assets_are_deduplicated_and_checked() {
        let h = "a9993e364706816aba3e25717850c26c9cd0d89d";
        let index = json!({ "objects": { "a.png": { "hash": h, "size": 3 }, "b.png": { "hash": h, "size": 3 } } });
        let jobs = asset_downloads(&index, Path::new("/assets/objects")).unwrap();
        assert_eq!(jobs.len(), 1);
        assert_eq!(jobs[0].url, format!("{ASSETS_URL}/a9/{h}"));
        assert!(asset_downloads(&json!({ "objects": { "x": { "hash": "../x" } } }), Path::new("/a")).is_err());
    }

    #[test]
    fn runtime_files_keep_executable_flag_and_skip_links() {
        let manifest = json!({ "files": {
            "bin": { "type": "directory" },
            "bin/java": { "type": "file", "executable": true, "downloads": { "raw": { "sha1": "0000000000000000000000000000000000000000", "size": 5, "url": "https://x/java" } } },
            "lib/link": { "type": "link", "target": "../x" }
        }});
        let jobs = runtime_downloads(&manifest, Path::new("/rt")).unwrap();
        assert_eq!(jobs.len(), 1);
        assert!(jobs[0].executable);
    }
}
