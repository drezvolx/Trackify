//! Pure wage math. Mirrors `core/domain` `DailyLog`, `WageMode`, `WagePeriod`, `WageCalculator`.
use serde::{Deserialize, Serialize};

#[derive(Clone, Debug, Default, PartialEq, Serialize, Deserialize)]
pub struct DailyLog {
    pub date: String,
    pub is_working_day: bool,
    pub packages_carried: i64,
    pub packages_delivered: i64,
    pub rate_per_package: f64,
    pub bonus: f64,
    pub expense: f64,
    pub notes: String,
}

impl DailyLog {
    pub fn new(date: impl Into<String>) -> Self {
        Self { date: date.into(), is_working_day: true, ..Default::default() }
    }

    pub fn safe_carried(&self) -> i64 { self.packages_carried.max(0) }
    pub fn safe_delivered(&self) -> i64 { self.packages_delivered.max(0).min(self.safe_carried()) }
    pub fn remaining_packages(&self) -> i64 { (self.safe_carried() - self.safe_delivered()).max(0) }

    pub fn sanitized(&self) -> DailyLog {
        let mut out = self.clone();
        out.packages_carried = self.safe_carried();
        out.packages_delivered = self.safe_delivered();
        out.rate_per_package = self.rate_per_package.max(0.0);
        out.bonus = self.bonus.max(0.0);
        out.expense = self.expense.max(0.0);
        if !out.is_working_day {
            out.packages_carried = 0;
            out.packages_delivered = 0;
            out.expense = 0.0;
        }
        out
    }

    pub fn gross_income(&self) -> f64 { self.safe_delivered() as f64 * self.rate_per_package.max(0.0) }
    pub fn net_income(&self) -> f64 { self.gross_income() + self.bonus.max(0.0) - self.expense.max(0.0) }
}

#[derive(Clone, Copy, Debug, PartialEq, Eq, Serialize, Deserialize)]
pub enum WageMode { PerPackage, FlatDaily }

#[derive(Clone, Copy, Debug, PartialEq, Eq, Serialize, Deserialize)]
pub enum WagePeriod { Daily, Weekly, Monthly }

#[derive(Clone, Debug, Default, PartialEq, Serialize, Deserialize)]
pub struct MonthlySummary {
    pub total_working_days: i64,
    pub total_delivered: i64,
    pub total_net_income: f64,
}

pub fn gross_income_of(log: &DailyLog, mode: WageMode, flat_daily_amount: f64) -> f64 {
    let l = log.sanitized();
    if !l.is_working_day { return 0.0; }
    match mode {
        WageMode::PerPackage => l.gross_income(),
        WageMode::FlatDaily => flat_daily_amount.max(0.0) + l.bonus.max(0.0),
    }
}

pub fn net_income_of(log: &DailyLog, mode: WageMode, flat_daily_amount: f64) -> f64 {
    let l = log.sanitized();
    if !l.is_working_day { return 0.0; }
    match mode {
        WageMode::PerPackage => l.net_income(),
        WageMode::FlatDaily => flat_daily_amount.max(0.0) + l.bonus.max(0.0) - l.expense.max(0.0),
    }
}

pub fn target_for_period(monthly_target: f64, period: WagePeriod) -> f64 {
    match period {
        WagePeriod::Daily => monthly_target.max(0.0) / 30.0,
        WagePeriod::Weekly => monthly_target.max(0.0) / 4.0,
        WagePeriod::Monthly => monthly_target.max(0.0),
    }
}

pub fn to_wage_summary(logs: &[DailyLog], mode: WageMode, flat_daily_amount: f64) -> MonthlySummary {
    let mut s = MonthlySummary::default();
    for raw in logs {
        let l = raw.sanitized();
        if l.is_working_day {
            s.total_working_days += 1;
            s.total_delivered += l.safe_delivered();
        }
        s.total_net_income += net_income_of(&l, mode, flat_daily_amount);
    }
    s
}

/// Mirrors Kotlin WageCalculator.incomeForPeriod.
pub fn income_for_period(
    logs: &[DailyLog],
    today: (i64, u32, u32),
    mode: WageMode,
    flat_daily_amount: f64,
    period: WagePeriod,
) -> f64 {
    let (y, m, d) = today;
    let today_str = format!("{:04}-{:02}-{:02}", y, m, d);
    let by_date = |s: &str| logs.iter().find(|l| l.date == s).cloned().unwrap_or_else(|| DailyLog::new(s.to_string()));
    match period {
        WagePeriod::Daily => net_income_of(&by_date(&today_str), mode, flat_daily_amount),
        WagePeriod::Weekly => {
            // last 7 days including today
            let base = days_from_civil(y, m, d);
            (0i64..7i64).map(|offset| {
                let (yy,mm,dd) = civil_from_days(base - offset);
                let ds = format!("{:04}-{:02}-{:02}", yy, mm, dd);
                net_income_of(&by_date(&ds), mode, flat_daily_amount)
            }).sum()
        }
        WagePeriod::Monthly => logs.iter().map(|l| net_income_of(l, mode, flat_daily_amount)).sum(),
    }
}

fn days_from_civil(y: i64, m: u32, d: u32) -> i64 {
    let y = y - if m <= 2 { 1 } else { 0 };
    let era = if y >= 0 { y } else { y - 399 } / 400;
    let yoe = (y - era * 400) as u32;
    let doy = (153 * (if m > 2 { m - 3 } else { m + 9 }) + 2) / 5 + d - 1;
    let doe = yoe * 365 + yoe / 4 - yoe / 100 + doy;
    era * 146097 + doe as i64 - 719468
}
fn civil_from_days(z: i64) -> (i64,u32,u32) {
    let z = z + 719468;
    let era = if z >= 0 { z } else { z - 146096 } / 146097;
    let doe = (z - era * 146097) as u32;
    let yoe = (doe - doe/1460 + doe/36524 - doe/146096) / 365;
    let y = yoe as i64 + era * 400;
    let doy = doe - (365*yoe + yoe/4 - yoe/100);
    let mp = (5*doy + 2)/153;
    let d = doy - (153*mp+2)/5 + 1;
    let m = if mp < 10 { mp + 3 } else { mp - 9 };
    let y = y + if m <= 2 { 1 } else { 0 };
    (y,m,d)
}

#[derive(Clone, Debug, Default, PartialEq, Serialize, Deserialize)]
pub struct PeriodBreakdown {
    pub p1_work_days: i64,
    pub p1_delivered: i64,
    pub p1_gross_income: f64,
    pub p1_expense: f64,
    pub p1_net_income: f64,
    pub p1_half_payout: f64,
    pub p1_half_carryover: f64,
    pub p2_work_days: i64,
    pub p2_delivered: i64,
    pub p2_gross_income: f64,
    pub p2_expense: f64,
    pub p2_net_income: f64,
    pub p2_total_payout: f64,
    pub avg_delivered_per_work_day: f64,
    pub delivery_efficiency_pct: i64,
    pub period_diff_packages: i64,
}

#[derive(Clone, Debug, Default, PartialEq, Serialize, Deserialize)]
pub struct DailyChartBar {
    pub day: i64,
    pub date_str: String,
    pub delivered: i64,
    pub carried: i64,
    pub expense: f64,
    pub net_income: f64,
    pub is_working_day: bool,
    pub has_log: bool,
}

#[derive(Clone, Debug, Default, PartialEq, Serialize, Deserialize)]
pub struct MonthlyChartSummary {
    pub bars: Vec<DailyChartBar>,
    pub max_delivered: i64,
    pub total_net_income: f64,
    pub total_expense: f64,
    pub best_day: Option<DailyChartBar>,
    pub avg_delivered: f64,
}

pub fn compute_period_breakdown(logs: &[DailyLog], work_days: i64) -> PeriodBreakdown {
    if logs.is_empty() { return PeriodBreakdown::default(); }
    let mut b = PeriodBreakdown::default();
    let mut total_carried_work: i64 = 0;
    let mut total_delivered_work: i64 = 0;
    for raw in logs {
        let l = raw.sanitized();
        let day_of_month: i64 = l.date.rsplit('-').next().and_then(|s| s.parse().ok()).unwrap_or(1);
        let gross = if l.is_working_day { l.gross_income() + l.bonus.max(0.0) } else { 0.0 };
        let exp = if l.is_working_day { l.expense.max(0.0) } else { 0.0 };
        let net = if l.is_working_day { l.net_income() } else { 0.0 };
        if l.is_working_day {
            total_carried_work += l.safe_carried();
            total_delivered_work += l.safe_delivered();
        }
        if day_of_month <= 15 {
            if l.is_working_day { b.p1_work_days += 1; }
            b.p1_delivered += l.safe_delivered();
            b.p1_gross_income += gross;
            b.p1_expense += exp;
            b.p1_net_income += net;
        } else {
            if l.is_working_day { b.p2_work_days += 1; }
            b.p2_delivered += l.safe_delivered();
            b.p2_gross_income += gross;
            b.p2_expense += exp;
            b.p2_net_income += net;
        }
    }
    b.p1_half_payout = b.p1_net_income * 0.5;
    b.p1_half_carryover = b.p1_net_income - b.p1_half_payout;
    b.p2_total_payout = b.p1_half_carryover + b.p2_net_income;
    let total_delivered = b.p1_delivered + b.p2_delivered;
    b.avg_delivered_per_work_day = if work_days > 0 { total_delivered as f64 / work_days as f64 } else { 0.0 };
    b.delivery_efficiency_pct = if total_carried_work > 0 {
        (((total_delivered_work as f64 / total_carried_work as f64) * 100.0).round() as i64).clamp(0, 100)
    } else { 0 };
    b.period_diff_packages = b.p2_delivered - b.p1_delivered;
    b
}

pub fn build_monthly_chart(year: i32, month: u32, logs: &[DailyLog]) -> MonthlyChartSummary {
    use std::collections::HashMap;
    let mut by_date: HashMap<String, DailyLog> = HashMap::new();
    for l in logs { let s = l.sanitized(); by_date.insert(s.date.clone(), s); }
    let days_count = days_in_month(year, month);
    let mut bars: Vec<DailyChartBar> = Vec::with_capacity(days_count as usize);
    let mut max_dlv: i64 = 0;
    let mut best: Option<DailyChartBar> = None;
    let mut work_days: i64 = 0;
    let mut total_dlv: i64 = 0;
    for day in 1..=days_count {
        let date_str = format!("{:04}-{:02}-{:02}", year, month, day);
        let bar = if let Some(log) = by_date.get(&date_str) {
            DailyChartBar {
                day: day as i64,
                date_str: date_str.clone(),
                delivered: log.safe_delivered(),
                carried: log.safe_carried(),
                expense: if log.is_working_day { log.expense.max(0.0) } else { 0.0 },
                net_income: if log.is_working_day { log.net_income() } else { 0.0 },
                is_working_day: log.is_working_day,
                has_log: true,
            }
        } else {
            DailyChartBar { day: day as i64, date_str: date_str.clone(), delivered: 0, carried: 0, expense: 0.0, net_income: 0.0, is_working_day: false, has_log: false }
        };
        if bar.has_log && bar.is_working_day {
            work_days += 1;
            total_dlv += bar.delivered;
            if bar.delivered > max_dlv { max_dlv = bar.delivered; best = Some(bar.clone()); }
        }
        bars.push(bar);
    }
    let avg = if work_days > 0 { total_dlv as f64 / work_days as f64 } else { 0.0 };
    MonthlyChartSummary { bars, max_delivered: max_dlv, total_net_income: 0.0, total_expense: 0.0, best_day: best, avg_delivered: avg }
}

fn days_in_month(year: i32, month: u32) -> u32 {
    match month {
        1|3|5|7|8|10|12 => 31,
        4|6|9|11 => 30,
        2 => { let y = year as i64; if (y % 4 == 0 && y % 100 != 0) || (y % 400 == 0) { 29 } else { 28 } }
        _ => 30,
    }
}

pub fn format_monthly_whatsapp_report(
    month_label: &str,
    total_working_days: i64,
    total_delivered: i64,
    total_net_income: f64,
    b: &PeriodBreakdown,
    earned_bonus: f64,
) -> String {
    let total_gross = b.p1_gross_income + b.p2_gross_income;
    let total_expense = b.p1_expense + b.p2_expense;
    let total_net_with_bonus = total_net_income + earned_bonus;
    let p2_with_bonus = b.p2_total_payout + earned_bonus;
    let mut out = String::new();
    out.push_str("*REKAP BULANAN KURIR - TRACKIFY*\n");
    out.push_str(&format!("Bulan      : {}\n", month_label));
    out.push_str(&format!("Hari Kerja : {} hari\n", total_working_days));
    out.push_str(&format!("Terkirim   : {} paket (Avg {:.1}/hr • {}%)\n", total_delivered, b.avg_delivered_per_work_day, b.delivery_efficiency_pct));
    out.push_str(&format!("Gajian 1 (1-15 ÷ 2) : {} (Full 1-15: {})\n", crate::currency::to_rupiah(b.p1_half_payout), crate::currency::to_rupiah(b.p1_net_income)));
    out.push_str(&format!("Gajian 2 (16-Akh)   : {} (Sisa P1: {} + P2: {})\n", crate::currency::to_rupiah(p2_with_bonus), crate::currency::to_rupiah(b.p1_half_carryover), crate::currency::to_rupiah(b.p2_net_income)));
    if earned_bonus > 0.0 {
        out.push_str(&format!("Bonus Tier : +{}\n", crate::currency::to_rupiah(earned_bonus)));
    }
    out.push_str(&format!("Kotor      : {}\n", crate::currency::to_rupiah(total_gross)));
    out.push_str(&format!("Potongan   : -{}\n", crate::currency::to_rupiah(total_expense)));
    out.push_str(&format!("Bersih     : {}", crate::currency::to_rupiah(total_net_with_bonus)));
    out
}

/// Formats a slice of `DailyLog` entries into a monthly CSV report matching `TrackifyEngine.encodeMonthlyCsv`.
pub fn to_csv_report(logs: &[DailyLog]) -> String {
    use std::fmt::Write;

    let mut sorted: Vec<DailyLog> = logs.iter().map(DailyLog::sanitized).collect();
    sorted.sort_by(|a, b| a.date.cmp(&b.date));

    let mut out = String::with_capacity(sorted.len() * 96 + 192);
    out.push_str(
        "Tanggal,Status,Paket_Dibawa,Paket_Terkirim,Sisa_Paket,Tarif_Satuan,Bonus,Pendapatan_Kotor,Potongan,Pendapatan_Bersih,Catatan\n",
    );

    let mut sum_carried: i64 = 0;
    let mut sum_delivered: i64 = 0;
    let mut sum_remaining: i64 = 0;
    let mut sum_bonus: i64 = 0;
    let mut sum_gross: i64 = 0;
    let mut sum_expense: i64 = 0;
    let mut sum_net: i64 = 0;

    for l in &sorted {
        let status = if l.is_working_day { "MASUK" } else { "LIBUR" };
        let carried = l.safe_carried();
        let delivered = l.safe_delivered();
        let remaining = l.remaining_packages();
        let rate = l.rate_per_package.max(0.0) as i64;
        let bonus = l.bonus.max(0.0) as i64;
        let gross = if l.is_working_day { (l.gross_income() + l.bonus.max(0.0)) as i64 } else { 0 };
        let expense = l.expense.max(0.0) as i64;
        let net = if l.is_working_day { l.net_income() as i64 } else { 0 };
        let clean_notes = l.notes.replace(',', ";").replace('\n', " ").trim().to_string();

        sum_carried += carried;
        sum_delivered += delivered;
        sum_remaining += remaining;
        sum_bonus += bonus;
        sum_gross += gross;
        sum_expense += expense;
        sum_net += net;

        let _ = writeln!(
            out,
            "{},{},{},{},{},{},{},{},{},{},\"{}\"",
            l.date, status, carried, delivered, remaining, rate, bonus, gross, expense, net, clean_notes
        );
    }

    let _ = writeln!(
        out,
        "TOTAL_BULAN,-,{},{},{},-,{},{},{},{},\"\"",
        sum_carried, sum_delivered, sum_remaining, sum_bonus, sum_gross, sum_expense, sum_net
    );
    out
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn sanitized_clamps_and_off_day_clears() {
        let l = DailyLog { packages_carried: -3, packages_delivered: 99, expense: -2.0, ..DailyLog::new("2026-12-01") };
        let s = l.sanitized();
        assert_eq!(s.safe_carried(), 0);
        assert_eq!(s.safe_delivered(), 0);
        assert_eq!(s.expense, 0.0);
    }
    #[test]
    fn net_income_math() {
        let l = DailyLog { packages_carried: 10, packages_delivered: 8, rate_per_package: 2500.0, bonus: 1000.0, expense: 500.0, ..DailyLog::new("2026-12-01") };
        assert_eq!(l.gross_income(), 20000.0);
        assert_eq!(l.net_income(), 20500.0);
        assert_eq!(net_income_of(&l, WageMode::FlatDaily, 2500.0), 3000.0);
    }
    #[test]
    fn target_periods() {
        assert_eq!(target_for_period(30000.0, WagePeriod::Daily), 1000.0);
        assert_eq!(target_for_period(30000.0, WagePeriod::Weekly), 7500.0);
        assert_eq!(target_for_period(30000.0, WagePeriod::Monthly), 30000.0);
    }
    #[test]
    fn csv_report_sorts_sanitizes_and_totals() {
        let logs = vec![
            DailyLog {
                date: "2026-12-02".to_string(),
                is_working_day: false,
                packages_carried: 5,
                packages_delivered: 5,
                rate_per_package: 2500.0,
                bonus: 1000.0,
                expense: 500.0,
                notes: "Day off, rest\nok".to_string(),
            },
            DailyLog {
                date: "2026-12-01".to_string(),
                is_working_day: true,
                packages_carried: 10,
                packages_delivered: 8,
                rate_per_package: 2500.0,
                bonus: 5000.0,
                expense: 2000.0,
                notes: "Area A, B\nC".to_string(),
            },
        ];
        let csv = to_csv_report(&logs);
        let lines: Vec<&str> = csv.lines().collect();
        assert_eq!(lines.len(), 4);
        assert!(lines[0].starts_with("Tanggal,Status,Paket_Dibawa"));
        assert_eq!(lines[1], "2026-12-01,MASUK,10,8,2,2500,5000,25000,2000,23000,\"Area A; B C\"");
        assert_eq!(lines[2], "2026-12-02,LIBUR,0,0,0,2500,1000,0,0,0,\"Day off; rest ok\"");
        assert_eq!(lines[3], "TOTAL_BULAN,-,10,8,2,-,6000,25000,2000,23000,\"\"");
    }
}
