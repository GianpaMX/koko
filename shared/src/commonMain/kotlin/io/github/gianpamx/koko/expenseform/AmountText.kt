package io.github.gianpamx.koko.expenseform

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.insert
import io.github.gianpamx.koko.domain.entity.amountCommaIndices
import io.github.gianpamx.koko.domain.entity.filterAmountInput

/** Lets an edit into an amount field only as [filterAmountInput] keeps it. */
internal object AmountInputTransformation : InputTransformation {
  override fun TextFieldBuffer.transformInput() {
    val typed = asCharSequence().toString()
    when (val kept = filterAmountInput(typed)) {
      null -> revertAllChanges()
      typed -> Unit
      else -> replace(0, length, kept)
    }
  }
}

/**
 * Shows an amount field's text with its whole part grouped by commas ("1400.50" → "1,400.50")
 * without changing the text itself, so typing and parsing never see the commas. The field maps the
 * cursor across the inserted commas.
 */
internal object AmountOutputTransformation : OutputTransformation {
  override fun TextFieldBuffer.transformOutput() {
    // Right to left, so each insert leaves the indices still to come where they were.
    amountCommaIndices(asCharSequence()).asReversed().forEach { insert(it, ",") }
  }
}
