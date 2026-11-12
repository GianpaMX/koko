package io.github.gianpamx.koko.designsystem.component

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.gianpamx.koko.designsystem.KokoTheme

/** An outlined badge with a currency code such as "MXN". */
@Composable
fun CurrencyBadge(code: String, modifier: Modifier = Modifier) {
  Box(
    modifier = modifier
      .heightIn(min = 24.dp)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
      .padding(horizontal = 8.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = code,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun CurrencyBadgePreviewContent() {
  Surface { CurrencyBadge("MXN", Modifier.padding(16.dp)) }
}

@Preview
@Composable
private fun CurrencyBadgeLightPreview() {
  KokoTheme(darkTheme = false) { CurrencyBadgePreviewContent() }
}

@Preview
@Composable
private fun CurrencyBadgeDarkPreview() {
  KokoTheme(darkTheme = true) { CurrencyBadgePreviewContent() }
}
