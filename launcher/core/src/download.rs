//! Parallel, verified downloads into the launcher's data folder.
//!
//! Every file is written to `<name>.part`, checked (size and SHA-1 or SHA-512 where known) and only then
//! renamed into place, so a broken or interrupted download never looks like a finished file. Files that are
//! already present with the right checksum are skipped.

use sha1::Sha1;
use sha2::{Digest, Sha512};
use std::fs;
use std::io::Read;
use std::path::{Path, PathBuf};
use std::sync::atomic::{AtomicBool, AtomicU64, Ordering};
use std::sync::{Arc, Mutex};
use std::time::Duration;

/// Expected content of a downloaded file.
#[derive(Debug, Clone, PartialEq, Eq)]
pub enum Checksum {
    Sha1(String),
    Sha512(String),
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct Download {
    pub url: String,
    pub target: PathBuf,
    pub size: Option<u64>,
    pub checksum: Checksum,
    /// Set the executable bit (Java runtime on Linux/macOS).
    pub executable: bool,
}

/// Progress of a running download batch (shared with the UI thread).
#[derive(Debug, Default)]
pub struct Progress {
    pub files_total: AtomicU64,
    pub files_done: AtomicU64,
    pub bytes_total: AtomicU64,
    pub bytes_done: AtomicU64,
}

pub fn http_agent() -> ureq::Agent {
    ureq::AgentBuilder::new()
        .timeout_connect(Duration::from_secs(15))
        .timeout_read(Duration::from_secs(60))
        .user_agent(concat!("MavenMC-Launcher/", env!("CARGO_PKG_VERSION")))
        .build()
}

/// Downloads a small text/JSON document (metadata) completely into memory, at most `max_bytes`.
pub fn get_bytes(agent: &ureq::Agent, url: &str, max_bytes: u64) -> Result<Vec<u8>, String> {
    let response = agent.get(url).call().map_err(|e| describe(url, e))?;
    let mut data = Vec::new();
    response.into_reader().take(max_bytes + 1).read_to_end(&mut data).map_err(|e| format!("{url}: {e}"))?;
    if data.len() as u64 > max_bytes {
        return Err(format!("{url}: Antwort zu groß"));
    }
    Ok(data)
}

pub fn describe(url: &str, error: ureq::Error) -> String {
    match error {
        ureq::Error::Status(code, _) => format!("{url}: Server antwortet mit {code}"),
        ureq::Error::Transport(t) => format!("{url}: nicht erreichbar ({t})"),
    }
}

pub fn sha1_hex(data: &[u8]) -> String {
    hex(&Sha1::digest(data))
}

pub fn sha512_hex(data: &[u8]) -> String {
    hex(&Sha512::digest(data))
}

fn hex(bytes: &[u8]) -> String {
    bytes.iter().map(|b| format!("{b:02x}")).collect()
}

/// True if `data` matches the expected size and checksum.
pub fn matches(data: &[u8], size: Option<u64>, checksum: &Checksum) -> bool {
    if size.is_some_and(|s| s != data.len() as u64) {
        return false;
    }
    match checksum {
        Checksum::Sha1(h) => sha1_hex(data).eq_ignore_ascii_case(h),
        Checksum::Sha512(h) => sha512_hex(data).eq_ignore_ascii_case(h),
    }
}

/// True if the file exists with the expected size and checksum.
pub fn is_valid_file(path: &Path, size: Option<u64>, checksum: &Checksum) -> bool {
    match fs::metadata(path) {
        Ok(meta) if size.is_none_or(|s| s == meta.len()) => fs::read(path).map(|d| matches(&d, size, checksum)).unwrap_or(false),
        _ => false,
    }
}

/// Downloads all files with `threads` parallel workers. Stops after the first error and returns it.
pub fn download_all(agent: &ureq::Agent, jobs: Vec<Download>, threads: usize, progress: &Progress) -> Result<(), String> {
    progress.files_total.fetch_add(jobs.len() as u64, Ordering::Relaxed);
    progress.bytes_total.fetch_add(jobs.iter().filter_map(|j| j.size).sum(), Ordering::Relaxed);
    let queue = Arc::new(Mutex::new(jobs));
    let failed = AtomicBool::new(false);
    let first_error: Mutex<Option<String>> = Mutex::new(None);
    std::thread::scope(|scope| {
        for _ in 0..threads.max(1) {
            scope.spawn(|| loop {
                if failed.load(Ordering::Relaxed) {
                    return;
                }
                let Some(job) = queue.lock().expect("queue").pop() else { return };
                if let Err(e) = download_one(agent, &job, progress) {
                    failed.store(true, Ordering::Relaxed);
                    first_error.lock().expect("error").get_or_insert(e);
                    return;
                }
                progress.files_done.fetch_add(1, Ordering::Relaxed);
            });
        }
    });
    match first_error.into_inner().expect("error") {
        Some(e) => Err(e),
        None => Ok(()),
    }
}

fn download_one(agent: &ureq::Agent, job: &Download, progress: &Progress) -> Result<(), String> {
    if is_valid_file(&job.target, job.size, &job.checksum) {
        let len = fs::metadata(&job.target).map(|m| m.len()).unwrap_or(0);
        progress.bytes_done.fetch_add(len, Ordering::Relaxed);
        return Ok(());
    }
    if !job.url.starts_with("https://") {
        return Err(format!("{}: nur verschlüsselte Downloads (https) erlaubt", job.url));
    }
    let limit = job.size.unwrap_or(512 * 1024 * 1024);
    let mut last_error = String::new();
    for _attempt in 0..3 {
        match get_bytes(agent, &job.url, limit) {
            Ok(data) if matches(&data, job.size, &job.checksum) => {
                write_file(&job.target, &data, job.executable).map_err(|e| format!("{}: {e}", job.target.display()))?;
                progress.bytes_done.fetch_add(data.len() as u64, Ordering::Relaxed);
                return Ok(());
            }
            Ok(_) => last_error = format!("{}: Prüfsumme stimmt nicht – Datei abgelehnt", job.url),
            Err(e) => last_error = e,
        }
    }
    Err(last_error)
}

pub fn write_file(target: &Path, data: &[u8], executable: bool) -> std::io::Result<()> {
    if let Some(dir) = target.parent() {
        fs::create_dir_all(dir)?;
    }
    let part = target.with_file_name(format!(
        "{}.part",
        target.file_name().and_then(|n| n.to_str()).unwrap_or("download")
    ));
    fs::write(&part, data)?;
    #[cfg(unix)]
    if executable {
        use std::os::unix::fs::PermissionsExt;
        fs::set_permissions(&part, fs::Permissions::from_mode(0o755))?;
    }
    #[cfg(not(unix))]
    let _ = executable;
    fs::rename(part, target)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn checksums() {
        assert_eq!(sha1_hex(b"abc"), "a9993e364706816aba3e25717850c26c9cd0d89d");
        assert!(matches(b"abc", Some(3), &Checksum::Sha1("A9993E364706816ABA3E25717850C26C9CD0D89D".into())));
        assert!(!matches(b"abc", Some(4), &Checksum::Sha1("a9993e364706816aba3e25717850c26c9cd0d89d".into())));
        assert!(!matches(b"abd", None, &Checksum::Sha1("a9993e364706816aba3e25717850c26c9cd0d89d".into())));
    }

    #[test]
    fn written_files_are_complete_and_valid() {
        let dir = std::env::temp_dir().join(format!("mavenmc-dl-{}", std::process::id()));
        let target = dir.join("a/b/file.bin");
        write_file(&target, b"abc", true).unwrap();
        assert!(is_valid_file(&target, Some(3), &Checksum::Sha1("a9993e364706816aba3e25717850c26c9cd0d89d".into())));
        assert!(!dir.join("a/b/file.bin.part").exists());
        fs::remove_dir_all(dir).unwrap();
    }

    #[test]
    fn refuses_plain_http() {
        let progress = Progress::default();
        let job = Download {
            url: "http://example.org/x".into(),
            target: std::env::temp_dir().join("mavenmc-never.bin"),
            size: Some(1),
            checksum: Checksum::Sha1("0".repeat(40)),
            executable: false,
        };
        let error = download_all(&http_agent(), vec![job], 2, &progress).unwrap_err();
        assert!(error.contains("https"), "{error}");
    }
}
