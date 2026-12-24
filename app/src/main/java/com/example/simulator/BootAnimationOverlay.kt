package com.example.simulator

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MonoTextStyle
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BootAnimationOverlay(
    request: BootRequest,
    customSplashBitmap: Bitmap?,
    optimization: OptimizationSettings,
    onFinished: () -> Unit,
) {
    // Stage 0 = hardware splash (Tecno Pova 7 Neo / custom logo.img)
    // Stage 1 = ROM boot animation (real animated graphics, no plain loading bar!)
    var stage by remember(request.rebootId) { mutableIntStateOf(0) }

    LaunchedEffect(request.rebootId) {
        val splashMs = if (optimization.reducedAnimations) 700L else 1250L
        val animMs = if (request.targetAfterBoot != BootTarget.HOME) {
            800L
        } else if (optimization.reducedAnimations) {
            1300L
        } else {
            2450L
        }
        delay(splashMs)
        stage = 1
        delay(animMs)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished,
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = stage,
            transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(250)) },
            label = "boot_stage",
        ) { currentStage ->
            if (currentStage == 0) {
                HardwareSplashStage(
                    customSplashBitmap = customSplashBitmap,
                    target = request.targetAfterBoot,
                )
            } else {
                when (request.targetAfterBoot) {
                    BootTarget.RECOVERY -> RecoveryBootText(label = "Booting Recovery...")
                    BootTarget.FASTBOOT -> RecoveryBootText(label = "Entering FASTBOOTD...")
                    BootTarget.HOME -> RomBootAnimationStage(
                        rom = request.rom,
                        limitParticles = optimization.limitBootParticles,
                    )
                }
            }
        }
    }
}

@Composable
private fun HardwareSplashStage(
    customSplashBitmap: Bitmap?,
    target: BootTarget,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(28.dp),
    ) {
        if (customSplashBitmap != null) {
            Image(
                bitmap = customSplashBitmap.asImageBitmap(),
                contentDescription = "Кастомный экран загрузки",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 280.dp)
                    .clip(RoundedCornerShape(18.dp)),
            )
        } else {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "TECNO",
                    color = Color.White,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 7.sp,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "POVA 7 NEO",
                    color = Color(0xFFAAAAAA),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 4.sp,
                )
                if (target != BootTarget.HOME) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (target == BootTarget.RECOVERY) "RECOVERY MODE" else "FASTBOOT MODE",
                        color = Color(0xFFFFD54F),
                        style = MonoTextStyle,
                    )
                }
            }
        }

        // Authentic bottom bootloader & Android mark
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Unlocked Bootloader • Orange State",
                color = Color(0xFFFFAB40).copy(alpha = 0.85f),
                style = MonoTextStyle.copy(fontSize = 10.sp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "POWERED BY android",
                color = Color(0xFF777777),
                fontSize = 12.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun RecoveryBootText(label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            color = Color.White,
            style = MonoTextStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "KatroDroid Virtual Bootloader",
            color = Color(0xFF777777),
            style = MonoTextStyle,
        )
    }
}

@Composable
private fun RomBootAnimationStage(
    rom: SimRom,
    limitParticles: Boolean,
) {
    val infinite = rememberInfiniteTransition(label = "rom_boot")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        when (rom) {
            SimRom.EVOLUTION_X -> EvolutionXBootCanvas(phase, pulse, limitParticles)
            SimRom.LINEAGE_OS -> LineageOsBootCanvas(phase)
            SimRom.PIXEL_EXPERIENCE -> PixelExperienceBootCanvas(phase, pulse)
            SimRom.ORIGIN_OS -> OriginOsBootCanvas(phase, pulse, limitParticles)
            SimRom.CR_DROID -> CrDroidBootCanvas(phase, pulse)
            SimRom.HIOS_STOCK, SimRom.CUSTOM_SYSTEM_IMG -> GenericSleekBootCanvas(rom.accentColor, phase, pulse)
        }

        Spacer(modifier = Modifier.height(26.dp))

        Text(
            text = when (rom) {
                SimRom.EVOLUTION_X -> "EVOLUTION X"
                SimRom.LINEAGE_OS -> "LINEAGE"
                SimRom.PIXEL_EXPERIENCE -> "Pixel Experience"
                SimRom.CR_DROID -> "crDroid"
                SimRom.ORIGIN_OS -> "OriginOS"
                SimRom.HIOS_STOCK -> "HiOS"
                SimRom.CUSTOM_SYSTEM_IMG -> "CUSTOM GSI"
            },
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = if (rom == SimRom.EVOLUTION_X) 5.sp else 2.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = when (rom) {
                SimRom.EVOLUTION_X -> "#KeepEvolving"
                SimRom.LINEAGE_OS -> "Tecno Pova 7 Neo • ${rom.androidVersion}"
                SimRom.PIXEL_EXPERIENCE -> rom.version
                SimRom.ORIGIN_OS -> "Fluid Motion Engine"
                else -> rom.version
            },
            color = rom.accentColor.copy(alpha = 0.9f),
            style = MonoTextStyle.copy(fontSize = 12.sp),
        )
    }
}

@Composable
private fun EvolutionXBootCanvas(phase: Float, pulse: Float, limitParticles: Boolean) {
    Canvas(modifier = Modifier.size(160.dp)) {
        val c = center
        val r = size.minDimension * 0.36f
        // Rotating cosmic halo rings
        rotate(phase * 360f) {
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(Color(0xFF4F8BFF), Color.Transparent, Color(0xFFFFFFFF), Color.Transparent, Color(0xFF4F8BFF))
                ),
                radius = r * pulse,
                center = c,
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        if (!limitParticles) {
            rotate(-phase * 240f) {
                drawCircle(
                    color = Color(0xFF4F8BFF).copy(alpha = 0.35f),
                    radius = r * 1.24f,
                    center = c,
                    style = Stroke(width = 2.dp.toPx()),
                )
                for (i in 0 until 6) {
                    val ang = i * (PI / 3.0)
                    val px = c.x + (r * 1.24f * cos(ang)).toFloat()
                    val py = c.y + (r * 1.24f * sin(ang)).toFloat()
                    drawCircle(color = Color.White, radius = 3.5.dp.toPx(), center = Offset(px, py))
                }
            }
        }
        // Bold glowing X emblem
        val xHalf = r * 0.48f
        drawLine(
            color = Color.White,
            start = Offset(c.x - xHalf, c.y - xHalf),
            end = Offset(c.x + xHalf, c.y + xHalf),
            strokeWidth = 9.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color(0xFF4F8BFF),
            start = Offset(c.x + xHalf, c.y - xHalf),
            end = Offset(c.x - xHalf, c.y + xHalf),
            strokeWidth = 9.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun LineageOsBootCanvas(phase: Float) {
    // Signature LineageOS sweeping teal curve + 3 gliding circles
    Canvas(modifier = Modifier.size(width = 240.dp, height = 100.dp)) {
        val w = size.width
        val h = size.height
        val arcPath = Path().apply {
            moveTo(w * 0.08f, h * 0.72f)
            quadraticTo(w * 0.50f, h * 0.06f, w * 0.92f, h * 0.72f)
        }
        drawPath(
            path = arcPath,
            color = Color(0xFF16A085).copy(alpha = 0.5f),
            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round),
        )
        val dotT = (phase * 1.0f) % 1f
        val x = (1 - dotT) * (1 - dotT) * (w * 0.08f) + 2 * (1 - dotT) * dotT * (w * 0.50f) + dotT * dotT * (w * 0.92f)
        val y = (1 - dotT) * (1 - dotT) * (h * 0.72f) + 2 * (1 - dotT) * dotT * (h * 0.06f) + dotT * dotT * (h * 0.72f)
        val mainR = 16.dp.toPx()
        drawCircle(color = Color(0xFF16A085), radius = mainR, center = Offset(x, y))
        drawCircle(color = Color.Black, radius = mainR * 0.52f, center = Offset(x, y))
        drawCircle(color = Color(0xFF56E0C2), radius = 8.dp.toPx(), center = Offset(w * 0.14f, h * 0.65f))
        drawCircle(color = Color(0xFF56E0C2), radius = 8.dp.toPx(), center = Offset(w * 0.86f, h * 0.65f))
    }
}

@Composable
private fun PixelExperienceBootCanvas(phase: Float, pulse: Float) {
    val colors = listOf(Color(0xFF4285F4), Color(0xFFEA4335), Color(0xFFFBBC04), Color(0xFF34A853))
    Canvas(modifier = Modifier.size(width = 200.dp, height = 100.dp)) {
        val spacing = size.width / 5f
        colors.forEachIndexed { idx, color ->
            val wave = sin((phase * 2f * PI + idx * 1.1).toDouble()).toFloat()
            val x = spacing * (idx + 1)
            val y = size.height / 2f + wave * 18.dp.toPx()
            drawCircle(
                color = color,
                radius = 10.dp.toPx() * (0.9f + 0.18f * pulse),
                center = Offset(x, y),
            )
        }
    }
}

@Composable
private fun OriginOsBootCanvas(phase: Float, pulse: Float, limitParticles: Boolean) {
    Canvas(modifier = Modifier.size(160.dp)) {
        val c = center
        val r = size.minDimension * 0.34f
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFF7B61FF), Color(0xFF00D2FF).copy(alpha = 0.25f), Color.Transparent)),
            radius = r * 1.45f * pulse,
            center = c,
        )
        if (!limitParticles) {
            rotate(phase * 360f) {
                drawCircle(color = Color(0xFF00D2FF), radius = 14.dp.toPx(), center = Offset(c.x + r * 0.7f, c.y))
                drawCircle(color = Color(0xFF7B61FF), radius = 18.dp.toPx(), center = Offset(c.x - r * 0.7f, c.y))
            }
        }
        drawCircle(
            color = Color.White,
            radius = 22.dp.toPx() * pulse,
            center = c,
            style = Stroke(width = 6.dp.toPx()),
        )
    }
}

@Composable
private fun CrDroidBootCanvas(phase: Float, pulse: Float) {
    Canvas(modifier = Modifier.size(150.dp)) {
        val c = center
        val r = size.minDimension * 0.35f
        rotate(phase * 360f) {
            drawCircle(
                brush = Brush.sweepGradient(listOf(Color(0xFF00E5FF), Color.Transparent, Color(0xFF00E5FF))),
                radius = r,
                center = c,
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        rotate(-phase * 180f) {
            val d = r * 0.55f * pulse
            val p = Path().apply {
                moveTo(c.x, c.y - d)
                lineTo(c.x + d, c.y)
                lineTo(c.x, c.y + d)
                lineTo(c.x - d, c.y)
                close()
            }
            drawPath(p, color = Color.White, style = Stroke(width = 4.dp.toPx()))
        }
    }
}

@Composable
private fun GenericSleekBootCanvas(accent: Color, phase: Float, pulse: Float) {
    Canvas(modifier = Modifier.size(140.dp)) {
        val c = center
        val r = size.minDimension * 0.36f
        rotate(phase * 360f) {
            drawCircle(
                brush = Brush.sweepGradient(listOf(accent, Color.Transparent, Color.White, Color.Transparent)),
                radius = r,
                center = c,
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        drawCircle(color = accent.copy(alpha = 0.25f), radius = r * 0.55f * pulse, center = c)
        drawCircle(color = Color.White, radius = 8.dp.toPx(), center = c)
    }
}
