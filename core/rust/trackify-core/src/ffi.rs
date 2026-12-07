use serde_json::{json, Value};

use crate::{backup, currency, frame, location, query_guard, release, reminder, wage};

pub fn dispatch(request: &str) -> String {
    let v: Value = match serde_json::from_str(request) {
        Ok(v) => v,
        Err(e) => return json!({"ok": false, "error": format!("bad json: {e}")}).to_string(),
    };
    let func = v.get("fn").and_then(|x| x.as_str()).unwrap_or("");
    let args = v.get("args").cloned().unwrap_or_else(|| json!({}));
    let result = match func {
        "format_idr" => {
            let amount = args.get("amount").and_then(|x| x.as_f64()).unwrap_or(0.0);
            json!(currency::format_idr(amount))
        }
        "to_rupiah" => {
            let amount = args.get("amount").and_then(|x| x.as_f64()).unwrap_or(0.0);
            json!(currency::to_rupiah(amount))
        }
        "format_compact_k" => {
            let amount = args.get("amount").and_then(|x| x.as_f64()).unwrap_or(0.0);
            json!(currency::format_compact_k(amount))
        }
        "net_income_of" => {
            let log: wage::DailyLog = serde_json::from_value(args.get("log").cloned().unwrap_or(json!({}))).unwrap_or_default();
            let mode = parse_wage_mode(args.get("mode").and_then(|x| x.as_str()).unwrap_or("PER_PACKAGE"));
            let flat = args.get("flatDailyAmount").and_then(|x| x.as_f64()).unwrap_or(0.0);
            json!(wage::net_income_of(&log, mode, flat))
        }
        "gross_income_of" => {
            let log: wage::DailyLog = serde_json::from_value(args.get("log").cloned().unwrap_or(json!({}))).unwrap_or_default();
            let mode = parse_wage_mode(args.get("mode").and_then(|x| x.as_str()).unwrap_or("PER_PACKAGE"));
            let flat = args.get("flatDailyAmount").and_then(|x| x.as_f64()).unwrap_or(0.0);
            json!(wage::gross_income_of(&log, mode, flat))
        }
        "target_for_period" => {
            let monthly = args.get("monthlyTarget").and_then(|x| x.as_f64()).unwrap_or(0.0);
            let period = parse_wage_period(args.get("period").and_then(|x| x.as_str()).unwrap_or("MONTHLY"));
            json!(wage::target_for_period(monthly, period))
        }
        "to_wage_summary" => {
            let logs: Vec<wage::DailyLog> = serde_json::from_value(args.get("logs").cloned().unwrap_or(json!([]))).unwrap_or_default();
            let mode = parse_wage_mode(args.get("mode").and_then(|x| x.as_str()).unwrap_or("PER_PACKAGE"));
            let flat = args.get("flatDailyAmount").and_then(|x| x.as_f64()).unwrap_or(0.0);
            serde_json::to_value(wage::to_wage_summary(&logs, mode, flat)).unwrap_or(json!(null))
        }
        "income_for_period" => {
            let logs: Vec<wage::DailyLog> = serde_json::from_value(args.get("logs").cloned().unwrap_or(json!([]))).unwrap_or_default();
            let today = args.get("today").and_then(|x| x.as_str()).unwrap_or("1970-01-01");
            let (y,m,d) = parse_ymd(today);
            let mode = parse_wage_mode(args.get("mode").and_then(|x| x.as_str()).unwrap_or("PER_PACKAGE"));
            let flat = args.get("flatDailyAmount").and_then(|x| x.as_f64()).unwrap_or(0.0);
            let period = parse_wage_period(args.get("period").and_then(|x| x.as_str()).unwrap_or("MONTHLY"));
            json!(wage::income_for_period(&logs, (y,m,d), mode, flat, period))
        }
        "sanitize_log" => {
            let log: wage::DailyLog = serde_json::from_value(args.get("log").cloned().unwrap_or(json!({}))).unwrap_or_default();
            serde_json::to_value(log.sanitized()).unwrap_or(json!(null))
        }
        "to_csv_report" => {
            let logs: Vec<wage::DailyLog> = serde_json::from_value(args.get("logs").cloned().unwrap_or(json!([]))).unwrap_or_default();
            json!(wage::to_csv_report(&logs))
        }
        "release_is_newer" => {
            let latest = args.get("latest").and_then(|x| x.as_str()).unwrap_or("");
            let installed = args.get("installed").and_then(|x| x.as_str()).unwrap_or("");
            json!(release::is_newer(latest, installed))
        }
        "reminder_clamped" => {
            let hour = args.get("hour").and_then(|x| x.as_i64()).unwrap_or(20);
            let minute = args.get("minute").and_then(|x| x.as_i64()).unwrap_or(0);
            serde_json::to_value(reminder::ReminderTime::clamped(hour, minute)).unwrap_or(json!(null))
        }
        "distance_meters" => {
            let a_lat = args.get("fromLat").and_then(|x| x.as_f64()).unwrap_or(0.0);
            let a_lng = args.get("fromLng").and_then(|x| x.as_f64()).unwrap_or(0.0);
            let b_lat = args.get("toLat").and_then(|x| x.as_f64()).unwrap_or(0.0);
            let b_lng = args.get("toLng").and_then(|x| x.as_f64()).unwrap_or(0.0);
            json!(location::distance_meters(a_lat, a_lng, b_lat, b_lng))
        }
        "parse_map_url" => {
            let input = args.get("input").and_then(|x| x.as_str()).unwrap_or("");
            let parsed = location::parse_map_url(input);
            serde_json::to_value(parsed).unwrap_or(json!(null))
        }
        "frame_grade_for_duration_ms" => {
            let ms = args.get("frameMs").and_then(|x| x.as_f64()).unwrap_or(0.0);
            json!(format!("{:?}", frame::grade_for_duration_ms(ms)).to_uppercase())
        }
        "query_signature" => {
            let sql = args.get("sql").and_then(|x| x.as_str()).unwrap_or("");
            json!(query_guard::signature_of(sql))
        }
        "query_shape_suggestion" => {
            let sql = args.get("sql").and_then(|x| x.as_str()).unwrap_or("");
            let v = query_guard::evaluate_shape(sql);
            serde_json::to_value(v).unwrap_or(json!(null))
        }
        "levenshtein_similarity" => {
            let a = args.get("a").and_then(|x| x.as_str()).unwrap_or("");
            let b = args.get("b").and_then(|x| x.as_str()).unwrap_or("");
            json!(location::levenshtein_similarity(a, b))
        }
        "format_distance" => {
            let meters = args.get("meters").and_then(|x| x.as_f64()).unwrap_or(0.0);
            if meters < 1000.0 {
                json!(format!("{} m", meters.round() as i64))
            } else {
                json!(format!("{:.1} km", meters / 1000.0))
            }
        }
        "is_geofence_arrived" => {
            let lat1 = args.get("fromLat").and_then(|x| x.as_f64()).unwrap_or(0.0);
            let lon1 = args.get("fromLng").and_then(|x| x.as_f64()).unwrap_or(0.0);
            let lat2 = args.get("toLat").and_then(|x| x.as_f64()).unwrap_or(0.0);
            let lon2 = args.get("toLng").and_then(|x| x.as_f64()).unwrap_or(0.0);
            let radius = args.get("radiusMeters").and_then(|x| x.as_f64()).unwrap_or(50.0);
            json!(location::is_geofence_arrived(lat1, lon1, lat2, lon2, radius))
        }
        "location_share_text" => {
            let customer = args.get("customerName").and_then(|x| x.as_str()).unwrap_or("");
            let landmark = args.get("landmarkNote").and_then(|x| x.as_str()).unwrap_or("");
            let lat = args.get("latitude").and_then(|x| x.as_f64()).unwrap_or(0.0);
            let lon = args.get("longitude").and_then(|x| x.as_f64()).unwrap_or(0.0);
            let labels = location::LocationShareLabels {
                recipient: args.get("recipient").and_then(|x| x.as_str()).unwrap_or("Recipient").to_string(),
                detail: args.get("detail").and_then(|x| x.as_str()).unwrap_or("Detail/Landmark").to_string(),
                maps: args.get("maps").and_then(|x| x.as_str()).unwrap_or("Maps").to_string(),
                footer: args.get("footer").and_then(|x| x.as_str()).unwrap_or("by Trackify.").to_string(),
            };
            json!(location::location_share_text(customer, landmark, lat, lon, &labels))
        }
        "note_parse" => {
            let content = args.get("content").and_then(|x| x.as_str()).unwrap_or("");
            let blocks = crate::note::parse(content);
            let out: Vec<Value> = blocks.into_iter().map(|b| json!({
                "type": match b.kind { crate::note::NoteType::Heading => "HEADING", crate::note::NoteType::Bullet => "BULLET", crate::note::NoteType::Task => "TASK", crate::note::NoteType::Paragraph => "PARAGRAPH" },
                "text": b.text,
                "lineIndex": b.order,
                "checked": b.checked
            })).collect();
            json!(out)
        }
        "note_serialize" => {
            let blocks = args.get("blocks").and_then(|v| v.as_array()).cloned().unwrap_or_default();
            let mapped: Vec<crate::note::NoteBlock> = blocks.into_iter().enumerate().map(|(i,o)| {
                let kind = match o.get("type").and_then(|v| v.as_str()).unwrap_or("PARAGRAPH") {
                    "HEADING" => crate::note::NoteType::Heading,
                    "BULLET" => crate::note::NoteType::Bullet,
                    "TASK" => crate::note::NoteType::Task,
                    _ => crate::note::NoteType::Paragraph,
                };
                crate::note::NoteBlock {
                    kind,
                    text: o.get("text").and_then(|v| v.as_str()).unwrap_or("").to_string(),
                    checked: o.get("checked").and_then(|v| v.as_bool()).unwrap_or(false),
                    order: o.get("lineIndex").and_then(|v| v.as_i64()).unwrap_or(i as i64) as i32,
                }
            }).collect();
            json!(crate::note::serialize(&mapped))
        }
        "period_breakdown" => {
            let logs: Vec<wage::DailyLog> = serde_json::from_value(args.get("logs").cloned().unwrap_or(json!([]))).unwrap_or_default();
            let work_days = args.get("workDays").and_then(|x| x.as_i64()).unwrap_or(0);
            serde_json::to_value(wage::compute_period_breakdown(&logs, work_days)).unwrap_or(json!(null))
        }
        "build_monthly_chart" => {
            let year = args.get("year").and_then(|x| x.as_i64()).unwrap_or(1970) as i32;
            let month = args.get("month").and_then(|x| x.as_i64()).unwrap_or(1) as u32;
            let logs: Vec<wage::DailyLog> = serde_json::from_value(args.get("logs").cloned().unwrap_or(json!([]))).unwrap_or_default();
            serde_json::to_value(wage::build_monthly_chart(year, month, &logs)).unwrap_or(json!(null))
        }
        "format_monthly_whatsapp_report" => {
            let month_label = args.get("monthLabel").and_then(|x| x.as_str()).unwrap_or("");
            let total_working_days = args.get("totalWorkingDays").and_then(|x| x.as_i64()).unwrap_or(0);
            let total_delivered = args.get("totalDelivered").and_then(|x| x.as_i64()).unwrap_or(0);
            let total_net_income = args.get("totalNetIncome").and_then(|x| x.as_f64()).unwrap_or(0.0);
            let earned_bonus = args.get("earnedBonus").and_then(|x| x.as_f64()).unwrap_or(0.0);
            let b = args.get("breakdown").cloned().unwrap_or(json!({}));
            let breakdown = wage::PeriodBreakdown {
                p1_work_days: b.get("p1WorkDays").and_then(|x| x.as_i64()).unwrap_or(0),
                p1_delivered: b.get("p1Delivered").and_then(|x| x.as_i64()).unwrap_or(0),
                p1_gross_income: b.get("p1GrossIncome").and_then(|x| x.as_f64()).unwrap_or(0.0),
                p1_expense: b.get("p1Expense").and_then(|x| x.as_f64()).unwrap_or(0.0),
                p1_net_income: b.get("p1NetIncome").and_then(|x| x.as_f64()).unwrap_or(0.0),
                p1_half_payout: b.get("p1HalfPayout").and_then(|x| x.as_f64()).unwrap_or(0.0),
                p1_half_carryover: b.get("p1HalfCarryover").and_then(|x| x.as_f64()).unwrap_or(0.0),
                p2_work_days: b.get("p2WorkDays").and_then(|x| x.as_i64()).unwrap_or(0),
                p2_delivered: b.get("p2Delivered").and_then(|x| x.as_i64()).unwrap_or(0),
                p2_gross_income: b.get("p2GrossIncome").and_then(|x| x.as_f64()).unwrap_or(0.0),
                p2_expense: b.get("p2Expense").and_then(|x| x.as_f64()).unwrap_or(0.0),
                p2_net_income: b.get("p2NetIncome").and_then(|x| x.as_f64()).unwrap_or(0.0),
                p2_total_payout: b.get("p2TotalPayout").and_then(|x| x.as_f64()).unwrap_or(0.0),
                avg_delivered_per_work_day: b.get("avgDeliveredPerWorkDay").and_then(|x| x.as_f64()).unwrap_or(0.0),
                delivery_efficiency_pct: b.get("deliveryEfficiencyPct").and_then(|x| x.as_i64()).unwrap_or(0),
                period_diff_packages: b.get("periodDiffPackages").and_then(|x| x.as_i64()).unwrap_or(0),
            };
            json!(wage::format_monthly_whatsapp_report(month_label, total_working_days, total_delivered, total_net_income, &breakdown, earned_bonus))
        }
        "filter_notes" => {
            let notes_arr = args.get("notes").and_then(|v| v.as_array()).cloned().unwrap_or_default();
            let notes: Vec<crate::note::CourierNoteLike> = notes_arr.into_iter().map(|o| crate::note::CourierNoteLike {
                id: o.get("id").and_then(|v| v.as_i64()).unwrap_or(0),
                title: o.get("title").and_then(|v| v.as_str()).unwrap_or("").to_string(),
                content: o.get("content").and_then(|v| v.as_str()).unwrap_or("").to_string(),
                is_pinned: o.get("isPinned").and_then(|v| v.as_bool()).unwrap_or(false),
                is_resolved: o.get("isResolved").and_then(|v| v.as_bool()).unwrap_or(false),
                linked_location_id: match o.get("linkedLocationId") { Some(Value::Null) | None => None, Some(v) => v.as_i64() },
            }).collect();
            let query = args.get("query").and_then(|v| v.as_str()).unwrap_or("");
            let filter_mode = args.get("filterMode").and_then(|v| v.as_i64()).unwrap_or(0);
            let mut names = std::collections::HashMap::new();
            if let Some(obj) = args.get("locationNames").and_then(|v| v.as_object()) {
                for (k,v) in obj { if let (Ok(id), Some(name)) = (k.parse::<i64>(), v.as_str()) { names.insert(id, name.to_string()); } }
            }
            json!(crate::note::filter_notes(&notes, query, filter_mode, &names))
        }
        "filter_locations" => {
            let locs_arr = args.get("locations").and_then(|v| v.as_array()).cloned().unwrap_or_default();
            let locs: Vec<crate::location::LocationLike> = locs_arr.into_iter().map(|o| crate::location::LocationLike {
                id: o.get("id").and_then(|v| v.as_i64()).unwrap_or(0),
                customer_name: o.get("customerName").and_then(|v| v.as_str()).unwrap_or("").to_string(),
                landmark_note: o.get("landmarkNote").and_then(|v| v.as_str()).unwrap_or("").to_string(),
                latitude: o.get("latitude").and_then(|v| v.as_f64()).unwrap_or(0.0),
                longitude: o.get("longitude").and_then(|v| v.as_f64()).unwrap_or(0.0),
            }).collect();
            let query = args.get("query").and_then(|v| v.as_str()).unwrap_or("");
            let current_lat = args.get("currentLat").and_then(|v| v.as_f64());
            let current_lon = args.get("currentLon").and_then(|v| v.as_f64());
            let favs: Vec<i64> = args.get("favoriteIds").and_then(|v| v.as_array()).cloned().unwrap_or_default().into_iter().filter_map(|v| v.as_i64()).collect();
            let res = crate::location::filter_locations(&locs, query, current_lat, current_lon, &favs);
            let out: Vec<Value> = res.into_iter().map(|r| json!({"index": r.index, "distanceMeters": r.distance_meters})).collect();
            json!(out)
        }
        "encode_backup" => {
            let today = args.get("today").and_then(|x| x.as_str()).unwrap_or("");
            let p = args.get("payload").cloned().unwrap_or(json!({}));
            let payload = parse_backup_payload(&p);
            json!(backup::encode_backup(today, &payload))
        }
        "decode_backup" => {
            let raw = args.get("raw").and_then(|x| x.as_str()).unwrap_or("");
            let fallback = args.get("fallbackDate").and_then(|x| x.as_str()).unwrap_or("");
            match backup::decode_backup(raw, fallback) {
                Ok(payload) => backup_payload_to_json(&payload),
                Err(e) => return json!({"ok": false, "error": e}).to_string(),
            }
        }
        _ => return json!({"ok": false, "error": format!("unknown fn: {func}")}).to_string(),
    };
    json!({"ok": true, "value": result}).to_string()
}

fn parse_backup_payload(p: &Value) -> backup::BackupPayload {
    let settings = p.get("settings").cloned().unwrap_or(json!({}));
    let logs = p.get("logs").and_then(|v| v.as_array()).cloned().unwrap_or_default().into_iter().map(|o| backup::BackupLog {
        date: o.get("date").and_then(|v| v.as_str()).unwrap_or("").to_string(),
        is_working_day: o.get("isWorkingDay").and_then(|v| v.as_bool()).unwrap_or(true),
        packages_carried: o.get("packagesCarried").and_then(|v| v.as_i64()).unwrap_or(0),
        packages_delivered: o.get("packagesDelivered").and_then(|v| v.as_i64()).unwrap_or(0),
        rate_per_package: o.get("ratePerPackage").and_then(|v| v.as_f64()).unwrap_or(2500.0),
        bonus: o.get("bonus").and_then(|v| v.as_f64()).unwrap_or(0.0),
        expense: o.get("expense").and_then(|v| v.as_f64()).unwrap_or(0.0),
        notes: o.get("notes").and_then(|v| v.as_str()).unwrap_or("").to_string(),
    }).collect();
    let locations = p.get("locations").and_then(|v| v.as_array()).cloned().unwrap_or_default().into_iter().map(|o| backup::BackupLocation {
        id: o.get("id").and_then(|v| v.as_i64()).unwrap_or(0),
        customer_name: o.get("customerName").and_then(|v| v.as_str()).unwrap_or("").to_string(),
        landmark_note: o.get("landmarkNote").and_then(|v| v.as_str()).unwrap_or("").to_string(),
        latitude: o.get("latitude").and_then(|v| v.as_f64()).unwrap_or(0.0),
        longitude: o.get("longitude").and_then(|v| v.as_f64()).unwrap_or(0.0),
        photo_path: o.get("photoPath").and_then(|v| v.as_str()).unwrap_or("").to_string(),
    }).collect();
    let notes = p.get("notes").and_then(|v| v.as_array()).cloned().unwrap_or_default().into_iter().map(|o| backup::BackupNote {
        id: o.get("id").and_then(|v| v.as_i64()).unwrap_or(0),
        title: o.get("title").and_then(|v| v.as_str()).unwrap_or("").to_string(),
        content: o.get("content").and_then(|v| v.as_str()).unwrap_or("").to_string(),
        is_pinned: o.get("isPinned").and_then(|v| v.as_bool()).unwrap_or(false),
        updated_at: o.get("updatedAt").and_then(|v| v.as_str()).unwrap_or("").to_string(),
        linked_location_id: match o.get("linkedLocationId") { Some(Value::Null) | None => None, Some(v) => v.as_i64() },
        is_resolved: o.get("isResolved").and_then(|v| v.as_bool()).unwrap_or(false),
        photos: o.get("photos").and_then(|v| v.as_array()).cloned().unwrap_or_default().into_iter().filter_map(|x| x.as_str().map(|s| s.to_string())).collect(),
    }).collect();
    let settings = backup::BackupSettings {
        default_rate: settings.get("defaultRate").and_then(|v| v.as_f64()).unwrap_or(2500.0),
        default_bonus: settings.get("defaultBonus").and_then(|v| v.as_f64()).unwrap_or(0.0),
        target_amount: settings.get("targetAmount").and_then(|v| v.as_f64()).unwrap_or(3_600_000.0),
        daily_reminder_enabled: settings.get("dailyReminderEnabled").and_then(|v| v.as_bool()).unwrap_or(true),
        wage_mode: settings.get("wageMode").and_then(|v| v.as_str()).unwrap_or("PER_PACKAGE").to_string(),
        flat_daily_amount: settings.get("flatDailyAmount").and_then(|v| v.as_f64()).unwrap_or(2_500.0),
        wage_period: settings.get("wagePeriod").and_then(|v| v.as_str()).unwrap_or("MONTHLY").to_string(),
        payday_date: settings.get("paydayDate").and_then(|v| v.as_i64()).unwrap_or(25),
        reminder_hour: settings.get("reminderHour").and_then(|v| v.as_i64()).unwrap_or(20),
        reminder_minute: settings.get("reminderMinute").and_then(|v| v.as_i64()).unwrap_or(0),
    };
    backup::BackupPayload { logs, locations, notes, settings }
}

fn backup_payload_to_json(p: &backup::BackupPayload) -> Value {
    json!({
        "logs": p.logs.iter().map(|l| json!({"date":l.date,"isWorkingDay":l.is_working_day,"packagesCarried":l.packages_carried,"packagesDelivered":l.packages_delivered,"ratePerPackage":l.rate_per_package,"bonus":l.bonus,"expense":l.expense,"notes":l.notes})).collect::<Vec<_>>(),
        "locations": p.locations.iter().map(|l| json!({"id":l.id,"customerName":l.customer_name,"landmarkNote":l.landmark_note,"latitude":l.latitude,"longitude":l.longitude,"photoPath":l.photo_path})).collect::<Vec<_>>(),
        "notes": p.notes.iter().map(|n| json!({"id":n.id,"title":n.title,"content":n.content,"isPinned":n.is_pinned,"updatedAt":n.updated_at,"linkedLocationId":n.linked_location_id,"isResolved":n.is_resolved,"photos":n.photos})).collect::<Vec<_>>(),
        "settings": {
            "defaultRate": p.settings.default_rate,
            "defaultBonus": p.settings.default_bonus,
            "targetAmount": p.settings.target_amount,
            "dailyReminderEnabled": p.settings.daily_reminder_enabled,
            "wageMode": p.settings.wage_mode,
            "flatDailyAmount": p.settings.flat_daily_amount,
            "wagePeriod": p.settings.wage_period,
            "paydayDate": p.settings.payday_date,
            "reminderHour": p.settings.reminder_hour,
            "reminderMinute": p.settings.reminder_minute
        }
    })
}

fn parse_wage_mode(s: &str) -> wage::WageMode {
    match s {
        "FLAT_DAILY" | "FlatDaily" => wage::WageMode::FlatDaily,
        _ => wage::WageMode::PerPackage,
    }
}
fn parse_wage_period(s: &str) -> wage::WagePeriod {
    match s {
        "DAILY" | "Daily" => wage::WagePeriod::Daily,
        "WEEKLY" | "Weekly" => wage::WagePeriod::Weekly,
        _ => wage::WagePeriod::Monthly,
    }
}
fn parse_ymd(s: &str) -> (i64,u32,u32) {
    let parts: Vec<&str> = s.split('-').collect();
    if parts.len() == 3 {
        let y = parts[0].parse().unwrap_or(1970);
        let m = parts[1].parse().unwrap_or(1);
        let d = parts[2].parse().unwrap_or(1);
        (y,m,d)
    } else { (1970,1,1) }
}

#[cfg(target_os = "android")]
mod android_jni {
    use super::dispatch;
    use jni::objects::{JClass, JString};
    use jni::sys::jstring;
    use jni::JNIEnv;

    #[no_mangle]
    pub extern "system" fn Java_com_blankpages_trackify_core_bridge_TrackifyRustBridge_nativeEval(
        mut env: JNIEnv,
        _class: JClass,
        request: JString,
    ) -> jstring {
        let req: String = env.get_string(&request).map(|s| s.into()).unwrap_or_else(|_| "{}".to_string());
        let out = dispatch(&req);
        env.new_string(out).expect("new_string").into_raw()
    }
}
