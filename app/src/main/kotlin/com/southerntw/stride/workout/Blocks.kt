package com.southerntw.stride.workout

import kotlinx.serialization.Serializable

enum class BlockType(val label: String) {
  Run("run"),
  Walk("walk");

  val other: BlockType
    get() = if (this == Run) Walk else Run
}

/** One run or walk entry in a group. [id] is unique across every block and group of a plan. */
@Serializable data class Block(val id: Int, val type: BlockType, val seconds: Int)

/** Blocks played in order, [loops] times over. Never empty. */
@Serializable
data class BlockGroup(val id: Int, val loops: Int, val blocks: List<Block>) {
  /** One pass through the blocks, in seconds. */
  val loopSeconds: Int
    get() = blocks.sumOf { it.seconds }
}

object BlockLimits {
  const val SECONDS_STEP = 15
  const val SECONDS_MIN = 15
  const val SECONDS_MAX = 3600
  const val LOOPS_MIN = 1
  const val LOOPS_MAX = 99
}

/** One group of [loops] x (run [runSeconds] + walk [walkSeconds]): the simple shape. */
fun simpleGroups(runSeconds: Int = 60, walkSeconds: Int = 60, loops: Int = 8): List<BlockGroup> =
  listOf(BlockGroup(1, loops, listOf(Block(2, BlockType.Run, runSeconds), Block(3, BlockType.Walk, walkSeconds))))

/** True when the groups are one group of exactly a run then a walk, which setup edits row by row. */
fun List<BlockGroup>.isSimple(): Boolean =
  size == 1 && single().blocks.map { it.type } == listOf(BlockType.Run, BlockType.Walk)

/** Seconds spent in blocks, every loop counted. */
fun List<BlockGroup>.blockSeconds(): Int = sumOf { it.loops * it.loopSeconds }

internal fun stepSeconds(seconds: Int, direction: Int): Int =
  (seconds + direction * BlockLimits.SECONDS_STEP).coerceIn(BlockLimits.SECONDS_MIN, BlockLimits.SECONDS_MAX)

internal fun stepLoops(loops: Int, direction: Int): Int =
  (loops + direction).coerceIn(BlockLimits.LOOPS_MIN, BlockLimits.LOOPS_MAX)

/** What the block editor has selected: a block or a whole group, by id. */
sealed interface Selection {
  val id: Int

  data class OfBlock(override val id: Int) : Selection

  data class OfGroup(override val id: Int) : Selection
}

/** A change made in the block editor. */
sealed interface BlockEdit {
  /** Selects [selection], or clears the selection if it is already selected (or null). */
  data class Select(val selection: Selection?) : BlockEdit

  data class StepBlock(val id: Int, val direction: Int) : BlockEdit

  /** Makes a run block a walk and vice versa. */
  data class SwapType(val id: Int) : BlockEdit

  data class DuplicateBlock(val id: Int) : BlockEdit

  /** Ignored for the last block of the plan. */
  data class DeleteBlock(val id: Int) : BlockEdit

  /** One place earlier (-1) or later (+1); across into the neighbouring group at a group's edge. */
  data class MoveBlock(val id: Int, val direction: Int) : BlockEdit

  /** Drops a block at [index] of the group at [groupIndex], counted with the block taken out. */
  data class DropBlock(val id: Int, val groupIndex: Int, val index: Int) : BlockEdit

  data class StepLoops(val groupId: Int, val direction: Int) : BlockEdit

  data class DuplicateGroup(val id: Int) : BlockEdit

  /** Ignored for the last group. */
  data class DeleteGroup(val id: Int) : BlockEdit

  data class MoveGroup(val id: Int, val direction: Int) : BlockEdit

  /** A 1:00 block after the selected block, else at the end of the selected group, else at the very end. */
  data class Add(val type: BlockType) : BlockEdit

  /** A run 1:00 + walk 1:00 group with 2 loops, after the selection, else at the end. */
  data object AddGroup : BlockEdit
}

/**
 * The plan's groups as the block editor sees them, with what is selected. Every edit keeps the
 * plan valid: no empty groups, at least one block, ids unique.
 */
data class BlockEditor(val groups: List<BlockGroup>, val selection: Selection? = null) {
  fun edit(edit: BlockEdit): BlockEditor =
    when (edit) {
      is BlockEdit.Select -> copy(selection = edit.selection.takeIf { it != selection })
      is BlockEdit.StepBlock -> mapBlock(edit.id) { it.copy(seconds = stepSeconds(it.seconds, edit.direction)) }
      is BlockEdit.SwapType -> mapBlock(edit.id) { it.copy(type = it.type.other) }
      is BlockEdit.DuplicateBlock -> duplicateBlock(edit.id)
      is BlockEdit.DeleteBlock -> deleteBlock(edit.id)
      is BlockEdit.MoveBlock -> moveBlock(edit.id, edit.direction)
      is BlockEdit.DropBlock -> copy(groups = groups.withBlockMoved(edit.id, edit.groupIndex, edit.index).pruned())
      is BlockEdit.StepLoops -> mapGroup(edit.groupId) { it.copy(loops = stepLoops(it.loops, edit.direction)) }
      is BlockEdit.DuplicateGroup -> duplicateGroup(edit.id)
      is BlockEdit.DeleteGroup -> deleteGroup(edit.id)
      is BlockEdit.MoveGroup -> moveGroup(edit.id, edit.direction)
      is BlockEdit.Add -> add(edit.type)
      BlockEdit.AddGroup -> addGroup()
    }

  private val nextId: Int
    get() = groups.maxOf { g -> maxOf(g.id, g.blocks.maxOf { it.id }) } + 1

  private fun locate(blockId: Int): Pair<Int, Int>? {
    groups.forEachIndexed { gi, g ->
      val bi = g.blocks.indexOfFirst { it.id == blockId }
      if (bi >= 0) return gi to bi
    }
    return null
  }

  private fun mapBlock(id: Int, transform: (Block) -> Block) =
    copy(groups = groups.map { g -> g.copy(blocks = g.blocks.map { if (it.id == id) transform(it) else it }) })

  private fun mapGroup(id: Int, transform: (BlockGroup) -> BlockGroup) =
    copy(groups = groups.map { if (it.id == id) transform(it) else it })

  private fun withBlocks(gi: Int, blocks: List<Block>, selection: Selection? = this.selection) =
    BlockEditor(groups.toMutableList().apply { set(gi, get(gi).copy(blocks = blocks)) }.pruned(), selection)

  private fun duplicateBlock(id: Int): BlockEditor {
    val (gi, bi) = locate(id) ?: return this
    val copy = groups[gi].blocks[bi].copy(id = nextId)
    return withBlocks(gi, groups[gi].blocks.toMutableList().apply { add(bi + 1, copy) }, Selection.OfBlock(copy.id))
  }

  private fun deleteBlock(id: Int): BlockEditor {
    if (groups.sumOf { it.blocks.size } < 2) return this
    val (gi, bi) = locate(id) ?: return this
    return withBlocks(gi, groups[gi].blocks.toMutableList().apply { removeAt(bi) }, null)
  }

  private fun moveBlock(id: Int, direction: Int): BlockEditor {
    val (gi, bi) = locate(id) ?: return this
    val size = groups[gi].blocks.size
    val (toGroup, toIndex) =
      when {
        direction < 0 && bi > 0 -> gi to bi - 1
        direction > 0 && bi < size - 1 -> gi to bi + 1
        direction < 0 && gi > 0 -> gi - 1 to groups[gi - 1].blocks.size
        direction > 0 && gi < groups.size - 1 -> gi + 1 to 0
        else -> return this
      }
    return copy(groups = groups.withBlockMoved(id, toGroup, toIndex).pruned())
  }

  private fun duplicateGroup(id: Int): BlockEditor {
    val gi = groups.indexOfFirst { it.id == id }.takeIf { it >= 0 } ?: return this
    var next = nextId
    val source = groups[gi]
    val copy = BlockGroup(next++, source.loops, source.blocks.map { it.copy(id = next++) })
    return BlockEditor(groups.toMutableList().apply { add(gi + 1, copy) }, Selection.OfGroup(copy.id))
  }

  private fun deleteGroup(id: Int): BlockEditor {
    if (groups.size < 2) return this
    return BlockEditor(groups.filterNot { it.id == id }, null)
  }

  private fun moveGroup(id: Int, direction: Int): BlockEditor {
    val gi = groups.indexOfFirst { it.id == id }
    val to = gi + direction
    if (gi < 0 || to !in groups.indices) return this
    return copy(groups = groups.toMutableList().apply { add(to, removeAt(gi)) })
  }

  private fun add(type: BlockType): BlockEditor {
    val block = Block(nextId, type, 60)
    val sel = selection
    val at = (sel as? Selection.OfBlock)?.let { locate(it.id) }
    val selectedGroup = (sel as? Selection.OfGroup)?.let { s -> groups.indexOfFirst { it.id == s.id } } ?: -1
    val (gi, bi) =
      when {
        at != null -> at.first to at.second + 1
        selectedGroup >= 0 -> selectedGroup to groups[selectedGroup].blocks.size
        else -> groups.lastIndex to groups.last().blocks.size
      }
    return withBlocks(gi, groups[gi].blocks.toMutableList().apply { add(bi, block) }, Selection.OfBlock(block.id))
  }

  private fun addGroup(): BlockEditor {
    var next = nextId
    val group =
      BlockGroup(next++, 2, listOf(Block(next++, BlockType.Run, 60), Block(next, BlockType.Walk, 60)))
    val at =
      when (val sel = selection) {
        null -> groups.size
        is Selection.OfGroup -> groups.indexOfFirst { it.id == sel.id }.let { if (it < 0) groups.size else it + 1 }
        is Selection.OfBlock -> (locate(sel.id)?.first ?: groups.lastIndex) + 1
      }
    return BlockEditor(groups.toMutableList().apply { add(at, group) }, Selection.OfGroup(group.id))
  }
}

/**
 * The groups with block [id] taken out and put back at [index] of the group at [groupIndex].
 * Groups left empty stay in place, so a drag can lay out where the block would land without the
 * list shifting under the finger; the editor removes them when the block is dropped.
 */
fun List<BlockGroup>.withBlockMoved(id: Int, groupIndex: Int, index: Int): List<BlockGroup> {
  val block = asSequence().flatMap { it.blocks }.firstOrNull { it.id == id } ?: return this
  val without = map { g -> g.copy(blocks = g.blocks.filterNot { it.id == id }) }
  val gi = groupIndex.coerceIn(without.indices)
  return without.toMutableList().apply {
    val target = get(gi)
    set(gi, target.copy(blocks = target.blocks.toMutableList().apply { add(index.coerceIn(0, size), block) }))
  }
}

private fun List<BlockGroup>.pruned(): List<BlockGroup> = filter { it.blocks.isNotEmpty() }
