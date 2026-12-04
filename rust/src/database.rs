// filepath: rust/src/database.rs
use super::{Song, Playlist, DownloadTask, DownloadStatus, Lyrics, LyricLine, OneMusicError, EqBand, FilterType};
use rusqlite::{Connection, params, OptionalExtension, Row};
use serde::{Deserialize, Serialize};
use std::path::Path;
use std::sync::{Arc, Mutex};
use log::{info, error, debug};

#[derive(uniffi::Object)]
pub struct Database {
    conn: Arc<Mutex<Connection>>,
}

#[uniffi::export]
impl Database {
    #[uniffi::constructor]
    pub fn new() -> Self {
        Self {
            conn: Arc::new(Mutex::new(Connection::open_in_memory().expect("Failed to open in-memory DB"))),
        }
    }

    pub fn init(&self, path: String) -> Result<(), OneMusicError> {
        let conn = self.conn.lock().unwrap();
        // Reopen connection at path
        *conn = Connection::open(&path)?;
        self.run_migrations(&conn)?;
        info!("Database initialized at: {}", path);
        Ok(())
    }

    fn run_migrations(&self, conn: &Connection) -> Result<(), OneMusicError> {
        conn.execute_batch(
            r#"
            PRAGMA journal_mode = WAL;
            PRAGMA busy_timeout = 5000;
            PRAGMA synchronous = NORMAL;
            PRAGMA cache_size = -32768; -- 32MB
            PRAGMA temp_store = MEMORY;

            CREATE TABLE IF NOT EXISTS songs (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                artist TEXT NOT NULL,
                album TEXT NOT NULL,
                album_id TEXT,
                duration_ms INTEGER NOT NULL,
                artwork_url TEXT,
                video_id TEXT NOT NULL,
                audio_url TEXT,
                is_offline INTEGER DEFAULT 0,
                local_path TEXT,
                quality TEXT DEFAULT 'HIGH',
                year INTEGER,
                track_number INTEGER,
                genre TEXT,
                created_at INTEGER DEFAULT (strftime('%s', 'now')),
                updated_at INTEGER DEFAULT (strftime('%s', 'now'))
            );

            CREATE INDEX IF NOT EXISTS idx_songs_artist ON songs(artist);
            CREATE INDEX IF NOT EXISTS idx_songs_album ON songs(album);
            CREATE INDEX IF NOT EXISTS idx_songs_title ON songs(title);
            CREATE VIRTUAL TABLE IF NOT EXISTS songs_fts USING fts5(title, artist, album, content='songs', content_rowid='rowid');

            CREATE TRIGGER IF NOT EXISTS songs_ai AFTER INSERT ON songs BEGIN
                INSERT INTO songs_fts(rowid, title, artist, album) VALUES (new.rowid, new.title, new.artist, new.album);
            END;
            CREATE TRIGGER IF NOT EXISTS songs_ad AFTER DELETE ON songs BEGIN
                INSERT INTO songs_fts(songs_fts, rowid, title, artist, album) VALUES('delete', old.rowid, old.title, old.artist, old.album);
            END;
            CREATE TRIGGER IF NOT EXISTS songs_au AFTER UPDATE ON songs BEGIN
                INSERT INTO songs_fts(songs_fts, rowid, title, artist, album) VALUES('delete', old.rowid, old.title, old.artist, old.album);
                INSERT INTO songs_fts(rowid, title, artist, album) VALUES (new.rowid, new.title, new.artist, new.album);
            END;

            CREATE TABLE IF NOT EXISTS playlists (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                description TEXT,
                artwork_url TEXT,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                is_system INTEGER DEFAULT 0
            );

            CREATE TABLE IF NOT EXISTS playlist_songs (
                playlist_id TEXT NOT NULL,
                song_id TEXT NOT NULL,
                position INTEGER NOT NULL,
                added_at INTEGER DEFAULT (strftime('%s', 'now')),
                PRIMARY KEY (playlist_id, song_id),
                FOREIGN KEY (playlist_id) REFERENCES playlists(id) ON DELETE CASCADE,
                FOREIGN KEY (song_id) REFERENCES songs(id) ON DELETE CASCADE
            );
            CREATE INDEX IF NOT EXISTS idx_playlist_songs_pos ON playlist_songs(playlist_id, position);

            CREATE TABLE IF NOT EXISTS favorites (
                song_id TEXT PRIMARY KEY,
                added_at INTEGER DEFAULT (strftime('%s', 'now')),
                FOREIGN KEY (song_id) REFERENCES songs(id) ON DELETE CASCADE
            );

            CREATE TABLE IF NOT EXISTS history (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                song_id TEXT NOT NULL,
                played_at INTEGER DEFAULT (strftime('%s', 'now')),
                FOREIGN KEY (song_id) REFERENCES songs(id) ON DELETE CASCADE
            );
            CREATE INDEX IF NOT EXISTS idx_history_played_at ON history(played_at DESC);

            CREATE TABLE IF NOT EXISTS downloads (
                id TEXT PRIMARY KEY,
                song_id TEXT NOT NULL,
                url TEXT NOT NULL,
                destination_path TEXT NOT NULL,
                total_bytes INTEGER DEFAULT 0,
                downloaded_bytes INTEGER DEFAULT 0,
                status INTEGER DEFAULT 0, -- 0=Pending, 1=Downloading, 2=Paused, 3=Completed, 4=Failed, 5=Cancelled
                error_message TEXT,
                quality TEXT DEFAULT 'HIGH',
                created_at INTEGER DEFAULT (strftime('%s', 'now')),
                updated_at INTEGER DEFAULT (strftime('%s', 'now')),
                FOREIGN KEY (song_id) REFERENCES songs(id) ON DELETE CASCADE
            );

            CREATE TABLE IF NOT EXISTS lyrics (
                song_id TEXT PRIMARY KEY,
                lines TEXT NOT NULL, -- JSON array of LyricLine
                synced INTEGER DEFAULT 1,
                FOREIGN KEY (song_id) REFERENCES songs(id) ON DELETE CASCADE
            );

            CREATE TABLE IF NOT EXISTS settings (
                key TEXT PRIMARY KEY,
                value TEXT NOT NULL
            );
            "#,
        )?;
        Ok(())
    }

    // --- Songs ---
    pub fn upsert_song(&self, song: Song) -> Result<(), OneMusicError> {
        let conn = self.conn.lock().unwrap();
        conn.execute(
            r#"
            INSERT INTO songs (id, title, artist, album, album_id, duration_ms, artwork_url, video_id, audio_url, is_offline, local_path, quality, year, track_number, genre, updated_at)
            VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, ?10, ?11, ?12, ?13, ?14, ?15, strftime('%s', 'now'))
            ON CONFLICT(id) DO UPDATE SET
                title=excluded.title, artist=excluded.artist, album=excluded.album, album_id=excluded.album_id,
                duration_ms=excluded.duration_ms, artwork_url=excluded.artwork_url, video_id=excluded.video_id,
                audio_url=excluded.audio_url, is_offline=excluded.is_offline, local_path=excluded.local_path,
                quality=excluded.quality, year=excluded.year, track_number=excluded.track_number, genre=excluded.genre,
                updated_at=strftime('%s', 'now')
            "#,
            params![
                song.id, song.title, song.artist, song.album, song.albumId,
                song.durationMs, song.artworkUrl, song.videoId, song.audioUrl,
                song.isOffline as i32, song.localPath, song.quality,
                song.year, song.trackNumber, song.genre
            ],
        )?;
        Ok(())
    }

    pub fn get_song(&self, id: String) -> Result<Option<Song>, OneMusicError> {
        let conn = self.conn.lock().unwrap();
        let mut stmt = conn.prepare("SELECT * FROM songs WHERE id = ?1")?;
        let song = stmt.query_row(params![id], |row| self.row_to_song(row)).optional()?;
        Ok(song)
    }

    pub fn get_all_songs(&self) -> Result<Vec<Song>, OneMusicError> {
        let conn = self.conn.lock().unwrap();
        let mut stmt = conn.prepare("SELECT * FROM songs ORDER BY title COLLATE NOCASE")?;
        let songs = stmt.query_map([], |row| self.row_to_song(row))?.collect::<Result<Vec<_>, _>>()?;
        Ok(songs)
    }

    pub fn search_songs(&self, query: String, limit: i32) -> Result<Vec<Song>, OneMusicError> {
        let conn = self.conn.lock().unwrap();
        // Use FTS5 for fast prefix search
        let sql = "SELECT s.* FROM songs s JOIN songs_fts f ON s.rowid = f.rowid WHERE songs_fts MATCH ?1 ORDER BY rank LIMIT ?2";
        let search_query = format!("{}*", query); // Prefix match
        let mut stmt = conn.prepare(sql)?;
        let songs = stmt.query_map(params![search_query, limit], |row| self.row_to_song(row))?.collect::<Result<Vec<_>, _>>()?;
        Ok(songs)
    }

    pub fn delete_song(&self, id: String) -> Result<(), OneMusicError> {
        let conn = self.conn.lock().unwrap();
        conn.execute("DELETE FROM songs WHERE id = ?1", params![id])?;
        Ok(())
    }

    fn row_to_song(&self, row: &Row) -> Result<Song, rusqlite::Error> {
        Ok(Song {
            id: row.get(0)?,
            title: row.get(1)?,
            artist: row.get(2)?,
            album: row.get(3)?,
            albumId: row.get(4)?,
            durationMs: row.get(5)?,
            artworkUrl: row.get(6)?,
            videoId: row.get(7)?,
            audioUrl: row.get(8)?,
            isOffline: row.get::<_, i32>(9)? != 0,
            localPath: row.get(10)?,
            quality: row.get(11)?,
            year: row.get(12)?,
            trackNumber: row.get(13)?,
            genre: row.get(14)?,
        })
    }

    // --- Playlists ---
    pub fn create_playlist(&self, playlist: Playlist) -> Result<(), OneMusicError> {
        let conn = self.conn.lock().unwrap();
        let tx = conn.transaction()?;
        tx.execute(
            "INSERT INTO playlists (id, name, description, artwork_url, created_at, updated_at, is_system) VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7)",
            params![playlist.id, playlist.name, playlist.description, playlist.artworkUrl, playlist.createdAt, playlist.updatedAt, playlist.isSystem as i32],
        )?;
        for (pos, song_id) in playlist.songIds.iter().enumerate() {
            tx.execute(
                "INSERT INTO playlist_songs (playlist_id, song_id, position) VALUES (?1, ?2, ?3)",
                params![playlist.id, song_id, pos as i32],
            )?;
        }
        tx.commit()?;
        Ok(())
    }

    pub fn get_playlist(&self, id: String) -> Result<Option<Playlist>, OneMusicError> {
        let conn = self.conn.lock().unwrap();
        let pl = conn.query_row(
            "SELECT id, name, description, artwork_url, created_at, updated_at, is_system FROM playlists WHERE id = ?1",
            params![id],
            |row| Ok(Playlist {
                id: row.get(0)?,
                name: row.get(1)?,
                description: row.get(2)?,
                artworkUrl: row.get(3)?,
                createdAt: row.get(4)?,
                updatedAt: row.get(5)?,
                isSystem: row.get::<_, i32>(6)? != 0,
                songIds: vec![],
            }),
        ).optional()?;

        if let Some(mut pl) = pl {
            let mut stmt = conn.prepare("SELECT song_id FROM playlist_songs WHERE playlist_id = ?1 ORDER BY position")?;
            pl.songIds = stmt.query_map(params![id], |row| row.get(0))?.collect::<Result<Vec<_>, _>>()?;
            Ok(Some(pl))
        } else {
            Ok(None)
        }
    }

    pub fn get_all_playlists(&self) -> Result<Vec<Playlist>, OneMusicError> {
        let conn = self.conn.lock().unwrap();
        let mut stmt = conn.prepare("SELECT id, name, description, artwork_url, created_at, updated_at, is_system FROM playlists ORDER BY is_system DESC, name COLLATE NOCASE")?;
        let playlists = stmt.query_map([], |row| Ok(Playlist {
            id: row.get(0)?,
            name: row.get(1)?,
            description: row.get(2)?,
            artworkUrl: row.get(3)?,
            createdAt: row.get(4)?,
            updatedAt: row.get(5)?,
            isSystem: row.get::<_, i32>(6)? != 0,
            songIds: vec![],
        }))?.collect::<Result<Vec<_>, _>>()?;
        Ok(playlists)
    }

    pub fn add_song_to_playlist(&self, playlist_id: String, song_id: String, position: i32) -> Result<(), OneMusicError> {
        let conn = self.conn.lock().unwrap();
        let tx = conn.transaction()?;
        // Shift existing songs
        tx.execute("UPDATE playlist_songs SET position = position + 1 WHERE playlist_id = ?1 AND position >= ?2", params![playlist_id, position])?;
        tx.execute("INSERT INTO playlist_songs (playlist_id, song_id, position) VALUES (?1, ?2, ?3)", params![playlist_id, song_id, position])?;
        tx.execute("UPDATE playlists SET updated_at = strftime('%s', 'now') WHERE id = ?1", params![playlist_id])?;
        tx.commit()?;
        Ok(())
    }

    pub fn remove_song_from_playlist(&self, playlist_id: String, song_id: String) -> Result<(), OneMusicError> {
        let conn = self.conn.lock().unwrap();
        conn.execute("DELETE FROM playlist_songs WHERE playlist_id = ?1 AND song_id = ?2", params![playlist_id, song_id])?;
        conn.execute("UPDATE playlists SET updated_at = strftime('%s', 'now') WHERE id = ?1", params![playlist_id])?;
        Ok(())
    }

    // --- Favorites ---
    pub fn toggle_favorite(&self, song_id: String) -> Result<(), OneMusicError> {
        let conn = self.conn.lock().unwrap();
        let exists: bool = conn.query_row("SELECT 1 FROM favorites WHERE song_id = ?1", params![song_id], |_| Ok(true)).optional()?.is_some();
        if exists {
            conn.execute("DELETE FROM favorites WHERE song_id = ?1", params![song_id])?;
        } else {
            conn.execute("INSERT INTO favorites (song_id) VALUES (?1)", params![song_id])?;
        }
        Ok(())
    }

    pub fn is_favorite(&self, song_id: String) -> Result<bool, OneMusicError> {
        let conn = self.conn.lock().unwrap();
        let exists: bool = conn.query_row("SELECT 1 FROM favorites WHERE song_id = ?1", params![song_id], |_| Ok(true)).optional()?.is_some();
        Ok(exists)
    }

    // --- History ---
    pub fn add_history(&self, song: Song) -> Result<(), OneMusicError> {
        self.upsert_song(song.clone())?; // Ensure song exists
        let conn = self.conn.lock().unwrap();
        conn.execute("INSERT INTO history (song_id) VALUES (?1)", params![song.id])?;
        // Limit history size
        conn.execute("DELETE FROM history WHERE id NOT IN (SELECT id FROM history ORDER BY played_at DESC LIMIT 1000)", [])?;
        Ok(())
    }

    pub fn get_history(&self, limit: i32) -> Result<Vec<Song>, OneMusicError> {
        let conn = self.conn.lock().unwrap();
        let sql = "SELECT s.* FROM songs s JOIN history h ON s.id = h.song_id ORDER BY h.played_at DESC LIMIT ?1";
        let mut stmt = conn.prepare(sql)?;
        let songs = stmt.query_map(params![limit], |row| self.row_to_song(row))?.collect::<Result<Vec<_>, _>>()?;
        Ok(songs)
    }

    // --- Downloads ---
    pub fn upsert_download(&self, task: DownloadTask) -> Result<(), OneMusicError> {
        let conn = self.conn.lock().unwrap();
        conn.execute(
            r#"
            INSERT INTO downloads (id, song_id, url, destination_path, total_bytes, downloaded_bytes, status, error_message, quality, updated_at)
            VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8, ?9, strftime('%s', 'now'))
            ON CONFLICT(id) DO UPDATE SET
                song_id=excluded.song_id, url=excluded.url, destination_path=excluded.destination_path,
                total_bytes=excluded.total_bytes, downloaded_bytes=excluded.downloaded_bytes,
                status=excluded.status, error_message=excluded.error_message, quality=excluded.quality,
                updated_at=strftime('%s', 'now')
            "#,
            params![
                task.id, task.songId, task.url, task.destinationPath,
                task.totalBytes, task.downloadedBytes, task.status as i32,
                task.errorMessage, task.quality
            ],
        )?;
        Ok(())
    }

    pub fn get_download(&self, id: String) -> Result<Option<DownloadTask>, OneMusicError> {
        let conn = self.conn.lock().unwrap();
        let mut stmt = conn.prepare("SELECT * FROM downloads WHERE id = ?1")?;
        let task = stmt.query_row(params![id], |row| self.row_to_download(row)).optional()?;
        Ok(task)
    }

    pub fn get_all_downloads(&self) -> Result<Vec<DownloadTask>, OneMusicError> {
        let conn = self.conn.lock().unwrap();
        let mut stmt = conn.prepare("SELECT * FROM downloads ORDER BY created_at DESC")?;
        let tasks = stmt.query_map([], |row| self.row_to_download(row))?.collect::<Result<Vec<_>, _>>()?;
        Ok(tasks)
    }

    pub fn update_download_progress(&self, id: String, progress: f64, status: DownloadStatus) -> Result<(), OneMusicError> {
        let conn = self.conn.lock().unwrap();
        conn.execute(
            "UPDATE downloads SET downloaded_bytes = ?1, status = ?2, updated_at = strftime('%s', 'now') WHERE id = ?3",
            params![progress as i64, status as i32, id],
        )?;
        Ok(())
    }

    fn row_to_download(&self, row: &Row) -> Result<DownloadTask, rusqlite::Error> {
        Ok(DownloadTask {
            id: row.get(0)?,
            songId: row.get(1)?,
            url: row.get(2)?,
            destinationPath: row.get(3)?,
            totalBytes: row.get(4)?,
            downloadedBytes: row.get(5)?,
            status: match row.get::<_, i32>(6)? { 0 => DownloadStatus::Pending, 1 => DownloadStatus::Downloading, 2 => DownloadStatus::Paused, 3 => DownloadStatus::Completed, 4 => DownloadStatus::Failed, 5 => DownloadStatus::Cancelled, _ => DownloadStatus::Pending },
            errorMessage: row.get(7)?,
            quality: row.get(8)?,
            createdAt: row.get(9)?,
        })
    }

    // --- Lyrics ---
    pub fn upsert_lyrics(&self, lyrics: Lyrics) -> Result<(), OneMusicError> {
        let conn = self.conn.lock().unwrap();
        let lines_json = serde_json::to_string(&lyrics.lines)?;
        conn.execute(
            "INSERT INTO lyrics (song_id, lines, synced) VALUES (?1, ?2, ?3) ON CONFLICT(song_id) DO UPDATE SET lines=excluded.lines, synced=excluded.synced",
            params![lyrics.songId, lines_json, lyrics.synced as i32],
        )?;
        Ok(())
    }

    pub fn get_lyrics(&self, song_id: String) -> Result<Option<Lyrics>, OneMusicError> {
        let conn = self.conn.lock().unwrap();
        let mut stmt = conn.prepare("SELECT song_id, lines, synced FROM lyrics WHERE song_id = ?1")?;
        let lyrics = stmt.query_row(params![song_id], |row| {
            let lines_json: String = row.get(1)?;
            let lines: Vec<LyricLine> = serde_json::from_str(&lines_json).unwrap_or_default();
            Ok(Lyrics { songId: row.get(0)?, lines, synced: row.get::<_, i32>(2)? != 0 })
        }).optional()?;
        Ok(lyrics)
    }

    // --- Settings ---
    pub fn set_setting(&self, key: String, value: String) -> Result<(), OneMusicError> {
        let conn = self.conn.lock().unwrap();
        conn.execute("INSERT INTO settings (key, value) VALUES (?1, ?2) ON CONFLICT(key) DO UPDATE SET value=excluded.value", params![key, value])?;
        Ok(())
    }

    pub fn get_setting(&self, key: String) -> Result<Option<String>, OneMusicError> {
        let conn = self.conn.lock().unwrap();
        let val: Option<String> = conn.query_row("SELECT value FROM settings WHERE key = ?1", params![key], |row| row.get(0)).optional()?;
        Ok(val)
    }
}
