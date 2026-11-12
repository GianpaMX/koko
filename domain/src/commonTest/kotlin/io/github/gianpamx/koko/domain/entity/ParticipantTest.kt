package io.github.gianpamx.koko.domain.entity

import kotlin.test.Test
import kotlin.test.assertEquals

class ParticipantTest {
  private fun initials(name: String) = Participant("id", name, AvatarColor.Pink).initials

  @Test
  fun takesTheFirstLetterOfTheFirstTwoWords() {
    assertEquals("AL", initials("Ana López"))
    assertEquals("JD", initials("Juan de la Cruz"))
  }

  @Test
  fun takesTheFirstTwoLettersOfASingleWord() {
    assertEquals("MA", initials("Mar"))
    assertEquals("X", initials("x"))
  }

  @Test
  fun handlesAccentsAndExtraWhitespace() {
    assertEquals("ÁR", initials("  ángel   ruiz "))
    assertEquals("", initials("   "))
  }
}
