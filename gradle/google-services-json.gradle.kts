import java.util.Properties

/**
 * Writes the google-services.json the Google Services plugin reads, from the gitignored
 * `firebase.properties` (the Android app's keys), so none is committed. Only the Crashlytics plugin
 * needs it, for the app id it uploads R8's mapping under: the app passes its Firebase options in code.
 * Apply this script to the app module, then hand the task's output to the Google Services plugin's
 * tasks (`androidApp/build.gradle.kts`): this script can't, since it can't see that plugin's classes.
 */
abstract class GenerateGoogleServicesJson : DefaultTask() {
  @get:InputFiles
  @get:PathSensitive(PathSensitivity.NONE)
  abstract val propertiesFile: ConfigurableFileCollection

  @get:Input
  abstract val packageName: Property<String>

  @get:OutputFile
  abstract val outputFile: RegularFileProperty

  @TaskAction
  fun generate() {
    val out = outputFile.get().asFile
    val file = propertiesFile.files.firstOrNull { it.isFile }
    if (file == null) {
      out.delete()
      return
    }
    val properties = Properties().apply { file.reader().use { load(it) } }
    fun value(key: String) = properties.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }
    val appId = value("applicationId")
    val projectId = value("projectId")
    if (appId == null || projectId == null) {
      out.delete()
      return
    }
    // An app id is 1:<project number>:android:<hash>.
    val projectNumber = value("gcmSenderId") ?: appId.split(":").getOrNull(1).orEmpty()
    fun json(text: String?) = "\"" + text.orEmpty().replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    out.parentFile.mkdirs()
    out.writeText(
      """
      |{
      |  "project_info": {
      |    "project_number": ${json(projectNumber)},
      |    "project_id": ${json(projectId)},
      |    "storage_bucket": ${json(value("storageBucket"))}
      |  },
      |  "client": [
      |    {
      |      "client_info": {
      |        "mobilesdk_app_id": ${json(appId)},
      |        "android_client_info": { "package_name": ${json(packageName.get())} }
      |      },
      |      "api_key": [{ "current_key": ${json(value("apiKey"))} }]
      |    }
      |  ],
      |  "configuration_version": "1"
      |}
      |""".trimMargin(),
    )
  }
}

// The app's settings. This script can't see AGP's classes, so they're read untyped.
val android = extensions.getByName("android")

tasks.register<GenerateGoogleServicesJson>("generateGoogleServicesJson") {
  propertiesFile.from(rootProject.layout.projectDirectory.file("firebase.properties"))
  packageName.set(
    provider {
      android.withGroovyBuilder {
        getProperty("defaultConfig").withGroovyBuilder { getProperty("applicationId") }
      } as String
    },
  )
  outputFile.set(layout.buildDirectory.file("generated/google-services/google-services.json"))
}
