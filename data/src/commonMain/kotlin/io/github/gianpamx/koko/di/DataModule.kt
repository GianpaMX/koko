package io.github.gianpamx.koko.di

import com.russhwolf.settings.Settings
import io.github.gianpamx.koko.AppDispatchers
import io.github.gianpamx.koko.DefaultAppDispatchers
import io.github.gianpamx.koko.ToLocal
import io.github.gianpamx.koko.Today
import io.github.gianpamx.koko.data.FirebaseAuthRepository
import io.github.gianpamx.koko.data.FirestoreActivityLog
import io.github.gianpamx.koko.data.FirestoreActivityRepository
import io.github.gianpamx.koko.data.FirestoreExpenseRepository
import io.github.gianpamx.koko.data.FirestoreGroupRepository
import io.github.gianpamx.koko.data.FirestoreIdGenerator
import io.github.gianpamx.koko.data.FirestoreSettlementRepository
import io.github.gianpamx.koko.data.SettingsAppSettingsRepository
import io.github.gianpamx.koko.data.SettingsLastOpenedGroupRepository
import io.github.gianpamx.koko.data.SettingsMeParticipantRepository
import io.github.gianpamx.koko.data.firestore.FirestoreCollections
import io.github.gianpamx.koko.data.firestore.FirestoreWrites
import io.github.gianpamx.koko.domain.IdGenerator
import io.github.gianpamx.koko.domain.repository.ActivityRepository
import io.github.gianpamx.koko.domain.repository.AppSettingsRepository
import io.github.gianpamx.koko.domain.repository.AuthRepository
import io.github.gianpamx.koko.domain.repository.ExpenseRepository
import io.github.gianpamx.koko.domain.repository.GroupRepository
import io.github.gianpamx.koko.domain.repository.LastOpenedGroupRepository
import io.github.gianpamx.koko.domain.repository.MeParticipantRepository
import io.github.gianpamx.koko.domain.repository.SettlementRepository
import io.github.gianpamx.koko.firebase.linkHostOrNull
import io.github.gianpamx.koko.sharing.GroupLinks
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * The app's infrastructure and repository bindings: Firebase-backed repositories, device storage,
 * dispatchers, clocks and ID generators. Use cases live in [domainModule].
 */
val dataModule = module {
  single<AppDispatchers> { DefaultAppDispatchers }
  // The device's key-value storage, for what stays on this device (who "me" is per group).
  single<Settings> { Settings() }
  single<MeParticipantRepository> { SettingsMeParticipantRepository(get()) }
  single<AppSettingsRepository> { SettingsAppSettingsRepository(get()) }
  single<LastOpenedGroupRepository> { SettingsLastOpenedGroupRepository(get()) }
  single<Clock> { Clock.System }
  // Writes outlive the screen that started them, so saving doesn't wait for the server.
  single { FirestoreWrites(get()) }
  single<AuthRepository> { FirebaseAuthRepository() }
  single<GroupRepository> { FirestoreGroupRepository(get(), get(), get(), get(), get()) }
  single<ExpenseRepository> { FirestoreExpenseRepository(get(), get(), get()) }
  single<SettlementRepository> { FirestoreSettlementRepository(get(), get(), get(), get()) }
  single<ActivityRepository> { FirestoreActivityRepository() }
  // What the other repositories record in a group's history along with each write.
  single { FirestoreActivityLog(get(), get()) }
  // Without firebase.properties the app fails at start-up anyway; .invalid never resolves.
  single { GroupLinks(linkHostOrNull ?: "koko.invalid") }
  // One id generator per Firestore collection, so each id is that collection's own auto-id.
  listOf(
    FirestoreCollections.Groups,
    FirestoreCollections.Participants,
    FirestoreCollections.Expenses,
    FirestoreCollections.Settlements,
  ).forEach { collection ->
    single<IdGenerator>(named(collection)) { FirestoreIdGenerator(collection) }
  }
  single<ToLocal> { ToLocal { it.toLocalDateTime(TimeZone.currentSystemDefault()) } }
  single<Today> { val clock = get<Clock>(); Today { clock.todayIn(TimeZone.currentSystemDefault()) } }
}
