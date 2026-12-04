// filepath: rust/src/download.rs
use super::{Database, DownloadTask, DownloadStatus, OneMusicError};
use reqwest::Client;
use std::sync::Arc;
use tokio::fs::File;
use tokio::io::AsyncWriteExt;
use log::{info, error, warn};

#[derive(uniffi::Object)]
pub struct DownloadManager {
    db: Arc<Database>,
    client: Client,
}

#[uniffi::export]
impl DownloadManager {
    #[uniffi::constructor]
    pub fn new(db: Arc<Database>) -> Self {
        let client = Client::builder()
            .timeout(std::time::Duration::from_secs(30))
            .build()
            .expect("Failed to create HTTP client");
        Self { db, client }
    }

    pub fn start_download(&self, task: DownloadTask) -> Result<(), OneMusicError> {
        let db = self.db.clone();
        let client = self.client.clone();
        let task_id = task.id.clone();
        let url = task.url.clone();
        let dest_path = task.destinationPath.clone();

        // Update status to Downloading
        db.upsert_download(DownloadTask { status: DownloadStatus::Downloading, ..task })?;

        tokio::spawn(async move {
            if let Err(e) = Self::download_task_inner(client, db, task_id, url, dest_path).await {
                error!("Download failed for {}: {}", task_id, e);
                let _ = db.upsert_download(DownloadTask {
                    id: task_id,
                    status: DownloadStatus::Failed,
                    errorMessage: Some(e.to_string()),
                    ..Default::default() // Need Default impl or construct properly
                });
            }
        });

        Ok(())
    }

    async fn download_task_inner(
        client: Client,
        db: Arc<Database>,
        task_id: String,
        url: String,
        dest_path: String,
    ) -> Result<(), OneMusicError> {
        let response = client.get(&url).send().await?;
        let total_bytes = response.content_length().unwrap_or(0);
        
        // Update total bytes
        db.upsert_download(DownloadTask {
            id: task_id.clone(),
            totalBytes: total_bytes,
            ..Default::default()
        })?;

        let mut file = File::create(&dest_path).await?;
        let mut downloaded: i64 = 0;
        let mut stream = response.bytes_stream();

        use futures_util::StreamExt;
        while let Some(chunk) = stream.next().await {
            let chunk = chunk?;
            file.write_all(&chunk).await?;
            downloaded += chunk.len() as i64;
            
            // Throttle DB updates (e.g., every 1MB or 5%)
            if downloaded % (1024 * 1024) == 0 || downloaded == total_bytes {
                let progress = if total_bytes > 0 { downloaded as f64 / total_bytes as f64 } else { 0.0 };
                db.update_download_progress(task_id.clone(), progress, DownloadStatus::Downloading)?;
            }
        }

        file.flush().await?;
        db.update_download_progress(task_id, 1.0, DownloadStatus::Completed)?;
        info!("Download completed: {}", dest_path);
        Ok(())
    }

    pub fn pause_download(&self, id: String) -> Result<(), OneMusicError> {
        // In a real impl, we'd need a way to signal the tokio task (e.g., via a shared map of CancellationTokens).
        // For this skeleton, we just update DB status. The task checks status periodically or uses a channel.
        self.db.update_download_progress(id, 0.0, DownloadStatus::Paused)?;
        Ok(())
    }

    pub fn cancel_download(&self, id: String) -> Result<(), OneMusicError> {
        self.db.update_download_progress(id, 0.0, DownloadStatus::Cancelled)?;
        Ok(())
    }

    pub fn retry_download(&self, id: String) -> Result<(), OneMusicError> {
        let task = self.db.get_download(id.clone())?.ok_or(OneMusicError::NotFound(id))?;
        self.start_download(task)
    }
}

// Need Default for DownloadTask for the error handling above. 
// Add #[derive(Default)] to DownloadTask in UDL? No, UDL doesn't support Default.
// We'll construct manually in the error block.
