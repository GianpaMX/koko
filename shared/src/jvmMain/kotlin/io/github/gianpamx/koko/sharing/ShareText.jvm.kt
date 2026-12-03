package io.github.gianpamx.koko.sharing

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

@Composable
actual fun rememberShareText(): (text: String) -> ShareResult = remember {
  { text ->
    Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
    ShareResult.Copied
  }
}
