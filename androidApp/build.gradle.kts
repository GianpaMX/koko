import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.androidApplication)
  alias(libs.plugins.composeCompiler)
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
