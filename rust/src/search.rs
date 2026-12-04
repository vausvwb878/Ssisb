// filepath: rust/src/search.rs
use super::{Database, Song, OneMusicError};
use strsim::jaro_winkler;
use std::sync::Arc;

#[derive(uniffi::Object)]
pub struct SearchEngine {
    db: Arc<Database>,
}

#[uniffi::export]
impl SearchEngine {
    #[uniffi::constructor]
    pub fn new(db: Arc<Database>) -> Self {
        Self { db }
    }

    pub fn fuzzy_search(&self, query: String, limit: i32) -> Result<Vec<Song>, OneMusicError> {
        // 1. Fast FTS5 Prefix Search
        let mut results = self.db.search_songs(query.clone(), limit * 3)?; // Get more candidates

        if results.is_empty() {
            // 2. Fallback: Load all (cached in memory ideally, but here we query) and score with Jaro-Winkler
            // Note: In production, keep an in-memory index. For now, query all.
            let all_songs = self.db.get_all_songs()?;
            let q_lower = query.to_lowercase();
            
            results = all_songs.into_iter()
                .filter_map(|song| {
                    let title_score = jaro_winkler(&song.title.to_lowercase(), &q_lower);
                    let artist_score = jaro_winkler(&song.artist.to_lowercase(), &q_lower);
                    let album_score = jaro_winkler(&song.album.to_lowercase(), &q_lower);
                    let max_score = title_score.max(artist_score).max(album_score);
                    
                    if max_score > 0.65 { // Threshold
                        Some((song, max_score))
                    } else {
                        None
                    }
                })
                .collect::<Vec<_>>();
            
            // Sort by score descending
            results.sort_by(|a, b| b.1.partial_cmp(&a.1).unwrap());
            results.truncate(limit as usize);
            return Ok(results.into_iter().map(|(s, _)| s).collect());
        }

        // If FTS returned results, they are already ranked by BM25 (rank).
        // We can optionally re-rank with Jaro-Winkler for better "fuzzy" feel.
        if results.len() > limit as usize {
            let q_lower = query.to_lowercase();
            results.sort_by(|a, b| {
                let score_a = jaro_winkler(&a.title.to_lowercase(), &q_lower).max(jaro_winkler(&a.artist.to_lowercase(), &q_lower));
                let score_b = jaro_winkler(&b.title.to_lowercase(), &q_lower).max(jaro_winkler(&b.artist.to_lowercase(), &q_lower));
                score_b.partial_cmp(&score_a).unwrap()
            });
            results.truncate(limit as usize);
        }

        Ok(results)
    }
}
