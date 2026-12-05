package com.southerntw.stride.ui.blocks

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.southerntw.stride.ui.components.Dot
import com.southerntw.stride.ui.components.Glyph
import com.southerntw.stride.ui.components.GlyphIcon
import com.southerntw.stride.ui.components.PrimaryButton
import com.southerntw.stride.ui.components.ScreenHeader
import com.southerntw.stride.ui.components.SessionStrip
import com.southerntw.stride.ui.components.SoftButton
import com.southerntw.stride.ui.components.StepButton
import com.southerntw.stride.ui.components.StripSegment
import com.southerntw.stride.ui.components.StripTicks
import com.southerntw.stride.ui.components.ToolButton
import com.southerntw.stride.ui.setup.SetupViewModel
import com.southerntw.stride.ui.theme.StrideColors
import com.southerntw.stride.ui.theme.StrideTheme
import com.southerntw.stride.ui.theme.StrideType
import com.southerntw.stride.workout.Block
import com.southerntw.stride.workout.BlockEdit
import com.southerntw.stride.workout.BlockGroup
import com.southerntw.stride.workout.BlockType
import com.southerntw.stride.workout.PlanMode
import com.southerntw.stride.workout.Selection
import com.southerntw.stride.workout.WorkoutConfig
import com.southerntw.stride.workout.blockSeconds
import com.southerntw.stride.workout.formatClock

@Composable
fun BlockEditorScreen(viewModel: SetupViewModel, onDone: () -> Unit, modifier: Modifier = Modifier) {
  val config by viewModel.config.collectAsStateWithLifecycle()
  val selection by viewModel.selection.collectAsStateWithLifecycle()
  // The editor always shows and edits the custom plan, whichever mode is selected.
  BlockEditorContent(config.copy(mode = PlanMode.Custom), selection, viewModel::editBlocks, onDone, modifier)
}

/** A block being dragged by its handle: where its row started and how far the finger has moved, in dp. */
private data class Drag(val id: Int, val top0: Float, val dy: Float = 0f)

@Composable
internal fun BlockEditorContent(
  config: WorkoutConfig,
  selection: Selection?,
  onEdit: (BlockEdit) -> Unit,
  onDone: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var drag by remember { mutableStateOf<Drag?>(null) }
  val current = drag
  val slot = current?.let { dropSlot(config.groups, it.id, it.top0 + it.dy) }
  val groups = if (current != null && slot != null) tentative(config.groups, current.id, slot) else config.groups
  val shownSelection = if (current != null) null else selection
  val layout = EditorLayout(groups, shownSelection)
  val highlight = if (current != null) Selection.OfBlock(current.id) else selection

  Column(modifier.fillMaxSize().background(StrideColors.Background).safeDrawingPadding()) {
    ScreenHeader("blocks", onBack = onDone)
    Summary(config, highlight, onPick = { id -> if (selection != Selection.OfBlock(id)) onEdit(BlockEdit.Select(Selection.OfBlock(id))) })

    val scroll = rememberScrollState()
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
      val viewport = maxHeight.value
      AutoScroll(drag, scroll, viewport) { scrolled -> drag = drag?.let { it.copy(dy = it.dy + scrolled) } }
      Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 8.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(layout.height.dp)) {
          val width = maxWidth
          groups.forEachIndexed { gi, g ->
            key("g${g.id}") {
              if (g.blocks.isNotEmpty() || current != null) {
                GroupCard(
                  group = g,
                  index = gi,
                  top = layout.groupTop.getValue(g.id),
                  height = layout.groupHeight.getValue(g.id),
                  selected = shownSelection == Selection.OfGroup(g.id),
                  onEdit = onEdit,
                  modifier = Modifier.requiredWidth(width + 24.dp), // overhangs the list by 12dp a side
                )
              }
            }
          }
          for (g in groups) {
            for (b in g.blocks) {
              key("b${b.id}") {
                val held = current?.takeIf { it.id == b.id }
                val dragging = held != null
                val top =
                  if (held != null) {
                    (held.top0 + held.dy).coerceIn(EditorLayout.HEAD - 16f, layout.height - EditorLayout.ROW + 8f)
                  } else {
                    layout.blockTop.getValue(b.id)
                  }
                BlockRow(
                  block = b,
                  top = top,
                  animate = !dragging,
                  selected = shownSelection == Selection.OfBlock(b.id),
                  dragging = dragging,
                  onEdit = onEdit,
                  onDragStart = {
                    drag = Drag(b.id, EditorLayout(config.groups, null).blockTop.getValue(b.id))
                    if (selection != null) onEdit(BlockEdit.Select(null))
                  },
                  onDrag = { dy -> drag = drag?.let { it.copy(dy = it.dy + dy) } },
                  onDragEnd = {
                    drag?.let { d ->
                      val drop = dropSlot(config.groups, d.id, d.top0 + d.dy)
                      onEdit(BlockEdit.DropBlock(d.id, drop.groupIndex, drop.index))
                    }
                    drag = null
                  },
                  modifier = Modifier.requiredWidth(width + 12.dp),
                )
              }
            }
          }
        }
      }
    }

    Footer(onEdit, onDone)
  }
}

/** Scrolls the list while a dragged row is held near its top or bottom edge. */
@Composable
private fun AutoScroll(drag: Drag?, scroll: ScrollState, viewport: Float, onScrolled: (Float) -> Unit) {
  val dragging = drag != null
  val latest by rememberUpdatedState(drag)
  val scrolled by rememberUpdatedState(onScrolled)
  val density = LocalDensity.current
  LaunchedEffect(dragging) {
    if (!dragging) return@LaunchedEffect
    while (true) {
      withFrameNanos {}
      val d = latest ?: break
      val scrollDp = with(density) { scroll.value.toDp().value }
      // Row top within the viewport; the list starts 14dp into the scrolled content.
      val inView = 14f + d.top0 + d.dy - scrollDp
      val speed =
        when {
          inView < EDGE -> -SPEED
          inView > viewport - EditorLayout.ROW - EDGE -> SPEED
          else -> 0f
        }
      if (speed != 0f) {
        val px = with(density) { speed.dp.toPx() }
        val moved = scroll.scrollBy(px)
        if (moved != 0f) scrolled(with(density) { moved.toDp().value })
      }
    }
  }
}

private const val EDGE = 24f
private const val SPEED = 6f

/** Total time, the whole workout as a strip, and its minute marks. */
@Composable
private fun Summary(config: WorkoutConfig, highlight: Selection?, onPick: (Int) -> Unit) {
  data class Part(val seconds: Int, val type: BlockType?, val blockId: Int, val groupId: Int)
  val parts = buildList {
    if (config.warmUpEnabled) add(Part(config.warmUpMinutes * 60, null, -1, -1))
    for (g in config.groups) repeat(g.loops) { for (b in g.blocks) add(Part(b.seconds, b.type, b.id, g.id)) }
    if (config.coolDownEnabled) add(Part(config.coolDownMinutes * 60, null, -1, -1))
  }
  val total = config.totalSeconds
  val inBlocks = config.groups.blockSeconds()
  val segments =
    parts.map { p ->
      val on =
        when (highlight) {
          null -> true
          is Selection.OfBlock -> p.blockId == highlight.id
          is Selection.OfGroup -> p.groupId == highlight.id
        }
      val color =
        when (p.type) {
          BlockType.Run -> StrideColors.Run
          BlockType.Walk -> StrideColors.Walk
          null -> StrideColors.Rest
        }
      StripSegment(p.seconds.toDouble(), color, if (on) 1f else 0.25f)
    }
  val latestParts by rememberUpdatedState(parts)

  Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
    Text(formatClock(total.toLong()), style = StrideType.EditorTotal, color = StrideColors.Ink)
    Text(
      if (total == inBlocks) "total time" else "total time, ${formatClock(inBlocks.toLong())} in blocks",
      style = StrideType.Caption,
      color = StrideColors.Muted,
    )
    SessionStrip(
      segments,
      corner = 6.dp,
      modifier =
        Modifier.padding(top = 20.dp)
          .fillMaxWidth()
          .height(28.dp)
          .semantics { contentDescription = "Session timeline, ${formatClock(total.toLong())}" }
          .pointerInput(Unit) {
            detectTapGestures { tap ->
              val all = latestParts
              val sum = all.sumOf { it.seconds }.toFloat()
              var at = 0f
              for (p in all) {
                at += p.seconds / sum * size.width
                if (tap.x < at) {
                  if (p.blockId >= 0) onPick(p.blockId)
                  break
                }
              }
            }
          },
    )
    StripTicks(total.toDouble(), Modifier.padding(top = 4.dp))
  }
}

@Composable
private fun GroupCard(
  group: BlockGroup,
  index: Int,
  top: Float,
  height: Float,
  selected: Boolean,
  onEdit: (BlockEdit) -> Unit,
  modifier: Modifier = Modifier,
) {
  val y by animateDpAsState(top.dp, label = "groupTop")
  val h by animateDpAsState(height.dp, label = "groupHeight")
  val shape = RoundedCornerShape(16.dp)
  val each = group.loopSeconds.toLong()
  Column(
    modifier
      .offset(y = y)
      .height(h)
      .border(if (selected) 2.dp else 1.dp, if (selected) StrideColors.Ink else StrideColors.Outline, shape)
  ) {
    Row(
      Modifier.height(56.dp).padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Column(
        Modifier.weight(1f)
          .fillMaxHeight()
          .clip(RoundedCornerShape(10.dp))
          .clickable(role = Role.Button) { onEdit(BlockEdit.Select(Selection.OfGroup(group.id))) }
          .semantics {
            contentDescription = "Group ${index + 1}, ${group.loops} ${if (group.loops == 1) "loop" else "loops"}"
            stateDescription = if (selected) "expanded" else "collapsed"
          },
        verticalArrangement = Arrangement.Center,
      ) {
        Text("${group.loops} ${if (group.loops == 1) "loop" else "loops"}", style = StrideType.BodyStrong, color = StrideColors.Ink)
        Text(
          if (group.loops == 1) formatClock(each) else "${formatClock(each)} each, ${formatClock(each * group.loops)}",
          style = StrideType.Caption,
          color = StrideColors.Muted,
        )
      }
      StepButton(Glyph.Minus, "Fewer loops", enabled = true, onClick = { onEdit(BlockEdit.StepLoops(group.id, -1)) })
      StepButton(Glyph.Plus, "More loops", enabled = true, onClick = { onEdit(BlockEdit.StepLoops(group.id, +1)) })
    }
    if (selected) {
      Row(Modifier.height(48.dp).padding(horizontal = 2.dp)) {
        ToolButton({ onEdit(BlockEdit.DuplicateGroup(group.id)) }, label = "duplicate group")
        ToolButton({ onEdit(BlockEdit.DeleteGroup(group.id)) }, label = "delete group")
        Spacer(Modifier.weight(1f))
        ToolButton({ onEdit(BlockEdit.MoveGroup(group.id, -1)) }, glyph = Glyph.Up, description = "Move group earlier")
        ToolButton({ onEdit(BlockEdit.MoveGroup(group.id, +1)) }, glyph = Glyph.Down, description = "Move group later")
      }
    }
  }
}

@Composable
private fun BlockRow(
  block: Block,
  top: Float,
  animate: Boolean,
  selected: Boolean,
  dragging: Boolean,
  onEdit: (BlockEdit) -> Unit,
  onDragStart: () -> Unit,
  onDrag: (Float) -> Unit,
  onDragEnd: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val animated by animateDpAsState(top.dp, label = "blockTop")
  val y = if (animate) animated else top.dp
  val shape = RoundedCornerShape(12.dp)
  val color = if (block.type == BlockType.Run) StrideColors.Run else StrideColors.Walk
  val time = formatClock(block.seconds.toLong())
  val density = LocalDensity.current
  val start by rememberUpdatedState(onDragStart)
  val move by rememberUpdatedState(onDrag)
  val end by rememberUpdatedState(onDragEnd)

  Column(
    modifier
      .offset(y = y)
      .zIndex(if (dragging) 3f else if (selected) 2f else 1f)
      .then(if (dragging) Modifier.shadow(14.dp, shape) else Modifier)
      .clip(shape)
      .background(if (dragging || selected) StrideColors.Surface else Color.Transparent)
      .then(
        if (dragging || selected) Modifier.border(1.dp, if (dragging) StrideColors.Outline else StrideColors.TickLine, shape)
        else Modifier
      )
      .padding(horizontal = 6.dp)
  ) {
    Row(Modifier.height(60.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Column(
        Modifier.weight(1f)
          .fillMaxHeight()
          .clip(RoundedCornerShape(10.dp))
          .clickable(role = Role.Button) { onEdit(BlockEdit.Select(Selection.OfBlock(block.id))) }
          .semantics {
            contentDescription = "${block.type.label} $time"
            stateDescription = if (selected) "expanded" else "collapsed"
          },
        verticalArrangement = Arrangement.Center,
      ) {
        Text(time, style = StrideType.Value, color = StrideColors.Ink)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Dot(color)
          Text(block.type.label, style = StrideType.Caption, color = StrideColors.Muted)
        }
      }
      if (selected) {
        StepButton(Glyph.Minus, "Shorter", enabled = true, onClick = { onEdit(BlockEdit.StepBlock(block.id, -1)) })
        StepButton(Glyph.Plus, "Longer", enabled = true, onClick = { onEdit(BlockEdit.StepBlock(block.id, +1)) })
      }
      Box(
        Modifier.size(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .semantics {
            contentDescription = "Drag to reorder"
            customActions =
              listOf(
                CustomAccessibilityAction("Move earlier") { onEdit(BlockEdit.MoveBlock(block.id, -1)); true },
                CustomAccessibilityAction("Move later") { onEdit(BlockEdit.MoveBlock(block.id, +1)); true },
              )
          }
          .pointerInput(block.id) {
            detectDragGestures(
              onDragStart = { start() },
              onDragEnd = { end() },
              onDragCancel = { end() },
              onDrag = { change, amount ->
                change.consume()
                move(with(density) { amount.y.toDp().value })
              },
            )
          },
        contentAlignment = Alignment.Center,
      ) {
        GlyphIcon(Glyph.Grip, if (dragging) StrideColors.Ink else StrideColors.Off, 20.dp)
      }
    }
    if (selected) {
      Row(Modifier.height(48.dp).padding(horizontal = 0.dp).offset(x = (-4).dp)) {
        ToolButton({ onEdit(BlockEdit.SwapType(block.id)) }, label = "make ${block.type.other.label}")
        ToolButton({ onEdit(BlockEdit.DuplicateBlock(block.id)) }, label = "duplicate")
        ToolButton({ onEdit(BlockEdit.DeleteBlock(block.id)) }, label = "delete")
        Spacer(Modifier.weight(1f))
        ToolButton({ onEdit(BlockEdit.MoveBlock(block.id, -1)) }, glyph = Glyph.Up, description = "Move earlier")
        ToolButton({ onEdit(BlockEdit.MoveBlock(block.id, +1)) }, glyph = Glyph.Down, description = "Move later")
      }
    }
  }
}

@Composable
private fun Footer(onEdit: (BlockEdit) -> Unit, onDone: () -> Unit) {
  Column(
    Modifier.fillMaxWidth()
      .drawBehind { drawLine(StrideColors.Divider, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }
      .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      AddButton("run", StrideColors.Run, "Add run block", Modifier.weight(1f)) { onEdit(BlockEdit.Add(BlockType.Run)) }
      AddButton("walk", StrideColors.Walk, "Add walk block", Modifier.weight(1f)) { onEdit(BlockEdit.Add(BlockType.Walk)) }
      AddButton("group", null, "Add group", Modifier.weight(1f)) { onEdit(BlockEdit.AddGroup) }
    }
    PrimaryButton("done", onClick = onDone)
  }
}

@Composable
private fun AddButton(label: String, dot: Color?, description: String, modifier: Modifier, onClick: () -> Unit) {
  SoftButton(onClick = onClick, modifier = modifier.semantics { contentDescription = description }) {
    GlyphIcon(Glyph.Plus, StrideColors.Ink, 16.dp)
    if (dot != null) Dot(dot)
    Text(label, style = StrideType.Phase, color = StrideColors.Ink)
  }
}

@Preview(widthDp = 412, heightDp = 915)
@Composable
private fun BlockEditorPreview() {
  val groups =
    listOf(
      BlockGroup(1, 3, listOf(Block(2, BlockType.Run, 90), Block(3, BlockType.Walk, 90))),
      BlockGroup(4, 2, listOf(Block(5, BlockType.Run, 180), Block(6, BlockType.Walk, 180))),
    )
  StrideTheme {
    BlockEditorContent(WorkoutConfig(mode = PlanMode.Custom, customPlan = groups), Selection.OfBlock(5), onEdit = {}, onDone = {})
  }
}
