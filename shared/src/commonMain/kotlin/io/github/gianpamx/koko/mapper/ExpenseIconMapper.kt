package io.github.gianpamx.koko.mapper

import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.ic_bed
import koko.shared.generated.resources.ic_confirmation_number
import koko.shared.generated.resources.ic_flight
import koko.shared.generated.resources.ic_local_bar
import koko.shared.generated.resources.ic_local_gas_station
import koko.shared.generated.resources.ic_receipt_long
import koko.shared.generated.resources.ic_restaurant
import koko.shared.generated.resources.ic_shopping_cart
import org.jetbrains.compose.resources.DrawableResource

/** Exhaustive on purpose: adding an [ExpenseIcon] won't compile until it has a drawable. */
val ExpenseIcon.drawable: DrawableResource
  get() = when (this) {
    ExpenseIcon.Receipt -> Res.drawable.ic_receipt_long
    ExpenseIcon.Ticket -> Res.drawable.ic_confirmation_number
    ExpenseIcon.Drinks -> Res.drawable.ic_local_bar
    ExpenseIcon.Gas -> Res.drawable.ic_local_gas_station
    ExpenseIcon.Restaurant -> Res.drawable.ic_restaurant
    ExpenseIcon.Lodging -> Res.drawable.ic_bed
    ExpenseIcon.Groceries -> Res.drawable.ic_shopping_cart
    ExpenseIcon.Travel -> Res.drawable.ic_flight
  }
