//! Companion mods: third-party libraries that True mods recommend but must not bundle (their authors ask for
//! separate installation, e.g. Bendable Cuboids, ADR-0016). The launcher installs them next to the True mods
//! that ask for them, straight from Modrinth, pinned to one version and verified by size and SHA-512.

use crate::catalog::{verify_file, CatalogFile};
use crate::catalog_client::Fetch;

/// One pinned third-party mod file.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Companion {
    pub id: &'static str,
    pub name: &'static str,
    pub version: &'static str,
    pub minecraft: &'static str,
    /// Download address (Modrinth CDN, https only).
    pub url: &'static str,
    pub file_name: &'static str,
    pub size: u64,
    pub sha512: &'static str,
}

impl Companion {
    pub fn file(&self) -> CatalogFile {
        CatalogFile { path: self.url.to_string(), size: self.size, sha512: self.sha512.to_string() }
    }
}

/// Pinned companions. Update together with `bendable_cuboids_version` in `minecraft/gradle.properties`.
pub const COMPANIONS: &[Companion] = &[Companion {
    // Bendable Cuboids 2.1.0 for 26.3 (MIT, ZigyTheBird; Modrinth project OI3FlFon, version DbUl93Sa):
    // bends arms and legs in the True Combat animations.
    id: "bendable_cuboids",
    name: "Bendable Cuboids",
    version: "2.1.0",
    minecraft: "26.3",
    url: "https://cdn.modrinth.com/data/OI3FlFon/versions/DbUl93Sa/BendableCuboidsMerged-2.1.0%2Bmc.26.3.jar",
    file_name: "BendableCuboidsMerged-2.1.0+mc.26.3.jar",
    size: 59841,
    sha512: "59428a7e216b0b0fef73e09d8859a608386643309470917f11b6a806295ee9d697adf81fae50d7f5543a6587e923915c2e472c1443f26a3588a127210a309616",
}];

/// The companion with this mod id for this Minecraft version, if the launcher knows one.
pub fn find(id: &str, minecraft: &str) -> Option<&'static Companion> {
    COMPANIONS.iter().find(|c| c.id == id && c.minecraft == minecraft)
}

/// Downloads a companion and checks it against the pinned size and SHA-512.
pub fn download(companion: &Companion, fetch: &dyn Fetch) -> Result<Vec<u8>, String> {
    let data = fetch.get(companion.url, companion.size)?;
    verify_file(&data, &companion.file()).map_err(|e| format!("{}: {e}", companion.name))?;
    Ok(data)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn pinned_entries_are_well_formed() {
        for c in COMPANIONS {
            assert!(c.url.starts_with("https://cdn.modrinth.com/"), "{}", c.id);
            assert_eq!(c.sha512.len(), 128, "{}", c.id);
            assert!(c.sha512.chars().all(|ch| ch.is_ascii_hexdigit() && !ch.is_ascii_uppercase()), "{}", c.id);
            assert!(!c.file_name.contains(['/', '\\']), "{}", c.id);
        }
        assert!(find("bendable_cuboids", "26.3").is_some());
        assert!(find("bendable_cuboids", "1.21").is_none());
    }

    struct Bytes(Vec<u8>);

    impl Fetch for Bytes {
        fn get(&self, _: &str, _: u64) -> Result<Vec<u8>, String> {
            Ok(self.0.clone())
        }
    }

    #[test]
    fn rejects_a_file_that_does_not_match() {
        let c = &COMPANIONS[0];
        let err = download(c, &Bytes(vec![0; c.size as usize])).unwrap_err();
        assert!(err.contains("SHA-512"), "{err}");
        assert!(download(c, &Bytes(vec![1, 2, 3])).unwrap_err().contains("Größe"));
    }
}
