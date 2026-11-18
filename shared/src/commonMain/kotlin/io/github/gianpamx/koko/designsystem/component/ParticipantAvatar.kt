package io.github.gianpamx.koko.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.gianpamx.koko.designsystem.KokoTheme
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.participants_count
import org.jetbrains.compose.resources.pluralStringResource

/** What an avatar draws. Map a domain `Participant` to one with `toAvatar()`. */
data class Avatar(
  val initials: String,
  val containerColor: Color,
  val contentColor: Color,
)

/**
 * A circle with initials. [borderColor] should be the color of whatever the avatar sits on, so
 * overlapping avatars read as separate. Pass `borderWidth = 0.dp` for an avatar that stands alone.
 */
@Composable
fun ParticipantAvatar(
  initials: String,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
  size: Dp = 28.dp,
  borderColor: Color = MaterialTheme.colorScheme.surface,
  borderWidth: Dp = 2.dp,
) {
  Box(
    modifier = modifier
      .size(size)
      // The ring is a filled circle under the avatar rather than a border drawn over it, so the
      // avatar color can't bleed through the ring's antialiased outer edge.
      .then(if (borderWidth > 0.dp) Modifier.background(borderColor, CircleShape) else Modifier)
      .padding(borderWidth)
      .background(containerColor, CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    // Sized from the avatar, not the user's font scale, so the initials always fit the circle.
    val fontSize = with(LocalDensity.current) { (size * 0.36f).toSp() }
    Text(
      text = initials,
      color = contentColor,
      style = TextStyle(fontSize = fontSize, fontWeight = FontWeight.SemiBold),
      maxLines = 1,
    )
  }
}

/** Overlapping avatars for the first [max] of [avatars], then a "+N" bubble for the rest. */
@Composable
fun AvatarStack(
  avatars: List<Avatar>,
  modifier: Modifier = Modifier,
  max: Int = 4,
  size: Dp = 28.dp,
  borderColor: Color = MaterialTheme.colorScheme.surface,
  borderWidth: Dp = 2.dp,
) {
  val description =
    pluralStringResource(Res.plurals.participants_count, avatars.size, avatars.size)
  Row(
    modifier = modifier.clearAndSetSemantics { contentDescription = description },
    horizontalArrangement = Arrangement.spacedBy(-(size * 2 / 7)),
  ) {
    avatars.take(max).forEach { avatar ->
      ParticipantAvatar(
        initials = avatar.initials,
        containerColor = avatar.containerColor,
        contentColor = avatar.contentColor,
        size = size,
        borderColor = borderColor,
        borderWidth = borderWidth,
      )
    }
    val overflow = avatars.size - max
    if (overflow > 0) {
      ParticipantAvatar(
        initials = "+$overflow",
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        size = size,
        borderColor = borderColor,
        borderWidth = borderWidth,
      )
    }
  }
}

private val PreviewAvatars = listOf(
  Avatar("AL", Color(0xFFFFD8E4), Color(0xFF3E001D)),
  Avatar("LM", Color(0xFFD3E3FD), Color(0xFF041E49)),
  Avatar("SR", Color(0xFFC4EED0), Color(0xFF0A3818)),
  Avatar("DP", Color(0xFFFFDDB3), Color(0xFF3D2400)),
  Avatar("MA", Color(0xFFE8DEF8), Color(0xFF21005D)),
  Avatar("TV", Color(0xFFC2E7FF), Color(0xFF001D35)),
)

@Composable
private fun AvatarStackPreviewContent() {
  Surface { AvatarStack(PreviewAvatars, Modifier.padding(16.dp)) }
}

@Preview
@Composable
private fun AvatarStackLightPreview() {
  KokoTheme(darkTheme = false) { AvatarStackPreviewContent() }
}

@Preview
@Composable
private fun AvatarStackDarkPreview() {
  KokoTheme(darkTheme = true) { AvatarStackPreviewContent() }
}
