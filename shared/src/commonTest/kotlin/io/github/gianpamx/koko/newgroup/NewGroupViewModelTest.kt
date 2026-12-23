package io.github.gianpamx.koko.newgroup

import io.github.gianpamx.koko.FakeGroupRepository
import io.github.gianpamx.koko.FakeMeParticipantRepository
import io.github.gianpamx.koko.TestAppDispatchers
import io.github.gianpamx.koko.data.CurrencyRepository
import io.github.gianpamx.koko.domain.IdGenerator
import io.github.gianpamx.koko.domain.entity.AvatarColor
import io.github.gianpamx.koko.domain.entity.NumberLocale
import io.github.gianpamx.koko.domain.entity.ThemePreference
import io.github.gianpamx.koko.domain.entity.Group
import io.github.gianpamx.koko.domain.entity.GroupIcon
import io.github.gianpamx.koko.domain.entity.Participant
import io.github.gianpamx.koko.domain.repository.AppSettingsRepository
import io.github.gianpamx.koko.domain.usecase.CreateGroup
import io.github.gianpamx.koko.domain.usecase.GetDefaultCurrency
import io.github.gianpamx.koko.mapper.containerColor
import io.github.gianpamx.koko.mapper.drawable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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
class NewGroupViewModelTest {
  private val dispatcher = StandardTestDispatcher()
  private val repository = FakeGroupRepository()
  private var nextId = 0

  @BeforeTest
  fun setUp() = Dispatchers.setMain(dispatcher)

  @AfterTest
  fun tearDown() = Dispatchers.resetMain()

  private class FakeAppSettingsRepository(private val currency: String = "MXN") : AppSettingsRepository {
    override fun getDefaultCurrency() = currency
    override suspend fun setDefaultCurrency(code: String) = Unit
    override fun observeThemePreference(): Flow<ThemePreference> = flowOf(ThemePreference.System)
    override fun getThemePreference() = ThemePreference.System
    override suspend fun setThemePreference(preference: ThemePreference) = Unit
    override fun observeNumberLocale(): Flow<NumberLocale> = flowOf(NumberLocale.System)
    override fun getNumberLocale() = NumberLocale.System
    override suspend fun setNumberLocale(locale: NumberLocale) = Unit
    override fun getCrashReportsEnabled() = false
    override suspend fun setCrashReportsEnabled(enabled: Boolean) = Unit
  }

  private fun viewModel(
    start: NewGroupStart = NewGroupStart(),
    defaultCurrency: String = "MXN",
  ) = NewGroupViewModel(
    start,
    CreateGroup(repository, FakeMeParticipantRepository(), IdGenerator { "id2" }, IdGenerator { "id${nextId++}" }),
    GetDefaultCurrency(FakeAppSettingsRepository(defaultCurrency)),
    CurrencyRepository(),
    TestAppDispatchers(dispatcher),
  )

  private fun NewGroupViewModel.add(name: String) {
    onDraftNameChange(name)
    onAddParticipant()
  }

  private val NewGroupViewModel.keys get() = state.value.form.participants.map { it.key }

  @Test
  fun startsEmptyWithLandscapeAndMxn() {
    val viewModel = viewModel()
    val state = viewModel.state.value.form

    assertEquals("", state.name)
    assertEquals("", state.description)
    assertEquals(GroupIcon.Landscape.drawable, state.selectedIcon)
    assertEquals(listOf(GroupIcon.Landscape.name), state.icons.filter { it.selected }.map { it.key })
    assertEquals("MXN", state.selectedCurrency.code)
    assertEquals(emptyList(), state.participants)
    assertFalse(state.nameMissing)
    assertFalse(state.meMissing)
  }

  @Test
  fun startsWithTheDefaultCurrencyFromSettings() {
    val form = viewModel(defaultCurrency = "EUR").state.value.form

    assertEquals("EUR", form.selectedCurrency.code)
  }

  @Test
  fun offersTwentyCurrenciesSortedByCode() {
    val codes = viewModel().state.value.form.currencies.map { it.code }

    assertEquals(20, codes.size)
    assertEquals(codes.sorted(), codes)
  }

  @Test
  fun selectsIconAndCurrency() {
    val viewModel = viewModel()

    viewModel.onIconSelect(GroupIcon.Flight.name)
    viewModel.onCurrencySelect("EUR")

    assertEquals(GroupIcon.Flight.drawable, viewModel.state.value.form.selectedIcon)
    assertEquals("EUR", viewModel.state.value.form.selectedCurrency.code)
  }

  @Test
  fun addsParticipantsWithTheNextColorAndClearsTheDraft() {
    val viewModel = viewModel()

    viewModel.add("  Ana López ")
    viewModel.add("Luis")

    val participants = viewModel.state.value.form.participants
    assertEquals(listOf("Ana López", "Luis"), participants.map { it.name })
    assertEquals(listOf("Ana", "Luis"), participants.map { it.firstName })
    assertEquals(listOf("AL", "LU"), participants.map { it.avatar.initials })
    assertEquals(
      listOf(AvatarColor.Pink.containerColor, AvatarColor.Blue.containerColor),
      participants.map { it.avatar.containerColor },
    )
    assertEquals("", viewModel.state.value.form.draftName)
    assertEquals(AvatarColor.Green.containerColor, viewModel.state.value.form.draftAvatar.containerColor)
  }

  @Test
  fun ignoresABlankDraft() {
    val viewModel = viewModel()

    viewModel.add("   ")

    assertEquals(emptyList(), viewModel.state.value.form.participants)
  }

  @Test
  fun previewsTheDraftInitials() {
    val viewModel = viewModel()

    viewModel.onDraftNameChange("Sofía Ruiz")

    assertEquals("SR", viewModel.state.value.form.draftAvatar.initials)
  }

  @Test
  fun cyclesAColorAndWrapsAround() {
    val viewModel = viewModel()
    viewModel.add("Ana")
    val key = viewModel.keys.single()

    viewModel.onCycleColor(key)
    assertEquals(AvatarColor.Blue.containerColor, viewModel.state.value.form.participants[0].avatar.containerColor)

    repeat(AvatarColor.entries.size - 1) { viewModel.onCycleColor(key) }
    assertEquals(AvatarColor.Pink.containerColor, viewModel.state.value.form.participants[0].avatar.containerColor)
  }

  @Test
  fun theFirstParticipantAddedIsMe() {
    val viewModel = viewModel()
    viewModel.add("Ana")
    viewModel.add("Luis")

    assertEquals(listOf(true, false), viewModel.state.value.form.participants.map { it.isMe })
  }

  @Test
  fun createMarksWhatIsMissingInsteadOfCreating() = runTest(dispatcher) {
    val viewModel = viewModel()
    assertTrue(viewModel.state.value.canCreate, "Create stays tappable")

    viewModel.onCreate()
    advanceUntilIdle()
    assertTrue(viewModel.state.value.form.nameMissing)
    assertTrue(viewModel.state.value.form.meMissing)
    assertEquals(1, viewModel.state.value.form.failedSubmits)

    viewModel.onNameChange("Trip")
    viewModel.onCreate()
    advanceUntilIdle()
    assertFalse(viewModel.state.value.form.nameMissing)
    assertTrue(viewModel.state.value.form.meMissing, "nobody is me yet")
    assertEquals(2, viewModel.state.value.form.failedSubmits)
    assertEquals(emptyList(), repository.created)
    assertNull(viewModel.state.value.createdGroupId)

    viewModel.add("Ana")
    assertFalse(viewModel.state.value.form.meMissing)
  }

  @Test
  fun removingMeClearsMe() {
    val viewModel = viewModel()
    viewModel.onNameChange("Trip")
    viewModel.add("Ana")
    viewModel.add("Luis")
    val (ana, luis) = viewModel.keys
    viewModel.onMeSelect(ana)

    viewModel.onRemoveParticipant(ana)

    assertEquals(listOf(luis), viewModel.keys)
    assertTrue(viewModel.state.value.form.participants.none { it.isMe })
  }

  @Test
  fun createsTheGroupAndReportsItsId() = runTest(dispatcher) {
    val viewModel = viewModel()
    viewModel.onIconSelect(GroupIcon.Restaurant.name)
    viewModel.onNameChange(" Tacos ")
    viewModel.onDescriptionChange("Friday dinner")
    viewModel.onCurrencySelect("USD")
    viewModel.add("Ana López")
    viewModel.add("Luis Méndez")
    viewModel.onMeSelect(viewModel.keys[1])

    viewModel.onCreate()
    assertFalse(viewModel.state.value.canCreate, "can't create twice while saving")
    assertNull(viewModel.state.value.createdGroupId)
    advanceUntilIdle()

    val expected = Group(
      id = "id2",
      name = "Tacos",
      description = "Friday dinner",
      icon = GroupIcon.Restaurant,
      currency = "USD",
      participants = listOf(
        Participant("id0", "Ana López", AvatarColor.Pink),
        Participant("id1", "Luis Méndez", AvatarColor.Blue),
      ),
      meParticipantId = "id1",
    )
    assertEquals(listOf(expected), repository.created)
    assertEquals("id2", viewModel.state.value.createdGroupId)
  }

  @Test
  fun doesNothingWhenItCannotCreate() = runTest(dispatcher) {
    val viewModel = viewModel()
    viewModel.add("Ana")

    viewModel.onCreate()
    advanceUntilIdle()

    assertEquals(emptyList(), repository.created)
    assertNull(viewModel.state.value.createdGroupId)
  }

  @Test
  fun aStartingPointFillsInItsIconAndNameWithNobodyInIt() = runTest(dispatcher) {
    val form = viewModel(NewGroupStart(GroupIcon.Flight, "Trip")).state.value.form

    assertEquals(GroupIcon.Flight.drawable, form.selectedIcon)
    assertEquals("Trip", form.name)
    assertEquals(emptyList(), form.participants)
  }
}
