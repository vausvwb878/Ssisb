// filepath: rust/src/lyrics.rs
use super::{Lyrics, LyricLine, OneMusicError};
use lrc2000::LrcParser;
use std::collections::BTreeMap;

#[derive(uniffi::Object)]
pub struct LyricsParser;

#[uniffi::export]
impl LyricsParser {
    #[uniffi::constructor]
    pub fn new() -> Self {
        Self
    }

    pub fn parse_lrc(&self, content: String) -> Result<Lyrics, OneMusicError> {
        let parser = LrcParser::new();
        let lrc = parser.parse(&content).map_err(|e| OneMusicError::Parse(e.to_string()))?;
        
        let mut lines = Vec::new();
        for (time, text) in lrc.lines {
            lines.push(LyricLine {
                timeMs: (time.as_millis() as i64),
                text,
                translation: None, // LRC usually doesn't have translation in standard format
            });
        }
        lines.sort_by_key(|l| l.timeMs);

        Ok(Lyrics {
            songId: "".to_string(), // Set by caller
            lines,
            synced: true,
        })
    }

    pub fn parse_txt(&self, content: String) -> Result<Lyrics, OneMusicError> {
        // Simple plain text: one line per timestamp? Or just unsynced lines.
        // Assume unsynced for now.
        let lines: Vec<LyricLine> = content.lines()
            .enumerate()
            .map(|(i, l)| LyricLine { timeMs: (i as i64) * 3000, text: l.trim().to_string(), translation: None })
            .filter(|l| !l.text.is_empty())
            .collect();

        Ok(Lyrics {
            songId: "".to_string(),
            lines,
            synced: false,
        })
    }

    pub fn get_current_line(&self, lyrics: Lyrics, position_ms: i64) -> Result<Option<LyricLine>, OneMusicError> {
        if lyrics.lines.is_empty() {
            return Ok(None);
        }

        // Binary search for the last line with time <= position
        let mut low = 0;
        let mut high = lyrics.lines.len();
        
        while low < high {
            let mid = (low + high) / 2;
            if lyrics.lines[mid].timeMs <= position_ms {
                low = mid + 1;
            } else {
                high = mid;
            }
        }

        // low is the index of the first line > position. So current is low - 1.
        if low == 0 {
            // Before first line
            Ok(None)
        } else {
            Ok(Some(lyrics.lines[low - 1].clone()))
        }
    }
}
