package io.github.gianpamx.koko

import kotlinx.datetime.LocalDateTime
import kotlin.time.Instant

/** The date and time an instant is where the user is. Injected so tests can pin the time zone. */
fun interface ToLocal {
  operator fun invoke(instant: Instant): LocalDateTime
}
