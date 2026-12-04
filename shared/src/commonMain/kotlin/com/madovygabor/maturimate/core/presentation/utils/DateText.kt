package com.madovygabor.maturimate.core.presentation.utils

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalDate
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.date_long
import maturimate.shared.generated.resources.date_short
import maturimate.shared.generated.resources.months
import maturimate.shared.generated.resources.percent_value
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/** A date written out in the app language: "2027. március 15." or "15. marca 2027". */
@Composable
fun longDate(date: LocalDate): String {
    val months = stringArrayResource(Res.array.months)
    return stringResource(Res.string.date_long, date.year, months[date.month.ordinal], date.day)
}

/** A date without the year in the app language: "3. 15." (month first) in Hungarian, "15. 3." (day first) in Slovak. */
@Composable
fun shortDate(date: LocalDate): String = stringResource(Res.string.date_short, date.month.ordinal + 1, date.day)

/** A percentage in the app language: "45%" in Hungarian, "45 %" in Slovak. */
@Composable
fun percentText(percent: Int): String = stringResource(Res.string.percent_value, percent)
