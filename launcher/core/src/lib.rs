//! MavenMC Launcher core: everything that does not need a window. The Tauri app (`src-tauri`) only wires
//! these functions to commands; all logic lives here so it can be unit-tested on any OS.

pub mod catalog;
pub mod catalog_client;
pub mod companions;
pub mod download;
pub mod game;
pub mod instances;
pub mod launch;
pub mod settings;
pub mod time;
