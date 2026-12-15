#![windows_subsystem = "windows"]
use std::{env, fs, path::PathBuf, process::Command};

fn appdata() -> Result<PathBuf, String> {
    env::var("APPDATA").map(PathBuf::from).map_err(|_| "APPDATA is not set".into())
}

fn open_dir(name: &str) -> Result<(), String> {
    let dir = appdata()?.join(".vibeclient").join(name);
    fs::create_dir_all(&dir).map_err(|e| e.to_string())?;
    Command::new("explorer").arg(dir).spawn().map_err(|e| e.to_string())?;
    Ok(())
}

#[tauri::command]
fn open_mods() -> Result<(), String> { open_dir("mods") }

#[tauri::command]
fn open_logs() -> Result<(), String> { open_dir("logs") }

#[tauri::command]
fn play() -> Result<(), String> {
    for var in ["ProgramFiles(x86)", "ProgramFiles"] {
        if let Ok(base) = env::var(var) {
            let exe = PathBuf::from(base).join("Minecraft Launcher").join("MinecraftLauncher.exe");
            if exe.exists() {
                Command::new(exe).spawn().map_err(|e| e.to_string())?;
                return Ok(());
            }
        }
    }
    // Microsoft Store / Xbox app version of the launcher
    let ok = Command::new("explorer")
        .arg(r"shell:AppsFolder\Microsoft.4297127D64EC6_8wekyb3d8bbwe!Minecraft")
        .spawn();
    ok.map(|_| ()).map_err(|e| format!("Couldn't open the Minecraft Launcher: {e}"))
}

fn main() {
    tauri::Builder::default()
        .invoke_handler(tauri::generate_handler![play, open_mods, open_logs])
        .run(tauri::generate_context!())
        .expect("failed to start VIBECLIENT");
}
