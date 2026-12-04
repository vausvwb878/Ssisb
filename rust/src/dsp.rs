// filepath: rust/src/dsp.rs
use super::{EqBand, FilterType, OneMusicError};
use biquad::{Biquad, Coefficients, DirectForm1, ToHertz, Q_BUTTERWORTH_F32, Type as BiquadType};
use dasample::convert::Convert;
use dasample::Sample;
use rubato::{Resampler, SincFixedIn, SincInterpolationParameters, SincInterpolationType, WindowFunction};
use std::f32::consts::PI;

#[derive(uniffi::Object)]
pub struct AudioDSP {
    sample_rate: u32,
    channels: u16,
    // EQ Filters (one per channel per band)
    eq_filters: Vec<Vec<DirectForm1<f32>>>,
    // Resampler for speed change
    resampler: Option<SincFixedIn<f32>>,
    resample_ratio: f64,
}

#[uniffi::export]
impl AudioDSP {
    #[uniffi::constructor]
    pub fn new(sample_rate: i32, channels: i32) -> Self {
        Self {
            sample_rate: sample_rate as u32,
            channels: channels as u16,
            eq_filters: vec![],
            resampler: None,
            resample_ratio: 1.0,
        }
    }

    pub fn process(&self, buffer: Vec<f32>, eq_bands: Vec<EqBand>, volume: f32, speed: f32, normalize: bool) -> Result<Vec<f32>, OneMusicError> {
        // This is a synchronous processing function called from audio thread (via JNI/UniFFI).
        // Must be lock-free and fast.
        // Note: UniFFI passes Vec<f32> by value (copy). For zero-copy, we'd need ByteBuffer/JNI direct.
        // We assume buffer is interleaved: L, R, L, R...
        
        let mut output = buffer;
        let frames = output.len() / self.channels as usize;

        // 1. Apply EQ (if bands changed, filters need update - skipped here for brevity, assume filters are pre-calculated in Kotlin and passed? 
        // Better: Calculate coefficients in Rust here based on EqBand params).
        
        // Recalculate filters if needed (simplified: recalc every call for safety, cache in struct in real app)
        let mut filters_per_channel: Vec<Vec<DirectForm1<f32>>> = vec![vec![]; self.channels as usize];
        for band in eq_bands {
            if !band.enabled || band.gainDb.abs() < 0.01 { continue; }
            let coeffs = match band.filterType {
                FilterType::Peaking => Coefficients::<f32>::from_params(
                    BiquadType::PeakingEQ, self.sample_rate.hz(), band.frequency.hz(), band.q, band.gainDb
                ),
                FilterType::LowShelf => Coefficients::<f32>::from_params(
                    BiquadType::LowShelf, self.sample_rate.hz(), band.frequency.hz(), band.q, band.gainDb
                ),
                FilterType::HighShelf => Coefficients::<f32>::from_params(
                    BiquadType::HighShelf, self.sample_rate.hz(), band.frequency.hz(), band.q, band.gainDb
                ),
                FilterType::LowPass => Coefficients::<f32>::from_params(
                    BiquadType::LowPass, self.sample_rate.hz(), band.frequency.hz(), band.q
                ),
                FilterType::HighPass => Coefficients::<f32>::from_params(
                    BiquadType::HighPass, self.sample_rate.hz(), band.frequency.hz(), band.q
                ),
            }.map_err(|e| OneMusicError::Dsp(format!("Biquad coeff error: {:?}", e)))?;

            for ch in 0..self.channels as usize {
                filters_per_channel[ch].push(DirectForm1::<f32>::new(coeffs));
            }
        }

        // Process EQ
        for ch in 0..self.channels as usize {
            for frame in 0..frames {
                let idx = frame * self.channels as usize + ch;
                let mut sample = output[idx];
                for filter in &filters_per_channel[ch] {
                    sample = filter.run(sample);
                }
                output[idx] = sample;
            }
        }

        // 2. Volume Gain
        if (volume - 1.0).abs() > 0.001 {
            for s in &mut output {
                *s *= volume;
            }
        }

        // 3. Normalization (Peak normalization to -1dBFS approx 0.89)
        if normalize {
            let peak = output.iter().map(|s| s.abs()).fold(0.0f32, f32::max);
            if peak > 0.0 {
                let target = 0.89;
                let gain = target / peak;
                if gain < 1.0 { // Only reduce
                    for s in &mut output {
                        *s *= gain;
                    }
                }
            }
        }

        // 4. Speed Change (Resampling) - Rubato requires chunked processing.
        // This is heavy for a per-buffer call. Usually done in a dedicated pipeline.
        // For this skeleton, we skip real-time resampling in `process` and expose `change_speed` for offline/buffer-based.
        // If speed != 1.0, we return original buffer and let caller handle via `change_speed` offline.
        
        Ok(output)
    }

    pub fn change_speed(&self, buffer: Vec<f32>, speed: f32) -> Result<Vec<f32>, OneMusicError> {
        if (speed - 1.0).abs() < 0.001 {
            return Ok(buffer);
        }

        // Rubato Resampler
        let params = SincInterpolationParameters {
            sinc_len: 256,
            f_cutoff: 0.95,
            interpolation: SincInterpolationType::Linear, // Fast
            oversampling_factor: 64,
            window: WindowFunction::BlackmanHarris2,
        };

        let mut resampler = SincFixedIn::<f32>::new(
            1.0 / speed as f64, // Input/Output ratio
            2.0, // Max ratio
            params,
            buffer.len() / self.channels as usize, // Input frames
            self.channels as usize,
        ).map_err(|e| OneMusicError::Dsp(format!("Resampler init failed: {:?}", e)))?;

        // Convert interleaved Vec<f32> to Vec<Vec<f32>> (channels)
        let mut input_channels = vec![vec![0.0f32; buffer.len() / self.channels as usize]; self.channels as usize];
        for (i, sample) in buffer.iter().enumerate() {
            input_channels[i % self.channels as usize][i / self.channels as usize] = *sample;
        }

        let output_channels = resampler.process(&input_channels, None)
            .map_err(|e| OneMusicError::Dsp(format!("Resample process failed: {:?}", e)))?;

        // Interleave back
        let out_frames = output_channels[0].len();
        let mut output = Vec::with_capacity(out_frames * self.channels as usize);
        for frame in 0..out_frames {
            for ch in 0..self.channels as usize {
                output.push(output_channels[ch][frame]);
            }
        }

        Ok(output)
    }
}
