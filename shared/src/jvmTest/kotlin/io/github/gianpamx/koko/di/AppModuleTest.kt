package io.github.gianpamx.koko.di

import kotlin.test.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.test.verify.verify

class AppModuleTest {
  @OptIn(KoinExperimentalAPI::class)
  @Test
  fun everyDefinitionCanBeResolved() {
    appModule.verify()
  }
}
