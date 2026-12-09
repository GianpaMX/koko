import java.util.Properties
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.kotlinMultiplatform)
  alias(libs.plugins.androidMultiplatformLibrary)
  alias(libs.plugins.composeMultiplatform)
  alias(libs.plugins.composeCompiler)
  alias(libs.plugins.kotlinSerialization)
}

/**
 * Writes the Firebase project settings from the gitignored `firebase.properties` (see
 * `firebase.properties.template`) into Kotlin, so no project values are committed. Each platform
 * gets its own options: `ios.<key>` and `web.<key>` override the base keys, since Firebase registers
 * a separate app (id and key) per platform. Without the file the options are null: the app still
 * builds, and fails at start-up saying what's missing. It also writes the host of the links that
 * share a group (`linkHost`, or else Firebase Hosting's default `<projectId>.web.app`).
 */
abstract class GenerateFirebaseOptions : DefaultTask() {
  @get:InputFiles
  abstract val propertiesFile: ConfigurableFileCollection

  @get:OutputDirectory
  abstract val outputDir: DirectoryProperty

  @TaskAction
  fun generate() {
    val file = propertiesFile.files.singleOrNull()?.takeIf { it.isFile }
    val properties = Properties().apply { file?.reader()?.use { load(it) } }
    fun value(key: String) = properties.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }
    fun quote(value: String?) =
      value?.let { "\"" + it.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\\$") + "\"" } ?: "null"
    val required = listOf("apiKey", "applicationId", "projectId")
    // Target to the prefix of its override keys (null: base keys only).
    val targets = listOf("Android" to null, "Desktop" to null, "Ios" to "ios", "Web" to "web")
    val branches = targets.joinToString("\n") { (target, prefix) ->
      fun resolved(key: String) = prefix?.let { value("$it.$key") } ?: value(key)
      val options = if (file == null || required.any { resolved(it) == null }) {
        "null"
      } else {
        """
        |FirebaseOptions(
        |    applicationId = ${quote(resolved("applicationId"))},
        |    apiKey = ${quote(resolved("apiKey"))},
        |    projectId = ${quote(resolved("projectId"))},
        |    storageBucket = ${quote(resolved("storageBucket"))},
        |    gcmSenderId = ${quote(resolved("gcmSenderId"))},
        |    authDomain = ${quote(resolved("authDomain"))},
        |  )
        """.trimMargin()
      }
      "  FirebaseTarget.$target -> $options"
    }
    val out = outputDir.get().file("io/github/gianpamx/koko/firebase/FirebaseConfig.kt").asFile
    out.parentFile.mkdirs()
    out.writeText(
      """
      |// Generated from firebase.properties by :shared:generateFirebaseOptions. Don't edit.
      |package io.github.gianpamx.koko.firebase
      |
      |import dev.gitlive.firebase.FirebaseOptions
      |
      |/** Host of the https links that share a group, or null if firebase.properties doesn't say. */
      |internal val linkHostOrNull: String? = ${quote(value("linkHost") ?: value("projectId")?.let { "$it.web.app" })}
      |
      |/** [target]'s Firebase settings, or null if firebase.properties is missing or incomplete. */
      |internal fun firebaseOptions(target: FirebaseTarget): FirebaseOptions? = when (target) {
      |${branches.replace("\n", "\n|")}
      |}
      |
      """.trimMargin(),
    )
  }
}

val generateFirebaseOptions = tasks.register<GenerateFirebaseOptions>("generateFirebaseOptions") {
  propertiesFile.from(rootProject.layout.projectDirectory.file("firebase.properties"))
  outputDir.set(layout.buildDirectory.dir("generated/firebase/commonMain/kotlin"))
}

kotlin {
  listOf(
    iosArm64(),
    iosSimulatorArm64()
  ).forEach { iosTarget ->
    iosTarget.binaries.framework {
      baseName = "Shared"
      isStatic = true
    }
  }
  jvm {
    compilerOptions {
      jvmTarget = JvmTarget.JVM_17
    }
  }
  js {
    browser()
    binaries.executable()
  }
  @OptIn(ExperimentalWasmDsl::class)
  wasmJs {
    browser()
    binaries.executable()
  }
  android {
    namespace = "io.github.gianpamx.koko.shared"
    compileSdk {
      version = release(libs.versions.android.compileSdk.get().toInt()) {
        minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
      }
    }
    minSdk = libs.versions.android.minSdk.get().toInt()
    compilerOptions {
      jvmTarget = JvmTarget.JVM_17
    }
    androidResources {
      enable = true
    }
    withHostTest {
      isIncludeAndroidResources = true
    }
    withDeviceTestBuilder {
      sourceSetTreeName = "test"
    }.configure {
      instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
  }
  sourceSets {
    commonMain {
      kotlin.srcDir(generateFirebaseOptions.map { it.outputDir })
    }
    androidMain.dependencies {
      implementation(libs.compose.uiToolingPreview)
      implementation(libs.compose.uiTooling)
    }
    commonMain.dependencies {
      implementation(project(":domain"))
      implementation(libs.compose.runtime)
      implementation(libs.compose.foundation)
      implementation(libs.compose.material3)
      implementation(libs.compose.ui)
      implementation(libs.compose.components.resources)
      implementation(libs.compose.uiToolingPreview)
      implementation(libs.androidx.lifecycle.viewmodelCompose)
      implementation(libs.androidx.lifecycle.runtimeCompose)
      implementation(libs.androidx.lifecycle.viewmodelNavigation3)
      implementation(libs.navigation3.ui)
      implementation(libs.kotlinx.serializationCore)
      implementation(libs.kotlinx.coroutinesCore)
      implementation(project.dependencies.platform(libs.koin.bom))
      implementation(libs.koin.core)
      implementation(libs.koin.compose)
      implementation(libs.koin.composeViewmodel)
      implementation(libs.gitlive.firebaseApp)
      implementation(libs.gitlive.firebaseFirestore)
      implementation(libs.gitlive.firebaseAuth)
      implementation(libs.multiplatformSettings.noArg)
    }
    commonTest.dependencies {
      implementation(libs.kotlin.test)
      implementation(libs.kotlinx.coroutinesTest)
      implementation(libs.multiplatformSettings.test)
    }
    jvmTest.dependencies {
      implementation(libs.koin.test)
    }
    jsMain.dependencies {
      implementation(libs.wrappers.browser)
    }
    getByName("androidDeviceTest").dependencies {
      implementation(libs.androidx.testRunner)
    }
  }
}

dependencies {
  androidRuntimeClasspath(libs.compose.uiTooling)
}
