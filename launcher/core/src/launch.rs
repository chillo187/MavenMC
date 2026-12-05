//! Starting the game for an instance (package 4.6).
//!
//! Builds the Java command line from the launch profile (4.5): Mojang's and Fabric's argument lists with
//! their rules evaluated and `${placeholders}` filled in, the instance's own game folder, the shared assets
//! and libraries. The player identity comes from an [`Account`]:
//! - [`Account::OfflineTest`] – developer test mode while the Microsoft login is deferred (owner decision
//!   2026-12-04): singleplayer only, a local name, no access token. Only available in builds with the
//!   `offline-test-mode` feature of the Tauri app; public release builds must not enable it (PHASE_04).

use crate::download::{is_valid_file, sha1_hex, write_file, Checksum};
use crate::game::{os_name, rules_allow, LaunchProfile};
use md5::{Digest, Md5};
use serde_json::Value;
use std::fs;
use std::path::{Path, PathBuf};

#[derive(Debug, Clone, PartialEq, Eq)]
pub enum Account {
    OfflineTest { name: String },
}

impl Account {
    pub fn name(&self) -> &str {
        match self {
            Account::OfflineTest { name } => name,
        }
    }

    /// UUID as Minecraft computes it for offline players (`UUID.nameUUIDFromBytes("OfflinePlayer:" + name)`).
    pub fn uuid(&self) -> String {
        let mut hash: [u8; 16] = Md5::digest(format!("OfflinePlayer:{}", self.name()).as_bytes()).into();
        hash[6] = (hash[6] & 0x0f) | 0x30; // version 3
        hash[8] = (hash[8] & 0x3f) | 0x80; // IETF variant
        hash.iter().map(|b| format!("{b:02x}")).collect()
    }
}

/// Valid Minecraft player name: 3–16 characters, letters, digits, underscore.
pub fn validate_player_name(name: &str) -> Result<String, String> {
    let name = name.trim();
    if (3..=16).contains(&name.len()) && name.chars().all(|c| c.is_ascii_alphanumeric() || c == '_') {
        Ok(name.to_string())
    } else {
        Err("Der Spielername muss 3–16 Zeichen lang sein (Buchstaben, Ziffern, _).".into())
    }
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct LaunchCommand {
    pub java: PathBuf,
    pub args: Vec<String>,
    pub working_dir: PathBuf,
}

pub struct LaunchOptions<'a> {
    pub game_dir: &'a Path,
    pub natives_dir: &'a Path,
    pub max_memory_mb: u32,
    pub launcher_version: &'a str,
}

/// Puts the Fabric API jar of the profile into the instance's mods folder (verified copy) and removes other
/// Fabric API versions the launcher put there before.
pub fn prepare_mods(profile: &LaunchProfile, game_dir: &Path) -> Result<(), String> {
    let mods = game_dir.join("mods");
    fs::create_dir_all(&mods).map_err(|e| e.to_string())?;
    let source = fs::read(&profile.fabric_api_jar).map_err(|e| format!("Fabric API fehlt: {e}"))?;
    let name = format!("fabric-api-{}.jar", profile.fabric_api);
    let target = mods.join(&name);
    if !is_valid_file(&target, Some(source.len() as u64), &Checksum::Sha1(sha1_hex(&source))) {
        write_file(&target, &source, false).map_err(|e| e.to_string())?;
    }
    for entry in fs::read_dir(&mods).map_err(|e| e.to_string())?.flatten() {
        let file = entry.file_name().to_string_lossy().to_string();
        if file.starts_with("fabric-api-") && file.ends_with(".jar") && file != name {
            let _ = fs::remove_file(entry.path());
        }
    }
    Ok(())
}

pub fn build_command(profile: &LaunchProfile, account: &Account, options: &LaunchOptions) -> LaunchCommand {
    let separator = if os_name() == "windows" { ";" } else { ":" };
    let classpath = profile.classpath.iter().map(|p| p.to_string_lossy().to_string()).collect::<Vec<_>>().join(separator);
    let libraries_dir = profile
        .classpath
        .first()
        .and_then(|p| p.ancestors().find(|a| a.file_name().is_some_and(|n| n == "libraries")))
        .map(Path::to_path_buf)
        .unwrap_or_default();
    let version_name = format!("fabric-loader-{}-{}", profile.fabric_loader, profile.minecraft);
    let path = |p: &Path| p.to_string_lossy().to_string();
    let values: Vec<(&str, String)> = vec![
        ("auth_player_name", account.name().to_string()),
        ("auth_uuid", account.uuid()),
        ("auth_access_token", "0".into()),
        ("auth_xuid", String::new()),
        ("clientid", String::new()),
        ("user_type", "legacy".into()),
        ("version_name", version_name),
        ("version_type", "MavenMC".into()),
        ("game_directory", path(options.game_dir)),
        ("assets_root", path(&profile.assets_dir)),
        ("assets_index_name", profile.asset_index.clone()),
        ("natives_directory", path(options.natives_dir)),
        ("launcher_name", "MavenMC".into()),
        ("launcher_version", options.launcher_version.to_string()),
        ("classpath", classpath),
        ("classpath_separator", separator.into()),
        ("library_directory", path(&libraries_dir)),
    ];
    let fill = |text: &str| {
        let mut out = text.to_string();
        for (key, value) in &values {
            out = out.replace(&format!("${{{key}}}"), value);
        }
        out
    };

    // Mojang's logging config (profile.logging_config) writes XML events for the official launcher's viewer;
    // without it the game uses its built-in plain-text console format, which the log view shows directly.
    let mut args = vec![format!("-Xmx{}M", options.max_memory_mb), "-Xms512M".to_string()];
    args.extend(resolve_arguments(&profile.jvm_arguments).iter().map(|a| fill(a)));
    args.push(profile.main_class.clone());
    args.extend(resolve_arguments(&profile.game_arguments).iter().map(|a| fill(a)));
    LaunchCommand { java: profile.java_executable.clone(), args, working_dir: options.game_dir.to_path_buf() }
}

/// Flattens Mojang/Fabric argument entries: plain strings, or `{rules, value}` with a string or list value.
fn resolve_arguments(entries: &[Value]) -> Vec<String> {
    let (os, arch) = (os_name(), std::env::consts::ARCH);
    let mut out = Vec::new();
    for entry in entries {
        match entry {
            Value::String(s) => out.push(s.clone()),
            Value::Object(_) if rules_allow(entry.get("rules"), os, arch) => match entry.get("value") {
                Some(Value::String(s)) => out.push(s.clone()),
                Some(Value::Array(list)) => out.extend(list.iter().filter_map(Value::as_str).map(String::from)),
                _ => {}
            },
            _ => {}
        }
    }
    out
}

/// Newest crash report written after `since` (seconds since the epoch) in the instance's game folder.
pub fn newest_crash_report(game_dir: &Path, since: std::time::SystemTime) -> Option<PathBuf> {
    fs::read_dir(game_dir.join("crash-reports"))
        .ok()?
        .flatten()
        .filter_map(|e| Some((e.metadata().ok()?.modified().ok()?, e.path())))
        .filter(|(modified, _)| *modified >= since)
        .max_by_key(|(modified, _)| *modified)
        .map(|(_, p)| p)
}

#[cfg(test)]
mod tests {
    use super::*;
    use serde_json::json;

    fn profile() -> LaunchProfile {
        LaunchProfile {
            minecraft: "26.3".into(),
            fabric_loader: "0.20.1".into(),
            fabric_api: "0.168.0+26.3".into(),
            main_class: "net.fabricmc.loader.impl.launch.knot.KnotClient".into(),
            classpath: vec![PathBuf::from("/data/game/libraries/a/b/1/b-1.jar"), PathBuf::from("/data/game/versions/26.3/26.3.jar")],
            java_executable: PathBuf::from("/data/game/runtime/java"),
            assets_dir: PathBuf::from("/data/game/assets"),
            asset_index: "30".into(),
            logging_config: Some(PathBuf::from("/data/game/assets/log_configs/client.xml")),
            logging_argument: Some("-Dlog4j.configurationFile=${path}".into()),
            game_arguments: vec![
                json!("--username"), json!("${auth_player_name}"),
                json!("--gameDir"), json!("${game_directory}"),
                json!("--assetIndex"), json!("${assets_index_name}"),
                json!("--uuid"), json!("${auth_uuid}"),
                json!({ "rules": [{ "action": "allow", "features": { "is_demo_user": true } }], "value": "--demo" }),
            ],
            jvm_arguments: vec![
                json!({ "rules": [{ "action": "allow", "os": { "name": "osx" } }], "value": ["-XstartOnFirstThread"] }),
                json!("-Djava.library.path=${natives_directory}"),
                json!("-cp"), json!("${classpath}"),
            ],
            fabric_api_jar: PathBuf::from("/data/game/libraries/fabric-api.jar"),
        }
    }

    #[test]
    fn offline_uuid_matches_minecraft() {
        // Value of UUID.nameUUIDFromBytes("OfflinePlayer:Notch".getBytes(UTF_8)) in Java.
        let account = Account::OfflineTest { name: "Notch".into() };
        assert_eq!(account.uuid(), "b50ad385829d3141a2167e7d7539ba7f");
    }

    #[test]
    fn builds_the_command_line() {
        let account = Account::OfflineTest { name: "Tester".into() };
        let options = LaunchOptions { game_dir: Path::new("/data/instances/a/minecraft"), natives_dir: Path::new("/data/game/natives"), max_memory_mb: 4096, launcher_version: "0.1.0" };
        let cmd = build_command(&profile(), &account, &options);
        let args = cmd.args.join(" ");
        assert!(args.starts_with("-Xmx4096M -Xms512M "));
        assert!(!args.contains("log4j.configurationFile"), "plain-text log for the log view");
        assert!(args.contains("-Djava.library.path=/data/game/natives"));
        assert!(args.contains("net.fabricmc.loader.impl.launch.knot.KnotClient --username Tester"));
        assert!(args.contains("--gameDir /data/instances/a/minecraft --assetIndex 30"));
        assert!(!args.contains("--demo"), "feature arguments stay off");
        assert!(!args.contains("${"), "every placeholder is filled: {args}");
        assert_eq!(cmd.args.contains(&"-XstartOnFirstThread".to_string()), os_name() == "osx");
        assert_eq!(cmd.working_dir, PathBuf::from("/data/instances/a/minecraft"));
    }

    #[test]
    fn player_names() {
        assert!(validate_player_name("Tester_1").is_ok());
        for bad in ["ab", "x".repeat(17).as_str(), "mit leer", "ümlaut"] {
            assert!(validate_player_name(bad).is_err(), "{bad}");
        }
    }
}
