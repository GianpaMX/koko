package io.github.gianpamx.koko.expenseform

/** `,` or `.`: the decimal mark of the number format chosen in Settings. Injected so tests can pin it. */
fun interface DecimalMark {
  operator fun invoke(): Char
}
