package io.github.gianpamx.koko.editgroup

import io.github.gianpamx.koko.FakeExpenseRepository
import io.github.gianpamx.koko.FakeGroupRepository
import io.github.gianpamx.koko.FakeMeParticipantRepository
import io.github.gianpamx.koko.FakeSettlementRepository
import io.github.gianpamx.koko.MyUid
import io.github.gianpamx.koko.TestAppDispatchers
import io.github.gianpamx.koko.testExpense
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.domain.IdGenerator
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Member
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.usecase.DeleteGroup
import io.github.gianpamx.koko.domain.usecase.GetGroupMembers
import io.github.gianpamx.koko.domain.usecase.RemoveMember
import io.github.gianpamx.koko.domain.usecase.ResetInviteLink
import io.github.gianpamx.koko.domain.usecase.GetGroupForEdit
import io.github.gianpamx.koko.domain.usecase.UpdateGroup
import io.github.gianpamx.koko.mapper.containerColor
import io.github.gianpamx.koko.mapper.drawable
import io.github.gianpamx.koko.mapper.toAvatar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class EditGroupViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  private val ana = Participant("ana", "Ana López", AvatarColor.Pink)
  private val luis = Participant("luis", "Luis Méndez", AvatarColor.Blue)
  private val sofia = Participant("sofia", "Sofía Ruiz", AvatarColor.Green)
  private val trip = Group(
    id = "trip",
    name = "Oaxaca road trip",
    description = "Long weekend",
    icon = GroupIcon.Landscape,
    currency = "EUR",
    participants = listOf(ana, luis, sofia),
    meParticipantId = luis.id,
  )
  // Sofía has no expenses, so she's the only one who can be removed.
  private val repository = FakeGroupRepository(listOf(trip))
  private val settlementRepository = FakeSettlementRepository()
  private val meParticipantRepository = FakeMeParticipantRepository(mapOf(trip.id to ana.id))
  private val expenseRepository = FakeExpenseRepository(
    listOf(testExpense("dinner", trip.id, 1_000, payerId = ana.id, beneficiaryIds = listOf(luis.id))),
  )
  private var nextId = 0

  @BeforeTest
  fun setUp() = Dispatchers.setMain(dispatcher)

  @AfterTest
  fun tearDown() = Dispatchers.resetMain()

  private fun viewModel(groupId: String = trip.id) = EditGroupViewModel(
    groupId,
    GetGroupForEdit(repository, expenseRepository, settlementRepository),
    UpdateGroup(repository, meParticipantRepository, expenseRepository, settlementRepository, IdGenerator { "new${nextId++}" }),
    DeleteGroup(repository, meParticipantRepository),
    GetGroupMembers(repository),
    RemoveMember(repository),
    ResetInviteLink(repository),
    CurrencyRepository(),
    TestAppDispatchers(dispatcher),
  )

  private fun TestScope.loaded() = viewModel().also { advanceUntilIdle() }

  private val EditGroupViewModel.form get() = state.value.form!!
  private fun EditGroupViewModel.key(name: String) = form.participants.first { it.name == name }.key

  @Test
  fun startsEmptyUntilLoaded() = runTest(dispatcher) {
    val viewModel = viewModel()

    assertNull(viewModel.state.value.form)
    assertFalse(viewModel.state.value.canSave)
  }

  @Test
  fun prefillsTheGroupAndLocksParticipantsWithExpenses() = runTest(dispatcher) {
    val viewModel = loaded()
    val form = viewModel.form

    assertEquals("Oaxaca road trip", form.name)
    assertEquals("Long weekend", form.description)
    assertEquals(GroupIcon.Landscape.drawable, form.selectedIcon)
    assertEquals("EUR", form.selectedCurrency.code)
    assertEquals(listOf("Ana López", "Luis Méndez", "Sofía Ruiz"), form.participants.map { it.name })
    assertEquals(listOf(false, true, false), form.participants.map { it.isMe })
    assertEquals(listOf(false, false, true), form.participants.map { it.removable })
    assertEquals(AvatarColor.Orange.containerColor, form.draftAvatar.containerColor)
    assertEquals("Oaxaca road trip", viewModel.state.value.groupName)
    assertTrue(viewModel.state.value.canSave)
  }

  @Test
  fun keepsLockedParticipantsButRemovesOthers() = runTest(dispatcher) {
    val viewModel = loaded()

    viewModel.onRemoveParticipant(viewModel.key("Ana López"))
    viewModel.onRemoveParticipant(viewModel.key("Sofía Ruiz"))

    assertEquals(listOf("Ana López", "Luis Méndez"), viewModel.form.participants.map { it.name })
  }

  @Test
  fun addedParticipantsCanBeRemoved() = runTest(dispatcher) {
    val viewModel = loaded()
    viewModel.onDraftNameChange("Marta Gil")
    viewModel.onAddParticipant()

    val marta = viewModel.form.participants.last()
    assertEquals("Marta Gil", marta.name)
    assertTrue(marta.removable)

    viewModel.onRemoveParticipant(marta.key)
    assertEquals(3, viewModel.form.participants.size)
  }

  @Test
  fun changingMeMovesTheYouBadge() = runTest(dispatcher) {
    val viewModel = loaded()

    viewModel.onMeSelect(viewModel.key("Ana López"))

    assertEquals(listOf(true, false, false), viewModel.form.participants.map { it.isMe })
  }

  @Test
  fun saveWithABlankNameMarksItInsteadOfSaving() = runTest(dispatcher) {
    val viewModel = loaded()

    viewModel.onNameChange("  ")
    viewModel.onSave()
    advanceUntilIdle()

    assertTrue(viewModel.form.nameMissing)
    assertFalse(viewModel.form.meMissing)
    assertEquals(emptyList(), repository.updated)
    assertTrue(viewModel.state.value.canSave, "Save stays tappable")
  }

  @Test
  fun savesTheChangesAndReportsSaved() = runTest(dispatcher) {
    val viewModel = loaded()
    viewModel.onNameChange(" Oaxaca ")
    viewModel.onIconSelect(GroupIcon.Flight.name)
    viewModel.onCurrencySelect("MXN")
    viewModel.onCycleColor(viewModel.key("Ana López"))
    viewModel.onRemoveParticipant(viewModel.key("Sofía Ruiz"))
    viewModel.onDraftNameChange("Marta Gil")
    viewModel.onAddParticipant()
    viewModel.onMeSelect(viewModel.key("Marta Gil"))

    viewModel.onSave()
    assertFalse(viewModel.state.value.canSave, "can't save twice while saving")
    advanceUntilIdle()

    val expected = trip.copy(
      name = "Oaxaca",
      icon = GroupIcon.Flight,
      currency = "MXN",
      participants = listOf(
        ana.copy(color = AvatarColor.Blue),
        luis,
        Participant("new0", "Marta Gil", AvatarColor.Green),
      ),
      meParticipantId = "new0",
    )
    assertEquals(listOf(expected), repository.updated)
    assertEquals(EditGroupViewModel.Result.Saved, viewModel.state.value.result)
  }

  @Test
  fun cancellingDeleteKeepsTheGroup() = runTest(dispatcher) {
    val viewModel = loaded()

    viewModel.onDeleteClick()
    assertTrue(viewModel.state.value.isDeleteDialogVisible)
    viewModel.onDeleteDismiss()
    advanceUntilIdle()

    assertFalse(viewModel.state.value.isDeleteDialogVisible)
    assertEquals(mapOf(trip.id to ana.id), meParticipantRepository.ids.value)
    assertNull(viewModel.state.value.result)
  }

  @Test
  fun confirmingDeleteForgetsTheGroupOnThisDeviceAndReportsDeleted() = runTest(dispatcher) {
    val viewModel = loaded()

    viewModel.onDeleteClick()
    viewModel.onDeleteConfirm()
    advanceUntilIdle()

    assertEquals(emptyMap(), meParticipantRepository.ids.value)
    // The group and its expenses stay stored for everyone else in it.
    assertEquals(emptyList(), repository.deleted)
    assertEquals(1, expenseRepository.expenses.value.size)
    assertFalse(viewModel.state.value.isDeleteDialogVisible)
    assertEquals(EditGroupViewModel.Result.Deleted, viewModel.state.value.result)
  }

  @Test
  fun reportsNotFoundForAMissingGroup() = runTest(dispatcher) {
    val viewModel = viewModel(groupId = "nope")
    advanceUntilIdle()

    assertNull(viewModel.state.value.form)
    assertEquals(EditGroupViewModel.Result.NotFound, viewModel.state.value.result)
  }

  @Test
  fun onlyTheOwnerSeesWhoHasAccess() = runTest(dispatcher) {
    assertNull(loaded().state.value.access)

    repository.groups.value = listOf(trip.copy(isOwner = true))
    repository.members.value = mapOf(
      "trip" to listOf(Member("new-uid", null, isMe = false), Member("ana-uid", ana.id, isMe = false), Member(MyUid, luis.id, isMe = true)),
    )

    assertEquals(
      listOf(
        EditGroupViewModel.MemberItem(MyUid, "Luis Méndez", luis.toAvatar(), isMe = true),
        EditGroupViewModel.MemberItem("ana-uid", "Ana López", ana.toAvatar(), isMe = false),
        EditGroupViewModel.MemberItem("new-uid", null, null, isMe = false),
      ),
      loaded().state.value.access?.members,
    )
  }

  @Test
  fun theOwnerRemovesSomeoneAfterConfirming() = runTest(dispatcher) {
    repository.groups.value = listOf(trip.copy(isOwner = true))
    repository.members.value = mapOf("trip" to listOf(Member(MyUid, luis.id, isMe = true), Member("ana-uid", ana.id, isMe = false)))
    val viewModel = loaded()

    viewModel.onRemoveMemberClick(MyUid) // Not themselves.
    assertNull(viewModel.state.value.access?.memberToRemove)
    viewModel.onRemoveMemberClick("ana-uid")
    assertEquals("Ana López", viewModel.state.value.access?.memberToRemove?.name)
    viewModel.onRemoveMemberConfirm()
    advanceUntilIdle()

    assertEquals(listOf("trip" to "ana-uid"), repository.removedMembers)
    assertEquals(listOf(MyUid), viewModel.state.value.access?.members?.map { it.uid })
  }

  @Test
  fun theOwnerResetsTheLinkAfterConfirming() = runTest(dispatcher) {
    repository.groups.value = listOf(trip.copy(isOwner = true))
    val viewModel = loaded()

    viewModel.onResetLinkClick()
    viewModel.onResetLinkDismiss()
    viewModel.onResetLinkConfirm()
    advanceUntilIdle()
    assertTrue(repository.resetInvites.isEmpty())

    viewModel.onResetLinkClick()
    assertTrue(viewModel.state.value.access?.isResetDialogVisible == true)
    viewModel.onResetLinkConfirm()
    advanceUntilIdle()

    assertEquals(listOf("trip"), repository.resetInvites)
    assertTrue(viewModel.state.value.access?.wasReset == true)
  }

  @Test
  fun deletingTheGroupLeavesIt() = runTest(dispatcher) {
    val viewModel = loaded()

    viewModel.onDeleteClick()
    viewModel.onDeleteConfirm()
    advanceUntilIdle()

    assertEquals(listOf("trip"), repository.left)
    assertEquals(EditGroupViewModel.Result.Deleted, viewModel.state.value.result)
  }
}
