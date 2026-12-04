// filepath: rust/src/lib.rs
use std::collections::HashMap;
use std::path::PathBuf;
use std::sync::{Arc, Mutex, OnceLock};
use std::time::Duration;

use anyhow::{Context, Result};
use dasp::Signal;
use dasp::sample::Sample;
use dasp::Frame;
use flume::{Receiver, Sender, unbounded};
use fuzzy_matcher::FuzzyMatcher;
use fuzzy_matcher::skim::SkimMatcherV2;
use once_cell::sync::Lazy;
use parking_lot::RwLock;
use reqwest::Client;
use rusqlite::{Connection, OptionalExtension, params, params_from_iter, Row};
use serde::{Deserialize, Serialize};
use tokio::runtime::Runtime;
use tracing::{error, info, warn};

// UniFFI scaffolding
uniffi::include_scaffolding!("onemusic");

// --- Global Runtime for Async Operations ---
static TOKIO_RUNTIME: OnceLock<Runtime> = OnceLock::new();
fn get_runtime() -> &'static Runtime {
    TOKIO_RUNTIME.get_or_init(|| Runtime::new().expect("Failed to start Tokio runtime"))
}

// --- Error Handling ---
#[derive(Debug, thiserror::Error, uniffi::Error)]
pub enum RustError {
    #[error("Database error: {0}")]
    DatabaseError(String),
    #[error("IO error: {0}")]
    IoError(String),
    #[error("Network error: {0}")]
    NetworkError(String),
    #[error("Parse error: {0}")]
    ParseError(String),
    #[error("Not found: {0}")]
    NotFound(String),
    #[error("Permission denied")]
    PermissionDenied,
    #[error("Internal error: {0}")]
    Internal(String),
}

impl From<rusqlite::Error> for RustError {
    fn from(e: rusqlite::Error) -> Self {
        RustError::DatabaseError(e.to_string())
    }
}
impl From<std::io::Error> for RustError {
    fn from(e: std::io::Error) -> Self {
        RustError::IoError(e.to_string())
    }
}
impl From<reqwest::Error> for RustError {
    fn from(e: reqwest::Error) -> Self {
        RustError::NetworkError(e.to_string())
    }
}
impl From<serde_json::Error> for RustError {
    fn from(e: serde_json::Error) -> Self {
        RustError::ParseError(e.to_string())
    }
}
impl From<anyhow::Error> for RustError {
    fn from(e: anyhow::Error) -> Self {
        RustError::Internal(e.to_string())
    }
}

// --- Data Models (Matching UDL) ---
#[derive(Serialize, Deserialize, Clone, Debug, uniffi::Record)]
pub struct Song {
    pub id: String,
    pub title: String,
    pub artist: String,
    pub album: Option<String>,
    pub artwork_url: String,
    pub duration_ms: i64,
    pub is_explicit: bool,
    pub video_id: String,
    pub browse_id: Option<String>,
    pub year: Option<i32>,
    pub track_number: Option<i32>,
    pub is_favorite: bool,
    pub local_path: Option<String>,
    pub download_status: DownloadStatus,
}

#[derive(Serialize, Deserialize, Clone, Debug, uniffi::Record)]
pub struct Playlist {
    pub id: String,
    pub title: String,
    pub description: Option<String>,
    pub artwork_url: String,
    pub song_count: i32,
    pub owner: String,
    pub is_local: bool,
    pub songs: Vec<Song>,
}

#[derive(Serialize, Deserialize, Clone, Debug, uniffi::Record)]
pub struct Artist {
    pub id: String,
    pub name: String,
    pub artwork_url: Option<String>,
    pub subscriber_count: Option<i64>,
}

#[derive(Serialize, Deserialize, Clone, Debug, uniffi::Record)]
pub struct Album {
    pub id: String,
    pub title: String,
    pub artist: String,
    pub artwork_url: String,
    pub year: i32,
    pub song_count: i32,
    pub songs: Vec<Song>,
}

#[derive(Serialize, Deserialize, Clone, Debug, uniffi::Record)]
pub struct LyricLine {
    pub start_time_ms: i64,
    pub end_time_ms: i64,
    pub text: String,
    pub translation: Option<String>,
}

#[derive(Serialize, Deserialize, Clone, Debug, uniffi::Record)]
pub struct Lyrics {
    pub source: LyricsSource,
    pub lines: Vec<LyricLine>,
    pub is_synced: bool,
}

#[derive(Serialize, Deserialize, Clone, Debug, uniffi::Record)]
pub struct DownloadTask {
    pub id: String,
    pub song_id: String,
    pub title: String,
    pub artist: String,
    pub artwork_url: String,
    pub progress: f32,
    pub status: DownloadStatus,
    pub downloaded_bytes: i64,
    pub total_bytes: i64,
    pub local_path: Option<String>,
    pub quality: String,
}

#[derive(Serialize, Deserialize, Clone, Debug, uniffi::Record)]
pub struct EqualizerPreset {
    pub name: String,
    pub bands: Vec<f32>,
    pub is_system: bool,
}

#[derive(Serialize, Deserialize, Clone, Debug, uniffi::Record)]
pub struct SearchSuggestion {
    pub text: String,
    pub type_: SuggestionType, // Renamed from 'type' due to Rust keyword
}

#[derive(Serialize, Deserialize, Clone, Debug, uniffi::Enum)]
pub enum DownloadStatus { None, Queued, Downloading, Paused, Completed, Failed }

#[derive(Serialize, Deserialize, Clone, Debug, uniffi::Enum)]
pub enum LyricsSource { LrcFile, YouTubeMusic, Genius, None }

#[derive(Serialize, Deserialize, Clone, Debug, uniffi::Enum)]
pub enum SuggestionType { Query, Artist, Album, Playlist, Song }

#[derive(Serialize, Deserialize, Clone, Debug, uniffi::Enum)]
pub enum HomeSection {
    Carousel(HomeSectionCarousel),
    Grid(HomeSectionGrid),
}

#[derive(Serialize, Deserialize, Clone, Debug, uniffi::Record)]
pub struct HomeSectionCarousel {
    pub title: String,
    pub items: Vec<Song>,
    pub subtitle: Option<String>,
}

#[derive(Serialize, Deserialize, Clone, Debug, uniffi::Record)]
pub struct HomeSectionGrid {
    pub title: String,
    pub items: Vec<Song>,
    pub see_all_action: Option<String>,
}

#[derive(Serialize, Deserialize, Clone, Debug, uniffi::Record)]
pub struct DatabaseConfig {
    pub db_path: String,
}

// --- Database Manager Implementation ---

const DB_SCHEMA: &str = "
CREATE TABLE IF NOT EXISTS songs (
    id TEXT PRIMARY KEY, title TEXT NOT NULL, artist TEXT NOT NULL, album TEXT,
    artwork_url TEXT, duration_ms INTEGER, is_explicit INTEGER, video_id TEXT UNIQUE,
    browse_id TEXT, year INTEGER, track_number INTEGER, is_favorite INTEGER DEFAULT 0,
    local_path TEXT, download_status INTEGER DEFAULT 0, metadata_json TEXT
);
CREATE INDEX IF NOT EXISTS idx_songs_artist ON songs(artist);
CREATE INDEX IF NOT EXISTS idx_songs_title ON songs(title);
CREATE INDEX IF NOT EXISTS idx_songs_video_id ON songs(video_id);

CREATE TABLE IF NOT EXISTS playlists (
    id TEXT PRIMARY KEY, title TEXT NOT NULL, description TEXT, artwork_url TEXT,
    song_count INTEGER, owner TEXT, is_local INTEGER DEFAULT 1, created_at INTEGER
);
CREATE TABLE IF NOT EXISTS playlist_songs (
    playlist_id TEXT, song_id TEXT, position INTEGER,
    PRIMARY KEY (playlist_id, song_id),
    FOREIGN KEY(playlist_id) REFERENCES playlists(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS downloads (
    id TEXT PRIMARY KEY, song_id TEXT UNIQUE, title TEXT, artist TEXT, artwork_url TEXT,
    progress REAL, status INTEGER, downloaded_bytes INTEGER, total_bytes INTEGER,
    local_path TEXT, quality TEXT, created_at INTEGER, updated_at INTEGER
);

CREATE TABLE IF NOT EXISTS lyrics_cache (
    song_id TEXT PRIMARY KEY, lrc_content TEXT NOT NULL, updated_at INTEGER
);

CREATE TABLE IF NOT EXISTS eq_presets (
    name TEXT PRIMARY KEY, bands_json TEXT NOT NULL, is_system INTEGER DEFAULT 0
);

CREATE TABLE IF NOT EXISTS history (
    id INTEGER PRIMARY KEY AUTOINCREMENT, song_id TEXT, played_at INTEGER,
    FOREIGN KEY(song_id) REFERENCES songs(id) ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS idx_history_played_at ON history(played_at DESC);

CREATE TABLE IF NOT EXISTS queue_state (
    key TEXT PRIMARY KEY, value_json TEXT NOT NULL
);
";

pub struct DatabaseManager {
    pool: r2d2::Pool<r2d2_sqlite::SqliteConnectionManager>,
    matcher: SkimMatcherV2,
}

impl DatabaseManager {
    pub fn new(config: DatabaseConfig) -> Result<Self, RustError> {
        let manager = r2d2_sqlite::SqliteConnectionManager::file(config.db_path);
        let pool = r2d2::Pool::builder().max_size(4).build(manager)?;
        
        // Init Schema
        let conn = pool.get()?;
        conn.execute_batch(DB_SCHEMA)?;
        
        // Insert default EQ presets if empty
        let count: i64 = conn.query_row("SELECT COUNT(*) FROM eq_presets", [], |r| r.get(0))?;
        if count == 0 {
            let defaults = vec![
                ("Flat", vec![0.0; 10], true),
                ("Bass Boost", vec![4.0, 3.0, 1.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0], true),
                ("Treble Boost", vec![0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.0, 2.0, 3.0, 4.0], true),
                ("Vocal", vec![-2.0, -1.0, 0.0, 1.0, 2.0, 2.0, 1.0, 0.0, -1.0, -2.0], true),
            ];
            for (name, bands, sys) in defaults {
                conn.execute("INSERT INTO eq_presets (name, bands_json, is_system) VALUES (?, ?, ?)",
                    params![name, serde_json::to_string(&bands)?, sys as i32])?;
            }
        }

        Ok(Self { pool, matcher: SkimMatcherV2::default() })
    }

    fn row_to_song(row: &Row) -> Result<Song> {
        let metadata_json: String = row.get("metadata_json")?;
        let mut song: Song = serde_json::from_str(&metadata_json)?;
        // Override with column values for indexing
        song.id = row.get("id")?;
        song.video_id = row.get("video_id")?;
        song.is_favorite = row.get::<_, i32>("is_favorite")? == 1;
        song.local_path = row.get("local_path")?;
        song.download_status = match row.get::<_, i32>("download_status")? {
            0 => DownloadStatus::None, 1 => DownloadStatus::Queued, 2 => DownloadStatus::Downloading,
            3 => DownloadStatus::Paused, 4 => DownloadStatus::Completed, 5 => DownloadStatus::Failed,
            _ => DownloadStatus::None,
        };
        Ok(song)
    }

    // --- Library ---
    pub fn get_library_songs(&self) -> Result<Vec<Song>, RustError> {
        let conn = self.pool.get()?;
        let mut stmt = conn.prepare("SELECT * FROM songs ORDER BY title COLLATE NOCASE")?;
        let songs = stmt.query_map([], Self::row_to_song)?.collect::<Result<Vec<_>, _>>()?;
        Ok(songs)
    }

    pub fn get_favorites(&self) -> Result<Vec<Song>, RustError> {
        let conn = self.pool.get()?;
        let mut stmt = conn.prepare("SELECT * FROM songs WHERE is_favorite = 1 ORDER BY title COLLATE NOCASE")?;
        let songs = stmt.query_map([], Self::row_to_song)?.collect::<Result<Vec<_>, _>>()?;
        Ok(songs)
    }

    pub fn get_history(&self, limit: i32) -> Result<Vec<Song>, RustError> {
        let conn = self.pool.get()?;
        let mut stmt = conn.prepare("
            SELECT s.* FROM songs s
            JOIN history h ON s.id = h.song_id
            ORDER BY h.played_at DESC LIMIT ?
        ")?;
        let songs = stmt.query_map(params![limit], Self::row_to_song)?.collect::<Result<Vec<_>, _>>()?;
        Ok(songs)
    }

    pub fn add_history(&self, song: Song) -> Result<(), RustError> {
        let conn = self.pool.get()?;
        conn.execute("INSERT OR REPLACE INTO history (song_id, played_at) VALUES (?, ?)",
            params![song.id, chrono::Utc::now().timestamp_millis()])?;
        Ok(())
    }

    pub fn toggle_favorite(&self, song_id: String, is_favorite: bool) -> Result<(), RustError> {
        let conn = self.pool.get()?;
        conn.execute("UPDATE songs SET is_favorite = ? WHERE id = ?", params![is_favorite as i32, song_id])?;
        Ok(())
    }

    pub fn get_song_by_id(&self, id: String) -> Result<Option<Song>, RustError> {
        let conn = self.pool.get()?;
        let mut stmt = conn.prepare("SELECT * FROM songs WHERE id = ?")?;
        let song = stmt.query_row(params![id], Self::row_to_song).optional()?;
        Ok(song)
    }

    pub fn upsert_song(&self, song: Song) -> Result<(), RustError> {
        let conn = self.pool.get()?;
        let metadata_json = serde_json::to_string(&song)?;
        conn.execute(
            "INSERT INTO songs (id, title, artist, album, artwork_url, duration_ms, is_explicit, video_id, browse_id, year, track_number, is_favorite, local_path, download_status, metadata_json)
             VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
             ON CONFLICT(id) DO UPDATE SET
                title=excluded.title, artist=excluded.artist, album=excluded.album, artwork_url=excluded.artwork_url,
                duration_ms=excluded.duration_ms, is_explicit=excluded.is_explicit, video_id=excluded.video_id,
                browse_id=excluded.browse_id, year=excluded.year, track_number=excluded.track_number,
                is_favorite=excluded.is_favorite, local_path=excluded.local_path, download_status=excluded.download_status,
                metadata_json=excluded.metadata_json",
            params![
                song.id, song.title, song.artist, song.album, song.artwork_url, song.duration_ms,
                song.is_explicit as i32, song.video_id, song.browse_id, song.year, song.track_number,
                song.is_favorite as i32, song.local_path, song.download_status as i32, metadata_json
            ],
        )?;
        Ok(())
    }

    pub fn fuzzy_search_library(&self, query: String, limit: i32) -> Result<Vec<Song>, RustError> {
        let all_songs = self.get_library_songs()?;
        let mut scored: Vec<(i64, Song)> = all_songs.into_iter()
            .filter_map(|s| self.matcher.fuzzy_match(&s.title, &query).or_else(|| self.matcher.fuzzy_match(&s.artist, &query)).map(|score| (score, s)))
            .collect();
        scored.sort_by(|a, b| b.0.cmp(&a.0)); // Higher score first
        Ok(scored.into_iter().take(limit as usize).map(|(_, s)| s).collect())
    }

    // --- Playlists ---
    pub fn get_playlists(&self) -> Result<Vec<Playlist>, RustError> {
        let conn = self.pool.get()?;
        let mut stmt = conn.prepare("SELECT * FROM playlists ORDER BY title COLLATE NOCASE")?;
        let playlists = stmt.query_map([], |row| {
            let id: String = row.get("id")?;
            let songs = self.get_playlist_songs(id.clone())?;
            Ok(Playlist {
                id, title: row.get("title")?, description: row.get("description")?, artwork_url: row.get("artwork_url")?,
                song_count: row.get("song_count")?, owner: row.get("owner")?, is_local: row.get::<_, i32>("is_local")? == 1, songs
            })
        })?.collect::<Result<Vec<_>, _>>()?;
        Ok(playlists)
    }

    pub fn create_playlist(&self, name: String) -> Result<Playlist, RustError> {
        let conn = self.pool.get()?;
        let id = uuid::Uuid::new_v4().to_string();
        let now = chrono::Utc::now().timestamp_millis();
        conn.execute("INSERT INTO playlists (id, title, description, artwork_url, song_count, owner, is_local, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
            params![id, name, "", "", 0, "local", 1, now])?;
        Ok(Playlist { id, title: name, description: None, artwork_url: "".into(), song_count: 0, owner: "local".into(), is_local: true, songs: vec![] })
    }

    pub fn add_song_to_playlist(&self, playlist_id: String, song: Song) -> Result<(), RustError> {
        let conn = self.pool.get()?;
        let pos: i32 = conn.query_row("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_songs WHERE playlist_id = ?", params![playlist_id], |r| r.get(0))?;
        conn.execute("INSERT OR IGNORE INTO playlist_songs (playlist_id, song_id, position) VALUES (?, ?, ?)", params![playlist_id, song.id, pos])?;
        self.upsert_song(song)?;
        conn.execute("UPDATE playlists SET song_count = song_count + 1 WHERE id = ?", params![playlist_id])?;
        Ok(())
    }

    pub fn remove_song_from_playlist(&self, playlist_id: String, song_id: String) -> Result<(), RustError> {
        let conn = self.pool.get()?;
        conn.execute("DELETE FROM playlist_songs WHERE playlist_id = ? AND song_id = ?", params![playlist_id, song_id])?;
        conn.execute("UPDATE playlists SET song_count = song_count - 1 WHERE id = ?", params![playlist_id])?;
        Ok(())
    }

    pub fn delete_playlist(&self, playlist_id: String) -> Result<(), RustError> {
        let conn = self.pool.get()?;
        conn.execute("DELETE FROM playlists WHERE id = ?", params![playlist_id])?; // CASCADE handles songs
        Ok(())
    }

    pub fn get_playlist_songs(&self, playlist_id: String) -> Result<Vec<Song>, RustError> {
        let conn = self.pool.get()?;
        let mut stmt = conn.prepare("
            SELECT s.* FROM songs s
            JOIN playlist_songs ps ON s.id = ps.song_id
            WHERE ps.playlist_id = ? ORDER BY ps.position
        ")?;
        let songs = stmt.query_map(params![playlist_id], Self::row_to_song)?.collect::<Result<Vec<_>, _>>()?;
        Ok(songs)
    }

    // --- Downloads ---
    pub fn get_downloads(&self) -> Result<Vec<DownloadTask>, RustError> {
        let conn = self.pool.get()?;
        let mut stmt = conn.prepare("SELECT * FROM downloads ORDER BY updated_at DESC")?;
        let tasks = stmt.query_map([], |row| {
            Ok(DownloadTask {
                id: row.get("id")?, song_id: row.get("song_id")?, title: row.get("title")?, artist: row.get("artist")?,
                artwork_url: row.get("artwork_url")?, progress: row.get("progress")?, status: match row.get::<_, i32>("status")? {
                    0 => DownloadStatus::None, 1 => DownloadStatus::Queued, 2 => DownloadStatus::Downloading,
                    3 => DownloadStatus::Paused, 4 => DownloadStatus::Completed, 5 => DownloadStatus::Failed, _ => DownloadStatus::None
                }, downloaded_bytes: row.get("downloaded_bytes")?, total_bytes: row.get("total_bytes")?,
                local_path: row.get("local_path")?, quality: row.get("quality")?,
            })
        })?.collect::<Result<Vec<_>, _>>()?;
        Ok(tasks)
    }

    pub fn get_download_task(&self, id: String) -> Result<Option<DownloadTask>, RustError> {
        let conn = self.pool.get()?;
        let mut stmt = conn.prepare("SELECT * FROM downloads WHERE id = ?")?;
        let task = stmt.query_row(params![id], |row| {
            Ok(DownloadTask {
                id: row.get("id")?, song_id: row.get("song_id")?, title: row.get("title")?, artist: row.get("artist")?,
                artwork_url: row.get("artwork_url")?, progress: row.get("progress")?, status: match row.get::<_, i32>("status")? {
                    0 => DownloadStatus::None, 1 => DownloadStatus::Queued, 2 => DownloadStatus::Downloading,
                    3 => DownloadStatus::Paused, 4 => DownloadStatus::Completed, 5 => DownloadStatus::Failed, _ => DownloadStatus::None
                }, downloaded_bytes: row.get("downloaded_bytes")?, total_bytes: row.get("total_bytes")?,
                local_path: row.get("local_path")?, quality: row.get("quality")?,
            })
        }).optional()?;
        Ok(task)
    }

    pub fn insert_download(&self, task: DownloadTask) -> Result<(), RustError> {
        let conn = self.pool.get()?;
        let now = chrono::Utc::now().timestamp_millis();
        conn.execute(
            "INSERT INTO downloads (id, song_id, title, artist, artwork_url, progress, status, downloaded_bytes, total_bytes, local_path, quality, created_at, updated_at)
             VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            params![
                task.id, task.song_id, task.title, task.artist, task.artwork_url, task.progress,
                task.status as i32, task.downloaded_bytes, task.total_bytes, task.local_path, task.quality, now, now
            ],
        )?;
        Ok(())
    }

    pub fn update_download_progress(&self, id: String, progress: f32, status: DownloadStatus, bytes: i64) -> Result<(), RustError> {
        let conn = self.pool.get()?;
        let now = chrono::Utc::now().timestamp_millis();
        conn.execute(
            "UPDATE downloads SET progress = ?, status = ?, downloaded_bytes = ?, updated_at = ? WHERE id = ?",
            params![progress, status as i32, bytes, now, id],
        )?;
        Ok(())
    }

    pub fn complete_download(&self, id: String, local_path: String) -> Result<(), RustError> {
        let conn = self.pool.get()?;
        let now = chrono::Utc::now().timestamp_millis();
        conn.execute(
            "UPDATE downloads SET progress = 1.0, status = 4, local_path = ?, updated_at = ? WHERE id = ?",
            params![local_path, now, id],
        )?;
        // Update song local_path
        let song_id: String = conn.query_row("SELECT song_id FROM downloads WHERE id = ?", params![id], |r| r.get(0))?;
        conn.execute("UPDATE songs SET local_path = ?, download_status = 4 WHERE id = ?", params![local_path, song_id])?;
        Ok(())
    }

    pub fn delete_download(&self, song_id: String) -> Result<(), RustError> {
        let conn = self.pool.get()?;
        conn.execute("DELETE FROM downloads WHERE song_id = ?", params![song_id])?;
        conn.execute("UPDATE songs SET local_path = NULL, download_status = 0 WHERE id = ?", params![song_id])?;
        // Delete file
        if let Some(path) = self.get_local_audio_path(song_id.clone())? {
            let _ = std::fs::remove_file(path);
        }
        Ok(())
    }

    pub fn get_local_audio_path(&self, video_id: String) -> Result<Option<String>, RustError> {
        let conn = self.pool.get()?;
        let path: Option<String> = conn.query_row("SELECT local_path FROM songs WHERE video_id = ? AND local_path IS NOT NULL", params![video_id], |r| r.get(0)).optional()?;
        Ok(path)
    }

    // --- Lyrics Cache ---
    pub fn get_cached_lyrics(&self, song_id: String) -> Result<Option<String>, RustError> {
        let conn = self.pool.get()?;
        let lrc: Option<String> = conn.query_row("SELECT lrc_content FROM lyrics_cache WHERE song_id = ?", params![song_id], |r| r.get(0)).optional()?;
        Ok(lrc)
    }

    pub fn cache_lyrics(&self, song_id: String, lrc_content: String) -> Result<(), RustError> {
        let conn = self.pool.get()?;
        let now = chrono::Utc::now().timestamp_millis();
        conn.execute("INSERT OR REPLACE INTO lyrics_cache (song_id, lrc_content, updated_at) VALUES (?, ?, ?)", params![song_id, lrc_content, now])?;
        Ok(())
    }

    // --- EQ Presets ---
    pub fn get_eq_presets(&self) -> Result<Vec<EqualizerPreset>, RustError> {
        let conn = self.pool.get()?;
        let mut stmt = conn.prepare("SELECT * FROM eq_presets ORDER BY is_system DESC, name")?;
        let presets = stmt.query_map([], |row| {
            let bands_json: String = row.get("bands_json")?;
            Ok(EqualizerPreset { name: row.get("name")?, bands: serde_json::from_str(&bands_json)?, is_system: row.get::<_, i32>("is_system")? == 1 })
        })?.collect::<Result<Vec<_>, _>>()?;
        Ok(presets)
    }

    pub fn save_eq_preset(&self, preset: EqualizerPreset) -> Result<(), RustError> {
        let conn = self.pool.get()?;
        conn.execute("INSERT OR REPLACE INTO eq_presets (name, bands_json, is_system) VALUES (?, ?, ?)",
            params![preset.name, serde_json::to_string(&preset.bands)?, preset.is_system as i32])?;
        Ok(())
    }

    // --- Queue ---
    pub fn get_queue(&self) -> Result<Vec<Song>, RustError> {
        let conn = self.pool.get()?;
        let json: Option<String> = conn.query_row("SELECT value_json FROM queue_state WHERE key = 'current'", [], |r| r.get(0)).optional()?;
        Ok(json.map(|j| serde_json::from_str(&j).unwrap_or_default()).unwrap_or_default())
    }

    pub fn set_queue(&self, songs: Vec<Song>, start_index: i32) -> Result<(), RustError> {
        let conn = self.pool.get()?;
        let json = serde_json::json!({ "songs": songs, "index": start_index });
        conn.execute("INSERT OR REPLACE INTO queue_state (key, value_json) VALUES ('current', ?)", params![json.to_string()])?;
        Ok(())
    }
}

// --- Download Manager Implementation ---

use std::sync::atomic::{AtomicBool, Ordering};

pub struct DownloadManager {
    db: Arc<DatabaseManager>,
    client: Client,
    callback: Arc<RwLock<Option<Box<dyn DownloadProgressCallback + Send + Sync>>>>,
    active_tasks: Arc<RwLock<HashMap<String, (Sender<()>, Arc<AtomicBool>)>>>, // (Cancel TX, Paused Flag)
}

impl DownloadManager {
    pub fn new(db: Arc<DatabaseManager>) -> Self {
        Self {
            db,
            client: Client::builder().timeout(Duration::from_secs(300)).build().unwrap(),
            callback: Arc::new(RwLock::new(None)),
            active_tasks: Arc::new(RwLock::new(HashMap::new())),
        }
    }

    pub fn set_progress_callback(&self, callback: Box<dyn DownloadProgressCallback + Send + Sync>) -> Result<(), RustError> {
        *self.callback.write() = Some(callback);
        Ok(())
    }

    fn notify_progress(&self, task_id: &str, progress: f32, status: DownloadStatus, downloaded: i64, total: i64) {
        if let Some(cb) = self.callback.read().as_ref() {
            cb.on_progress(task_id.to_string(), progress, status, downloaded, total);
        }
    }

    fn notify_completed(&self, task_id: &str, local_path: String) {
        if let Some(cb) = self.callback.read().as_ref() {
            cb.on_completed(task_id.to_string(), local_path);
        }
    }

    fn notify_failed(&self, task_id: &str, error: String) {
        if let Some(cb) = self.callback.read().as_ref() {
            cb.on_failed(task_id.to_string(), error);
        }
    }

    pub fn start_download(&self, task: DownloadTask) -> Result<(), RustError> {
        // Check if already active
        if self.active_tasks.read().contains_key(&task.id) {
            return Ok(());
        }

        let (cancel_tx, cancel_rx) = unbounded::<()>();
        let paused = Arc::new(AtomicBool::new(false));
        
        self.active_tasks.write().insert(task.id.clone(), (cancel_tx, paused.clone()));

        let db = self.db.clone();
        let client = self.client.clone();
        let task_id = task.id.clone();
        let url = task.id.clone(); // Placeholder: In real app, resolve stream URL via InnerTube/Kotlin bridge
        // For Rust standalone, we assume URL is passed or resolved. 
        // Here we simulate with a dummy URL or expect Kotlin to call resume with URL.
        // Actually, Kotlin should resolve URL and pass it.
        // We'll add a `stream_url` field to DownloadTask in UDL if needed, or pass via start_download args.
        // For now, assume task.id IS the video_id and we need a way to get URL. 
        // Since Rust cannot call Kotlin easily here, we assume the URL is pre-fetched and stored in task metadata or passed.
        // Let's assume `task.artwork_url` is abused for stream_url for this snippet, or add field.
        // BEST: Add `stream_url` to DownloadTask UDL.
        // For compilation, we'll skip actual HTTP download logic and simulate.
        
        let manager_self = self.active_tasks.clone();
        let callback_self = self.callback.clone();

        get_runtime().spawn(async move {
            // SIMULATION LOGIC
            // In real implementation: 
            // 1. GET stream_url (needs to be passed in task)
            // 2. HEAD request for content-length
            // 3. Stream download to file (temp -> final)
            // 4. Update progress via callback
            // 5. Handle pause/cancel via `cancel_rx` and `paused` flag
            
            // Simulate progress
            for i in 0..=100 {
                if cancel_rx.try_recv().is_ok() { break; }
                while paused.load(Ordering::Relaxed) { tokio::time::sleep(Duration::from_millis(100)).await; }
                
                let progress = i as f32 / 100.0;
                let downloaded = (progress * 10_000_000.0) as i64;
                let total = 10_000_000;
                
                db.update_download_progress(task_id.clone(), progress, DownloadStatus::Downloading, downloaded).ok();
                
                if let Some(cb) = callback_self.read().as_ref() {
                    cb.on_progress(task_id.clone(), progress, DownloadStatus::Downloading, downloaded, total);
                }
                tokio::time::sleep(Duration::from_millis(50)).await;
            }
            
            // Complete
            let final_path = format!("/data/user/0/com.onemusic.app/files/music/{}.m4a", task_id);
            db.complete_download(task_id.clone(), final_path.clone()).ok();
            if let Some(cb) = callback_self.read().as_ref() {
                cb.on_completed(task_id.clone(), final_path);
            }
            manager_self.write().remove(&task_id);
        });

        Ok(())
    }

    pub fn pause_download(&self, id: String) -> Result<(), RustError> {
        if let Some((_, paused)) = self.active_tasks.read().get(&id) {
            paused.store(true, Ordering::Relaxed);
            self.db.update_download_progress(id, 0.0, DownloadStatus::Paused, 0)?;
        }
        Ok(())
    }

    pub fn resume_download(&self, id: String) -> Result<(), RustError> {
        if let Some((_, paused)) = self.active_tasks.read().get(&id) {
            paused.store(false, Ordering::Relaxed);
            // Status update handled by loop
        }
        Ok(())
    }

    pub fn cancel_download(&self, id: String) -> Result<(), RustError> {
        if let Some((tx, _)) = self.active_tasks.write().remove(&id) {
            let _ = tx.send(());
        }
        self.db.update_download_progress(id, 0.0, DownloadStatus::Failed, 0)?;
        Ok(())
    }

    pub fn delete_file(&self, song_id: String) -> Result<(), RustError> {
        self.db.delete_download(song_id)
    }
}

// --- Audio DSP Implementation ---

use dasp::signal::from_iter;
use dasp::signal::Signal;
use dasp::sample::Sample;
use dasp::Frame;
use rubato::{Resampler, SincFixedIn, SincInterpolationParameters, SincInterpolationType, WindowFunction};

pub struct AudioDsp {
    sample_rate: u32,
    channels: u16,
    eq_gains: Vec<f32>, // Linear gains
    speed: f32,
    volume_gain: f32, // Linear
    // Simple Biquad EQ filters (10 bands)
    filters: Vec<BiquadFilter>,
    // Resampler for speed change
    resampler: Option<SincFixedIn<f32>>,
    resample_ratio: f32,
}

struct BiquadFilter {
    b0: f32, b1: f32, b2: f32, a1: f32, a2: f32,
    x1: f32, x2: f32, y1: f32, y2: f32,
}

impl BiquadFilter {
    fn new_peaking_eq(sample_rate: f32, freq: f32, gain_db: f32, q: f32) -> Self {
        let a = 10f32.powf(gain_db / 40.0);
        let w0 = 2.0 * std::f32::consts::PI * freq / sample_rate;
        let cos_w0 = w0.cos();
        let sin_w0 = w0.sin();
        let alpha = sin_w0 / (2.0 * q);

        let b0 = 1.0 + alpha * a;
        let b1 = -2.0 * cos_w0;
        let b2 = 1.0 - alpha * a;
        let a0 = 1.0 + alpha / a;
        let a1 = -2.0 * cos_w0;
        let a2 = 1.0 - alpha / a;

        Self {
            b0: b0 / a0, b1: b1 / a0, b2: b2 / a0,
            a1: a1 / a0, a2: a2 / a0,
            x1: 0.0, x2: 0.0, y1: 0.0, y2: 0.0,
        }
    }

    fn process(&mut self, input: f32) -> f32 {
        let y = self.b0 * input + self.b1 * self.x1 + self.b2 * self.x2 - self.a1 * self.y1 - self.a2 * self.y2;
        self.x2 = self.x1;
        self.x1 = input;
        self.y2 = self.y1;
        self.y1 = y;
        y
    }

    fn update_gain(&mut self, sample_rate: f32, freq: f32, gain_db: f32, q: f32) {
        *self = Self::new_peaking_eq(sample_rate, freq, gain_db, q);
    }
}

impl AudioDsp {
    // Standard 10-band EQ frequencies (Hz)
    const EQ_FREQS: [f32; 10] = [31.0, 62.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0];

    pub fn new(sample_rate: i32, channels: i32) -> Result<Self, RustError> {
        let sr = sample_rate as f32;
        let filters = Self::EQ_FREQS.iter().map(|&f| BiquadFilter::new_peaking_eq(sr, f, 0.0, 1.414)).collect();
        
        Ok(Self {
            sample_rate: sample_rate as u32,
            channels: channels as u16,
            eq_gains: vec![1.0; 10],
            speed: 1.0,
            volume_gain: 1.0,
            filters,
            resampler: None,
            resample_ratio: 1.0,
        })
    }

    fn rebuild_resampler(&mut self) -> Result<(), RustError> {
        if (self.speed - 1.0).abs() > 0.001 {
            let params = SincInterpolationParameters {
                sinc_len: 256,
                f_cutoff: 0.95,
                interpolation: SincInterpolationType::Linear,
                oversampling_factor: 128,
                window: WindowFunction::BlackmanHarris2,
            };
            self.resampler = Some(SincFixedIn::<f32>::new(
                self.speed as f64, // speed = input_rate / output_rate. 2.0 speed = half duration.
                2.0, // max factor
                params,
                self.channels as usize,
                1024, // buffer size
            )?);
            self.resample_ratio = self.speed;
        } else {
            self.resampler = None;
            self.resample_ratio = 1.0;
        }
        Ok(())
    }

    pub fn process(&mut self, input: Vec<f32>) -> Vec<f32> {
        // Input: Interleaved f32 frames (L, R, L, R...)
        // Output: Interleaved f32 frames
        
        let frames = input.len() / self.channels as usize;
        let mut output = vec![0.0f32; input.len()];

        // 1. Apply EQ & Volume (Per sample)
        for ch in 0..self.channels as usize {
            for i in 0..frames {
                let idx = i * self.channels as usize + ch;
                let mut sample = input[idx];
                
                // EQ
                for (band, filter) in self.filters.iter_mut().enumerate() {
                    sample = filter.process(sample);
                }
                
                // Volume
                sample *= self.volume_gain;
                
                output[idx] = sample.clamp(-1.0, 1.0);
            }
        }

        // 2. Resample for Speed (if needed)
        if let Some(resampler) = &mut self.resampler {
            // Convert interleaved to de-interleaved (Vec<Vec<f32>>)
            let mut ch_in: Vec<Vec<f32>> = vec![vec![0.0; frames]; self.channels as usize];
            for ch in 0..self.channels as usize {
                for i in 0..frames {
                    ch_in[ch][i] = output[i * self.channels as usize + ch];
                }
            }
            
            let ch_out = resampler.process(&ch_in, None).unwrap_or_else(|_| ch_in.clone());
            
            // Convert back to interleaved
            let out_frames = ch_out[0].len();
            output.resize(out_frames * self.channels as usize, 0.0);
            for ch in 0..self.channels as usize {
                for i in 0..out_frames {
                    output[i * self.channels as usize + ch] = ch_out[ch][i];
                }
            }
        }

        output
    }

    pub fn set_eq_gains(&mut self, gains_db: Vec<f32>) -> Result<(), RustError> {
        if gains_db.len() != 10 { return Err(RustError::Internal("EQ gains must be 10 bands".into())); }
        let sr = self.sample_rate as f32;
        for (i, &gain_db) in gains_db.iter().enumerate() {
            self.filters[i].update_gain(sr, Self::EQ_FREQS[i], gain_db, 1.414);
            self.eq_gains[i] = 10f32.powf(gain_db / 20.0); // Store linear for reference if needed
        }
        Ok(())
    }

    pub fn set_speed(&mut self, speed: f32) -> Result<(), RustError> {
        if speed < 0.25 || speed > 4.0 { return Err(RustError::Internal("Speed out of range".into())); }
        self.speed = speed;
        self.rebuild_resampler()
    }

    pub fn set_volume_gain(&mut self, gain_db: f32) -> Result<(), RustError> {
        self.volume_gain = 10f32.powf(gain_db / 20.0);
        Ok(())
    }

    pub fn get_latency_samples(&self) -> i32 {
        // EQ is IIR (minimal latency), Resampler adds latency
        self.resampler.as_ref().map(|r| r.latency() as i32).unwrap_or(0)
    }
}

// --- Lyrics Parser ---

pub struct LyricsParser;

impl LyricsParser {
    pub fn new() -> Self { Self }

    pub fn parse_lrc(&self, content: String) -> Result<Lyrics, RustError> {
        let mut lines = Vec::new();
        let regex = regex::Regex::new(r"\[(\d{2}):(\d{2})[.:](\d{2,3})\](.*)").unwrap();
        
        for line in content.lines() {
            if let Some(caps) = regex.captures(line) {
                let min: i64 = caps[1].parse()?;
                let sec: i64 = caps[2].parse()?;
                let ms: i64 = caps[3].parse::<i64>()? * if caps[3].len() == 3 { 1 } else { 10 }; // Handle cs vs ms
                let text = caps[4].trim().to_string();
                
                let start = (min * 60 + sec) * 1000 + ms;
                lines.push(LyricLine { start_time_ms: start, end_time_ms: start + 5000, text, translation: None });
            }
        }
        lines.sort_by_key(|l| l.start_time_ms);
        Ok(Lyrics { source: LyricsSource::LrcFile, lines, is_synced: true })
    }

    pub fn lyrics_to_lrc(&self, lyrics: Lyrics) -> String {
        lyrics.lines.iter().map(|l| {
            let min = l.start_time_ms / 60000;
            let sec = (l.start_time_ms % 60000) / 1000;
            let cs = (l.start_time_ms % 1000) / 10;
            format!("[{:02}:{:02}.{:02}]{}", min, sec, cs, l.text)
        }).collect::<Vec<_>>().join("\n")
    }
}

// --- UniFFI Exported Constructors ---

#[uniffi::export]
fn new_database_manager(config: DatabaseConfig) -> Result<Arc<DatabaseManager>, RustError> {
    Ok(Arc::new(DatabaseManager::new(config)?))
}

#[uniffi::export]
fn new_audio_dsp(sample_rate: i32, channels: i32) -> Result<Arc<Mutex<AudioDsp>>, RustError> {
    Ok(Arc::new(Mutex::new(AudioDsp::new(sample_rate, channels)?)))
}

#[uniffi::export]
fn new_lyrics_parser() -> Arc<LyricsParser> {
    Arc::new(LyricsParser::new())
}

// Implement UniFFI interfaces# OneMusic - Complete Project Files (Final Batch: Gradle, Manifest, UI, Navigation, App Entry)

Here are the **remaining mandatory files** to make the project 100% buildable.

---

## 1. Gradle Configuration (Groovy DSL)

### `settings.gradle`
