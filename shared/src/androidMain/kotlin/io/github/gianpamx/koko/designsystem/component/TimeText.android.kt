package io.github.gianpamx.koko.designsystem.component

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import kotlinx.datetime.LocalTime
import java.util.Calendar

/** Follows the 24-hour switch in the device's settings, which the locale alone doesn't know about. */
@Composable
actual fun LocalTime.formatTimeOfDay(): String {
  val time = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, hour)
    set(Calendar.MINUTE, minute)
  }
  return DateFormat.getTimeFormat(LocalContext.current).format(time.time)
}
