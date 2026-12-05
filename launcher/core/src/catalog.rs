//! The signed MavenMC catalog (format: `backend/distribution/src/catalog.ts`, ADR-0012).
//!
//! The launcher trusts nothing it downloads until these checks pass:
//! 1. Ed25519 signature of the exact catalog bytes with the built-in public key,
//! 2. schema, safe relative paths and hash format,
//! 3. not expired, and not older than the newest catalog accepted before (replay protection),
//! 4. every downloaded file: size and SHA-512 as listed in the catalog.

use crate::time::parse_utc_seconds;
use base64::Engine;
use ed25519_dalek::pkcs8::DecodePublicKey;
use ed25519_dalek::{Signature, VerifyingKey};
use serde::{Deserialize, Serialize};
use sha2::{Digest, Sha512};
use std::collections::HashSet;
use std::fmt;

pub const CATALOG_SCHEMA_VERSION: u32 = 1;
pub const CATALOG_PATH: &str = "catalog/v1/index.json";
pub const SIGNATURE_PATH: &str = "catalog/v1/index.json.sig";

/// Public key of the official catalog signing key (owner's key, secret `CATALOG_SIGNING_KEY`).
pub const OFFICIAL_PUBLIC_KEY_PEM: &str =
    include_str!("../../../backend/distribution/release/catalog-signing.public.pem");

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct Catalog {
    pub schema_version: u32,
    pub sequence: u64,
    pub generated_at: String,
    pub expires_at: String,
    pub mods: Vec<CatalogMod>,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct CatalogMod {
    pub id: String,
    pub name: String,
    pub description: String,
    #[serde(default, skip_serializing_if = "Option::is_none")]
    pub icon: Option<CatalogFile>,
    pub versions: Vec<CatalogVersion>,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct CatalogVersion {
    pub version: String,
    pub minecraft: String,
    pub loader: String,
    pub channel: String,
    pub released_at: String,
    pub file: CatalogFile,
    pub dependencies: Vec<CatalogDependency>,
    #[serde(default, skip_serializing_if = "std::ops::Not::not")]
    pub yanked: bool,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct CatalogFile {
    pub path: String,
    pub size: u64,
    pub sha512: String,
}

#[derive(Debug, Clone, PartialEq, Eq, Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct CatalogDependency {
    pub id: String,
    pub kind: String,
    pub range: String,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub enum CatalogError {
    BadSignature,
    BadPublicKey,
    Malformed(String),
    Expired { expires_at: String },
    Replayed { sequence: u64, newest_seen: u64 },
    FileMismatch { path: String, reason: String },
}

impl fmt::Display for CatalogError {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        match self {
            Self::BadSignature => write!(f, "Die Unterschrift des Katalogs ist ungültig – der Katalog wurde abgelehnt."),
            Self::BadPublicKey => write!(f, "Der eingebaute Prüfschlüssel ist ungültig."),
            Self::Malformed(reason) => write!(f, "Der Katalog ist fehlerhaft: {reason}"),
            Self::Expired { expires_at } => write!(f, "Der Katalog ist abgelaufen ({expires_at}) und wurde abgelehnt."),
            Self::Replayed { sequence, newest_seen } => write!(
                f,
                "Der Katalog ist älter als ein bereits geprüfter (Nummer {sequence} < {newest_seen}) und wurde abgelehnt."
            ),
            Self::FileMismatch { path, reason } => write!(f, "Datei {path} wurde abgelehnt: {reason}"),
        }
    }
}

impl std::error::Error for CatalogError {}

/// Verifies signature, content, expiry and sequence; returns the parsed catalog.
pub fn verify_catalog(
    catalog_bytes: &[u8],
    signature_text: &str,
    public_key_pem: &str,
    now_unix: i64,
    newest_seen_sequence: u64,
) -> Result<Catalog, CatalogError> {
    let key = VerifyingKey::from_public_key_pem(public_key_pem.trim()).map_err(|_| CatalogError::BadPublicKey)?;
    let raw = base64::engine::general_purpose::STANDARD
        .decode(signature_text.trim())
        .map_err(|_| CatalogError::BadSignature)?;
    let signature = Signature::from_slice(&raw).map_err(|_| CatalogError::BadSignature)?;
    key.verify_strict(catalog_bytes, &signature).map_err(|_| CatalogError::BadSignature)?;

    let catalog: Catalog =
        serde_json::from_slice(catalog_bytes).map_err(|e| CatalogError::Malformed(e.to_string()))?;
    validate(&catalog).map_err(CatalogError::Malformed)?;

    let expires = parse_utc_seconds(&catalog.expires_at)
        .ok_or_else(|| CatalogError::Malformed("ungültiges Ablaufdatum".into()))?;
    if expires <= now_unix {
        return Err(CatalogError::Expired { expires_at: catalog.expires_at.clone() });
    }
    if catalog.sequence < newest_seen_sequence {
        return Err(CatalogError::Replayed { sequence: catalog.sequence, newest_seen: newest_seen_sequence });
    }
    Ok(catalog)
}

/// Checks a downloaded file against its catalog entry (size + SHA-512).
pub fn verify_file(data: &[u8], file: &CatalogFile) -> Result<(), CatalogError> {
    let mismatch = |reason: String| Err(CatalogError::FileMismatch { path: file.path.clone(), reason });
    if data.len() as u64 != file.size {
        return mismatch(format!("Größe {} statt {}", data.len(), file.size));
    }
    if sha512_hex(data) != file.sha512 {
        return mismatch("Prüfsumme (SHA-512) stimmt nicht".into());
    }
    Ok(())
}

pub fn sha512_hex(data: &[u8]) -> String {
    Sha512::digest(data).iter().map(|b| format!("{b:02x}")).collect()
}

/// Same rule as `isSafePath` in the publishing tool: below `files/`, no `..`, only plain characters.
pub fn is_safe_path(path: &str) -> bool {
    let mut parts = path.split('/');
    if parts.next() != Some("files") {
        return false;
    }
    let rest: Vec<&str> = parts.collect();
    rest.len() >= 2
        && rest.iter().enumerate().all(|(i, part)| {
            !part.is_empty()
                && *part != "."
                && *part != ".."
                && part.chars().all(|c| {
                    c.is_ascii_digit()
                        || c.is_ascii_lowercase()
                        || matches!(c, '_' | '.' | '+' | '-')
                        || (i > 0 && c.is_ascii_uppercase())
                })
        })
}

fn validate(catalog: &Catalog) -> Result<(), String> {
    if catalog.schema_version != CATALOG_SCHEMA_VERSION {
        return Err(format!("unbekannte Version {}", catalog.schema_version));
    }
    let mut ids = HashSet::new();
    for m in &catalog.mods {
        if !ids.insert(m.id.as_str()) {
            return Err(format!("Mod {} doppelt", m.id));
        }
        let files = m.versions.iter().map(|v| &v.file).chain(m.icon.iter());
        for file in files {
            if !is_safe_path(&file.path) {
                return Err(format!("unsicherer Pfad {}", file.path));
            }
            if file.sha512.len() != 128 || !file.sha512.chars().all(|c| c.is_ascii_hexdigit() && !c.is_ascii_uppercase()) {
                return Err(format!("ungültige Prüfsumme bei {}", file.path));
            }
        }
    }
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;

    const BUNDLE: &str = concat!(env!("CARGO_MANIFEST_DIR"), "/tests/fixtures/bundle");
    const TEST_KEY: &str = include_str!("../tests/fixtures/test-signing.public.pem");
    /// 2026-12-02T00:00:00Z – inside the fixture's validity (2026-12-01 … 2026-12-31).
    const NOW: i64 = 1_796_169_600;

    fn read(path: &str) -> Vec<u8> {
        std::fs::read(format!("{BUNDLE}/{path}")).unwrap()
    }

    fn signature() -> String {
        String::from_utf8(read(SIGNATURE_PATH)).unwrap()
    }

    #[test]
    fn accepts_the_signed_fixture_and_its_files() {
        let catalog = verify_catalog(&read(CATALOG_PATH), &signature(), TEST_KEY, NOW, 0).unwrap();
        assert_eq!(catalog.mods.len(), 1);
        let m = &catalog.mods[0];
        assert_eq!(m.id, "true_example");
        verify_file(&read(&m.versions[0].file.path), &m.versions[0].file).unwrap();
        verify_file(&read(&m.icon.as_ref().unwrap().path), m.icon.as_ref().unwrap()).unwrap();
    }

    #[test]
    fn rejects_a_changed_catalog() {
        let mut bytes = read(CATALOG_PATH);
        let pos = bytes.windows(4).position(|w| w == b"Test").unwrap();
        bytes[pos] = b'B';
        assert_eq!(verify_catalog(&bytes, &signature(), TEST_KEY, NOW, 0), Err(CatalogError::BadSignature));
    }

    #[test]
    fn rejects_another_key() {
        let result = verify_catalog(&read(CATALOG_PATH), &signature(), OFFICIAL_PUBLIC_KEY_PEM, NOW, 0);
        assert_eq!(result, Err(CatalogError::BadSignature));
    }

    #[test]
    fn rejects_expired_and_replayed_catalogs() {
        let bytes = read(CATALOG_PATH);
        let later = NOW + 40 * 86_400;
        assert!(matches!(verify_catalog(&bytes, &signature(), TEST_KEY, later, 0), Err(CatalogError::Expired { .. })));
        let catalog = verify_catalog(&bytes, &signature(), TEST_KEY, NOW, 0).unwrap();
        assert!(matches!(
            verify_catalog(&bytes, &signature(), TEST_KEY, NOW, catalog.sequence + 1),
            Err(CatalogError::Replayed { .. })
        ));
        assert!(verify_catalog(&bytes, &signature(), TEST_KEY, NOW, catalog.sequence).is_ok());
    }

    #[test]
    fn rejects_changed_files() {
        let catalog = verify_catalog(&read(CATALOG_PATH), &signature(), TEST_KEY, NOW, 0).unwrap();
        let file = &catalog.mods[0].versions[0].file;
        let mut data = read(&file.path);
        data[10] ^= 0xff;
        assert!(matches!(verify_file(&data, file), Err(CatalogError::FileMismatch { .. })));
        assert!(matches!(verify_file(&data[1..], file), Err(CatalogError::FileMismatch { .. })));
    }

    #[test]
    fn official_key_is_valid() {
        assert!(VerifyingKey::from_public_key_pem(OFFICIAL_PUBLIC_KEY_PEM.trim()).is_ok());
    }

    #[test]
    fn safe_paths() {
        assert!(is_safe_path("files/true_timber/0.1.0+mc26.3/true_timber-0.1.0+mc26.3.jar"));
        assert!(is_safe_path("files/true_timber/icon.png"));
        for bad in ["files/../x", "files/a/../../b", "/files/a/b", "files/a", "files/A/b", "other/a/b", "files/a//b", "files/a/b c"] {
            assert!(!is_safe_path(bad), "{bad}");
        }
    }
}
