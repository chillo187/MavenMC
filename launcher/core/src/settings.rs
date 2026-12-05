//! Launcher settings, stored as JSON in the user's app config folder.

use serde::{Deserialize, Serialize};
use std::fmt;
use std::fs;
use std::path::Path;

/// Default catalog address: the local file server of Phase 3 (`node src/cli.ts serve`).
pub const DEFAULT_CATALOG_URL: &str = "http://127.0.0.1:8080";

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "camelCase", default)]
pub struct Settings {
    /// Base URL of the signed catalog (Phase 3). `https://` anywhere, plain `http://` only on this computer.
    pub catalog_url: String,
    /// Player name in the developer test mode (offline, singleplayer only).
    pub offline_name: String,
    /// Maximum memory for the game in MB.
    pub max_memory_mb: u32,
}

pub const DEFAULT_MAX_MEMORY_MB: u32 = 4096;

impl Default for Settings {
    fn default() -> Self {
        Self { catalog_url: DEFAULT_CATALOG_URL.to_string(), offline_name: "Tester".to_string(), max_memory_mb: DEFAULT_MAX_MEMORY_MB }
    }
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub enum SettingsError {
    InvalidCatalogUrl(String),
    Invalid(String),
    Io(String),
}

impl fmt::Display for SettingsError {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        match self {
            Self::InvalidCatalogUrl(reason) => write!(f, "Ungültige Katalog-Adresse: {reason}"),
            Self::Invalid(reason) => write!(f, "{reason}"),
            Self::Io(reason) => write!(f, "Einstellungen konnten nicht gespeichert werden: {reason}"),
        }
    }
}

impl std::error::Error for SettingsError {}

impl Settings {
    /// Normalises and checks the settings; returns the cleaned value.
    pub fn validated(&self) -> Result<Settings, SettingsError> {
        let offline_name = crate::launch::validate_player_name(&self.offline_name).map_err(SettingsError::Invalid)?;
        if !(1024..=32768).contains(&self.max_memory_mb) {
            return Err(SettingsError::Invalid("Arbeitsspeicher muss zwischen 1024 und 32768 MB liegen.".into()));
        }
        Ok(Settings { catalog_url: validate_catalog_url(&self.catalog_url)?, offline_name, max_memory_mb: self.max_memory_mb })
    }

    /// Reads the settings file; a missing, unreadable or invalid file gives the defaults.
    pub fn load_or_default(file: &Path) -> Settings {
        fs::read_to_string(file)
            .ok()
            .and_then(|text| serde_json::from_str::<Settings>(&text).ok())
            .and_then(|settings| settings.validated().ok())
            .unwrap_or_default()
    }

    /// Validates and writes the settings atomically (temporary file + rename).
    pub fn save(&self, file: &Path) -> Result<Settings, SettingsError> {
        let clean = self.validated()?;
        let io = |e: std::io::Error| SettingsError::Io(e.to_string());
        if let Some(dir) = file.parent() {
            fs::create_dir_all(dir).map_err(io)?;
        }
        let json = serde_json::to_string_pretty(&clean).map_err(|e| SettingsError::Io(e.to_string()))?;
        let tmp = file.with_extension("json.tmp");
        fs::write(&tmp, json + "\n").map_err(io)?;
        fs::rename(&tmp, file).map_err(io)?;
        Ok(clean)
    }
}

/// Accepts `https://host[:port][/path]`, and `http://` only for 127.0.0.1 / localhost (local testing).
/// Removes a trailing slash.
pub fn validate_catalog_url(raw: &str) -> Result<String, SettingsError> {
    let url = raw.trim().trim_end_matches('/');
    let invalid = |reason: &str| Err(SettingsError::InvalidCatalogUrl(reason.to_string()));
    if url.is_empty() || url.len() > 2048 {
        return invalid("leer oder zu lang");
    }
    if url.chars().any(|c| c.is_whitespace() || c.is_control()) {
        return invalid("enthält Leerzeichen");
    }
    let (rest, secure) = if let Some(rest) = url.strip_prefix("https://") {
        (rest, true)
    } else if let Some(rest) = url.strip_prefix("http://") {
        (rest, false)
    } else {
        return invalid("muss mit https:// beginnen");
    };
    if rest.contains(['?', '#', '@', '\\']) {
        return invalid("darf keine Parameter, Anker oder Zugangsdaten enthalten");
    }
    let host_port = rest.split('/').next().unwrap_or_default();
    let host = match host_port.rsplit_once(':') {
        Some((host, port)) if !port.is_empty() && port.chars().all(|c| c.is_ascii_digit()) => host,
        Some(_) => return invalid("ungültiger Port"),
        None => host_port,
    };
    if host.is_empty() || !host.chars().all(|c| c.is_ascii_alphanumeric() || c == '.' || c == '-') {
        return invalid("ungültiger Servername");
    }
    if !secure && host != "127.0.0.1" && host != "localhost" {
        return invalid("http:// ist nur für diesen Computer erlaubt (127.0.0.1), sonst https://");
    }
    Ok(url.to_string())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn accepts_local_and_https_urls() {
        assert_eq!(validate_catalog_url("http://127.0.0.1:8080/").unwrap(), "http://127.0.0.1:8080");
        assert_eq!(validate_catalog_url(" https://dl.example.org ").unwrap(), "https://dl.example.org");
        assert_eq!(validate_catalog_url("https://example.org:8443/mavenmc").unwrap(), "https://example.org:8443/mavenmc");
        assert!(validate_catalog_url("http://localhost:8080").is_ok());
    }

    #[test]
    fn rejects_unsafe_urls() {
        for bad in [
            "",
            "ftp://example.org",
            "http://example.org",
            "https://user:pw@example.org",
            "https://example.org/?x=1",
            "https://exa mple.org",
            "https://example.org:abc",
            "https://",
            "file:///C:/catalog",
        ] {
            assert!(validate_catalog_url(bad).is_err(), "{bad} must be rejected");
        }
    }

    #[test]
    fn saves_and_loads_settings() {
        let dir = std::env::temp_dir().join(format!("mavenmc-settings-{}", std::process::id()));
        let file = dir.join("settings.json");
        let saved = Settings { catalog_url: "https://dl.example.org/".into(), ..Settings::default() }.save(&file).unwrap();
        assert_eq!(saved.catalog_url, "https://dl.example.org");
        assert_eq!(Settings::load_or_default(&file), saved);
        fs::write(&file, "{ broken").unwrap();
        assert_eq!(Settings::load_or_default(&file), Settings::default());
        fs::remove_dir_all(dir).unwrap();
    }

    #[test]
    fn old_settings_files_get_defaults_for_new_fields() {
        let parsed: Settings = serde_json::from_str(r#"{"catalogUrl":"http://127.0.0.1:8080"}"#).unwrap();
        assert_eq!(parsed.offline_name, "Tester");
        assert_eq!(parsed.max_memory_mb, DEFAULT_MAX_MEMORY_MB);
        assert!(Settings { max_memory_mb: 100, ..Settings::default() }.validated().is_err());
        assert!(Settings { offline_name: "x".into(), ..Settings::default() }.validated().is_err());
    }

    #[test]
    fn invalid_settings_are_not_saved() {
        let file = std::env::temp_dir().join("mavenmc-never-written.json");
        assert!(Settings { catalog_url: "http://evil.example".into(), ..Settings::default() }.save(&file).is_err());
        assert!(!file.exists());
    }
}
