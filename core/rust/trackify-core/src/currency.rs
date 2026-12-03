//! `CurrencyFormat`. IDR. Full locale formatting is UI; this gives deterministic integer IDR.
pub fn to_rupiah(amount: f64) -> String { format!("Rp {}", format_idr(amount)) }

/// id-ID grouping `.`, no decimals.
pub fn format_idr(amount: f64) -> String {
    let rounded = amount.round() as i64;
    let negative = rounded < 0;
    let digits = rounded.unsigned_abs().to_string();
    let mut out = String::new();
    for (i, ch) in digits.chars().rev().enumerate() {
        if i != 0 && i % 3 == 0 { out.push('.'); }
        out.push(ch);
    }
    let grouped: String = out.chars().rev().collect();
    if negative { format!("-{}", grouped) } else { grouped }
}

pub fn format_compact_k(amount: f64) -> String {
    let rounded = amount.round() as i64;
    let sign = if rounded < 0 { "-" } else { "" };
    let abs = rounded.unsigned_abs() as f64;
    if abs >= 1000.0 {
        let k = abs / 1000.0;
        if k.fract() == 0.0 { format!("{}{}k", sign, k as i64) } else { format!("{}{:.1}k", sign, k) }
    } else { format!("{}{}", sign, abs as i64) }
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn idr_grouping() {
        assert_eq!(format_idr(264600.0), "264.600");
        assert_eq!(to_rupiah(1000.0), "Rp 1.000");
        assert_eq!(format_compact_k(2500.0), "2.5k");
    }
}
