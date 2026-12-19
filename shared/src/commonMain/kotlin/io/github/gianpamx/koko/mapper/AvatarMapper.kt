package io.github.gianpamx.koko.mapper

import androidx.compose.ui.graphics.Color
import io.github.gianpamx.koko.designsystem.component.Avatar
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Participant

val AvatarColor.containerColor: Color get() = Color(container)

val AvatarColor.contentColor: Color get() = Color(content)

fun Participant.toAvatar() = Avatar(
  initials = initials,
  containerColor = color.containerColor,
  contentColor = color.contentColor,
)

/** How someone is called where there's little room. */
val Participant.firstName: String get() = name.trim().substringBefore(' ')
