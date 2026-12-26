package com.example.ui.components

import android.content.Context
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.ai.AvatarEmotion
import com.example.data.ai.AvatarEnvironment
import com.example.data.ai.AvatarQuality
import com.example.data.ai.AvatarStyle
import com.example.data.ai.VoiceState
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.CyanDeep
import com.example.ui.theme.DeepNavyVoid
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.LavenderGlow
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.RoseWarmth
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun emotionAccent(emotion: AvatarEmotion): Color = when (emotion) {
    AvatarEmotion.HAPPY -> EmeraldOnline
    AvatarEmotion.EXCITED -> ElectricBlue
    AvatarEmotion.CARING -> RoseWarmth
    AvatarEmotion.MOTIVATIONAL -> AmberNotice
    AvatarEmotion.CURIOUS -> NeonPurple
    AvatarEmotion.SURPRISED -> AmberNotice
    AvatarEmotion.SAD -> Color(0xFF7FA6EE)
    AvatarEmotion.SLEEPY -> Color(0xFF8C7BBF)
    AvatarEmotion.CONFUSED -> Color(0xFFFFB74D)
    AvatarEmotion.NEUTRAL -> ElectricBlue
}

private fun environmentGradient(env: AvatarEnvironment, accent: Color): List<Color> = when (env) {
    AvatarEnvironment.AI_LAB -> listOf(Color(0xFF06102B), accent.copy(alpha = 0.22f), NeonPurple.copy(alpha = 0.14f), DeepNavyVoid)
    AvatarEnvironment.HOLO_ROOM -> listOf(Color(0xFF150A30), NeonPurple.copy(alpha = 0.28f), Color(0xFF061530))
    AvatarEnvironment.MODERN_STUDIO -> listOf(Color(0xFF101830), Color(0xFF281A45), ObsidianNight)
    AvatarEnvironment.MINIMAL_DARK -> listOf(DeepNavyVoid, Color(0xFF0D142C), DeepNavyVoid)
    AvatarEnvironment.NIGHT_STUDY -> listOf(Color(0xFF181122), Color(0xFF0A1432), DeepNavyVoid)
}

/**
 * Checks honestly at runtime whether a real rigged GLB/GLTF 3D avatar file
 * has been bundled under app/src/main/assets/models/.
 */
fun detectBundled3dAvatarAsset(context: Context): String? {
    return try {
        val candidates = listOf("models/kaveri.glb", "models/kaveri.gltf", "kaveri.glb")
        candidates.firstOrNull { relPath ->
            val dir = relPath.substringBeforeLast('/', "")
            val file = relPath.substringAfterLast('/')
            val entries = context.assets.list(dir).orEmpty()
            entries.contains(file)
        }
    } catch (_: Exception) {
        null
    }
}

@Composable
fun InteractiveAvatarStage(
    style: AvatarStyle,
    environment: AvatarEnvironment,
    emotion: AvatarEmotion,
    voiceState: VoiceState,
    audioLevel: Float,
    animationEnabled: Boolean,
    lipSyncEnabled: Boolean,
    quality: AvatarQuality,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    stageHeight: Dp = 300.dp,
    showStatusBadge: Boolean = true,
    onTapAvatar: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val bundledModel = remember(context) { detectBundled3dAvatarAsset(context) }
    val accent = emotionAccent(emotion)
    val shouldAnimate = animationEnabled && !reducedMotion && quality != AvatarQuality.BATTERY_SAVER

    var targetTiltX by remember { mutableFloatStateOf(0f) }
    var targetTiltY by remember { mutableFloatStateOf(0f) }
    var tapPulse by remember { mutableStateOf(false) }

    val tiltX by animateFloatAsState(
        targetValue = targetTiltX,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tilt_x"
    )
    val tiltY by animateFloatAsState(
        targetValue = targetTiltY,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tilt_y"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "avatar_motion")
    val breath by if (shouldAnimate) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breath"
        )
    } else {
        remember { mutableStateOf(0.5f) }
    }

    val ringRotation by if (shouldAnimate) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 15000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ring_rotation"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    val activeLevel = if (lipSyncEnabled && (voiceState == VoiceState.SPEAKING || voiceState == VoiceState.LISTENING)) {
        audioLevel.coerceIn(0f, 1f)
    } else {
        0f
    }

    val modeLabel = if (bundledModel != null) "3D Asset Found" else "2D Holo Fallback"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(stageHeight)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(environmentGradient(environment, accent)))
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        ElectricBlue.copy(alpha = 0.72f),
                        NeonPurple.copy(alpha = 0.65f),
                        accent.copy(alpha = 0.48f)
                    )
                ),
                shape = RoundedCornerShape(28.dp)
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        tapPulse = !tapPulse
                        onTapAvatar?.invoke()
                    }
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        targetTiltX = 0f
                        targetTiltY = 0f
                    },
                    onDragCancel = {
                        targetTiltX = 0f
                        targetTiltY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        targetTiltY = (targetTiltY + dragAmount.x * 0.12f).coerceIn(-16f, 16f)
                        targetTiltX = (targetTiltX - dragAmount.y * 0.12f).coerceIn(-12f, 12f)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Rotating neon electric-blue / purple rings + reactive spectrum
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.47f)
            val baseRadius = size.minDimension * 0.38f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ElectricBlue.copy(alpha = 0.24f + activeLevel * 0.16f),
                        NeonPurple.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * 1.55f
                ),
                center = center,
                radius = baseRadius * 1.55f
            )

            drawArc(
                brush = Brush.sweepGradient(listOf(ElectricBlue, NeonPurple, ElectricBlue)),
                startAngle = ringRotation,
                sweepAngle = 225f,
                useCenter = false,
                topLeft = Offset(center.x - baseRadius, center.y - baseRadius),
                size = Size(baseRadius * 2f, baseRadius * 2f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            drawArc(
                color = NeonPurple.copy(alpha = 0.42f),
                startAngle = -ringRotation * 0.7f,
                sweepAngle = 155f,
                useCenter = false,
                topLeft = Offset(center.x - baseRadius * 1.15f, center.y - baseRadius * 1.15f),
                size = Size(baseRadius * 2.3f, baseRadius * 2.3f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )

            if (quality == AvatarQuality.HIGH || activeLevel > 0.05f) {
                val barCount = 40
                val innerR = baseRadius * 1.03f
                for (i in 0 until barCount) {
                    val angle = ((i.toFloat() / barCount) * 360f + ringRotation * 0.35f) * (PI / 180.0)
                    val wave = ((sin(i * 0.9f + breath * 6f) + 1f) * 0.5f)
                    val len = (5f + wave * 12f + activeLevel * 38f) * (0.4f + 0.6f * wave)
                    val start = Offset(
                        center.x + cos(angle).toFloat() * innerR,
                        center.y + sin(angle).toFloat() * innerR
                    )
                    val end = Offset(
                        center.x + cos(angle).toFloat() * (innerR + len),
                        center.y + sin(angle).toFloat() * (innerR + len)
                    )
                    drawLine(
                        color = when {
                            i % 3 == 0 -> ElectricBlue.copy(alpha = 0.72f)
                            i % 3 == 1 -> NeonPurple.copy(alpha = 0.62f)
                            else -> CyanDeep.copy(alpha = 0.55f)
                        },
                        start = start,
                        end = end,
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // Render-mode pill at top-right disclosing honest 2D fallback vs bundled GLB
        Surface(
            shape = CircleShape,
            color = DeepNavyVoid.copy(alpha = 0.76f),
            border = BorderStroke(1.dp, if (bundledModel != null) EmeraldOnline.copy(alpha = 0.5f) else NeonPurple.copy(alpha = 0.45f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
        ) {
            Text(
                text = modeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (bundledModel != null) EmeraldOnline else LavenderGlow,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        // Interactive 3D-parallax portrait frame (responds to touch drag + breathing + speaking pulse)
        val portraitSize = stageHeight * 0.68f
        Box(
            modifier = Modifier
                .size(portraitSize)
                .graphicsLayer {
                    val scale = 1f + (breath - 0.5f) * 0.028f + activeLevel * 0.045f + if (tapPulse) 0.01f else 0f
                    scaleX = scale
                    scaleY = scale
                    translationY = (breath - 0.5f) * -6f
                    rotationX = tiltX
                    rotationY = tiltY
                    cameraDistance = 14f * density
                }
                .clip(CircleShape)
                .border(
                    width = (2.5f + activeLevel * 3f).dp,
                    brush = Brush.sweepGradient(listOf(ElectricBlue, NeonPurple, RoseWarmth, ElectricBlue)),
                    shape = CircleShape
                )
                .padding(4.dp)
        ) {
            Image(
                painter = painterResource(id = style.portraitRes),
                contentDescription = "Kaveri avatar (${style.label}, ${emotion.label}, drag to tilt)",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )

            // Subtle holographic speaking rim sheen inside portrait frame
            if (activeLevel > 0.05f || voiceState == VoiceState.PROCESSING) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color.Transparent, accent.copy(alpha = 0.14f + activeLevel * 0.18f))
                            )
                        )
                )
            }
        }

        // Bottom live lip-sync waveform equalizer + emotion badge
        if (showStatusBadge) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(22.dp)
                ) {
                    val weights = listOf(0.35f, 0.65f, 0.9f, 1f, 0.8f, 1f, 0.6f, 0.4f)
                    weights.forEachIndexed { idx, w ->
                        val dynamicH = if (activeLevel > 0.02f) {
                            (6f + activeLevel * 16f * w * (0.6f + 0.4f * sin(breath * 6f + idx).toFloat().coerceAtLeast(0f))).dp
                        } else if (voiceState == VoiceState.PROCESSING) {
                            (6f + 8f * ((sin(breath * 6.28f + idx * 0.7f) + 1f) * 0.5f)).dp
                        } else {
                            4.dp
                        }
                        Box(
                            modifier = Modifier
                                .size(width = 4.dp, height = dynamicH)
                                .clip(CircleShape)
                                .background(if (idx % 2 == 0) ElectricBlue else NeonPurple)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = CircleShape,
                    color = DeepNavyVoid.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = "${voiceState.label} • ${emotion.label} • Drag to tilt",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}
