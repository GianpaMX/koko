package io.github.gianpamx.koko.designsystem.component

import kotlin.test.Test
import kotlin.test.assertEquals

class ShareFileNameTest {
  @Test
  fun keepsAccentsAndOtherScripts() {
    assertEquals("koko-monte-albán-tickets.png", shareFileName("Monte Albán tickets"))
    assertEquals("koko-東京-ラ.png", shareFileName("東京 ラ"))
  }

  @Test
  fun joinsWordsWithSingleDashes() {
    assertEquals("koko-tacos-beer.png", shareFileName(" Tacos & beer!! "))
    assertEquals("koko-a-b.png", shareFileName("../a/b"))
  }

  @Test
  fun doesNotEndInADashWhenCut() {
    assertEquals("koko-${"a".repeat(39)}.png", shareFileName("a".repeat(39) + " bcd"))
  }

  @Test
  fun fallsBackWhenNothingIsLeft() {
    assertEquals("koko-receipt.png", shareFileName(""))
    assertEquals("koko-receipt.png", shareFileName("!!!"))
  }
}
