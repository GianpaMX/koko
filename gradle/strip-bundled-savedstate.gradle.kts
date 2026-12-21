import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * firebase-java-sdk (GitLive's Firebase on the JVM) is a fat jar that bundles an old copy of
 * `androidx.savedstate`. On the classpath it can shadow the savedstate that Compose uses, which
 * crashes at start-up with a `NoSuchFieldError` on `SavedStateRegistryController.Companion`. This
 * strips those classes from it; every other jar passes through untouched. It only applies where
 * `savedStateStripped` is requested, so every classpath that composes anything needs it: the
 * desktop app's (hot reload's included) and `:shared`'s jvmTest. Apply this script, then set the
 * attribute to true on those classpaths.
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

