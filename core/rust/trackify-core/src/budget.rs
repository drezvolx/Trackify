//! `AdaptiveBudget`. Pure. `PerformanceTier` from domain.
use serde::{Deserialize, Serialize};

#[derive(Clone, Copy, Debug, PartialEq, Eq, Serialize, Deserialize)]
pub enum PerformanceTier { Low, Balanced, High }

#[derive(Clone, Copy, Debug, PartialEq, Eq, Serialize, Deserialize)]
pub enum FrameGrade { Smooth, Stable, Janky, Severe }

#[derive(Clone, Copy, Debug, PartialEq, Serialize, Deserialize)]
pub struct AdaptiveBudget {
    pub tier: PerformanceTier,
    pub grade: FrameGrade,
    pub preview_quota: i32,
    pub query_warn_ms: i64,
    pub frame_sample_every: i32,
    pub defer_decode_while_scrolling: bool,
}

impl AdaptiveBudget {
    pub const INITIAL: AdaptiveBudget = AdaptiveBudget {
        tier: PerformanceTier::Balanced,
        grade: FrameGrade::Smooth,
        preview_quota: 3,
        query_warn_ms: 20,
        frame_sample_every: 2,
        defer_decode_while_scrolling: false,
    };
}

/// `sampleSize`/`inSampleSize`. Power of two downsampling. Android bitmap itself stays Kotlin.
pub fn sample_size(src_width: i32, src_height: i32, req_width: i32, req_height: i32) -> i32 {
    let mut in_sample_size = 1;
    if src_width > req_width || src_height > req_height {
        let half_width = src_width / 2;
        let half_height = src_height / 2;
        while half_width / in_sample_size >= req_width && half_height / in_sample_size >= req_height { in_sample_size *= 2; }
    }
    in_sample_size
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn downsamples_power_of_two() {
        assert_eq!(sample_size(2048, 2048, 512, 512), 4);
        assert_eq!(sample_size(512, 512, 512, 512), 1);
    }
}
