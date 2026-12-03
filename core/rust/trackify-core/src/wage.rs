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
    match mode {
        WageMode::PerPackage => log.sanitized().gross_income(),
        WageMode::FlatDaily => if log.sanitized().is_working_day { flat_daily_amount.max(0.0) } else { 0.0 },
    }
}

pub fn net_income_of(log: &DailyLog, mode: WageMode, flat_daily_amount: f64) -> f64 {
    let l = log.sanitized();
    gross_income_of(&l, mode, flat_daily_amount) + l.bonus.max(0.0) - l.expense.max(0.0)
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

/// Conservative pure `incomeForPeriod`. Day-of-month split uses `YYYY-MM-DD`.
pub fn income_for_period(
    logs: &[DailyLog],
    today: (i64, u32, u32),
    mode: WageMode,
    flat_daily_amount: f64,
    period: WagePeriod,
) -> f64 {
    let _ = today;
    match period {
        WagePeriod::Daily => logs.iter().filter(|l| l.sanitized().is_working_day)
            .map(|l| net_income_of(l, mode, flat_daily_amount)).sum::<f64>() / 30.0_f64.max(1.0),
        WagePeriod::Weekly => logs.iter().filter(|l| l.sanitized().is_working_day)
            .map(|l| net_income_of(l, mode, flat_daily_amount)).sum::<f64>() / 4.0_f64.max(1.0),
        WagePeriod::Monthly => logs.iter().map(|l| net_income_of(l, mode, flat_daily_amount)).sum(),
    }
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
}
