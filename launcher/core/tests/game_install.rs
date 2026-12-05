//! Real installation against Mojang and Fabric servers (network). Run in CI:
//! `cargo test -p mavenmc-launcher-core --test game_install -- --ignored --nocapture`

use mavenmc_launcher_core::download::Progress;
use mavenmc_launcher_core::game::{pinned_versions, GameInstaller};
use std::process::Command;
use std::sync::atomic::Ordering;

#[test]
#[ignore = "downloads Minecraft, Java and Fabric (network)"]
fn installs_minecraft_java_and_fabric() {
    let root = std::env::temp_dir().join("mavenmc-game-install-test");
    let pinned = pinned_versions();
    let installer = GameInstaller::new(&root);
    let progress = Progress::default();
    let started = std::time::Instant::now();
    let profile = installer.install(&pinned, &progress, Some(200)).expect("installation");
    println!(
        "[game-install] {} files, {:.1} MB in {:.1} s",
        progress.files_done.load(Ordering::Relaxed),
        progress.bytes_done.load(Ordering::Relaxed) as f64 / 1e6,
        started.elapsed().as_secs_f64()
    );
    assert!(installer.installed_profile(&pinned).is_some(), "profile complete");
    assert!(profile.main_class.contains("fabricmc"), "Fabric main class: {}", profile.main_class);
    assert!(profile.classpath.iter().any(|p| p.to_string_lossy().contains("fabric-loader")));
    assert!(profile.fabric_api_jar.is_file());

    let java = if cfg!(windows) { profile.java_executable.with_file_name("java.exe") } else { profile.java_executable.clone() };
    let output = Command::new(&java).arg("-version").output().expect("java starts");
    let text = String::from_utf8_lossy(&output.stderr);
    println!("[game-install] {}", text.lines().next().unwrap_or_default());
    assert!(text.contains(&format!("\"{}", pinned.java)) || text.contains(&format!(" {}.", pinned.java)), "Java {}: {text}", pinned.java);

    // Second run: everything is present and verified, nothing is downloaded again.
    let again = Progress::default();
    installer.install(&pinned, &again, Some(200)).expect("second installation");
    assert_eq!(again.bytes_done.load(Ordering::Relaxed), progress.bytes_done.load(Ordering::Relaxed));
}

#[test]
#[ignore = "downloads and starts the game (network, display)"]
fn starts_the_game_with_fabric() {
    use mavenmc_launcher_core::launch::{build_command, prepare_mods, Account, LaunchOptions};
    use std::io::{BufRead, BufReader};
    use std::process::Stdio;
    use std::time::{Duration, Instant};

    let root = std::env::temp_dir().join("mavenmc-game-install-test");
    let pinned = pinned_versions();
    let installer = GameInstaller::new(&root);
    let profile = installer.install(&pinned, &Progress::default(), Some(200)).expect("installation");
    let game_dir = root.join("instance/minecraft");
    prepare_mods(&profile, &game_dir).expect("fabric api in mods");
    let natives = root.join("natives");
    std::fs::create_dir_all(&natives).unwrap();
    let account = Account::OfflineTest { name: "Tester".into() };
    let command = build_command(&profile, &account, &LaunchOptions { game_dir: &game_dir, natives_dir: &natives, max_memory_mb: 2048, launcher_version: "test" });

    let java = if cfg!(windows) { command.java.with_file_name("java.exe") } else { command.java.clone() };
    let mut child = Command::new(java)
        .args(&command.args)
        .current_dir(&command.working_dir)
        .stdout(Stdio::piped())
        .stderr(Stdio::piped())
        .spawn()
        .expect("game process starts");
    let (tx, rx) = std::sync::mpsc::channel::<String>();
    for stream in [Box::new(child.stdout.take().unwrap()) as Box<dyn std::io::Read + Send>, Box::new(child.stderr.take().unwrap())] {
        let tx = tx.clone();
        std::thread::spawn(move || {
            for line in BufReader::new(stream).lines().map_while(Result::ok) {
                let _ = tx.send(line);
            }
        });
    }
    let (mut fabric, mut user) = (false, false);
    let deadline = Instant::now() + Duration::from_secs(240);
    while Instant::now() < deadline && !(fabric && user) {
        match rx.recv_timeout(Duration::from_secs(5)) {
            Ok(line) => {
                println!("[game] {line}");
                fabric |= line.contains("Loading Minecraft") && line.contains("Fabric Loader");
                user |= line.contains("Setting user: Tester");
            }
            Err(_) => {
                if let Ok(Some(status)) = child.try_wait() {
                    panic!("game exited early with {status}");
                }
            }
        }
    }
    let _ = child.kill();
    assert!(fabric, "Fabric Loader started Minecraft");
    assert!(user, "game started with the test player");
    println!("[game-start] Minecraft {} with Fabric Loader {} started", pinned.minecraft, pinned.fabric_loader);
}
