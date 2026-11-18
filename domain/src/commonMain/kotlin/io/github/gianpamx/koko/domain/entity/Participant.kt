package io.github.gianpamx.koko.domain.entity

/**
 * The avatar colors a participant can pick, as ARGB values (0xAARRGGBB). They are fixed and
 * user-chosen, never derived from the UI theme.
 */
enum class AvatarColor(val container: Long, val content: Long) {
  Pink(0xFFFFD8E4, 0xFF3E001D),
  Blue(0xFFD3E3FD, 0xFF041E49),
  Green(0xFFC4EED0, 0xFF0A3818),
  Orange(0xFFFFDDB3, 0xFF3D2400),
  Purple(0xFFE8DEF8, 0xFF21005D),
  Sky(0xFFC2E7FF, 0xFF001D35),
  Red(0xFFFFDAD6, 0xFF410002),
  Gray(0xFFE6E1E5, 0xFF1D1B20),
}

data class Participant(
  val id: String,
  val name: String,
  val color: AvatarColor,
) {
  /** See [initialsOf]. */
  val initials: String get() = initialsOf(name)
}

/**
 * First letters of the first two words of [name], or the first two letters of a single word,
 * uppercased. Empty for a blank name.
 */
fun initialsOf(name: String): String {
  val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
  return when {
    words.isEmpty() -> ""
    words.size == 1 -> words[0].take(2)
    else -> "${words[0].first()}${words[1].first()}"
  }.uppercase()
}
