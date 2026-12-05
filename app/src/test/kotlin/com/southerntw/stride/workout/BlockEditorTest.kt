package com.southerntw.stride.workout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BlockEditorTest {
  /** Group 1: run 2, walk 3 (3 loops). Group 4: run 5, walk 6 (2 loops). */
  private val groups =
    listOf(
      BlockGroup(1, 3, listOf(Block(2, BlockType.Run, 90), Block(3, BlockType.Walk, 90))),
      BlockGroup(4, 2, listOf(Block(5, BlockType.Run, 180), Block(6, BlockType.Walk, 180))),
    )

  private fun editor(selection: Selection? = null) = BlockEditor(groups, selection)

  /** Block ids per group, e.g. [[2, 3], [5, 6]]. */
  private fun BlockEditor.shape() = this.groups.map { g -> g.blocks.map { it.id } }

  @Test
  fun selectingTwiceClearsTheSelection() {
    val once = editor().edit(BlockEdit.Select(Selection.OfBlock(2)))
    assertEquals(Selection.OfBlock(2), once.selection)
    assertNull(once.edit(BlockEdit.Select(Selection.OfBlock(2))).selection)
  }

  @Test
  fun blockLengthStepsByFifteenSecondsWithinBounds() {
    assertEquals(105, editor().edit(BlockEdit.StepBlock(2, +1)).groups[0].blocks[0].seconds)
    val short = BlockEditor(listOf(BlockGroup(1, 1, listOf(Block(2, BlockType.Run, 15)))))
    assertEquals(15, short.edit(BlockEdit.StepBlock(2, -1)).groups[0].blocks[0].seconds)
  }

  @Test
  fun swapTypeMakesARunAWalk() {
    assertEquals(BlockType.Walk, editor().edit(BlockEdit.SwapType(2)).groups[0].blocks[0].type)
  }

  @Test
  fun duplicateGoesRightAfterAndIsSelected() {
    val e = editor().edit(BlockEdit.DuplicateBlock(2))
    assertEquals(listOf(listOf(2, 7, 3), listOf(5, 6)), e.shape())
    assertEquals(Selection.OfBlock(7), e.selection)
  }

  @Test
  fun deletingAGroupsLastBlockRemovesTheGroup() {
    val e = editor().edit(BlockEdit.DeleteBlock(5)).edit(BlockEdit.DeleteBlock(6))
    assertEquals(listOf(listOf(2, 3)), e.shape())
  }

  @Test
  fun theLastBlockCannotBeDeleted() {
    val one = BlockEditor(listOf(BlockGroup(1, 1, listOf(Block(2, BlockType.Run, 60)))))
    assertEquals(one, one.edit(BlockEdit.DeleteBlock(2)))
  }

  @Test
  fun movingPastAGroupEdgeCrossesIntoTheNextGroup() {
    assertEquals(listOf(listOf(3, 2), listOf(5, 6)), editor().edit(BlockEdit.MoveBlock(2, +1)).shape())
    assertEquals(listOf(listOf(2), listOf(3, 5, 6)), editor().edit(BlockEdit.MoveBlock(3, +1)).shape())
    assertEquals(listOf(listOf(2, 3, 5), listOf(6)), editor().edit(BlockEdit.MoveBlock(5, -1)).shape())
    assertEquals(editor(), editor().edit(BlockEdit.MoveBlock(2, -1)))
    assertEquals(editor(), editor().edit(BlockEdit.MoveBlock(6, +1)))
  }

  @Test
  fun droppingALonelyBlockElsewhereRemovesItsGroup() {
    val lonely = editor().edit(BlockEdit.DeleteBlock(6))
    // Group 4 is now just [5]; drop 5 at the end of group 1.
    assertEquals(listOf(listOf(2, 3, 5)), lonely.edit(BlockEdit.DropBlock(5, 0, 2)).shape())
  }

  @Test
  fun aDragPreviewKeepsTheEmptyGroupInPlace() {
    val lonely = listOf(groups[0], BlockGroup(4, 2, listOf(Block(5, BlockType.Run, 180))))
    assertEquals(listOf(listOf(2, 5, 3), listOf()), lonely.withBlockMoved(5, 0, 1).map { g -> g.blocks.map { it.id } })
  }

  @Test
  fun loopsStepWithinBounds() {
    assertEquals(4, editor().edit(BlockEdit.StepLoops(1, +1)).groups[0].loops)
    val once = BlockEditor(listOf(BlockGroup(1, 1, listOf(Block(2, BlockType.Run, 60)))))
    assertEquals(1, once.edit(BlockEdit.StepLoops(1, -1)).groups[0].loops)
  }

  @Test
  fun duplicateGroupCopiesBlocksWithFreshIds() {
    val e = editor().edit(BlockEdit.DuplicateGroup(1))
    assertEquals(listOf(listOf(2, 3), listOf(8, 9), listOf(5, 6)), e.shape())
    assertEquals(listOf(1, 7, 4), e.groups.map { it.id })
    assertEquals(Selection.OfGroup(7), e.selection)
  }

  @Test
  fun theLastGroupCannotBeDeleted() {
    val e = editor().edit(BlockEdit.DeleteGroup(1))
    assertEquals(listOf(listOf(5, 6)), e.shape())
    assertEquals(e, e.edit(BlockEdit.DeleteGroup(4)))
  }

  @Test
  fun groupsMoveEarlierAndLater() {
    assertEquals(listOf(4, 1), editor().edit(BlockEdit.MoveGroup(1, +1)).groups.map { it.id })
    assertEquals(editor(), editor().edit(BlockEdit.MoveGroup(1, -1)))
  }

  @Test
  fun newBlocksGoAfterTheSelectedBlock() {
    val e = editor(Selection.OfBlock(2)).edit(BlockEdit.Add(BlockType.Walk))
    assertEquals(listOf(listOf(2, 7, 3), listOf(5, 6)), e.shape())
    assertEquals(Block(7, BlockType.Walk, 60), e.groups[0].blocks[1])
    assertEquals(Selection.OfBlock(7), e.selection)
  }

  @Test
  fun newBlocksGoAtTheEndOfTheSelectedGroupElseTheLastGroup() {
    assertEquals(listOf(listOf(2, 3, 7), listOf(5, 6)), editor(Selection.OfGroup(1)).edit(BlockEdit.Add(BlockType.Run)).shape())
    assertEquals(listOf(listOf(2, 3), listOf(5, 6, 7)), editor().edit(BlockEdit.Add(BlockType.Run)).shape())
  }

  @Test
  fun aNewGroupIsTwoLoopsOfRunAndWalkAfterTheSelection() {
    val e = editor(Selection.OfBlock(3)).edit(BlockEdit.AddGroup)
    assertEquals(
      BlockGroup(7, 2, listOf(Block(8, BlockType.Run, 60), Block(9, BlockType.Walk, 60))),
      e.groups[1],
    )
    assertEquals(Selection.OfGroup(7), e.selection)
    assertEquals(listOf(1, 4, 7), editor().edit(BlockEdit.AddGroup).groups.map { it.id })
  }
}
