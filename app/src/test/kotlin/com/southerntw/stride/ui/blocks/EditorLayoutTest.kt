package com.southerntw.stride.ui.blocks

import com.southerntw.stride.workout.Block
import com.southerntw.stride.workout.BlockGroup
import com.southerntw.stride.workout.BlockType
import com.southerntw.stride.workout.Selection
import org.junit.Assert.assertEquals
import org.junit.Test

class EditorLayoutTest {
  private val groups =
    listOf(
      BlockGroup(1, 3, listOf(Block(2, BlockType.Run, 90), Block(3, BlockType.Walk, 90))),
      BlockGroup(4, 2, listOf(Block(5, BlockType.Run, 180), Block(6, BlockType.Walk, 180))),
    )

  @Test
  fun rowsStackUnderTheirGroupHeaders() {
    val l = EditorLayout(groups, null)
    assertEquals(56f, l.blockTop[2])
    assertEquals(116f, l.blockTop[3])
    assertEquals(0f, l.groupTop[1])
    assertEquals(182f, l.groupHeight[1]) // 56 + 2 x 60 + 6
    assertEquals(194f, l.groupTop[4]) // + 12 gap
    assertEquals(376f, l.height)
  }

  @Test
  fun aSelectionOpensItsToolbar() {
    val l = EditorLayout(groups, Selection.OfBlock(2))
    assertEquals(164f, l.blockTop[3]) // 56 + 60 + 48
  }

  @Test
  fun aDraggedRowLandsInTheNearestSlot() {
    // Without block 2, group 1 is [3] at 56; group 4 starts at 134, rows at 190 and 250.
    assertEquals(DropSlot(0, 0), dropSlot(groups, 2, 40f))
    assertEquals(DropSlot(0, 1), dropSlot(groups, 2, 110f))
    assertEquals(DropSlot(1, 1), dropSlot(groups, 2, 250f))
    assertEquals(DropSlot(1, 2), dropSlot(groups, 2, 400f))
  }
}
