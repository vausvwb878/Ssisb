use jni::JNIEnv;
use jni::objects::{JClass, JString};
use jni::sys::jobjectArray;
use rusqlite::{Connection, params};
use fuzzy_matcher::skim::SkimMatcherV2;
use fuzzy_matcher::FuzzyMatcher;
use std::sync::Mutex;
use std::collections::HashMap;
use serde::Serialize;

lazy_static::lazy_static! {
    static ref DB_CONN: Mutex<Option<Connection>> = Mutex::new(None);
}

#[derive(Serialize)]
struct TrackRow {
    id: String,
    title: String,
    artist: String,
    thumbnail: String,
    duration_ms: i64,
}

fn ensure_db(path: &str) -> rusqlite::Result<Connection> {
    let mut guard = DB_CONN.lock().unwrap();
    if guard.is_none() {
        let conn = Connection::open(path)?;
        conn.execute_batch(
            "CREATE TABLE IF NOT EXISTS history (
                id TEXT PRIMARY KEY,
                title TEXT,
                artist TEXT,
                thumbnail TEXT,
                duration_ms INTEGER
            );
            CREATE TABLE IF NOT EXISTS favorites (
                track_id TEXT PRIMARY KEY,
                title TEXT,
                artist TEXT,
                thumbnail TEXT
            );"
        )?;
        *guard = Some(conn);
    }
    Ok(guard.as_ref().unwrap().clone())
}

#[no_mangle]
pub extern "system" fn Java_com_onemusic_app_data_local_RustNativeBridge_initDatabase(
    mut env: JNIEnv,
    _class: JClass,
    path: JString,
) {
    let path_str: String = env.get_string(path).unwrap().into();
    if let Ok(conn) = ensure_db(&path_str) {
        let _ = conn;
    }
}

#[no_mangle]
pub extern "system" fn Java_com_onemusic_app_data_local_RustNativeBridge_saveHistory(
    mut env: JNIEnv,
    _class: JClass,
    id: JString,
    title: JString,
    artist: JString,
    thumbnail: JString,
    duration_ms: jlong,
) {
    let id_str: String = env.get_string(id).unwrap().into();
    let title_str: String = env.get_string(title).unwrap().into();
    let artist_str: String = env.get_string(artist).unwrap().into();
    let thumb_str: String = env.get_string(thumbnail).unwrap().into();

    if let Ok(conn) = ensure_db(&format!("/data/user/0/com.onemusic.app/databases/onemusic.db")) {
        let _ = conn.execute(
            "INSERT OR REPLACE INTO history (id, title, artist, thumbnail, duration_ms) VALUES (?1, ?2, ?3, ?4, ?5)",
            params![id_str, title_str, artist_str, thumb_str, duration_ms],
        );
    }
}

#[no_mangle]
pub extern "system" fn Java_com_onemusic_app_data_local_RustNativeBridge_getHistory(
    mut env: JNIEnv,
    _class: JClass,
    path: JString,
) -> jobjectArray {
    let path_str: String = env.get_string(path).unwrap().into();
    let mut rows: Vec<Vec<String>> = Vec::new();
    if let Ok(conn) = ensure_db(&path_str) {
        if let Ok(mut stmt) = conn.prepare("SELECT id, title, artist, thumbnail, duration_ms FROM history ORDER BY rowid DESC") {
            let rows_iter = stmt.query_map([], |row| {
                Ok(vec![
                    row.get(0).unwrap_or_default(),
                    row.get(1).unwrap_or_default(),
                    row.get(2).unwrap_or_default(),
                    row.get(3).unwrap_or_default(),
                    row.get::<_, i64>(4).unwrap_or(0).to_string(),
                ])
            }).unwrap();
            for r in rows_iter {
                if let Ok(r) = r { rows.push(r); }
            }
        }
    }
    to_jobject_array(&mut env, &rows)
}

#[no_mangle]
pub extern "system" fn Java_com_onemusic_app_data_local_RustNativeBridge_clearHistory(
    mut env: JNIEnv,
    _class: JClass,
    path: JString,
) {
    let path_str: String = env.get_string(path).unwrap().into();
    if let Ok(conn) = ensure_db(&path_str) {
        let _ = conn.execute("DELETE FROM history", []);
    }
}

#[no_mangle]
pub extern "system" fn Java_com_onemusic_app_data_local_RustNativeBridge_saveFavorite(
    mut env: JNIEnv,
    _class: JClass,
    path: JString,
    track_id: JString,
    title: JString,
    artist: JString,
    thumbnail: JString,
) {
    let path_str: String = env.get_string(path).unwrap().into();
    let id_str: String = env.get_string(track_id).unwrap().into();
    let title_str: String = env.get_string(title).unwrap().into();
    let artist_str: String = env.get_string(artist).unwrap().into();
    let thumb_str: String = env.get_string(thumbnail).unwrap().into();

    if let Ok(conn) = ensure_db(&path_str) {
        let _ = conn.execute(
            "INSERT OR REPLACE INTO favorites (track_id, title, artist, thumbnail) VALUES (?1, ?2, ?3, ?4)",
            params![id_str, title_str, artist_str, thumb_str],
        );
    }
}

#[no_mangle]
pub extern "system" fn Java_com_onemusic_app_data_local_RustNativeBridge_removeFavorite(
    mut env: JNIEnv,
    _class: JClass,
    path: JString,
    track_id: JString,
) {
    let path_str: String = env.get_string(path).unwrap().into();
    let id_str: String = env.get_string(track_id).unwrap().into();
    if let Ok(conn) = ensure_db(&path_str) {
        let _ = conn.execute("DELETE FROM favorites WHERE track_id = ?1", params![id_str]);
    }
}

#[no_mangle]
pub extern "system" fn Java_com_onemusic_app_data_local_RustNativeBridge_getFavorites(
    mut env: JNIEnv,
    _class: JClass,
    path: JString,
) -> jobjectArray {
    let path_str: String = env.get_string(path).unwrap().into();
    let mut rows: Vec<Vec<String>> = Vec::new();
    if let Ok(conn) = ensure_db(&path_str) {
        if let Ok(mut stmt) = conn.prepare("SELECT track_id, title, artist, thumbnail, '0' FROM favorites") {
            let rows_iter = stmt.query_map([], |row| {
                Ok(vec![
                    row.get(0).unwrap_or_default(),
                    row.get(1).unwrap_or_default(),
                    row.get(2).unwrap_or_default(),
                    row.get(3).unwrap_or_default(),
                    row.get::<_, String>(4).unwrap_or_default(),
                ])
            }).unwrap();
            for r in rows_iter {
                if let Ok(r) = r { rows.push(r); }
            }
        }
    }
    to_jobject_array(&mut env, &rows)
}

#[no_mangle]
pub extern "system" fn Java_com_onemusic_app_data_local_RustNativeBridge_isFavorite(
    mut env: JNIEnv,
    _class: JClass,
    path: JString,
    track_id: JString,
) -> jboolean {
    let path_str: String = env.get_string(path).unwrap().into();
    let id_str: String = env.get_string(track_id).unwrap().into();
    if let Ok(conn) = ensure_db(&path_str) {
        let count: i64 = conn.query_row(
            "SELECT COUNT(*) FROM favorites WHERE track_id = ?1",
            params![id_str],
            |row| row.get(0),
        ).unwrap_or(0);
        return (count > 0) as jboolean;
    }
    0
}

#[no_mangle]
pub extern "system" fn Java_com_onemusic_app_data_local_RustNativeBridge_fuzzySearch(
    mut env: JNIEnv,
    _class: JClass,
    path: JString,
    query: JString,
) -> jobjectArray {
    let path_str: String = env.get_string(path).unwrap().into();
    let query_str: String = env.get_string(query).unwrap().into();
    let matcher = SkimMatcherV2::default();
    let mut rows: Vec<Vec<String>> = Vec::new();

    if let Ok(conn) = ensure_db(&path_str) {
        let mut all: Vec<TrackRow> = Vec::new();
        if let Ok(mut stmt) = conn.prepare("SELECT id, title, artist, thumbnail, duration_ms FROM history") {
            let iter = stmt.query_map([], |row| {
                Ok(TrackRow {
                    id: row.get(0).unwrap_or_default(),
                    title: row.get(1).unwrap_or_default(),
                    artist: row.get(2).unwrap_or_default(),
                    thumbnail: row.get(3).unwrap_or_default(),
                    duration_ms: row.get(4).unwrap_or(0),
                })
            }).unwrap();
            for item in iter.flatten() {
                all.push(item);
            }
        }

        let mut scored: Vec<(i64, TrackRow)> = all.into_iter()
            .filter_map(|track| {
                matcher.fuzzy_match(&track.title, &query_str).map(|score| (score as i64, track))
            })
            .collect();
        scored.sort_by(|a, b| b.0.cmp(&a.0));
        for (_, track) in scored.into_iter().take(50) {
            rows.push(vec![
                track.id,
                track.title,
                track.artist,
                track.thumbnail,
                track.duration_ms.to_string(),
            ]);
        }
    }
    to_jobject_array(&mut env, &rows)
}

fn to_jobject_array(env: &mut JNIEnv, rows: &Vec<Vec<String>>) -> jobjectArray {
    let string_class = env.find_class("java/lang/String").unwrap();
    let outer = env.new_object_array(rows.len() as i32, string_class, None).unwrap();
    for (i, row) in rows.iter().enumerate() {
        let inner = env.new_object_array(row.len() as i32, string_class, None).unwrap();
        for (j, cell) in row.iter().enumerate() {
            let jstr = env.new_string(cell).unwrap();
            env.set_object_array_element(&inner, j as i32, jstr).unwrap();
        }
        env.set_object_array_element(&outer, i as i32, inner).unwrap();
    }
    outer.into_inner()
}
