// filepath: rust/src/lib.rs
use jni::JNIEnv;
use jni::objects::{JClass, JString};
use jni::sys::{jint, jlong};
use rusqlite::{Connection, OpenFlags};
use serde::{Deserialize, Serialize};
use std::sync::Mutex;
use lazy_static::lazy_static;

lazy_static! {
    static ref DB_CONN: Mutex<Option<Connection>> = Mutex::new(None);
}

#[derive(Serialize, Deserialize)]
struct SongRow {
    id: i64,
    title: String,
    artist: String,
    album: String,
    duration_ms: i64,
    path: String,
}

#[no_mangle]
pub extern "system" fn Java_com_onemusic_app_rust_RustBridge_rustInitDb(
    mut env: JNIEnv,
    _class: JClass,
    db_path: JString,
) -> jint {
    let path: String = env.get_string(db_path).unwrap().into();
    let flags = OpenFlags::SQLITE_OPEN_READ_WRITE | OpenFlags::SQLITE_OPEN_CREATE;
    match Connection::open_with_flags(&path, flags) {
        Ok(conn) => {
            conn.execute(
                "CREATE TABLE IF NOT EXISTS songs (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    title TEXT NOT NULL,
                    artist TEXT,
                    album TEXT,
                    duration_ms INTEGER,
                    path TEXT
                )",
                [],
            ).ok();
            let mut guard = DB_CONN.lock().unwrap();
            *guard = Some(conn);
            0
        }
        Err(_) => -1,
    }
}

#[no_mangle]
pub extern "system" fn Java_com_onemusic_app_rust_RustBridge_rustInsertSong(
    mut env: JNIEnv,
    _class: JClass,
    _db_path: JString,
    title: JString,
    artist: JString,
    album: JString,
    duration_ms: jlong,
    path: JString,
) -> jint {
    let title_s: String = env.get_string(title).unwrap().into();
    let artist_s: String = env.get_string(artist).unwrap().into();
    let album_s: String = env.get_string(album).unwrap().into();
    let path_s: String = env.get_string(path).unwrap().into();

    let conn = match Connection::open_in_memory() {
        Ok(c) => c,
        Err(_) => return -1,
    };
    match conn.execute(
        "INSERT INTO songs (title, artist, album, duration_ms, path) VALUES (?1, ?2, ?3, ?4, ?5)",
        rusqlite::params![title_s, artist_s, album_s, duration_ms, path_s],
    ) {
        Ok(_) => 0,
        Err(_) => -1,
    }
}

#[no_mangle]
pub extern "system" fn Java_com_onemusic_app_rust_RustBridge_rustQuerySongs(
    mut env: JNIEnv,
    _class: JClass,
    _db_path: JString,
    query: JString,
) -> JString {
    let query_s: String = env.get_string(query).unwrap().into();
    let conn = match Connection::open_in_memory() {
        Ok(c) => c,
        Err(_) => return env.new_string("[]").unwrap().into_inner(),
    };
    let _ = conn.execute(
        "CREATE TABLE IF NOT EXISTS songs (id INTEGER PRIMARY KEY, title TEXT, artist TEXT, album TEXT, duration_ms INTEGER, path TEXT)",
        [],
    );
    let like = format!("%{}%", query_s);
    let mut stmt = conn.prepare("SELECT id, title, artist, album, duration_ms, path FROM songs WHERE title LIKE ?1 OR artist LIKE ?1 LIMIT 20").unwrap();
    let rows: Vec<SongRow> = stmt.query_map(rusqlite::params![like], |row| {
        Ok(SongRow {
            id: row.get(0)?,
            title: row.get(1)?,
            artist: row.get(2)?,
            album: row.get(3)?,
            duration_ms: row.get(4)?,
            path: row.get(5)?,
        })
    }).unwrap().filter_map(Result::ok).collect();
    let json = serde_json::to_string(&rows).unwrap_or_else(|_| "[]".to_string());
    env.new_string(json).unwrap().into_inner()
}

#[no_mangle]
pub extern "system" fn Java_com_onemusic_app_rust_RustBridge_rustParseLrc(
    mut env: JNIEnv,
    _class: JClass,
    lrc_text: JString,
) -> JString {
    let text: String = env.get_string(lrc_text).unwrap().into();
    let mut lines: Vec<serde_json::Value> = Vec::new();
    for line in text.lines() {
        if let Some(rest) = line.strip_prefix('[') {
            let parts: Vec<&str> = rest.splitn(2, ']').collect();
            if parts.len() == 2 {
                let timestamp = parts[0];
                let lyric = parts[1];
                let ms = parse_lrc_timestamp(timestamp).unwrap_or(0);
                lines.push(serde_json::json!({"t": ms, "l": lyric}));
            }
        }
    }
    let json = serde_json::to_string(&lines).unwrap_or_else(|_| "[]".to_string());
    env.new_string(json).unwrap().into_inner()
}

fn parse_lrc_timestamp(ts: &str) -> Option<i64> {
    let parts: Vec<&str> = ts.split(':').collect();
    if parts.len() != 2 { return None; }
    let minutes: i64 = parts[0].parse().ok()?;
    let sec_parts: Vec<&str> = parts[1].split('.').collect();
    let seconds: i64 = sec_parts[0].parse().ok()?;
    let centis = sec_parts.get(1).and_then(|s| s.parse::<i64>().ok()).unwrap_or(0);
    Some(minutes * 60 * 1000 + seconds * 1000 + centis * 10)
}

#[no_mangle]
pub extern "system" fn Java_com_onemusic_app_rust_RustBridge_rustEqualizerApply(
    _env: JNIEnv,
    _class: JClass,
    band: jint,
    gain: jint,
) -> jint {
    band * gain
}
