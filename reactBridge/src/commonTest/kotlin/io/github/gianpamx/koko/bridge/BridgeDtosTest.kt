package io.github.gianpamx.koko.bridge

import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Expense
import io.github.gianpamx.koko.domain.entity.ExpenseIcon
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Money
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.entity.Payer
import io.github.gianpamx.koko.domain.entity.SyncStatus
import io.github.gianpamx.koko.domain.usecase.DraftPayer
import io.github.gianpamx.koko.domain.usecase.EditedParticipant
import io.github.gianpamx.koko.domain.usecase.ExpenseDetails
import io.github.gianpamx.koko.domain.usecase.ExpenseDraft
import io.github.gianpamx.koko.domain.usecase.GroupEdit
import kotlinx.datetime.LocalDate
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

/** The JSON here is what `reactApp/src/types.ts` describes: change both together. */
class BridgeDtosTest {
  private val group = Group(
    id = "oaxaca",
    name = "Oaxaca",
    description = "",
    icon = GroupIcon.Landscape,
    currency = "MXN",
    participants = listOf(Participant("ana", "Ana López", AvatarColor.Pink)),
    meParticipantId = null,
  )
  private val expense = Expense(
    id = "mezcal",
    groupId = "oaxaca",
    name = "Mezcal",
    icon = ExpenseIcon.Drinks,
    date = LocalDate(2024, 11, 8),
    payers = listOf(Payer("ana", Money(99_999_999_999_999, "MXN"))),
    beneficiaryIds = listOf("ana"),
    syncStatus = SyncStatus.Pending,
  )

  @Test
  fun expenseDetailsSurviveTheRoundTrip() {
    val dto = ExpenseDetails(group, expense).toDto()
    assertEquals(dto, Json.decodeFromString<ExpenseDetailsDto>(Json.encodeToString(dto)))
  }

  @Test
  fun writesWhatReactReads() {
    val json = Json.encodeToJsonElement(ExpenseDetailsDto.serializer(), ExpenseDetails(group, expense).toDto()).jsonObject
    val written = json.getValue("expense").jsonObject

    assertEquals("2024-11-08", written.getValue("date").jsonPrimitive.content)
    assertEquals("Drinks", written.getValue("icon").jsonPrimitive.content)
    assertEquals("Pending", written.getValue("syncStatus").jsonPrimitive.content)
    assertEquals("99999999999999", written.getValue("total").jsonObject.getValue("minorUnits").jsonPrimitive.content)
    val participant = json.getValue("group").jsonObject.getValue("participants").jsonArray.single().jsonObject
    assertEquals("AL", participant.getValue("initials").jsonPrimitive.content)
  }

  @Test
  fun readsAnExpenseDraftFromReact() {
    val input = Json.decodeFromString<ExpenseDraftInput>(
      """{"groupId":"oaxaca","name":"Mezcal","icon":"Drinks","date":"2024-11-08",
        "payers":[{"participantId":"ana","minorUnits":1050}],"beneficiaryIds":["ana"]}""",
    )
    assertEquals(
      ExpenseDraft("oaxaca", "Mezcal", ExpenseIcon.Drinks, LocalDate(2024, 11, 8), listOf(DraftPayer("ana", 1050)), setOf("ana")),
      input.toDomain(),
    )
  }

  @Test
  fun readsAGroupEditFromReact() {
    val input = Json.decodeFromString<GroupEditInput>(
      """{"id":"oaxaca","name":"Oaxaca","description":"","icon":"Landscape","currency":"MXN",
        "participants":[{"id":"ana","name":"Ana","color":"Pink"},{"id":null,"name":"Luis","color":"Blue"}],"meIndex":0}""",
    )
    assertEquals(
      GroupEdit(
        "oaxaca", "Oaxaca", "", GroupIcon.Landscape, "MXN",
        listOf(EditedParticipant("ana", "Ana", AvatarColor.Pink), EditedParticipant(null, "Luis", AvatarColor.Blue)),
        0,
      ),
      input.toDomain(),
    )
  }
}
