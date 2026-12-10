package io.github.gianpamx.koko.di

import io.github.gianpamx.koko.data.FirestoreIdGenerator
import io.github.gianpamx.koko.data.firestore.FirestoreCollections
import io.github.gianpamx.koko.domain.IdGenerator
import io.github.gianpamx.koko.domain.usecase.AddMeParticipant
import io.github.gianpamx.koko.domain.usecase.CreateExpense
import io.github.gianpamx.koko.domain.usecase.CreateGroup
import io.github.gianpamx.koko.domain.usecase.RecordSettlement
import io.github.gianpamx.koko.domain.usecase.UpdateGroup
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import io.github.gianpamx.koko.newgroup.NewGroupStart
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import org.koin.test.verify.verify

class AppModuleTest {
  @OptIn(KoinExperimentalAPI::class)
  @Test
  fun everyDefinitionCanBeResolved() {
    // GroupLinks' host and JoinGroupViewModel's ids are plain Strings, given in their definitions;
    // NewGroupStart is passed to NewGroupViewModel as a parameter.
    appModule.verify(extraTypes = listOf(String::class, NewGroupStart::class))
  }

  // verify() can't see inside `factory { … }` lambdas, so the use cases taking named id generators
  // are resolved for real. Nothing here touches Firebase: ids are only made when asked for.
  @Test
  fun useCasesWithFirestoreIdsResolve() {
    val koin = koinApplication { modules(appModule) }.koin

    assertNotNull(koin.get<CreateGroup>())
    assertNotNull(koin.get<UpdateGroup>())
    assertNotNull(koin.get<CreateExpense>())
    assertNotNull(koin.get<RecordSettlement>())
    assertNotNull(koin.get<AddMeParticipant>())
    listOf(
      FirestoreCollections.Groups,
      FirestoreCollections.Participants,
      FirestoreCollections.Expenses,
      FirestoreCollections.Settlements,
    ).forEach { assertIs<FirestoreIdGenerator>(koin.get<IdGenerator>(named(it))) }
  }
}
