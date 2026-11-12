package io.github.gianpamx.koko.mapper

import androidx.compose.ui.graphics.Color
import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Participant
import kotlin.test.Test
import kotlin.test.assertEquals

class AvatarMapperTest {
  @Test
  fun mapsArgbLongsToOpaqueColors() {
    assertEquals(Color(red = 0xFF, green = 0xD8, blue = 0xE4), AvatarColor.Pink.containerColor)
    assertEquals(Color(red = 0x3E, green = 0x00, blue = 0x1D), AvatarColor.Pink.contentColor)
  }

  @Test
  fun mapsAParticipantToAnAvatar() {
    assertEquals(
      Avatar("LM", AvatarColor.Blue.containerColor, AvatarColor.Blue.contentColor),
      Participant("luis", "Luis Méndez", AvatarColor.Blue).toAvatar(),
    )
  }
}
