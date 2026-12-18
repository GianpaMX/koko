package io.github.gianpamx.koko

import kotlinx.datetime.LocalDate

/** Today's date where the user is. Injected so tests can pin it. */
fun interface Today {
  operator fun invoke(): LocalDate
}
