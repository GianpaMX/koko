package io.github.gianpamx.koko.designsystem.component

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toJavaLocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
actual fun LocalTime.formatTimeOfDay(): String =
  DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).format(toJavaLocalTime())
