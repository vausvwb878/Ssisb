// filepath: rust/src/error.rs
use thiserror::Error;

#[derive(Error, Debug, uniffi::Error)]
pub enum OneMusicError {
    #[error("Database error: {0}")]
    Database(#[from] rusqlite::Error),
    #[error("IO error: {0}")]
    Io(#[from] std::io::Error),
    #[error("Network error: {0}")]
    Network(#[from] reqwest::Error),
    #[error("Serialization error: {0}")]
    Serialization(#[from] serde_json::Error),
    #[error("Parse error: {0}")]
    Parse(String),
    #[error("Download error: {0}")]
    Download(String),
    #[error("DSP error: {0}")]
    Dsp(String),
    #[error("Not found: {0}")]
    NotFound(String),
    #[error("Invalid argument: {0}")]
    InvalidArgument(String),
}

impl From<OneMusicError> for uniffi::UnexpectedUniFFICallbackError {
    fn from(e: OneMusicError) -> Self {
        uniffi::UnexpectedUniFFICallbackError::new(e.to_string())
    }
}
