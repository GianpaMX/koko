package io.github.gianpamx.koko.designsystem.component

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalTime

/** "10:42" or "10:42 AM", as the device writes the time of day. */
@Composable
expect fun LocalTime.formatTimeOfDay(): String
