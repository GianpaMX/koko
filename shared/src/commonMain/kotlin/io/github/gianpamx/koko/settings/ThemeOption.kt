package io.github.gianpamx.koko.settings

import koko.shared.generated.resources.Res
import koko.shared.generated.resources.settings_theme_dark
import koko.shared.generated.resources.settings_theme_light
import koko.shared.generated.resources.settings_theme_system
import org.jetbrains.compose.resources.StringResource

/** A choice in the theme field, in the order it's listed. */
enum class ThemeOption(val label: StringResource) {
  System(Res.string.settings_theme_system),
  Light(Res.string.settings_theme_light),
  Dark(Res.string.settings_theme_dark),
}
