//! `LocationShareText`, `MapUrlParser`. Pure.
use serde::{Deserialize, Serialize};

#[derive(Clone, Debug, PartialEq, Serialize, Deserialize)]
pub struct LocationShareLabels {
    pub recipient: String,
    pub detail: String,
    pub maps: String,
    pub footer: String,
}

impl Default for LocationShareLabels {
    fn default() -> Self {
        Self { recipient: "Recipient".into(), detail: "Detail/Landmark".into(), maps: "Maps".into(), footer: "by Trackify.".into() }
    }
}

pub fn location_share_text(customer_name: &str, landmark_note: &str, latitude: f64, longitude: f64, labels: &LocationShareLabels) -> String {
    let maps_url = format!("https://www.google.com/maps/search/?api=1&query={:.6},{:.6}", latitude, longitude);
    [
        format!("{} : {}", labels.recipient, customer_name.trim()),
        format!("{} : {}", labels.detail, landmark_note.trim()),
        format!("{} : {}", labels.maps, maps_url),
        labels.footer.clone(),
    ].join("\n")
}

#[derive(Clone, Copy, Debug, PartialEq, Serialize, Deserialize)]
pub struct Coordinates { pub latitude: f64, pub longitude: f64 }

/// Parse Google Maps URL or `lat,lon`. `!3d/!4d`, `@lat,lon`, `q/query/destination/ll/center`.
pub fn parse_map_url(input: &str) -> Option<Coordinates> {
    let cleaned = input.trim();
    if cleaned.is_empty() { return None; }

    if let Some(coords) = parse_coordinate_pair(cleaned) { return Some(coords); }

    // !3dLAT!4dLON
    if let Some(rest) = cleaned.split("!3d").nth(1) {
        let mut parts = rest.split("!4d");
        if let (Some(lat), Some(lon)) = (parts.next(), parts.next()) {
            let lat = lat.split(['!', '&', '?', '#']).next()?.parse::<f64>().ok()?;
            let lon = lon.split(['!', '&', '?', '#', '/']).next()?.parse::<f64>().ok()?;
            return valid(lat, lon);
        }
    }

    // @lat,lon
    if let Some(at) = cleaned.split('@').nth(1) {
        let pair = at.split(['/', '?', '&', '#']).next().unwrap_or("");
        if let Some(c) = parse_coordinate_pair(pair) { return Some(c); }
    }

    // query keys
    for key in ["q", "query", "destination", "ll", "center"] {
        let needle = format!("{}=", key);
        let lower = cleaned.to_lowercase();
        if let Some(pos) = lower.find(&needle) {
            let value = cleaned[pos + needle.len()..].split(['&', '#']).next().unwrap_or("");
            let value = url_decode(value);
            if let Some(c) = parse_coordinate_pair(&value) { return Some(c); }
        }
    }

    None
}

pub fn parse_coordinate_pair(value: &str) -> Option<Coordinates> {
    let value = value.trim().trim_start_matches('@');
    let parts: Vec<&str> = value.split([',', ';', ' ']).filter(|s| !s.is_empty()).collect();
    if parts.len() < 2 { return None; }
    let lat = parts[0].parse::<f64>().ok()?;
    let lon = parts[1].parse::<f64>().ok()?;
    valid(lat, lon)
}

fn valid(lat: f64, lon: f64) -> Option<Coordinates> {
    if (-90.0..=90.0).contains(&lat) && (-180.0..=180.0).contains(&lon) { Some(Coordinates { latitude: lat, longitude: lon }) } else { None }
}

fn url_decode(value: &str) -> String {
    let mut out = String::new();
    let bytes = value.as_bytes();
    let mut i = 0;
    while i < bytes.len() {
        if bytes[i] == b'%' && i + 2 < bytes.len() {
            if let Ok(b) = u8::from_str_radix(&value[i + 1..i + 3], 16) { out.push(b as char); i += 3; continue; }
        }
        if bytes[i] == b'+' { out.push(' '); } else { out.push(bytes[i] as char); }
        i += 1;
    }
    out
}

/// Haversine distance in meters.
pub fn distance_meters(lat1: f64, lon1: f64, lat2: f64, lon2: f64) -> f64 {
    let r = 6_371_000.0;
    let dlat = (lat2 - lat1).to_radians();
    let dlon = (lon2 - lon1).to_radians();
    let a = (dlat / 2.0).sin().powi(2) + (lat1.to_radians().cos() * lat2.to_radians().cos() * (dlon / 2.0).sin().powi(2));
    2.0 * r * a.sqrt().atan2((1.0 - a).sqrt())
}

pub fn is_geofence_arrived(lat1: f64, lon1: f64, lat2: f64, lon2: f64, radius_meters: f64) -> bool {
    distance_meters(lat1, lon1, lat2, lon2) <= radius_meters.max(1.0)
}

/// Levenshtein string similarity metric (0.0 to 1.0).
pub fn levenshtein_similarity(a: &str, b: &str) -> f64 {
    let a_clean = a.trim().to_lowercase();
    let b_clean = b.trim().to_lowercase();
    if a_clean == b_clean { return 1.0; }
    if a_clean.is_empty() || b_clean.is_empty() { return 0.0; }

    let a_chars: Vec<char> = a_clean.chars().collect();
    let b_chars: Vec<char> = b_clean.chars().collect();
    let len_a = a_chars.len();
    let len_b = b_chars.len();

    let mut row: Vec<usize> = (0..=len_b).collect();
    for i in 1..=len_a {
        let mut prev_diag = row[0];
        row[0] = i;
        for j in 1..=len_b {
            let temp = row[j];
            let cost = if a_chars[i - 1] == b_chars[j - 1] { 0 } else { 1 };
            row[j] = (row[j] + 1).min(row[j - 1] + 1).min(prev_diag + cost);
            prev_diag = temp;
        }
    }
    let dist = row[len_b] as f64;
    let max_len = len_a.max(len_b) as f64;
    (1.0 - (dist / max_len)).max(0.0)
}

#[derive(Clone, Debug, Default, PartialEq, Serialize, Deserialize)]
pub struct LocationLike {
    pub id: i64,
    pub customer_name: String,
    pub landmark_note: String,
    pub latitude: f64,
    pub longitude: f64,
}

#[derive(Clone, Debug, PartialEq, Serialize, Deserialize)]
pub struct FilteredLocation {
    pub index: usize,
    pub distance_meters: Option<f64>,
}

pub fn filter_locations(
    items: &[LocationLike],
    query: &str,
    current_lat: Option<f64>,
    current_lon: Option<f64>,
    favorite_ids: &[i64],
) -> Vec<FilteredLocation> {
    let q = query.trim().to_lowercase();
    let has_coords = current_lat.is_some() && current_lon.is_some();
    let fav: std::collections::HashSet<i64> = favorite_ids.iter().copied().collect();
    let mut out: Vec<FilteredLocation> = Vec::new();
    for (idx, loc) in items.iter().enumerate() {
        if !q.is_empty() {
            let name = loc.customer_name.to_lowercase();
            let note = loc.landmark_note.to_lowercase();
            if !name.contains(&q) && !note.contains(&q) { continue; }
        }
        let dist = if has_coords {
            Some(distance_meters(current_lat.unwrap(), current_lon.unwrap(), loc.latitude, loc.longitude))
        } else { None };
        out.push(FilteredLocation { index: idx, distance_meters: dist });
    }
    if out.len() > 1 && (has_coords || !fav.is_empty()) {
        out.sort_by(|a, b| {
            let a_fav = fav.contains(&items[a.index].id);
            let b_fav = fav.contains(&items[b.index].id);
            if a_fav != b_fav { return if a_fav { std::cmp::Ordering::Less } else { std::cmp::Ordering::Greater }; }
            if has_coords {
                let ad = a.distance_meters.unwrap_or(f64::MAX);
                let bd = b.distance_meters.unwrap_or(f64::MAX);
                return ad.partial_cmp(&bd).unwrap_or(std::cmp::Ordering::Equal);
            }
            std::cmp::Ordering::Equal
        });
    }
    out
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn share_layout() {
        let t = location_share_text(" Bud ", " Depan ", -6.2, 106.8, &LocationShareLabels::default());
        assert!(t.starts_with("Recipient : Bud"));
        assert!(t.contains("Detail/Landmark : Depan"));
        assert!(t.contains("query=-6.200000,106.800000"));
    }
    #[test]
    fn parse_maps() {
        assert_eq!(parse_map_url("https://www.google.com/maps/search/?api=1&query=-6.2,106.8"), Some(Coordinates { latitude: -6.2, longitude: 106.8 }));
        assert_eq!(parse_map_url("https://maps.google.com/?q=1.0,2.0").map(|c| (c.latitude, c.longitude)), Some((1.0, 2.0)));
        assert_eq!(parse_map_url("-6.374365, 106.892254").map(|c| (c.latitude, c.longitude)), Some((-6.374365, 106.892254)));
    }
}
