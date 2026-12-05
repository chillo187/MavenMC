//! Downloads the catalog, verifies it (see `catalog`) and keeps a verified copy for offline use.
//!
//! Stored in the launcher's data folder (`catalog/`):
//! - `state.json`  – highest catalog sequence ever accepted (replay protection survives restarts)
//! - `index.json`, `index.json.sig` – last verified catalog, used when the server is not reachable
//! - `icons/<sha512>` – verified mod icons

use crate::catalog::{verify_catalog, verify_file, Catalog, CatalogError, CATALOG_PATH, SIGNATURE_PATH};
use serde::{Deserialize, Serialize};
use std::fs;
use std::io::Read;
use std::path::{Path, PathBuf};
use std::time::Duration;

const MAX_CATALOG_BYTES: u64 = 8 * 1024 * 1024;
const MAX_SIGNATURE_BYTES: u64 = 1024;
const MAX_ICON_BYTES: u64 = 1024 * 1024;

/// Source of bytes by relative bundle path (HTTP server, or a folder in tests).
pub trait Fetch {
    fn get(&self, path: &str, max_bytes: u64) -> Result<Vec<u8>, String>;
}

pub struct HttpFetch {
    base: String,
    agent: ureq::Agent,
}

impl HttpFetch {
    pub fn new(base_url: &str) -> Self {
        let agent = ureq::AgentBuilder::new()
            .timeout_connect(Duration::from_secs(10))
            .timeout(Duration::from_secs(60))
            .user_agent(concat!("MavenMC-Launcher/", env!("CARGO_PKG_VERSION")))
            .build();
        Self { base: base_url.trim_end_matches('/').to_string(), agent }
    }
}

impl Fetch for HttpFetch {
    fn get(&self, path: &str, max_bytes: u64) -> Result<Vec<u8>, String> {
        // Absolute https addresses (pinned companion mods) are used as they are; everything else is relative to
        // the catalog server.
        let url = if path.starts_with("https://") { path.to_string() } else { format!("{}/{}", self.base, path) };
        let response = self.agent.get(&url).call().map_err(|e| match e {
            ureq::Error::Status(code, _) => format!("Server antwortet mit {code} für {path}"),
            ureq::Error::Transport(t) => format!("Server nicht erreichbar ({t})"),
        })?;
        read_limited(response.into_reader(), max_bytes, path)
    }
}

pub struct DirFetch(pub PathBuf);

impl Fetch for DirFetch {
    fn get(&self, path: &str, max_bytes: u64) -> Result<Vec<u8>, String> {
        let file = fs::File::open(self.0.join(path)).map_err(|e| format!("{path}: {e}"))?;
        read_limited(file, max_bytes, path)
    }
}

fn read_limited(reader: impl Read, max_bytes: u64, path: &str) -> Result<Vec<u8>, String> {
    let mut data = Vec::new();
    reader.take(max_bytes + 1).read_to_end(&mut data).map_err(|e| format!("{path}: {e}"))?;
    if data.len() as u64 > max_bytes {
        return Err(format!("{path} ist zu groß"));
    }
    Ok(data)
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Serialize)]
#[serde(rename_all = "camelCase")]
pub enum CatalogSource {
    /// Freshly downloaded and verified.
    Server,
    /// Server not reachable: the last verified copy (still valid).
    Offline,
}

#[derive(Debug, Clone)]
pub struct LoadedCatalog {
    pub catalog: Catalog,
    pub source: CatalogSource,
    /// Reason the server could not be used (only for `Offline`).
    pub offline_reason: Option<String>,
}

#[derive(Debug, Default, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
struct State {
    newest_sequence: u64,
}

pub struct CatalogStore {
    dir: PathBuf,
    public_key_pem: String,
}

impl CatalogStore {
    pub fn new(dir: impl Into<PathBuf>, public_key_pem: &str) -> Self {
        Self { dir: dir.into(), public_key_pem: public_key_pem.to_string() }
    }

    /// Downloads and verifies the catalog. If the server cannot be reached, falls back to the last verified
    /// copy (checked again, so it is refused once expired). A catalog that fails verification is never used.
    pub fn load(&self, fetch: &dyn Fetch, now_unix: i64) -> Result<LoadedCatalog, String> {
        let newest = self.state().newest_sequence;
        let downloaded = fetch
            .get(CATALOG_PATH, MAX_CATALOG_BYTES)
            .and_then(|bytes| Ok((bytes, fetch.get(SIGNATURE_PATH, MAX_SIGNATURE_BYTES)?)));
        match downloaded {
            Ok((bytes, signature)) => {
                let signature = String::from_utf8(signature).map_err(|_| CatalogError::BadSignature.to_string())?;
                let catalog = verify_catalog(&bytes, &signature, &self.public_key_pem, now_unix, newest)
                    .map_err(|e| e.to_string())?;
                self.save_verified(&bytes, &signature, catalog.sequence)?;
                Ok(LoadedCatalog { catalog, source: CatalogSource::Server, offline_reason: None })
            }
            Err(network_error) => {
                let cached = fs::read(self.dir.join("index.json")).ok().zip(fs::read_to_string(self.dir.join("index.json.sig")).ok());
                let Some((bytes, signature)) = cached else {
                    return Err(format!("{network_error}. Es gibt noch keine gespeicherte Kopie des Katalogs."));
                };
                let catalog = verify_catalog(&bytes, &signature, &self.public_key_pem, now_unix, newest)
                    .map_err(|e| format!("{network_error}. Gespeicherte Kopie unbrauchbar: {e}"))?;
                Ok(LoadedCatalog { catalog, source: CatalogSource::Offline, offline_reason: Some(network_error) })
            }
        }
    }

    /// Returns the verified icon bytes of a mod (from the icon cache or downloaded), or `None`.
    pub fn icon(&self, fetch: &dyn Fetch, file: &crate::catalog::CatalogFile) -> Option<Vec<u8>> {
        let cached = self.dir.join("icons").join(&file.sha512);
        if let Ok(data) = fs::read(&cached) {
            if verify_file(&data, file).is_ok() {
                return Some(data);
            }
        }
        if file.size > MAX_ICON_BYTES {
            return None;
        }
        let data = fetch.get(&file.path, MAX_ICON_BYTES).ok()?;
        verify_file(&data, file).ok()?;
        let _ = fs::create_dir_all(self.dir.join("icons")).and_then(|_| write_atomic(&cached, &data));
        Some(data)
    }

    fn state(&self) -> State {
        fs::read_to_string(self.dir.join("state.json"))
            .ok()
            .and_then(|text| serde_json::from_str(&text).ok())
            .unwrap_or_default()
    }

    fn save_verified(&self, bytes: &[u8], signature: &str, sequence: u64) -> Result<(), String> {
        let io = |e: std::io::Error| format!("Katalog konnte nicht gespeichert werden: {e}");
        fs::create_dir_all(&self.dir).map_err(io)?;
        write_atomic(&self.dir.join("index.json"), bytes).map_err(io)?;
        write_atomic(&self.dir.join("index.json.sig"), signature.as_bytes()).map_err(io)?;
        let state = serde_json::to_vec(&State { newest_sequence: sequence.max(self.state().newest_sequence) })
            .map_err(|e| e.to_string())?;
        write_atomic(&self.dir.join("state.json"), &state).map_err(io)
    }
}

fn write_atomic(file: &Path, data: &[u8]) -> std::io::Result<()> {
    let tmp = file.with_extension("tmp");
    fs::write(&tmp, data)?;
    fs::rename(tmp, file)
}

#[cfg(test)]
mod tests {
    use super::*;

    const TEST_KEY: &str = include_str!("../tests/fixtures/test-signing.public.pem");
    const NOW: i64 = 1_796_169_600;

    fn bundle() -> PathBuf {
        PathBuf::from(concat!(env!("CARGO_MANIFEST_DIR"), "/tests/fixtures/bundle"))
    }

    fn temp_dir(name: &str) -> PathBuf {
        let dir = std::env::temp_dir().join(format!("mavenmc-{name}-{}", std::process::id()));
        let _ = fs::remove_dir_all(&dir);
        dir
    }

    struct Unreachable;
    impl Fetch for Unreachable {
        fn get(&self, _: &str, _: u64) -> Result<Vec<u8>, String> {
            Err("Server nicht erreichbar".into())
        }
    }

    #[test]
    fn loads_from_server_then_works_offline() {
        let dir = temp_dir("catalog-offline");
        let store = CatalogStore::new(&dir, TEST_KEY);
        let online = store.load(&DirFetch(bundle()), NOW).unwrap();
        assert_eq!(online.source, CatalogSource::Server);
        let offline = store.load(&Unreachable, NOW).unwrap();
        assert_eq!(offline.source, CatalogSource::Offline);
        assert_eq!(offline.catalog, online.catalog);
        // The offline copy expires like any catalog.
        assert!(store.load(&Unreachable, NOW + 60 * 86_400).is_err());
        fs::remove_dir_all(dir).unwrap();
    }

    #[test]
    fn without_server_and_copy_there_is_a_clear_error() {
        let dir = temp_dir("catalog-none");
        let error = CatalogStore::new(&dir, TEST_KEY).load(&Unreachable, NOW).unwrap_err();
        assert!(error.contains("keine gespeicherte Kopie"), "{error}");
    }

    #[test]
    fn a_replayed_older_catalog_is_refused_after_a_newer_one() {
        let dir = temp_dir("catalog-replay");
        fs::create_dir_all(&dir).unwrap();
        fs::write(dir.join("state.json"), r#"{"newestSequence": 99999999999}"#).unwrap();
        let error = CatalogStore::new(&dir, TEST_KEY).load(&DirFetch(bundle()), NOW).unwrap_err();
        assert!(error.contains("älter"), "{error}");
        fs::remove_dir_all(dir).unwrap();
    }

    #[test]
    fn icons_are_verified_and_cached() {
        let dir = temp_dir("catalog-icons");
        let store = CatalogStore::new(&dir, TEST_KEY);
        let loaded = store.load(&DirFetch(bundle()), NOW).unwrap();
        let icon = loaded.catalog.mods[0].icon.clone().unwrap();
        assert!(store.icon(&DirFetch(bundle()), &icon).is_some());
        assert!(store.icon(&Unreachable, &icon).is_some(), "served from the cache");
        let mut wrong = icon.clone();
        wrong.sha512 = "0".repeat(128);
        assert!(store.icon(&DirFetch(bundle()), &wrong).is_none(), "a mismatching icon is not used");
        fs::remove_dir_all(dir).unwrap();
    }
}
