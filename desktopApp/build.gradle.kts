import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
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

/**
 * firebase-java-sdk (GitLive's Firebase on the JVM) is a fat jar that bundles an old copy of
 * `androidx.savedstate`. On the classpath it can shadow the savedstate that Compose uses, which
 * crashes at start-up with a `NoSuchFieldError` on `SavedStateRegistryController.Companion`. This
 * strips those classes from it; every other jar passes through untouched. It only applies where
 * `savedStateStripped` is requested, so every classpath that launches the app needs it, hot
 * reload's included.
 */
abstract class StripBundledSavedState : TransformAction<TransformParameters.None> {
  @get:InputArtifact
  abstract val inputArtifact: Provider<FileSystemLocation>

  override fun transform(outputs: TransformOutputs) {
    val input = inputArtifact.get().asFile
    if (!input.name.startsWith("firebase-java-sdk")) {
      outputs.file(input)
      return
    }
    val output = outputs.file("${input.nameWithoutExtension}-without-savedstate.jar")
    ZipInputStream(input.inputStream().buffered()).use { zip ->
      ZipOutputStream(output.outputStream().buffered()).use { out ->
        generateSequence { zip.nextEntry }
          .filterNot { it.name.startsWith("androidx/savedstate/") }
          .forEach { entry ->
            out.putNextEntry(ZipEntry(entry.name))
            zip.copyTo(out)
            out.closeEntry()
          }
      }
    }
  }
}

val savedStateStripped = Attribute.of("io.github.gianpamx.koko.savedStateStripped", Boolean::class.javaObjectType)

dependencies {
  attributesSchema { attribute(savedStateStripped) }
  artifactTypes.getByName("jar") { attributes.attribute(savedStateStripped, false) }
  registerTransform(StripBundledSavedState::class) {
    from.attribute(savedStateStripped, false).attribute(ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE, "jar")
    to.attribute(savedStateStripped, true).attribute(ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE, "jar")
  }
}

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
