use serde::{Deserialize, Serialize};
use serde_json::{json, Value};

#[derive(Clone, Debug, Default, Serialize, Deserialize)]
pub struct BackupSettings {
    pub default_rate: f64,
    pub default_bonus: f64,
    pub target_amount: f64,
    pub daily_reminder_enabled: bool,
    pub wage_mode: String,
    pub flat_daily_amount: f64,
    pub wage_period: String,
    pub payday_date: i64,
    pub reminder_hour: i64,
    pub reminder_minute: i64,
}

#[derive(Clone, Debug, Default, Serialize, Deserialize)]
pub struct BackupLog {
    pub date: String,
    pub is_working_day: bool,
    pub packages_carried: i64,
    pub packages_delivered: i64,
    pub rate_per_package: f64,
    pub bonus: f64,
    pub expense: f64,
    pub notes: String,
}

#[derive(Clone, Debug, Default, Serialize, Deserialize)]
pub struct BackupLocation {
    pub id: i64,
    pub customer_name: String,
    pub landmark_note: String,
    pub latitude: f64,
    pub longitude: f64,
    pub photo_path: String,
}

#[derive(Clone, Debug, Default, Serialize, Deserialize)]
pub struct BackupNote {
    pub id: i64,
    pub title: String,
    pub content: String,
    pub is_pinned: bool,
    pub updated_at: String,
    pub linked_location_id: Option<i64>,
    pub is_resolved: bool,
    pub photos: Vec<String>,
}

#[derive(Clone, Debug, Default, Serialize, Deserialize)]
pub struct BackupPayload {
    pub logs: Vec<BackupLog>,
    pub locations: Vec<BackupLocation>,
    pub notes: Vec<BackupNote>,
    pub settings: BackupSettings,
}

pub fn encode_backup(today: &str, payload: &BackupPayload) -> String {
    let settings = json!({
        "defaultRate": payload.settings.default_rate,
        "defaultBonus": payload.settings.default_bonus,
        "targetAmount": payload.settings.target_amount,
        "dailyReminderEnabled": payload.settings.daily_reminder_enabled,
        "wageMode": payload.settings.wage_mode,
        "flatDailyAmount": payload.settings.flat_daily_amount,
        "wagePeriod": payload.settings.wage_period,
        "paydayDate": payload.settings.payday_date,
        "reminderHour": payload.settings.reminder_hour,
        "reminderMinute": payload.settings.reminder_minute,
    });
    let logs: Vec<Value> = payload.logs.iter().map(|l| json!({
        "date": l.date,
        "isWorkingDay": l.is_working_day,
        "packagesCarried": l.packages_carried,
        "packagesDelivered": l.packages_delivered,
        "ratePerPackage": l.rate_per_package,
        "bonus": l.bonus,
        "expense": l.expense,
        "notes": l.notes,
    })).collect();
    let locations: Vec<Value> = payload.locations.iter().map(|l| json!({
        "id": l.id,
        "customerName": l.customer_name,
        "landmarkNote": l.landmark_note,
        "latitude": l.latitude,
        "longitude": l.longitude,
        "photoPath": l.photo_path,
    })).collect();
    let notes: Vec<Value> = payload.notes.iter().map(|n| json!({
        "id": n.id,
        "title": n.title,
        "content": n.content,
        "isPinned": n.is_pinned,
        "updatedAt": n.updated_at,
        "linkedLocationId": n.linked_location_id,
        "isResolved": n.is_resolved,
        "photos": n.photos,
    })).collect();
    let root = json!({
        "app": "Trackify",
        "schema": 8,
        "exportedAt": today,
        "settings": settings,
        "daily_logs": logs,
        "saved_locations": locations,
        "courier_notes": notes,
    });
    serde_json::to_string_pretty(&root).unwrap_or_else(|_| "{}".to_string())
}

pub fn decode_backup(raw: &str, fallback_date: &str) -> Result<BackupPayload, String> {
    let root: Value = serde_json::from_str(raw).map_err(|e| e.to_string())?;
    if root.get("app").and_then(|v| v.as_str()) != Some("Trackify") {
        return Err("Header file mismatch (not a Trackify backup)".to_string());
    }
    let logs = root.get("daily_logs").and_then(|v| v.as_array()).cloned().unwrap_or_default()
        .into_iter().map(|o| {
            let date = o.get("date").and_then(|v| v.as_str()).unwrap_or("").trim().to_string();
            if date.is_empty() { return Err("A summary entry has an empty date".to_string()); }
            let is_working_day = o.get("isWorkingDay").and_then(|v| v.as_bool()).unwrap_or(true);
            let packages_carried = o.get("packagesCarried").and_then(|v| v.as_i64()).unwrap_or(0).max(0);
            let packages_delivered = o.get("packagesDelivered").and_then(|v| v.as_i64()).unwrap_or(0).max(0);
            let mut log = BackupLog {
                date,
                is_working_day,
                packages_carried,
                packages_delivered,
                rate_per_package: o.get("ratePerPackage").and_then(|v| v.as_f64()).unwrap_or(2500.0).max(0.0),
                bonus: o.get("bonus").and_then(|v| v.as_f64()).unwrap_or(0.0).max(0.0),
                expense: o.get("expense").and_then(|v| v.as_f64()).unwrap_or(0.0).max(0.0),
                notes: o.get("notes").and_then(|v| v.as_str()).unwrap_or("").to_string(),
            };
            // sanitize
            if !log.is_working_day { log.packages_carried = 0; log.packages_delivered = 0; log.expense = 0.0; }
            if log.packages_delivered > log.packages_carried { log.packages_delivered = log.packages_carried; }
            Ok(log)
        }).collect::<Result<Vec<_>, String>>()?;

    let locations = root.get("saved_locations").and_then(|v| v.as_array()).cloned().unwrap_or_default()
        .into_iter().map(|o| {
            Ok(BackupLocation {
                id: o.get("id").and_then(|v| v.as_i64()).unwrap_or(0),
                customer_name: o.get("customerName").and_then(|v| v.as_str()).unwrap_or("").trim().to_string(),
                landmark_note: o.get("landmarkNote").and_then(|v| v.as_str()).unwrap_or("").trim().to_string(),
                latitude: o.get("latitude").and_then(|v| v.as_f64()).unwrap_or(0.0),
                longitude: o.get("longitude").and_then(|v| v.as_f64()).unwrap_or(0.0),
                photo_path: o.get("photoPath").and_then(|v| v.as_str()).unwrap_or("").to_string(),
            })
        }).collect::<Result<Vec<_>, String>>()?;

    let mut notes = Vec::new();
    for o in root.get("courier_notes").and_then(|v| v.as_array()).cloned().unwrap_or_default() {
        let mut photos = Vec::new();
        if let Some(arr) = o.get("photos").and_then(|v| v.as_array()) {
            for p in arr {
                if let Some(s) = p.as_str() {
                    let s = s.trim();
                    if !s.is_empty() && photos.len() < 5 { photos.push(s.to_string()); }
                }
            }
        }
        notes.push(BackupNote {
            id: o.get("id").and_then(|v| v.as_i64()).unwrap_or(0),
            title: o.get("title").and_then(|v| v.as_str()).unwrap_or("").trim().to_string(),
            content: o.get("content").and_then(|v| v.as_str()).unwrap_or("").trim().to_string(),
            is_pinned: o.get("isPinned").and_then(|v| v.as_bool()).unwrap_or(false),
            updated_at: o.get("updatedAt").and_then(|v| v.as_str()).unwrap_or(fallback_date).to_string(),
            linked_location_id: match o.get("linkedLocationId") { Some(Value::Null) | None => None, Some(v) => v.as_i64() },
            is_resolved: o.get("isResolved").and_then(|v| v.as_bool()).unwrap_or(false),
            photos,
        });
    }

    let settings_obj = root.get("settings").and_then(|v| v.as_object());
    let settings = if let Some(s) = settings_obj {
        BackupSettings {
            default_rate: s.get("defaultRate").and_then(|v| v.as_f64()).unwrap_or(2500.0).max(0.0),
            default_bonus: s.get("defaultBonus").and_then(|v| v.as_f64()).unwrap_or(0.0).max(0.0),
            target_amount: s.get("targetAmount").and_then(|v| v.as_f64()).unwrap_or(3_600_000.0).max(0.0),
            daily_reminder_enabled: s.get("dailyReminderEnabled").and_then(|v| v.as_bool()).unwrap_or(true),
            wage_mode: s.get("wageMode").and_then(|v| v.as_str()).unwrap_or("PER_PACKAGE").to_string(),
            flat_daily_amount: s.get("flatDailyAmount").and_then(|v| v.as_f64()).unwrap_or(2_500.0).max(0.0),
            wage_period: s.get("wagePeriod").and_then(|v| v.as_str()).unwrap_or("MONTHLY").to_string(),
            payday_date: s.get("paydayDate").and_then(|v| v.as_i64()).unwrap_or(25).clamp(1,31),
            reminder_hour: s.get("reminderHour").and_then(|v| v.as_i64()).unwrap_or(20).clamp(0,23),
            reminder_minute: s.get("reminderMinute").and_then(|v| v.as_i64()).unwrap_or(0).clamp(0,59),
        }
    } else {
        BackupSettings {
            default_rate: 2500.0, default_bonus: 0.0, target_amount: 3_600_000.0, daily_reminder_enabled: true,
            wage_mode: "PER_PACKAGE".into(), flat_daily_amount: 2_500.0, wage_period: "MONTHLY".into(),
            payday_date: 25, reminder_hour: 20, reminder_minute: 0,
        }
    };

    Ok(BackupPayload { logs, locations, notes, settings })
}
