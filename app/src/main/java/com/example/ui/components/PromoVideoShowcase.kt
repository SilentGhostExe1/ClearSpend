package com.example.ui.components

import android.speech.tts.TextToSpeech
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.LocalSemanticColors
import kotlinx.coroutines.delay
import java.util.Locale

private const val SCENE_DURATION_MS = 5200L

private enum class SceneOverlay {
    GAUGE,
    SCANNER,
    WAVEFORM,
    GROWTH_BARS
}

private data class PromoScene(
    val imageRes: Int,
    val title: String,
    val caption: String,
    val voiceScript: String,
    val overlay: SceneOverlay
)

private fun promoScenesFor(language: String): List<PromoScene> = when (language) {
    "fr" -> listOf(
        PromoScene(
            imageRes = R.drawable.img_hero_calm_finance_1798383956650,
            title = "Maîtrisez votre budget",
            caption = "Votre reste à vivre en temps réel",
            voiceScript = "Découvrez ClearSpend. Maîtrisez votre budget et suivez votre reste à vivre en temps réel, en toute sérénité.",
            overlay = SceneOverlay.GAUGE
        ),
        PromoScene(
            imageRes = R.drawable.img_promo_receipt_scan_1798386981445,
            title = "Scannez vos reçus",
            caption = "Classement instantané et intelligent",
            voiceScript = "Photographiez vos reçus. ClearSpend organise et classe vos dépenses en un instant.",
            overlay = SceneOverlay.SCANNER
        ),
        PromoScene(
            imageRes = R.drawable.img_empty_insights_1798383957967,
            title = "Anticipez avec l'IA",
            caption = "Conseils proactifs et abonnements",
            voiceScript = "Recevez des conseils proactifs et repérez vos abonnements avant qu'ils ne pèsent sur votre mois.",
            overlay = SceneOverlay.WAVEFORM
        ),
        PromoScene(
            imageRes = R.drawable.img_promo_savings_growth_1798386982272,
            title = "Atteignez vos objectifs",
            caption = "ClearSpend — Finance proactive",
            voiceScript = "Fixez vos objectifs et regardez votre épargne grandir chaque mois. ClearSpend, la finance proactive.",
            overlay = SceneOverlay.GROWTH_BARS
        )
    )
    "es" -> listOf(
        PromoScene(
            imageRes = R.drawable.img_hero_calm_finance_1798383956650,
            title = "Domina tu presupuesto",
            caption = "Tu saldo disponible en tiempo real",
            voiceScript = "Descubre ClearSpend. Domina tu presupuesto y controla tu saldo disponible en tiempo real, con total tranquilidad.",
            overlay = SceneOverlay.GAUGE
        ),
        PromoScene(
            imageRes = R.drawable.img_promo_receipt_scan_1798386981445,
            title = "Escanea tus recibos",
            caption = "Clasificación instantánea e inteligente",
            voiceScript = "Haz una foto a tus recibos. ClearSpend organiza y clasifica tus gastos al instante.",
            overlay = SceneOverlay.SCANNER
        ),
        PromoScene(
            imageRes = R.drawable.img_empty_insights_1798383957967,
            title = "Anticípate con IA",
            caption = "Consejos proactivos y suscripciones",
            voiceScript = "Recibe consejos proactivos y detecta suscripciones antes de que afecten tu mes.",
            overlay = SceneOverlay.WAVEFORM
        ),
        PromoScene(
            imageRes = R.drawable.img_promo_savings_growth_1798386982272,
            title = "Alcanza tus metas",
            caption = "ClearSpend — Finanzas proactivas",
            voiceScript = "Fija tus metas y mira crecer tu ahorro cada mes. ClearSpend, finanzas proactivas.",
            overlay = SceneOverlay.GROWTH_BARS
        )
    )
    else -> listOf(
        PromoScene(
            imageRes = R.drawable.img_hero_calm_finance_1798383956650,
            title = "Master your budget",
            caption = "Your safe-to-spend in real time",
            voiceScript = "Meet ClearSpend. Master your budget and track your safe-to-spend balance in real time, effortlessly.",
            overlay = SceneOverlay.GAUGE
        ),
        PromoScene(
            imageRes = R.drawable.img_promo_receipt_scan_1798386981445,
            title = "Scan every receipt",
            caption = "Instant smart expense sorting",
            voiceScript = "Snap any receipt photo. ClearSpend organizes and categorizes your spending in seconds.",
            overlay = SceneOverlay.SCANNER
        ),
        PromoScene(
            imageRes = R.drawable.img_empty_insights_1798383957967,
            title = "Stay ahead with AI",
            caption = "Proactive guidance & subscriptions",
            voiceScript = "Get proactive guidance and catch recurring subscriptions before they impact your month.",
            overlay = SceneOverlay.WAVEFORM
        ),
        PromoScene(
            imageRes = R.drawable.img_promo_savings_growth_1798386982272,
            title = "Reach your goals",
            caption = "ClearSpend — Proactive finance",
            voiceScript = "Set clear goals and watch your savings grow month after month. ClearSpend, proactive finance.",
            overlay = SceneOverlay.GROWTH_BARS
        )
    )
}

@Composable
fun PromoVideoShowcase(
    language: String,
    modifier: Modifier = Modifier,
    autoPlayVoice: Boolean = true
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isInspection = LocalInspectionMode.current
    val semantics = LocalSemanticColors.current

    val scenes = remember(language) { promoScenesFor(language) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(true) }
    var isVoiceEnabled by remember { mutableStateOf(autoPlayVoice) }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }

    val activeScene = scenes[currentIndex % scenes.size]
    val progressAnim = remember { Animatable(0f) }

    val locale = remember(language) {
        when (language) {
            "fr" -> Locale.FRENCH
            "es" -> Locale.forLanguageTag("es")
            else -> Locale.US
        }
    }

    val badgeLabel = remember(language) {
        when (language) {
            "fr" -> "PRÉSENTATION"
            "es" -> "PRESENTACIÓN"
            else -> "OVERVIEW"
        }
    }
    val playDesc = remember(language) {
        when (language) {
            "fr" -> "Lire"
            "es" -> "Reproducir"
            else -> "Play"
        }
    }
    val pauseDesc = remember(language) {
        when (language) {
            "fr" -> "Pause"
            "es" -> "Pausa"
            else -> "Pause"
        }
    }
    val muteDesc = remember(language) {
        when (language) {
            "fr" -> "Couper la voix off"
            "es" -> "Silenciar voz en off"
            else -> "Mute voice-over"
        }
    }
    val unmuteDesc = remember(language) {
        when (language) {
            "fr" -> "Activer la voix off"
            "es" -> "Activar voz en off"
            else -> "Enable voice-over"
        }
    }
    val nextSceneDesc = remember(language) {
        when (language) {
            "fr" -> "Scène suivante"
            "es" -> "Siguiente escena"
            else -> "Next scene"
        }
    }

    // Initialize Android TextToSpeech cleanly for voice-over narration
    DisposableEffect(context, isInspection) {
        if (isInspection) {
            return@DisposableEffect onDispose { }
        }
        var disposed = false
        var localTts: TextToSpeech? = null
        runCatching {
            localTts = TextToSpeech(context.applicationContext) { status ->
                if (!disposed && status == TextToSpeech.SUCCESS) {
                    ttsReady = true
                }
            }
            ttsInstance = localTts
        }
        onDispose {
            disposed = true
            ttsReady = false
            runCatching {
                localTts?.stop()
                localTts?.shutdown()
            }
            ttsInstance = null
        }
    }

    // Pause voice-over cleanly when app goes to background or a system dialog opens
    DisposableEffect(lifecycleOwner, ttsInstance) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                runCatching { ttsInstance?.stop() }
                isPlaying = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Trigger voice-over narration on active scene, language, play, or mute updates
    LaunchedEffect(ttsReady, ttsInstance, currentIndex, language, isPlaying, isVoiceEnabled) {
        val tts = ttsInstance ?: return@LaunchedEffect
        if (!isPlaying || !isVoiceEnabled || !ttsReady) {
            runCatching { tts.stop() }
            return@LaunchedEffect
        }
        runCatching {
            tts.language = locale
            tts.setSpeechRate(0.96f)
            tts.setPitch(1.01f)
            tts.speak(
                activeScene.voiceScript,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "promo_scene_${language}_$currentIndex"
            )
        }
    }

    // Smooth auto-advancing timeline for the 4-scene commercial spot
    LaunchedEffect(currentIndex, isPlaying, language) {
        if (!isPlaying) return@LaunchedEffect
        progressAnim.snapTo(0f)
        progressAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = SCENE_DURATION_MS.toInt(), easing = LinearEasing)
        )
        delay(80L)
        currentIndex = (currentIndex + 1) % scenes.size
    }

    // Continuous subtle Ken Burns zoom & pan per scene
    val kenBurnsScale = remember { Animatable(1.0f) }
    val kenBurnsPanX = remember { Animatable(0f) }
    LaunchedEffect(currentIndex, isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        kenBurnsScale.snapTo(1.0f)
        kenBurnsPanX.snapTo(if (currentIndex % 2 == 0) -8f else 8f)
        kenBurnsScale.animateTo(
            targetValue = 1.09f,
            animationSpec = tween(durationMillis = SCENE_DURATION_MS.toInt(), easing = FastOutSlowInEasing)
        )
    }
    LaunchedEffect(currentIndex, isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        kenBurnsPanX.animateTo(
            targetValue = if (currentIndex % 2 == 0) 8f else -8f,
            animationSpec = tween(durationMillis = SCENE_DURATION_MS.toInt(), easing = FastOutSlowInEasing)
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .testTag("promo_video_surface"),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, semantics.cardBorder.copy(alpha = 0.7f)),
        shadowElevation = 4.dp,
        color = Color(0xFF0A1F19)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = nextSceneDesc }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button
                ) {
                    currentIndex = (currentIndex + 1) % scenes.size
                }
        ) {
            // Animated video backdrop with Crossfade + Ken Burns drift
            Crossfade(
                targetState = activeScene,
                animationSpec = tween(durationMillis = 550),
                label = "promo_scene_backdrop"
            ) { scene ->
                val inspectionPainter = if (isInspection) painterResource(scene.imageRes) else null
                AsyncImage(
                    model = scene.imageRes,
                    contentDescription = scene.title,
                    placeholder = inspectionPainter,
                    error = inspectionPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = kenBurnsScale.value
                            scaleY = kenBurnsScale.value
                            translationX = kenBurnsPanX.value
                        }
                )
            }

            // Editorial top & bottom scrims for crisp readability
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black.copy(alpha = 0.52f),
                                0.30f to Color.Transparent,
                                0.52f to Color.Black.copy(alpha = 0.14f),
                                1.0f to Color(0xFF061611).copy(alpha = 0.86f)
                            )
                        )
                    )
            )

            // Subtle kinetic motion-graphic overlay tailored to each scene
            SceneMotionGraphic(
                overlay = activeScene.overlay,
                isPlaying = isPlaying,
                accentColor = Color(0xFF5EEAD4),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 18.dp, bottom = 14.dp)
            )

            // Top progress bars + brand badge
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    scenes.indices.forEach { index ->
                        val fillFraction = when {
                            index < currentIndex -> 1f
                            index == currentIndex -> progressAnim.value
                            else -> 0f
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.32f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(fillFraction)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.42f),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            VoiceEqualizerDot(
                                active = isPlaying && isVoiceEnabled,
                                accentColor = Color(0xFF5EEAD4)
                            )
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    letterSpacing = 0.8.sp,
                                    fontSize = 10.sp
                                ),
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Text(
                        text = "0${currentIndex + 1} / 0${scenes.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.82f),
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Bottom editorial caption + accessible 48.dp voice/playback controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, end = 6.dp, bottom = 10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AnimatedContent(
                    targetState = activeScene,
                    transitionSpec = {
                        (fadeIn(tween(380)) + slideInVertically(tween(380)) { it / 3 }) togetherWith
                            (fadeOut(tween(240)) + slideOutVertically(tween(240)) { -it / 4 })
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = 4.dp, end = 8.dp),
                    label = "promo_scene_caption"
                ) { scene ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = scene.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = scene.caption,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { isVoiceEnabled = !isVoiceEnabled },
                        modifier = Modifier.testTag("promo_voice_toggle_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.46f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isVoiceEnabled) {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                },
                                contentDescription = if (isVoiceEnabled) muteDesc else unmuteDesc,
                                tint = if (isVoiceEnabled) Color(0xFF5EEAD4) else Color.White.copy(alpha = 0.82f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier.testTag("promo_play_pause_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.46f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) pauseDesc else playDesc,
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceEqualizerDot(
    active: Boolean,
    accentColor: Color
) {
    val infinite = rememberInfiniteTransition(label = "voice_bars")
    val barA by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "bar_a"
    )
    val barB by infinite.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "bar_b"
    )
    val barC by infinite.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(380), RepeatMode.Reverse),
        label = "bar_c"
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(10.dp)
    ) {
        val color = if (active) accentColor else Color.White.copy(alpha = 0.55f)
        listOf(
            if (active) barA else 0.45f,
            if (active) barB else 0.7f,
            if (active) barC else 0.45f
        ).forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .fillMaxHeight(fraction)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun SceneMotionGraphic(
    overlay: SceneOverlay,
    isPlaying: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "scene_overlay")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "overlay_pulse"
    )
    val phase = if (isPlaying) pulse else 0.55f

    Canvas(modifier = modifier.size(64.dp)) {
        when (overlay) {
            SceneOverlay.GAUGE -> {
                val stroke = 4.dp.toPx()
                val pad = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = Color.White.copy(alpha = 0.22f),
                    startAngle = 140f,
                    sweepAngle = 260f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accentColor.copy(alpha = 0.92f),
                    startAngle = 140f,
                    sweepAngle = 150f + 85f * phase,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            SceneOverlay.SCANNER -> {
                val corner = 12.dp.toPx()
                val stroke = 2.5.dp.toPx()
                val c = Color.White.copy(alpha = 0.8f)
                // Top-left bracket
                drawLine(c, Offset(0f, corner), Offset(0f, 0f), stroke, StrokeCap.Round)
                drawLine(c, Offset(0f, 0f), Offset(corner, 0f), stroke, StrokeCap.Round)
                // Top-right bracket
                drawLine(c, Offset(size.width - corner, 0f), Offset(size.width, 0f), stroke, StrokeCap.Round)
                drawLine(c, Offset(size.width, 0f), Offset(size.width, corner), stroke, StrokeCap.Round)
                // Bottom-left bracket
                drawLine(c, Offset(0f, size.height - corner), Offset(0f, size.height), stroke, StrokeCap.Round)
                drawLine(c, Offset(0f, size.height), Offset(corner, size.height), stroke, StrokeCap.Round)
                // Bottom-right bracket
                drawLine(c, Offset(size.width - corner, size.height), Offset(size.width, size.height), stroke, StrokeCap.Round)
                drawLine(c, Offset(size.width, size.height - corner), Offset(size.width, size.height), stroke, StrokeCap.Round)
                // Sweeping scanline
                val y = 8.dp.toPx() + (size.height - 16.dp.toPx()) * phase
                drawLine(
                    color = accentColor,
                    start = Offset(6.dp.toPx(), y),
                    end = Offset(size.width - 6.dp.toPx(), y),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            SceneOverlay.WAVEFORM -> {
                val barCount = 5
                val gap = 5.dp.toPx()
                val barWidth = (size.width - gap * (barCount - 1)) / barCount
                val heights = listOf(0.32f, 0.72f, 0.95f, 0.6f, 0.38f)
                heights.forEachIndexed { idx, base ->
                    val dynamic = if (idx % 2 == 0) 0.55f + 0.45f * phase else 1.0f - 0.4f * phase
                    val h = (size.height * 0.78f) * (base * dynamic).coerceIn(0.2f, 1f)
                    val x = idx * (barWidth + gap)
                    val y = (size.height - h) / 2f
                    drawRoundRect(
                        color = if (idx == 2) accentColor else Color.White.copy(alpha = 0.8f),
                        topLeft = Offset(x, y),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }
            }
            SceneOverlay.GROWTH_BARS -> {
                val barCount = 4
                val gap = 6.dp.toPx()
                val barWidth = (size.width - gap * (barCount - 1)) / barCount
                val targets = listOf(0.28f, 0.48f, 0.68f, 0.92f)
                targets.forEachIndexed { idx, target ->
                    val animFactor = 0.72f + 0.28f * phase
                    val h = size.height * (target * animFactor).coerceAtMost(0.96f)
                    val x = idx * (barWidth + gap)
                    val y = size.height - h
                    drawRoundRect(
                        color = if (idx == barCount - 1) accentColor else Color.White.copy(alpha = 0.78f),
                        topLeft = Offset(x, y),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }
        }
    }
}
