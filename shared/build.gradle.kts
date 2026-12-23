import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.jetbrains.kotlin.gradle.dsl.JvmTarget


/** Parses Android-style string resources from composeResources values and values-* directories. */
object AndroidStringsCatalog {
  data class Catalog(
    val strings: LinkedHashMap<String, String> = linkedMapOf(),
    val plurals: LinkedHashMap<String, LinkedHashMap<String, String>> = linkedMapOf(),
    val arrays: LinkedHashMap<String, List<String>> = linkedMapOf(),
  )

  private val Placeholder = Regex("%(\\d+)\\$[sd]|%[sd]")

  fun parseAll(resourcesDir: File): LinkedHashMap<String, Catalog> {
    val valuesDir = File(resourcesDir, "values")
    val defaultFile = File(valuesDir, "strings.xml")
    if (!defaultFile.isFile) throw GradleException("Missing ${defaultFile.path}")
    val default = parse(defaultFile)
    val catalogs = linkedMapOf("en" to default)
    resourcesDir.listFiles()
      ?.filter { it.isDirectory && it.name.startsWith("values-") && it.name != "values-en" }
      ?.sortedBy { it.name }
      ?.forEach { dir ->
        val file = File(dir, "strings.xml")
        if (file.isFile) {
          val locale = dir.name.removePrefix("values-").substringBefore('-').lowercase()
          val catalog = parse(file)
          validate(default, catalog, dir.name)
          catalogs[locale] = catalog
        }
      }
    return catalogs
  }

  private fun parse(file: File): Catalog {
    val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
    val catalog = Catalog()
    val resources = doc.documentElement.childNodes
    for (i in 0 until resources.length) {
      val node = resources.item(i)
      if (node !is Element) continue
      when (node.tagName) {
        "string" -> catalog.strings[node.getAttribute("name")] = node.textContent
        "plurals" -> {
          val items = linkedMapOf<String, String>()
          val children = node.childNodes
          for (j in 0 until children.length) {
            val child = children.item(j)
            if (child is Element && child.tagName == "item") {
              items[child.getAttribute("quantity")] = child.textContent.trim()
            }
          }
          catalog.plurals[node.getAttribute("name")] = items
        }
        "string-array" -> {
          val items = mutableListOf<String>()
          val children = node.childNodes
          for (j in 0 until children.length) {
            val child = children.item(j)
            if (child is Element && child.tagName == "item") items += child.textContent.trim()
          }
          catalog.arrays[node.getAttribute("name")] = items
        }
      }
    }
    return catalog
  }

  private fun validate(default: Catalog, other: Catalog, name: String) {
    fun fail(message: String): Nothing = throw GradleException("$name/strings.xml: $message")
    val missingStrings = default.strings.keys - other.strings.keys
    val extraStrings = other.strings.keys - default.strings.keys
    if (missingStrings.isNotEmpty()) fail("missing strings: ${missingStrings.sorted().joinToString()}")
    if (extraStrings.isNotEmpty()) fail("unknown strings: ${extraStrings.sorted().joinToString()}")
    for ((key, value) in default.strings) {
      val otherValue = other.strings.getValue(key)
      if (placeholders(value) != placeholders(otherValue)) {
        fail("placeholders differ for '$key': expected ${placeholders(value)}, got ${placeholders(otherValue)}")
      }
    }
    val missingPlurals = default.plurals.keys - other.plurals.keys
    val extraPlurals = other.plurals.keys - default.plurals.keys
    if (missingPlurals.isNotEmpty()) fail("missing plurals: ${missingPlurals.sorted().joinToString()}")
    if (extraPlurals.isNotEmpty()) fail("unknown plurals: ${extraPlurals.sorted().joinToString()}")
    for ((key, items) in default.plurals) {
      val otherItems = other.plurals.getValue(key)
      if (items.keys != otherItems.keys) fail("plural quantities differ for '$key'")
      for ((quantity, value) in items) {
        val otherValue = otherItems.getValue(quantity)
        if (placeholders(value) != placeholders(otherValue)) {
          fail("placeholders differ for '$key[$quantity]'")
        }
      }
    }
    if (default.arrays.keys != other.arrays.keys) fail("string-array keys differ")
    for ((key, items) in default.arrays) {
      val otherItems = other.arrays.getValue(key)
      if (items.size != otherItems.size) fail("string-array '$key' length differs")
      for (index in items.indices) {
        if (placeholders(items[index]) != placeholders(otherItems[index])) {
          fail("placeholders differ for '$key[$index]'")
        }
      }
    }
  }

  private fun placeholders(text: String): List<String> =
    Placeholder.findAll(text).map { it.value.substringBefore('$').ifEmpty { it.value } }.sorted().toList()

  fun quote(value: String): String = buildString {
    append('"')
    for (ch in value) {
      when (ch) {
        '\\' -> append("\\\\")
        '"' -> append("\\\"")
        '\n' -> append("\\n")
        '\r' -> append("\\r")
        '\t' -> append("\\t")
        else -> if (ch.code < 0x20) append("\\u%04x".format(ch.code)) else append(ch)
      }
    }
    append('"')
  }

  private fun quoteSwift(value: String): String = buildString {
    append('"')
    for (ch in value) {
      when (ch) {
        '\\' -> append("\\\\")
        '"' -> append("\\\"")
        '\n' -> append("\\n")
        '\r' -> append("\\r")
        '\t' -> append("\\t")
        else -> if (ch.code < 0x20) append("\\u{%x}".format(ch.code)) else append(ch)
      }
    }
    append('"')
  }

  private val SwiftKeywords = setOf("default", "in", "is", "as", "do", "if", "for", "case", "class", "func", "import", "let", "var", "return", "self", "static", "struct", "switch", "where", "while", "true", "false", "nil", "repeat", "try", "throw", "enum", "protocol", "extension", "operator", "init", "deinit", "subscript", "break", "continue", "fallthrough", "guard", "else", "defer", "catch", "throws", "rethrows", "super", "inout", "internal", "private", "public", "fileprivate", "open", "typealias", "associatedtype", "any", "some", "Type")

  private fun swiftCase(key: String) = if (key in SwiftKeywords) "`$key`" else key

  /**
   * The SwiftUI app's catalog: [StringKey], [PluralKey] and [ArrayKey] enums of the default
   * catalog's keys, and every locale's texts, read by iosApp's `Strings.swift`.
   */
  fun writeSwift(catalogs: Map<String, Catalog>, out: File) {
    out.parentFile.mkdirs()
    val default = catalogs.getValue("en")
    out.writeText(
      buildString {
        appendLine("// Generated from shared composeResources by :shared:syncIosStrings. Don't edit.")
        appendLine()
        appendLine("enum StringKey: String {")
        for (key in default.strings.keys) appendLine("    case ${swiftCase(key)}")
        appendLine("}")
        appendLine()
        appendLine("enum PluralKey: String {")
        for (key in default.plurals.keys) appendLine("    case ${swiftCase(key)}")
        appendLine("}")
        appendLine()
        appendLine("enum ArrayKey: String {")
        for (key in default.arrays.keys) appendLine("    case ${swiftCase(key)}")
        appendLine("}")
        appendLine()
        appendLine("let stringCatalogs: [String: StringCatalog] = [")
        for ((locale, catalog) in catalogs) {
          appendLine("    ${quoteSwift(locale)}: StringCatalog(")
          appendLine("        strings: [")
          for ((key, value) in catalog.strings) appendLine("            ${quoteSwift(key)}: ${quoteSwift(value)},")
          appendLine("        ] as [String: String],")
          appendLine("        plurals: [")
          for ((key, items) in catalog.plurals) {
            appendLine("            ${quoteSwift(key)}: [${items.entries.joinToString(", ") { "${quoteSwift(it.key)}: ${quoteSwift(it.value)}" }}] as [String: String],")
          }
          appendLine("        ] as [String: [String: String]],")
          appendLine("        arrays: [")
          for ((key, items) in catalog.arrays) {
            appendLine("            ${quoteSwift(key)}: [${items.joinToString(", ") { quoteSwift(it) }}] as [String],")
          }
          appendLine("        ] as [String: [String]]")
          appendLine("    ),")
        }
        appendLine("]")
      },
    )
  }

  fun writeTypeScript(catalogs: Map<String, Catalog>, outDir: File) {
    outDir.mkdirs()
    val kotlin = catalogs.getValue("en")
    val out = File(outDir, "catalog.ts")
    out.writeText(
      buildString {
        appendLine("// Generated from shared composeResources by :shared:syncReactStrings. Don't edit.")
        appendLine()
        fun emitObject(name: String, catalog: Catalog, const: Boolean) {
          appendLine("export const $name = {")
          appendLine("  strings: {")
          for ((key, value) in catalog.strings) appendLine("    ${quote(key)}: ${quote(value)},")
          appendLine("  },")
          appendLine("  plurals: {")
          for ((key, items) in catalog.plurals) {
            appendLine("    ${quote(key)}: {")
            for ((quantity, value) in items) appendLine("      ${quote(quantity)}: ${quote(value)},")
            appendLine("    },")
          }
          appendLine("  },")
          appendLine("  arrays: {")
          for ((key, items) in catalog.arrays) {
            appendLine("    ${quote(key)}: [${items.joinToString(", ") { quote(it) }}],")
          }
          appendLine("  },")
          if (const) appendLine("} as const;") else appendLine("};")
          appendLine()
        }
        fun varName(locale: String) = locale.replace('-', '_').let { if (it.firstOrNull()?.isDigit() == true) "_$it" else it }
        appendLine("export type Catalog = {")
        appendLine("  strings: Record<string, string>;")
        appendLine("  plurals: Record<string, Record<string, string>>;")
        appendLine("  arrays: Record<string, readonly string[]>;")
        appendLine("};")
        appendLine()
        emitObject("en", kotlin, true)
        for ((locale, catalog) in catalogs) {
          if (locale != "en") emitObject(varName(locale), catalog, true)
        }
        appendLine("export const catalogs: Record<string, Catalog> = {")
        appendLine("  en,")
        for (locale in catalogs.keys) {
          if (locale != "en") appendLine("  ${quote(locale)}: ${varName(locale)},")
        }
        appendLine("};")
        appendLine()
        appendLine("export type Locale = keyof typeof catalogs;")
        appendLine("export const defaultLocale: Locale = 'en';")
        appendLine("export type MessageKey = keyof typeof en.strings;")
        appendLine("export type PluralKey = keyof typeof en.plurals;")
        appendLine("export type ArrayKey = keyof typeof en.arrays;")
      },
    )
  }
}

abstract class SyncReactStrings : DefaultTask() {
  @get:InputDirectory
  @get:PathSensitive(PathSensitivity.RELATIVE)
  abstract val resourcesDir: DirectoryProperty

  @get:OutputDirectory
  abstract val outputDir: DirectoryProperty

  @TaskAction
  fun sync() {
    val catalogs = AndroidStringsCatalog.parseAll(resourcesDir.get().asFile)
    AndroidStringsCatalog.writeTypeScript(catalogs, outputDir.get().asFile)
  }
}

abstract class SyncIosStrings : DefaultTask() {
  @get:InputDirectory
  @get:PathSensitive(PathSensitivity.RELATIVE)
  abstract val resourcesDir: DirectoryProperty

  @get:OutputFile
  abstract val outputFile: RegularFileProperty

  @TaskAction
  fun sync() {
    AndroidStringsCatalog.writeSwift(AndroidStringsCatalog.parseAll(resourcesDir.get().asFile), outputFile.get().asFile)
  }
}

abstract class VerifyLocalizedStrings : DefaultTask() {
  @get:InputDirectory
  @get:PathSensitive(PathSensitivity.RELATIVE)
  abstract val resourcesDir: DirectoryProperty

  @TaskAction
  fun verify() {
    AndroidStringsCatalog.parseAll(resourcesDir.get().asFile)
  }
}

plugins {
  alias(libs.plugins.kotlinMultiplatform)
  alias(libs.plugins.androidMultiplatformLibrary)
  alias(libs.plugins.composeMultiplatform)
  alias(libs.plugins.composeCompiler)
  alias(libs.plugins.kotlinSerialization)
}

val syncReactStrings = tasks.register<SyncReactStrings>("syncReactStrings") {
  resourcesDir.set(layout.projectDirectory.dir("src/commonMain/composeResources"))
  outputDir.set(rootProject.layout.projectDirectory.dir("reactApp/src/i18n/generated"))
}

val syncIosStrings = tasks.register<SyncIosStrings>("syncIosStrings") {
  resourcesDir.set(layout.projectDirectory.dir("src/commonMain/composeResources"))
  outputFile.set(rootProject.layout.projectDirectory.file("iosApp/iosApp/Generated/Strings.swift"))
}

val verifyLocalizedStrings = tasks.register<VerifyLocalizedStrings>("verifyLocalizedStrings") {
  resourcesDir.set(layout.projectDirectory.dir("src/commonMain/composeResources"))
}

tasks.matching { it.name == "check" }.configureEach {
  dependsOn(verifyLocalizedStrings)
}

kotlin {
  jvm {
    compilerOptions {
      jvmTarget = JvmTarget.JVM_17
    }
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
    androidMain.dependencies {
      implementation(libs.androidx.core.ktx)
      implementation(project.dependencies.platform(libs.firebase.bom))
      implementation(libs.firebase.crashlytics)
      implementation(libs.compose.uiToolingPreview)
      implementation(libs.compose.uiTooling)
    }
    commonMain.dependencies {
      api(project(":data"))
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
    }
    commonTest.dependencies {
      implementation(libs.kotlin.test)
      implementation(libs.kotlinx.coroutinesTest)
    }
    jvmTest.dependencies {
      implementation(libs.koin.test)
    }
    getByName("androidDeviceTest").dependencies {
      implementation(libs.androidx.testRunner)
    }
  }
}

dependencies {
  androidRuntimeClasspath(libs.compose.uiTooling)
}

// Composing in jvmTest (WebsiteScreenshots) needs firebase-java-sdk without its old
// androidx.savedstate, as the desktop app does: see gradle/strip-bundled-savedstate.gradle.kts.
apply(from = rootProject.file("gradle/strip-bundled-savedstate.gradle.kts"))
configurations.named("jvmTestRuntimeClasspath") {
  attributes.attribute(Attribute.of("io.github.gianpamx.koko.savedStateStripped", Boolean::class.javaObjectType), true)
}
