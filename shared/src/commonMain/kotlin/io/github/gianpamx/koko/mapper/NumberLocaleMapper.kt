package io.github.gianpamx.koko.mapper

import io.github.gianpamx.koko.domain.entity.NumberLocale
import io.github.gianpamx.koko.settings.NumberLocaleOption

fun NumberLocale.toOption() = NumberLocaleOption(key = name, tag = tag, name = displayName)
