//! `FrameHealthTracker` pure core. No Choreographer. `FrameGrade` + histeresis.
use crate::budget::FrameGrade;

pub fn grade_for_duration_ms(frame_ms: f64) -> FrameGrade {
    match frame_ms {
        x if x <= 16.7 => FrameGrade::Smooth,
        x if x <= 33.4 => FrameGrade::Stable,
        x if x <= 50.0 => FrameGrade::Janky,
        _ => FrameGrade::Severe,
    }
}

/// `confirmations` reads before grade change.
pub fn stable_grade(current: FrameGrade, proposed: FrameGrade, confirmations: u32, count: u32) -> FrameGrade {
    if count >= confirmations { proposed } else { current }
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn grades() {
        assert_eq!(grade_for_duration_ms(8.0), FrameGrade::Smooth);
        assert_eq!(grade_for_duration_ms(40.0), FrameGrade::Janky);
        assert_eq!(grade_for_duration_ms(100.0), FrameGrade::Severe);
    }
}
