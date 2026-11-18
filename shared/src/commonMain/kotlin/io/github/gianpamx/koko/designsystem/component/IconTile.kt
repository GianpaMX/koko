package io.github.gianpamx.koko.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.gianpamx.koko.designsystem.KokoTheme
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.ic_landscape
import org.jetbrains.compose.resources.painterResource

/** A decorative icon on a rounded, tinted square: group icons, expense category icons. */
@Composable
fun IconTile(
  icon: Painter,
  modifier: Modifier = Modifier,
  containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
  contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
  size: Dp = 52.dp,
  iconSize: Dp = 28.dp,
  cornerRadius: Dp = 16.dp,
) {
  Box(
    modifier = modifier
      .size(size)
      .clip(RoundedCornerShape(cornerRadius))
      .background(containerColor),
    contentAlignment = Alignment.Center,
  ) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(iconSize), tint = contentColor)
  }
}

@Composable
private fun IconTilePreviewContent() {
  Surface { IconTile(painterResource(Res.drawable.ic_landscape), Modifier.padding(16.dp)) }
}

@Preview
@Composable
private fun IconTileLightPreview() {
  KokoTheme(darkTheme = false) { IconTilePreviewContent() }
}

@Preview
@Composable
private fun IconTileDarkPreview() {
  KokoTheme(darkTheme = true) { IconTilePreviewContent() }
}
