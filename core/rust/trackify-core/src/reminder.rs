//! `ReminderTime`. Pure validation/clamp. `scheduling` is Android outside Rust.
use serde::{Deserialize, Serialize};

#[derive(Clone, Copy, Debug, PartialEq, Eq, Serialize, Deserialize)]
pub struct ReminderTime { pub hour: u32, pub minute: u32 }

impl Default for ReminderTime { fn default() -> Self { Self { hour: 20, minute: 0 } } }

impl ReminderTime {
    pub fn clamped(hour: i64, minute: i64) -> Self {
        Self { hour: hour.clamp(0, 23) as u32, minute: minute.clamp(0, 59) as u32 }
    }
    pub fn label(&self) -> String { format!("{:02}:{:02}", self.hour, self.minute) }
}

pub const DEFAULT_REMINDER: ReminderTime = ReminderTime { hour: 20, minute: 0 };

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn clamps_and_labels() {
        assert_eq!(ReminderTime::clamped(99, -5).label(), "23:00");
        assert_eq!(ReminderTime::clamped(7, 8).label(), "07:08");
    }
}
