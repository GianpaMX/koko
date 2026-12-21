import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.kotlinJvm)
  alias(libs.plugins.composeMultiplatform)
  alias(libs.plugins.composeCompiler)
}

kotlin {
  compilerOptions {
    jvmTarget = JvmTarget.JVM_17
  }
}

java {
  sourceCompatibility = JavaVersion.VERSION_17
  targetCompatibility = JavaVersion.VERSION_17
}

// Strips the old androidx.savedstate bundled in firebase-java-sdk (see the script) from the
// classpaths that ask for it.
apply(from = rootProject.file("gradle/strip-bundled-savedstate.gradle.kts"))
val savedStateStripped = Attribute.of("io.github.gianpamx.koko.savedStateStripped", Boolean::class.javaObjectType)

// Everything that launches the app: run (runtimeClasspath) and Compose Hot Reload's hotRun
// (composeHotReloadDev*RuntimeClasspath, which extends runtimeClasspath but not its attributes).
configurations
  .matching { it.name == "runtimeClasspath" || it.name.endsWith("RuntimeClasspath") }
  .configureEach { attributes.attribute(savedStateStripped, true) }

dependencies {
  implementation(project(":shared"))

  implementation(compose.desktop.currentOs)
  implementation(libs.kotlinx.coroutinesSwing)

  implementation(libs.compose.uiToolingPreview)
}

compose.desktop {
  application {
    mainClass = "io.github.gianpamx.koko.MainKt"

    nativeDistributions {
      targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
      packageName = "io.github.gianpamx.koko"
      packageVersion = "1.0.0"

      macOS { iconFile.set(project.file("icons/koko.icns")) }
      windows { iconFile.set(project.file("icons/koko.ico")) }
      linux { iconFile.set(project.file("icons/koko.png")) }
    }
  }
}
