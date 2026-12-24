package com.example.ui.easteregg

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalKatroDesignSpec
import com.example.ui.theme.MonoTextStyle
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun EasterEggChooserDialog(
    catsEnabled: Boolean,
    onToggleCats: (Boolean) -> Unit,
    onOpenMinesweeper: () -> Unit,
    onDismiss: () -> Unit,
) {
    val spec = LocalKatroDesignSpec.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(spec.sheetRadius),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Секретное меню",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Закрыть",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = "Вы нашли пасхалку KatroFlash! Выберите режим:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Option 1: Котики на экран
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(spec.cardRadius))
                        .clickable { onToggleCats(!catsEnabled) }
                        .testTag("easter_egg_cats_option"),
                    shape = RoundedCornerShape(spec.cardRadius),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Котики на экран",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = if (catsEnabled) "Гуляют поверх интерфейса (тапните для мяу)" else "Запустить котиков поверх экрана",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = catsEnabled,
                            onCheckedChange = onToggleCats,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Option 2: Сапёр
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(spec.cardRadius))
                        .clickable {
                            onDismiss()
                            onOpenMinesweeper()
                        }
                        .testTag("easter_egg_minesweeper_option"),
                    shape = RoundedCornerShape(spec.cardRadius),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Сапёр (Minesweeper)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "Классическая мини-игра в стиле AMOLED",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(spec.buttonRadius),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Закрыть", color = MaterialTheme.colorScheme.onBackground)
                }
            }
        }
    }
}

// ============================================================
// Cute Roaming Cats Overlay
// ============================================================

private data class CatSpec(
    val id: Int,
    val yFraction: Float,
    val speedSec: Int,
    val sizeDp: Float,
    val initialPhase: Float,
    val isFilledWhite: Boolean,
    val bubbleText: String,
)

@Composable
fun CatsScreenOverlay(
    visible: Boolean,
    onDisable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!visible) return

    val primaryColor = MaterialTheme.colorScheme.primary
    val bgColor = MaterialTheme.colorScheme.background
    val cardColor = MaterialTheme.colorScheme.surfaceContainer

    val cats = remember {
        listOf(
            CatSpec(0, 0.84f, 11000, 48f, 0.05f, true, "мяу!"),
            CatSpec(1, 0.72f, 14500, 42f, 0.55f, false, "мурр~"),
            CatSpec(2, 0.14f, 13000, 40f, 0.30f, true, "фшш"),
            CatSpec(3, 0.48f, 16500, 44f, 0.80f, false, "=^.^="),
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "cats_motion")
    val phase0 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(cats[0].speedSec, easing = LinearEasing), RepeatMode.Restart),
        label = "cat0",
    )
    val phase1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(cats[1].speedSec, easing = LinearEasing), RepeatMode.Restart),
        label = "cat1",
    )
    val phase2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(cats[2].speedSec, easing = LinearEasing), RepeatMode.Restart),
        label = "cat2",
    )
    val phase3 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(cats[3].speedSec, easing = LinearEasing), RepeatMode.Restart),
        label = "cat3",
    )
    val blinkTick by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "blink",
    )
    val phases = listOf(phase0, phase1, phase2, phase3)

    var poppedCatId by remember { mutableIntStateOf(-1) }
    var popNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(popNonce) {
        if (poppedCatId >= 0) {
            delay(1100L)
            poppedCatId = -1
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()

        cats.forEachIndexed { idx, cat ->
            val raw = (phases[idx] + cat.initialPhase) % 2f
            val goingRight = raw < 1f
            val xFrac = if (goingRight) raw else (2f - raw)
            val bounceY = abs(sin(raw * Math.PI * 6f)).toFloat() * (if (poppedCatId == cat.id) 24f else 6f)
            val tailWave = sin(raw * Math.PI * 10f).toFloat()
            val isBlinking = blinkTick > 0.92f
            val catSizePx = cat.sizeDp * 2.2f
            val xPx = (xFrac * (widthPx - catSizePx).coerceAtLeast(10f)).roundToInt()
            val yPx = (cat.yFraction * (heightPx - catSizePx).coerceAtLeast(10f) - bounceY).roundToInt()

            Box(
                modifier = Modifier
                    .offset { IntOffset(xPx, yPx) }
                    .size(48.dp)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                    ) {
                        poppedCatId = cat.id
                        popNonce += 1
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(cat.sizeDp.dp)) {
                    val dir = if (goingRight) 1f else -1f
                    scale(scaleX = dir, scaleY = 1f) {
                        val w = size.width
                        val h = size.height
                        val bodyColor = if (cat.isFilledWhite) primaryColor else cardColor
                        val strokeColor = if (cat.isFilledWhite) bgColor else primaryColor

                        // Tail
                        val tailPath = Path().apply {
                            moveTo(w * 0.22f, h * 0.68f)
                            quadraticTo(
                                w * 0.04f,
                                h * (0.48f + tailWave * 0.12f),
                                w * 0.12f,
                                h * (0.28f + tailWave * 0.08f),
                            )
                        }
                        drawPath(
                            path = tailPath,
                            color = primaryColor,
                            style = Stroke(width = w * 0.07f, cap = StrokeCap.Round),
                        )

                        // Body
                        drawRoundRect(
                            color = bodyColor,
                            topLeft = Offset(w * 0.22f, h * 0.50f),
                            size = Size(w * 0.52f, h * 0.34f),
                            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
                        )
                        drawRoundRect(
                            color = strokeColor,
                            topLeft = Offset(w * 0.22f, h * 0.50f),
                            size = Size(w * 0.52f, h * 0.34f),
                            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
                            style = Stroke(width = w * 0.045f),
                        )

                        // Paws
                        drawRoundRect(
                            color = bodyColor,
                            topLeft = Offset(w * 0.28f, h * 0.78f),
                            size = Size(w * 0.11f, h * 0.14f),
                            cornerRadius = CornerRadius(4f, 4f),
                        )
                        drawRoundRect(
                            color = bodyColor,
                            topLeft = Offset(w * 0.56f, h * 0.78f),
                            size = Size(w * 0.11f, h * 0.14f),
                            cornerRadius = CornerRadius(4f, 4f),
                        )

                        // Ears
                        val leftEar = Path().apply {
                            moveTo(w * 0.44f, h * 0.32f)
                            lineTo(w * 0.48f, h * 0.10f)
                            lineTo(w * 0.60f, h * 0.27f)
                            close()
                        }
                        val rightEar = Path().apply {
                            moveTo(w * 0.62f, h * 0.27f)
                            lineTo(w * 0.75f, h * 0.10f)
                            lineTo(w * 0.80f, h * 0.34f)
                            close()
                        }
                        drawPath(leftEar, color = bodyColor)
                        drawPath(leftEar, color = strokeColor, style = Stroke(width = w * 0.04f, join = StrokeJoin.Round))
                        drawPath(rightEar, color = bodyColor)
                        drawPath(rightEar, color = strokeColor, style = Stroke(width = w * 0.04f, join = StrokeJoin.Round))

                        // Head
                        drawOval(
                            color = bodyColor,
                            topLeft = Offset(w * 0.40f, h * 0.24f),
                            size = Size(w * 0.44f, h * 0.36f),
                        )
                        drawOval(
                            color = strokeColor,
                            topLeft = Offset(w * 0.40f, h * 0.24f),
                            size = Size(w * 0.44f, h * 0.36f),
                            style = Stroke(width = w * 0.045f),
                        )

                        // Eyes
                        if (isBlinking || poppedCatId == cat.id) {
                            drawLine(
                                color = strokeColor,
                                start = Offset(w * 0.52f, h * 0.41f),
                                end = Offset(w * 0.59f, h * 0.41f),
                                strokeWidth = w * 0.045f,
                                cap = StrokeCap.Round,
                            )
                            drawLine(
                                color = strokeColor,
                                start = Offset(w * 0.67f, h * 0.41f),
                                end = Offset(w * 0.74f, h * 0.41f),
                                strokeWidth = w * 0.045f,
                                cap = StrokeCap.Round,
                            )
                        } else {
                            drawCircle(color = strokeColor, radius = w * 0.036f, center = Offset(w * 0.56f, h * 0.41f))
                            drawCircle(color = strokeColor, radius = w * 0.036f, center = Offset(w * 0.71f, h * 0.41f))
                        }

                        // Nose
                        drawCircle(color = strokeColor, radius = w * 0.025f, center = Offset(w * 0.64f, h * 0.48f))
                    }
                }

                // Meow speech bubble when tapped
                AnimatedVisibility(
                    visible = poppedCatId == cat.id,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.offset(y = (-34).dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            text = cat.bubbleText,
                            style = MonoTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }

        // Subtle dismiss pill in bottom-end above navigation bar
        Surface(
            onClick = onDisable,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 86.dp, end = 12.dp)
                .testTag("dismiss_cats_pill"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Pets,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Скрыть",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Убрать котиков",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

// ============================================================
// Playable AMOLED Minesweeper (Сапёр)
// ============================================================

private enum class MineDifficulty(val label: String, val size: Int, val mines: Int) {
    EASY("8×8", 8, 9),
    MEDIUM("9×9", 9, 12),
    HARD("10×10", 10, 18),
}

private data class MineCell(
    val isMine: Boolean = false,
    val isRevealed: Boolean = false,
    val isFlagged: Boolean = false,
    val adjacentMines: Int = 0,
)

private enum class GameStatus { READY, PLAYING, WON, LOST }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MinesweeperDialog(
    onDismiss: () -> Unit,
) {
    val spec = LocalKatroDesignSpec.current
    var difficulty by remember { mutableStateOf(MineDifficulty.EASY) }
    var board by remember(difficulty) {
        mutableStateOf(List(difficulty.size * difficulty.size) { MineCell() })
    }
    var status by remember(difficulty) { mutableStateOf(GameStatus.READY) }
    var flagMode by remember { mutableStateOf(false) }
    var elapsedSec by remember(difficulty) { mutableLongStateOf(0L) }

    val size = difficulty.size
    val totalMines = difficulty.mines
    val flaggedCount = board.count { it.isFlagged }
    val remainingMines = totalMines - flaggedCount

    LaunchedEffect(status) {
        while (status == GameStatus.PLAYING) {
            delay(1000L)
            elapsedSec += 1L
        }
    }

    fun resetGame(newDiff: MineDifficulty = difficulty) {
        difficulty = newDiff
        board = List(newDiff.size * newDiff.size) { MineCell() }
        status = GameStatus.READY
        elapsedSec = 0L
        flagMode = false
    }

    fun neighbors(index: Int, n: Int): List<Int> {
        val r = index / n
        val c = index % n
        val out = mutableListOf<Int>()
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val nr = r + dr
                val nc = c + dc
                if (nr in 0 until n && nc in 0 until n) out.add(nr * n + nc)
            }
        }
        return out
    }

    fun generateBoard(firstIndex: Int): List<MineCell> {
        val safeSet = (neighbors(firstIndex, size) + firstIndex).toSet()
        val candidates = (0 until size * size).filterNot { it in safeSet }.shuffled(Random)
        val mineSet = candidates.take(totalMines).toSet()
        val fresh = MutableList(size * size) { idx -> MineCell(isMine = idx in mineSet) }
        for (i in fresh.indices) {
            if (!fresh[i].isMine) {
                val adj = neighbors(i, size).count { fresh[it].isMine }
                fresh[i] = fresh[i].copy(adjacentMines = adj)
            }
        }
        return fresh
    }

    fun revealCell(index: Int) {
        if (status == GameStatus.WON || status == GameStatus.LOST) return
        val working = if (status == GameStatus.READY) {
            status = GameStatus.PLAYING
            generateBoard(index).toMutableList()
        } else {
            board.toMutableList()
        }

        val cell = working[index]
        if (cell.isRevealed || cell.isFlagged) return

        if (cell.isMine) {
            for (i in working.indices) {
                if (working[i].isMine) working[i] = working[i].copy(isRevealed = true)
            }
            board = working
            status = GameStatus.LOST
            return
        }

        val queue = ArrayDeque<Int>()
        queue.add(index)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            val c = working[cur]
            if (c.isRevealed || c.isFlagged) continue
            working[cur] = c.copy(isRevealed = true)
            if (c.adjacentMines == 0) {
                for (nb in neighbors(cur, size)) {
                    if (!working[nb].isRevealed && !working[nb].isMine) {
                        queue.add(nb)
                    }
                }
            }
        }

        val safeUnrevealed = working.count { !it.isMine && !it.isRevealed }
        if (safeUnrevealed == 0) {
            status = GameStatus.WON
            for (i in working.indices) {
                if (working[i].isMine) working[i] = working[i].copy(isFlagged = true)
            }
        }
        board = working
    }

    fun toggleFlag(index: Int) {
        if (status == GameStatus.WON || status == GameStatus.LOST) return
        val cur = board[index]
        if (cur.isRevealed) return
        val updated = board.toMutableList()
        updated[index] = cur.copy(isFlagged = !cur.isFlagged)
        board = updated
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            shape = RoundedCornerShape(spec.sheetRadius),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Сапёр",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { resetGame() }, modifier = Modifier.testTag("minesweeper_restart")) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Начать заново", tint = MaterialTheme.colorScheme.onBackground)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("minesweeper_close")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Difficulty chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MineDifficulty.entries.forEach { diff ->
                        FilterChip(
                            selected = difficulty == diff,
                            onClick = { resetGame(diff) },
                            label = { Text(diff.label, style = MonoTextStyle) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.background,
                                labelColor = MaterialTheme.colorScheme.onBackground,
                            ),
                            shape = RoundedCornerShape(spec.chipRadius),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Status bar: mines left, timer, game state
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Мин: $remainingMines",
                            style = MonoTextStyle.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = when (status) {
                                GameStatus.WON -> "Победа!"
                                GameStatus.LOST -> "Взрыв"
                                else -> "В игре"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = when (status) {
                                GameStatus.WON -> StatusGreen
                                GameStatus.LOST -> StatusRed
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        Text(
                            text = "%02d:%02d".format(elapsedSec / 60, elapsedSec % 60),
                            style = MonoTextStyle.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Grid board
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    for (r in 0 until size) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            for (c in 0 until size) {
                                val idx = r * size + c
                                val cell = board[idx]
                                val cellBg = when {
                                    cell.isRevealed && cell.isMine -> StatusRed.copy(alpha = 0.35f)
                                    cell.isRevealed -> MaterialTheme.colorScheme.background
                                    cell.isFlagged -> MaterialTheme.colorScheme.surfaceContainerHighest
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(cellBg)
                                        .border(
                                            width = 0.75.dp,
                                            color = if (cell.isRevealed) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                            else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(6.dp),
                                        )
                                        .combinedClickable(
                                            onClick = {
                                                if (flagMode) toggleFlag(idx) else revealCell(idx)
                                            },
                                            onLongClick = { toggleFlag(idx) },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    when {
                                        cell.isFlagged -> Icon(
                                            imageVector = Icons.Rounded.Flag,
                                            contentDescription = "Флаг",
                                            tint = StatusAmber,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        cell.isRevealed && cell.isMine -> Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = "Мина",
                                            tint = StatusRed,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        cell.isRevealed && cell.adjacentMines > 0 -> Text(
                                            text = cell.adjacentMines.toString(),
                                            style = MonoTextStyle.copy(
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = mineNumberColor(cell.adjacentMines, MaterialTheme.colorScheme.onBackground),
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Mode toggle & restart
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { flagMode = !flagMode },
                        shape = RoundedCornerShape(spec.buttonRadius),
                        border = BorderStroke(
                            1.dp,
                            if (flagMode) StatusAmber else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (flagMode) StatusAmber.copy(alpha = 0.14f) else MaterialTheme.colorScheme.background,
                            contentColor = MaterialTheme.colorScheme.onBackground,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("minesweeper_flag_mode"),
                    ) {
                        Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (flagMode) StatusAmber else MaterialTheme.colorScheme.onBackground)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (flagMode) "Режим флага: ВКЛ" else "Флаг (или удержание)", maxLines = 1, fontSize = 12.sp)
                    }
                    Button(
                        onClick = { resetGame() },
                        shape = RoundedCornerShape(spec.buttonRadius),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Text("Заново", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun mineNumberColor(count: Int, defaultColor: Color): Color = when (count) {
    1 -> defaultColor
    2 -> StatusGreen
    3 -> StatusRed
    4 -> StatusAmber
    else -> defaultColor.copy(alpha = 0.9f)
}
