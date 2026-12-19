package io.github.gianpamx.koko.designsystem.component

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalTime
import platform.Foundation.NSCalendar
import platform.Foundation.NSDateComponents
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterShortStyle

/** The formatter follows the 24-Hour Time switch in the device's settings. */
@Composable
actual fun LocalTime.formatTimeOfDay(): String {
  val components = NSDateComponents()
  components.hour = hour.toLong()
  components.minute = minute.toLong()
  val date = NSCalendar.currentCalendar.dateFromComponents(components) ?: return ""
  return NSDateFormatter().apply {
    dateStyle = NSDateFormatterNoStyle
    timeStyle = NSDateFormatterShortStyle
  }.stringFromDate(date)
}
