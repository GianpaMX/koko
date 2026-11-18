package io.github.gianpamx.koko.mapper

import io.github.gianpamx.koko.domain.entity.GroupIcon
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.group_icon_car
import koko.shared.generated.resources.group_icon_food
import koko.shared.generated.resources.group_icon_home
import koko.shared.generated.resources.group_icon_outdoors
import koko.shared.generated.resources.group_icon_party
import koko.shared.generated.resources.group_icon_shopping
import koko.shared.generated.resources.group_icon_sports
import koko.shared.generated.resources.group_icon_travel
import koko.shared.generated.resources.ic_celebration
import koko.shared.generated.resources.ic_directions_car
import koko.shared.generated.resources.ic_flight
import koko.shared.generated.resources.ic_home
import koko.shared.generated.resources.ic_landscape
import koko.shared.generated.resources.ic_restaurant
import koko.shared.generated.resources.ic_shopping_cart
import koko.shared.generated.resources.ic_sports_tennis
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

/** Exhaustive on purpose: adding a [GroupIcon] won't compile until it has a drawable. */
val GroupIcon.drawable: DrawableResource
  get() = when (this) {
    GroupIcon.Landscape -> Res.drawable.ic_landscape
    GroupIcon.Home -> Res.drawable.ic_home
    GroupIcon.Flight -> Res.drawable.ic_flight
    GroupIcon.Restaurant -> Res.drawable.ic_restaurant
    GroupIcon.SportsTennis -> Res.drawable.ic_sports_tennis
    GroupIcon.Celebration -> Res.drawable.ic_celebration
    GroupIcon.DirectionsCar -> Res.drawable.ic_directions_car
    GroupIcon.ShoppingCart -> Res.drawable.ic_shopping_cart
  }

/** What a screen reader says for the icon in the icon picker. */
val GroupIcon.label: StringResource
  get() = when (this) {
    GroupIcon.Landscape -> Res.string.group_icon_outdoors
    GroupIcon.Home -> Res.string.group_icon_home
    GroupIcon.Flight -> Res.string.group_icon_travel
    GroupIcon.Restaurant -> Res.string.group_icon_food
    GroupIcon.SportsTennis -> Res.string.group_icon_sports
    GroupIcon.Celebration -> Res.string.group_icon_party
    GroupIcon.DirectionsCar -> Res.string.group_icon_car
    GroupIcon.ShoppingCart -> Res.string.group_icon_shopping
  }
