package com.southerntw.stride.ui.blocks

import com.southerntw.stride.workout.BlockGroup
import com.southerntw.stride.workout.Selection
import com.southerntw.stride.workout.withBlockMoved

/**
 * Where the block editor draws each group card and block row, in dp from the top of the list.
 * Rows have fixed heights, so a drag can work out where a block would land from its position alone.
 */
internal class EditorLayout(groups: List<BlockGroup>, selection: Selection?) {
  val groupTop = mutableMapOf<Int, Float>()
  val groupHeight = mutableMapOf<Int, Float>()
  val blockTop = mutableMapOf<Int, Float>()
  val height: Float

  init {
    var y = 0f
    for (g in groups) {
      val top = y
      y += HEAD + if (selection == Selection.OfGroup(g.id)) TOOLS else 0f
      for (b in g.blocks) {
        blockTop[b.id] = y
        y += ROW + if (selection == Selection.OfBlock(b.id)) TOOLS else 0f
      }
      y += PAD
      groupTop[g.id] = top
      groupHeight[g.id] = y - top
      y += GAP
    }
    height = (y - GAP).coerceAtLeast(0f)
  }

  companion object {
    const val HEAD = 56f
    const val ROW = 60f
    const val TOOLS = 48f
    const val PAD = 6f
    const val GAP = 12f
  }
}

/** Where a dragged block would be dropped: a slot in a group, counted with the block taken out. */
internal data class DropSlot(val groupIndex: Int, val index: Int)

/** The slot nearest to a dragged row whose top is at [rowTop]. */
internal fun dropSlot(groups: List<BlockGroup>, blockId: Int, rowTop: Float): DropSlot {
  val without = groups.map { g -> g.copy(blocks = g.blocks.filterNot { it.id == blockId }) }
  val layout = EditorLayout(without, null)
  var best = DropSlot(0, 0)
  var bestDistance = Float.MAX_VALUE
  without.forEachIndexed { gi, g ->
    for (i in 0..g.blocks.size) {
      val distance = kotlin.math.abs(layout.groupTop.getValue(g.id) + EditorLayout.HEAD + i * EditorLayout.ROW - rowTop)
      if (distance < bestDistance) {
        bestDistance = distance
        best = DropSlot(gi, i)
      }
    }
  }
  return best
}

/** The groups as they would be if the block were dropped at [slot], empty groups kept in place. */
internal fun tentative(groups: List<BlockGroup>, blockId: Int, slot: DropSlot): List<BlockGroup> =
  groups.withBlockMoved(blockId, slot.groupIndex, slot.index)
