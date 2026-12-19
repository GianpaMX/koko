package io.github.gianpamx.koko.settings

/**
 * A choice in the number format field.
 *
 * @param tag language tag of the region, to show a sample; null for the device's.
 * @param name null for the device's region, which has a translated name instead.
 */
data class NumberLocaleOption(val key: String, val tag: String?, val name: String?)
