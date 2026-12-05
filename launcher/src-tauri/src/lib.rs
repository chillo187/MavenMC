//! Tauri commands of the MavenMC Launcher. Each command is a thin wrapper around `mavenmc-launcher-core`.

use base64::Engine;
use mavenmc_launcher_core::catalog::{CatalogDependency, OFFICIAL_PUBLIC_KEY_PEM};
use mavenmc_launcher_core::catalog_client::{CatalogSource, CatalogStore, HttpFetch};
use mavenmc_launcher_core::download::Progress;
use mavenmc_launcher_core::game::{pinned_versions, GameInstaller, PinnedVersions};
use mavenmc_launcher_core::instances::{Instance, InstanceStore};
use mavenmc_launcher_core::launch::{build_command, newest_crash_report, prepare_mods, Account, LaunchOptions};
use std::collections::HashMap;
use std::io::{BufRead, BufReader};
use std::process::{Child, Command, Stdio};
use std::sync::atomic::{AtomicBool, Ordering};
use std::sync::Arc;
use tauri::Emitter;
use mavenmc_launcher_core::settings::Settings;
use mavenmc_launcher_core::time::now_unix;
use serde::Serialize;
use std::path::PathBuf;
use std::sync::Mutex;
use tauri::Manager;

struct AppState {
    settings: Mutex<Settings>,
    settings_file: PathBuf,
    catalog_dir: PathBuf,
    instances_dir: PathBuf,
    game_dir: PathBuf,
    installing: Arc<AtomicBool>,
    running: Arc<Mutex<HashMap<String, Child>>>,
}

#[derive(Clone, Serialize)]
#[serde(rename_all = "camelCase")]
struct GameLog {
    id: String,
    line: String,
}

#[derive(Clone, Serialize)]
#[serde(rename_all = "camelCase")]
struct GameState {
    id: String,
    /// "installing" | "starting" | "running" | "exited"
    state: String,
    code: Option<i32>,
    crashed: bool,
    crash_report: Option<String>,
}

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
struct BuildInfo {
    version: String,
    offline_test_mode: bool,
}

#[tauri::command]
fn build_info(app: tauri::AppHandle) -> BuildInfo {
    BuildInfo { version: app.package_info().version.to_string(), offline_test_mode: cfg!(feature = "offline-test-mode") }
}

#[tauri::command]
fn running_instances(state: tauri::State<'_, AppState>) -> Vec<String> {
    state.running.lock().expect("running lock").keys().cloned().collect()
}

#[tauri::command]
fn stop_instance(state: tauri::State<'_, AppState>, id: String) -> Result<(), String> {
    match state.running.lock().expect("running lock").get_mut(&id) {
        Some(child) => child.kill().map_err(|e| e.to_string()),
        None => Ok(()),
    }
}

/// Starts an instance: installs the game files if needed, puts Fabric API into the mods folder, starts Java.
/// Sends `game-state` and `game-log` events. Without the Microsoft login only the developer test mode exists.
#[tauri::command]
async fn launch_instance(app: tauri::AppHandle, state: tauri::State<'_, AppState>, id: String) -> Result<(), String> {
    if !cfg!(feature = "offline-test-mode") {
        return Err("Zum Spielen wird die Microsoft-Anmeldung benötigt – sie ist noch nicht verfügbar.".into());
    }
    if state.running.lock().expect("running lock").contains_key(&id) {
        return Err("Dieses Modpack läuft bereits.".into());
    }
    let settings = state.settings.lock().expect("settings lock").clone();
    let (game_root, instances, running, installing) =
        (state.game_dir.clone(), InstanceStore::new(state.instances_dir.clone()), state.running.clone(), state.installing.clone());
    let version = app.package_info().version.to_string();
    blocking(move || {
        let emit_state = |s: &str| {
            let _ = app.emit("game-state", GameState { id: id.clone(), state: s.into(), code: None, crashed: false, crash_report: None });
        };
        let game_dir = instances.game_dir(&id)?;
        instances.get(&id)?;
        let installer = GameInstaller::new(&game_root);
        let pinned = pinned_versions();
        let profile = match installer.installed_profile(&pinned) {
            Some(profile) => profile,
            None => {
                if installing.swap(true, Ordering::SeqCst) {
                    return Err("Die Spieldateien werden gerade installiert – bitte warten.".into());
                }
                emit_state("installing");
                let progress = Arc::new(Progress::default());
                let done = Arc::new(AtomicBool::new(false));
                let reporter = {
                    let (progress, done, app) = (progress.clone(), done.clone(), app.clone());
                    std::thread::spawn(move || {
                        while !done.load(Ordering::Relaxed) {
                            let _ = app.emit("game-install-progress", snapshot(&progress));
                            std::thread::sleep(std::time::Duration::from_millis(250));
                        }
                    })
                };
                let result = installer.install(&pinned, &progress, None);
                done.store(true, Ordering::Relaxed);
                let _ = reporter.join();
                installing.store(false, Ordering::SeqCst);
                result?
            }
        };
        emit_state("starting");
        prepare_mods(&profile, &game_dir)?;
        let natives = game_root.join("natives").join(&profile.minecraft);
        std::fs::create_dir_all(&natives).map_err(|e| e.to_string())?;
        let account = Account::OfflineTest { name: settings.offline_name.clone() };
        let command = build_command(
            &profile,
            &account,
            &LaunchOptions { game_dir: &game_dir, natives_dir: &natives, max_memory_mb: settings.max_memory_mb, launcher_version: &version },
        );
        let started_at = std::time::SystemTime::now();
        let mut process = Command::new(&command.java);
        process.args(&command.args).current_dir(&command.working_dir).stdin(Stdio::null()).stdout(Stdio::piped()).stderr(Stdio::piped());
        #[cfg(windows)]
        {
            use std::os::windows::process::CommandExt;
            process.creation_flags(0x0800_0000); // CREATE_NO_WINDOW
        }
        let mut child = process.spawn().map_err(|e| format!("Java konnte nicht gestartet werden: {e}"))?;
        for stream in [child.stdout.take().map(|s| Box::new(s) as Box<dyn std::io::Read + Send>), child.stderr.take().map(|s| Box::new(s) as Box<dyn std::io::Read + Send>)].into_iter().flatten() {
            let (app, id) = (app.clone(), id.clone());
            std::thread::spawn(move || {
                for line in BufReader::new(stream).lines().map_while(Result::ok) {
                    let _ = app.emit("game-log", GameLog { id: id.clone(), line });
                }
            });
        }
        running.lock().expect("running lock").insert(id.clone(), child);
        emit_state("running");
        let (app, id) = (app.clone(), id.clone());
        std::thread::spawn(move || loop {
            std::thread::sleep(std::time::Duration::from_millis(500));
            let mut map = running.lock().expect("running lock");
            let Some(child) = map.get_mut(&id) else { return };
            if let Ok(Some(status)) = child.try_wait() {
                map.remove(&id);
                drop(map);
                let crash = newest_crash_report(&game_dir, started_at);
                let crashed = !status.success() || crash.is_some();
                let _ = app.emit("game-state", GameState {
                    id: id.clone(),
                    state: "exited".into(),
                    code: status.code(),
                    crashed,
                    crash_report: crash.map(|p| p.to_string_lossy().to_string()),
                });
                return;
            }
        });
        Ok(())
    })
    .await
}

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
struct GameStatus {
    versions: PinnedVersions,
    installed: bool,
    installing: bool,
}

#[derive(Clone, Serialize)]
#[serde(rename_all = "camelCase")]
struct InstallProgress {
    files_done: u64,
    files_total: u64,
    bytes_done: u64,
    bytes_total: u64,
}

#[tauri::command]
async fn game_status(state: tauri::State<'_, AppState>) -> Result<GameStatus, String> {
    let (dir, installing) = (state.game_dir.clone(), state.installing.load(Ordering::Relaxed));
    blocking(move || {
        let versions = pinned_versions();
        let installed = GameInstaller::new(dir).installed_profile(&versions).is_some();
        Ok(GameStatus { versions, installed, installing })
    })
    .await
}

/// Installs (or checks and repairs) Minecraft, Java, Fabric Loader and Fabric API. Sends
/// `game-install-progress` events while running.
#[tauri::command]
async fn install_game(app: tauri::AppHandle, state: tauri::State<'_, AppState>) -> Result<(), String> {
    if state.installing.swap(true, Ordering::SeqCst) {
        return Err("Die Installation läuft bereits.".into());
    }
    let (dir, flag) = (state.game_dir.clone(), state.installing.clone());
    let result = blocking(move || {
        let progress = Arc::new(Progress::default());
        let done = Arc::new(AtomicBool::new(false));
        let reporter = {
            let (progress, done, app) = (progress.clone(), done.clone(), app.clone());
            std::thread::spawn(move || {
                while !done.load(Ordering::Relaxed) {
                    let _ = app.emit("game-install-progress", snapshot(&progress));
                    std::thread::sleep(std::time::Duration::from_millis(250));
                }
                let _ = app.emit("game-install-progress", snapshot(&progress));
            })
        };
        let result = GameInstaller::new(dir).install(&pinned_versions(), &progress, None).map(|_| ());
        done.store(true, Ordering::Relaxed);
        let _ = reporter.join();
        result
    })
    .await;
    flag.store(false, Ordering::SeqCst);
    result
}

fn snapshot(p: &Progress) -> InstallProgress {
    InstallProgress {
        files_done: p.files_done.load(Ordering::Relaxed),
        files_total: p.files_total.load(Ordering::Relaxed),
        bytes_done: p.bytes_done.load(Ordering::Relaxed),
        bytes_total: p.bytes_total.load(Ordering::Relaxed),
    }
}

impl AppState {
    fn catalog_url(&self) -> String {
        self.settings.lock().expect("settings lock").catalog_url.clone()
    }
}

/// Runs blocking work (files, downloads) on a worker thread so the window stays responsive.
async fn blocking<T: Send + 'static>(work: impl FnOnce() -> Result<T, String> + Send + 'static) -> Result<T, String> {
    tauri::async_runtime::spawn_blocking(work).await.map_err(|e| e.to_string())?
}

#[tauri::command]
async fn list_instances(state: tauri::State<'_, AppState>) -> Result<Vec<Instance>, String> {
    let store = InstanceStore::new(state.instances_dir.clone());
    blocking(move || Ok(store.list())).await
}

#[tauri::command]
async fn rename_instance(state: tauri::State<'_, AppState>, id: String, name: String) -> Result<Instance, String> {
    let store = InstanceStore::new(state.instances_dir.clone());
    blocking(move || store.rename(&id, &name)).await
}

#[tauri::command]
async fn delete_instance(state: tauri::State<'_, AppState>, id: String) -> Result<(), String> {
    let store = InstanceStore::new(state.instances_dir.clone());
    blocking(move || store.delete(&id)).await
}

/// Creates a modpack and installs the chosen True mods (with their dependencies).
#[tauri::command]
async fn create_instance(state: tauri::State<'_, AppState>, name: String, mods: Vec<String>) -> Result<Instance, String> {
    let (store, catalog_dir, url) = (InstanceStore::new(state.instances_dir.clone()), state.catalog_dir.clone(), state.catalog_url());
    blocking(move || {
        let instance = store.create(&name)?;
        if mods.is_empty() {
            return Ok(instance);
        }
        install(&store, &catalog_dir, &url, &instance.id, &mods)
            .map_err(|e| format!("Das Modpack wurde angelegt, aber die Mods konnten nicht installiert werden: {e}"))
    })
    .await
}

/// Sets the True mods of a modpack: installs missing ones, removes deselected ones.
#[tauri::command]
async fn set_instance_mods(state: tauri::State<'_, AppState>, id: String, mods: Vec<String>) -> Result<Instance, String> {
    let (store, catalog_dir, url) = (InstanceStore::new(state.instances_dir.clone()), state.catalog_dir.clone(), state.catalog_url());
    blocking(move || install(&store, &catalog_dir, &url, &id, &mods)).await
}

fn install(store: &InstanceStore, catalog_dir: &std::path::Path, url: &str, id: &str, mods: &[String]) -> Result<Instance, String> {
    let fetch = HttpFetch::new(url);
    let loaded = CatalogStore::new(catalog_dir, OFFICIAL_PUBLIC_KEY_PEM).load(&fetch, now_unix())?;
    store.set_mods(id, &loaded.catalog, mods, &fetch, &fetch)
}

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
struct CatalogView {
    source: CatalogSource,
    offline_reason: Option<String>,
    sequence: u64,
    expires_at: String,
    mods: Vec<ModView>,
}

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
struct ModView {
    id: String,
    name: String,
    description: String,
    /// Verified icon as data URL (the window may only show data:/own images, see CSP).
    icon: Option<String>,
    versions: Vec<VersionView>,
}

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
struct VersionView {
    version: String,
    minecraft: String,
    channel: String,
    released_at: String,
    yanked: bool,
    size: u64,
    dependencies: Vec<CatalogDependency>,
}

/// Downloads and verifies the catalog (signature, expiry, sequence, icon hashes) on a worker thread.
#[tauri::command]
async fn load_catalog(state: tauri::State<'_, AppState>) -> Result<CatalogView, String> {
    let base_url = state.catalog_url();
    let dir = state.catalog_dir.clone();
    tauri::async_runtime::spawn_blocking(move || {
        let fetch = HttpFetch::new(&base_url);
        let store = CatalogStore::new(dir, OFFICIAL_PUBLIC_KEY_PEM);
        let loaded = store.load(&fetch, now_unix())?;
        let mods = loaded
            .catalog
            .mods
            .iter()
            .map(|m| ModView {
                id: m.id.clone(),
                name: m.name.clone(),
                description: m.description.clone(),
                icon: m.icon.as_ref().and_then(|file| store.icon(&fetch, file)).map(|data| {
                    format!("data:image/png;base64,{}", base64::engine::general_purpose::STANDARD.encode(data))
                }),
                versions: m
                    .versions
                    .iter()
                    .rev()
                    .map(|v| VersionView {
                        version: v.version.clone(),
                        minecraft: v.minecraft.clone(),
                        channel: v.channel.clone(),
                        released_at: v.released_at.clone(),
                        yanked: v.yanked,
                        size: v.file.size,
                        dependencies: v.dependencies.clone(),
                    })
                    .collect(),
            })
            .collect();
        Ok(CatalogView {
            source: loaded.source,
            offline_reason: loaded.offline_reason,
            sequence: loaded.catalog.sequence,
            expires_at: loaded.catalog.expires_at,
            mods,
        })
    })
    .await
    .map_err(|e| e.to_string())?
}

#[tauri::command]
fn get_settings(state: tauri::State<'_, AppState>) -> Settings {
    state.settings.lock().expect("settings lock").clone()
}

#[tauri::command]
fn save_settings(state: tauri::State<'_, AppState>, settings: Settings) -> Result<Settings, String> {
    let saved = settings.save(&state.settings_file).map_err(|e| e.to_string())?;
    *state.settings.lock().expect("settings lock") = saved.clone();
    Ok(saved)
}

#[tauri::command]
fn app_version(app: tauri::AppHandle) -> String {
    app.package_info().version.to_string()
}

#[cfg_attr(mobile, tauri::mobile_entry_point)]
pub fn run() {
    tauri::Builder::default()
        .setup(|app| {
            let settings_file = app.path().app_config_dir()?.join("settings.json");
            let data_dir = app.path().app_data_dir()?;
            let settings = Settings::load_or_default(&settings_file);
            app.manage(AppState {
                settings: Mutex::new(settings),
                settings_file,
                catalog_dir: data_dir.join("catalog"),
                instances_dir: data_dir.join("instances"),
                game_dir: data_dir.join("game"),
                installing: Arc::new(AtomicBool::new(false)),
                running: Arc::new(Mutex::new(HashMap::new())),
            });
            Ok(())
        })
        .invoke_handler(tauri::generate_handler![
            get_settings,
            save_settings,
            app_version,
            load_catalog,
            list_instances,
            create_instance,
            rename_instance,
            delete_instance,
            set_instance_mods,
            game_status,
            install_game,
            build_info,
            running_instances,
            stop_instance,
            launch_instance
        ])
        .run(tauri::generate_context!())
        .expect("error while running the MavenMC Launcher");
}
