package io.github.gianpamx.koko.mapper

import io.github.gianpamx.koko.designsystem.component.MoneyAmount
import io.github.gianpamx.koko.domain.entity.Money
import org.jetbrains.compose.resources.StringResource

/** No formatting here: the composable formats it with `MoneyAmount.format()`. */
fun Money.toMoneyAmount(symbol: StringResource?) = MoneyAmount(minorUnits, currency, symbol)
