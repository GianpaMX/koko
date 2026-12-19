package io.github.gianpamx.koko.mapper

import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import koko.shared.generated.resources.Res
import koko.shared.generated.resources.ic_bed
import koko.shared.generated.resources.ic_celebration
import koko.shared.generated.resources.ic_confirmation_number
import koko.shared.generated.resources.ic_directions_car
import koko.shared.generated.resources.ic_flight
import koko.shared.generated.resources.ic_local_bar
import koko.shared.generated.resources.ic_local_cafe
import koko.shared.generated.resources.ic_local_gas_station
import koko.shared.generated.resources.ic_local_parking
import koko.shared.generated.resources.ic_local_taxi
import koko.shared.generated.resources.ic_movie
import koko.shared.generated.resources.ic_music_note
import koko.shared.generated.resources.ic_receipt_long
import koko.shared.generated.resources.ic_restaurant
import koko.shared.generated.resources.ic_shopping_cart
import koko.shared.generated.resources.ic_sports_tennis
import koko.shared.generated.resources.ic_train
import koko.shared.generated.resources.expense_icon_car
import koko.shared.generated.resources.expense_icon_coffee
import koko.shared.generated.resources.expense_icon_drinks
import koko.shared.generated.resources.expense_icon_food
import koko.shared.generated.resources.expense_icon_gas
import koko.shared.generated.resources.expense_icon_general
import koko.shared.generated.resources.expense_icon_groceries
import koko.shared.generated.resources.expense_icon_lodging
import koko.shared.generated.resources.expense_icon_movies
import koko.shared.generated.resources.expense_icon_music
import koko.shared.generated.resources.expense_icon_parking
import koko.shared.generated.resources.expense_icon_party
import koko.shared.generated.resources.expense_icon_sports
import koko.shared.generated.resources.expense_icon_taxi
import koko.shared.generated.resources.expense_icon_tickets
import koko.shared.generated.resources.expense_icon_transit
import koko.shared.generated.resources.expense_icon_travel
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

/** Exhaustive on purpose: adding an [ExpenseIcon] won't compile until it has a drawable. */
val ExpenseIcon.drawable: DrawableResource
  get() = when (this) {
    ExpenseIcon.Receipt -> Res.drawable.ic_receipt_long
    ExpenseIcon.Restaurant -> Res.drawable.ic_restaurant
    ExpenseIcon.Coffee -> Res.drawable.ic_local_cafe
    ExpenseIcon.Drinks -> Res.drawable.ic_local_bar
    ExpenseIcon.Groceries -> Res.drawable.ic_shopping_cart
    ExpenseIcon.Lodging -> Res.drawable.ic_bed
    ExpenseIcon.Travel -> Res.drawable.ic_flight
    ExpenseIcon.Transit -> Res.drawable.ic_train
    ExpenseIcon.Taxi -> Res.drawable.ic_local_taxi
    ExpenseIcon.Car -> Res.drawable.ic_directions_car
    ExpenseIcon.Gas -> Res.drawable.ic_local_gas_station
    ExpenseIcon.Parking -> Res.drawable.ic_local_parking
    ExpenseIcon.Ticket -> Res.drawable.ic_confirmation_number
    ExpenseIcon.Movies -> Res.drawable.ic_movie
    ExpenseIcon.Music -> Res.drawable.ic_music_note
    ExpenseIcon.Party -> Res.drawable.ic_celebration
    ExpenseIcon.Sports -> Res.drawable.ic_sports_tennis
  }

/** What the icon menu shows next to the icon, and what a screen reader says for it. */
val ExpenseIcon.label: StringResource
  get() = when (this) {
    ExpenseIcon.Receipt -> Res.string.expense_icon_general
    ExpenseIcon.Restaurant -> Res.string.expense_icon_food
    ExpenseIcon.Coffee -> Res.string.expense_icon_coffee
    ExpenseIcon.Drinks -> Res.string.expense_icon_drinks
    ExpenseIcon.Groceries -> Res.string.expense_icon_groceries
    ExpenseIcon.Lodging -> Res.string.expense_icon_lodging
    ExpenseIcon.Travel -> Res.string.expense_icon_travel
    ExpenseIcon.Transit -> Res.string.expense_icon_transit
    ExpenseIcon.Taxi -> Res.string.expense_icon_taxi
    ExpenseIcon.Car -> Res.string.expense_icon_car
    ExpenseIcon.Gas -> Res.string.expense_icon_gas
    ExpenseIcon.Parking -> Res.string.expense_icon_parking
    ExpenseIcon.Ticket -> Res.string.expense_icon_tickets
    ExpenseIcon.Movies -> Res.string.expense_icon_movies
    ExpenseIcon.Music -> Res.string.expense_icon_music
    ExpenseIcon.Party -> Res.string.expense_icon_party
    ExpenseIcon.Sports -> Res.string.expense_icon_sports
  }
