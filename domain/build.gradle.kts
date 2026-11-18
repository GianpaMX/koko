import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Pure Kotlin: business rules, entities, use cases and repository interfaces. Keep it free of
// Compose, Android, iOS and any other platform or framework dependency. Android consumes the
// jvm target, so there is deliberately no Android target (and no Android plugin) here.
plugins {
  alias(libs.plugins.kotlinMultiplatform)
}

kotlin {
  jvm {
    compilerOptions {
      jvmTarget = JvmTarget.JVM_11
    }
  }
  iosArm64()
  iosSimulatorArm64()
  js {
    browser()
  }
  @OptIn(ExperimentalWasmDsl::class)
  wasmJs {
    browser()
  }

  sourceSets {
    commonMain.dependencies {
      implementation(libs.kotlinx.coroutinesCore)
      // api: entities expose LocalDate, so :shared sees it too.
      api(libs.kotlinx.datetime)
    }
    commonTest.dependencies {
      implementation(libs.kotlin.test)
      implementation(libs.kotlinx.coroutinesTest)
    }
  }
}
