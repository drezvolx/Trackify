package com.blankpages.trackify.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.blankpages.trackify.R
import com.blankpages.trackify.domain.WageMode
import com.blankpages.trackify.domain.WagePeriod

/** Localized names for wage periods; the domain enum itself stays language-neutral. */
@Composable
fun wagePeriodLabel(period: WagePeriod): String = stringResource(
    when (period) {
        WagePeriod.DAILY -> R.string.wage_period_daily
        WagePeriod.WEEKLY -> R.string.wage_period_weekly
        WagePeriod.MONTHLY -> R.string.wage_period_monthly
    },
)

/** Localized names for wage modes. */
@Composable
fun wageModeLabel(mode: WageMode): String = stringResource(
    when (mode) {
        WageMode.PER_PACKAGE -> R.string.wage_mode_per_package
        WageMode.FLAT_DAILY -> R.string.wage_mode_flat_daily
    },
)
