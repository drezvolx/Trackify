//! `ReleaseVersion`. Numeric semver parse; pre-release/build metadata ignored.
pub fn parse_numeric_version(tag: &str) -> Option<Vec<u64>> {
    let cleaned = tag.trim().trim_start_matches(['v', 'V']);
    let core = cleaned.split(['-', '+']).next()?;
    if core.is_empty() { return None; }
    let parts: Result<Vec<u64>, _> = core.split('.').map(|p| p.parse::<u64>()).collect();
    let parts = parts.ok()?;
    if parts.is_empty() { return None; }
    Some(parts)
}

pub fn is_newer(latest_tag: &str, installed_tag: &str) -> bool {
    match (parse_numeric_version(latest_tag), parse_numeric_version(installed_tag)) {
        (Some(latest), Some(installed)) => compare(&latest, &installed) == std::cmp::Ordering::Greater,
        _ => false,
    }
}

fn compare(a: &[u64], b: &[u64]) -> std::cmp::Ordering {
    let len = a.len().max(b.len());
    for i in 0..len {
        let av = *a.get(i).unwrap_or(&0);
        let bv = *b.get(i).unwrap_or(&0);
        match av.cmp(&bv) { std::cmp::Ordering::Equal => continue, ord => return ord }
    }
    std::cmp::Ordering::Equal
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn numeric_and_prerelease() {
        assert_eq!(parse_numeric_version("v1.2.3"), Some(vec![1, 2, 3]));
        assert_eq!(parse_numeric_version("1.2.3-rc1"), Some(vec![1, 2, 3]));
        assert_eq!(parse_numeric_version("not-a-version"), None);
        assert!(is_newer("1.2.4", "1.2.3"));
        assert!(!is_newer("1.2.3", "1.2.3"));
    }
}
