package io.github.gianpamx.koko.designsystem

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class WindowLayoutTest {
  @Test
  fun eachMockupSizeGetsItsLayout() {
    assertEquals(WindowLayout.Phone, windowLayout(390.dp, 844.dp))
    assertEquals(WindowLayout.Landscape, windowLayout(844.dp, 390.dp))
    assertEquals(WindowLayout.Tablet, windowLayout(800.dp, 1280.dp))
    assertEquals(WindowLayout.Wide, windowLayout(1280.dp, 800.dp))
    assertEquals(WindowLayout.Wide, windowLayout(1440.dp, 900.dp))
  }

  @Test
  fun theDefaultDesktopWindowIsATablet() {
    assertEquals(WindowLayout.Tablet, windowLayout(800.dp, 600.dp))
  }

  @Test
  fun compactHeightWinsOverWidth() {
    assertEquals(WindowLayout.Landscape, windowLayout(1280.dp, 479.dp))
    assertEquals(WindowLayout.Wide, windowLayout(1280.dp, 480.dp))
  }
}
