import org.jetbrains.kotlin.gradle.dsl.JsModuleKind

/**
 * Exports Koko's use cases to the UIs written outside Kotlin: to JavaScript, as a library the React
 * app imports, and to Swift, as the `KokoKit` framework the SwiftUI app links. It owns no
 * business logic: it maps domain entities to JSON DTOs and wraps the Koin use cases from `:data`.
 */
plugins {
  alias(libs.plugins.kotlinMultiplatform)
  alias(libs.plugins.kotlinSerialization)
}

kotlin {
  listOf(
    iosArm64(),
    iosSimulatorArm64(),
  ).forEach { iosTarget ->
    iosTarget.binaries.framework {
      baseName = "KokoKit"
      isStatic = true
      // Swift calls the suspend functions from any thread, not only the main one.
      binaryOption("objcExportSuspendFunctionLaunchThreadRestriction", "none")
    }
  }
  js {
    browser()
    // Only to run the tests without a browser.
    nodejs()
    binaries.library()
    compilerOptions {
      moduleKind.set(JsModuleKind.MODULE_ES)
    }
  }

  sourceSets {
    commonMain.dependencies {
      implementation(project(":data"))
      implementation(project(":domain"))
      implementation(libs.kotlinx.coroutinesCore)
      implementation(libs.kotlinx.serializationCore)
      implementation(libs.kotlinx.serializationJson)
      implementation(project.dependencies.platform(libs.koin.bom))
      implementation(libs.koin.core)
    }
    commonTest.dependencies {
      implementation(libs.kotlin.test)
    }
  }
}

val syncReactAppBridge by tasks.registering(Copy::class) {
  dependsOn("jsBrowserProductionLibraryDistribution")
  from(layout.buildDirectory.dir("dist/js/productionLibrary"))
  into(rootProject.layout.projectDirectory.dir("reactApp/src/kmp/generated"))
}
