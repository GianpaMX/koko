package io.github.gianpamx.koko.newgroup

import io.github.gianpamx.koko.domain.entity.GroupIcon
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.template_event
import koko.shared.generated.resources.template_event_hint
import koko.shared.generated.resources.template_home
import koko.shared.generated.resources.template_home_hint
import koko.shared.generated.resources.template_night_out
import koko.shared.generated.resources.template_night_out_hint
import koko.shared.generated.resources.template_trip
import koko.shared.generated.resources.template_trip_hint
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.StringResource

/** A starting point for a new group, offered on Welcome: New group opens with its icon and name. */
@Serializable
enum class GroupTemplate(val icon: GroupIcon, val title: StringResource, val hint: StringResource) {
  Trip(GroupIcon.Flight, Res.string.template_trip, Res.string.template_trip_hint),
  Home(GroupIcon.Home, Res.string.template_home, Res.string.template_home_hint),
  NightOut(GroupIcon.Restaurant, Res.string.template_night_out, Res.string.template_night_out_hint),
  Event(GroupIcon.Celebration, Res.string.template_event, Res.string.template_event_hint),
}

/** What New group starts with: a template's icon and name, or a blank form. */
data class NewGroupStart(val icon: GroupIcon = GroupIcon.Landscape, val name: String = "")
