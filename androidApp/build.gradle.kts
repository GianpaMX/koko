import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import com.google.gms.googleservices.GoogleServicesTask
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.androidApplication)
  alias(libs.plugins.composeCompiler)
  alias(libs.plugins.googleServices)
  alias(libs.plugins.firebaseCrashlytics)
}

kotlin {
  compilerOptions {
    jvmTarget = JvmTarget.JVM_17
  }
}
dependencies {
  implementation(project(":shared"))

  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.core.splashscreen)
  implementation(platform(libs.firebase.bom))
  implementation(libs.firebase.crashlytics)

  implementation(libs.compose.uiToolingPreview)
  debugImplementation(libs.compose.uiTooling)
}

android {
  namespace = "io.github.gianpamx.koko"
  compileSdk {
    version = release(libs.versions.android.compileSdk.get().toInt()) {
      minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
    }
  }

  defaultConfig {
    applicationId = "io.github.gianpamx.koko"
    minSdk = libs.versions.android.minSdk.get().toInt()
    targetSdk = libs.versions.android.targetSdk.get().toInt()
    // Release builds get their version from CI (.github/workflows/android-release.yml).
    versionCode = providers.environmentVariable("KOKO_VERSION_CODE").orNull?.toInt() ?: 1
    versionName = providers.environmentVariable("KOKO_VERSION_NAME").orNull ?: "1.0"
    // The host of group links, as :shared:generateFirebaseOptions works it out from firebase.properties.
    val firebase = Properties().apply {
      rootProject.file("firebase.properties").takeIf { it.isFile }?.reader()?.use { load(it) }
    }
    fun value(key: String) = firebase.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }
    manifestPlaceholders["linkHost"] =
      value("linkHost") ?: value("projectId")?.let { "$it.web.app" } ?: "koko.invalid"
  }
  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
    jniLibs {
      // Prebuilt and already stripped; without this AGP warns that it can't strip them again.
      keepDebugSymbols += listOf("**/libandroidx.graphics.path.so", "**/libdatastore_shared_counter.so")
    }
  }
  buildTypes {
    debug {
      // Debug builds never report (see crashreports/ in :shared) and aren't shrunk.
      configure<CrashlyticsExtension> { mappingFileUploadEnabled = false }
    }
    release {
      // R8 shrinks, optimizes and obfuscates release builds (Play flags unoptimized DEX).
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(
        getDefaultProguardFile("proguard-android-optimize.txt"),
        "proguard-rules.pro"
      )
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
  }
}

// The Google Services plugin reads a google-services.json written from firebase.properties
// (generateGoogleServicesJson, in the script), so none is committed.
apply(from = rootProject.file("gradle/google-services-json.gradle.kts"))
val generateGoogleServicesJson = tasks.named("generateGoogleServicesJson")

googleServices {
  // Without firebase.properties there's nothing to write: say so rather than fail the build.
  missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN
}

// The plugin sets each variant's files in its own onVariants, so this one, registered after it, wins.
androidComponents.onVariants { variant ->
  tasks.named<GoogleServicesTask>("process${variant.name.replaceFirstChar { it.uppercase() }}GoogleServices") {
    dependsOn(generateGoogleServicesJson)
    googleServicesJsonFiles.set(generateGoogleServicesJson.map { it.outputs.files.files })
  }
}
