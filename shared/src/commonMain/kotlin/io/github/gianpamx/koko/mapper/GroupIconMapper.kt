package io.github.gianpamx.koko.mapper

import io.github.gianpamx.koko.domain.entity.GroupIcon
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.ic_flight
import koko.shared.generated.resources.ic_home
import koko.shared.generated.resources.ic_landscape
import koko.shared.generated.resources.ic_sports_tennis
import org.jetbrains.compose.resources.DrawableResource

/** Exhaustive on purpose: adding a [GroupIcon] won't compile until it has a drawable. */
val GroupIcon.drawable: DrawableResource
  get() = when (this) {
    GroupIcon.Landscape -> Res.drawable.ic_landscape
    GroupIcon.Home -> Res.drawable.ic_home
    GroupIcon.Flight -> Res.drawable.ic_flight
    GroupIcon.SportsTennis -> Res.drawable.ic_sports_tennis
  }
