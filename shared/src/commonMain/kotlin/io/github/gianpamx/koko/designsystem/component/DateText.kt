package io.github.gianpamx.koko.designsystem.component

import androidx.compose.runtime.Composable
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.date_month_day_year
import koko.shared.generated.resources.date_weekday_month_day_year
import koko.shared.generated.resources.months_short
import koko.shared.generated.resources.weekdays_short
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/** "Sat, Nov 9, 2024", from string resources so it can be translated. */
@Composable
fun LocalDate.formatWeekdayDate(): String {
  val weekdays = stringArrayResource(Res.array.weekdays_short)
  val month = shortMonth() ?: return ""
  // The arrays can be empty for a frame while resources load.
  if (weekdays.size < 7) return ""
  return stringResource(Res.string.date_weekday_month_day_year, weekdays[dayOfWeek.isoDayNumber - 1], month, day, year)
}

/** "Nov 11, 2024", from string resources so it can be translated. */
@Composable
fun LocalDate.formatDate(): String {
  val month = shortMonth() ?: return ""
  return stringResource(Res.string.date_month_day_year, month, day, year)
}

@Composable
private fun LocalDate.shortMonth(): String? =
  stringArrayResource(Res.array.months_short).getOrNull(month.number - 1)
