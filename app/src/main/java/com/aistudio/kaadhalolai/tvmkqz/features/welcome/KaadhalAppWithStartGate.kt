package com.aistudio.kaadhalolai.tvmkqz.features.welcome

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.TamilSerifFontFamily
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val RoyalMaroonGlow = Color(0xFF6B1829)
private val RoyalMaroonCenter = Color(0xFF4A0E1B)
private val RoyalMaroonMid = Color(0xFF330812)
private val RoyalMaroonEdge = Color(0xFF1C0309)
private val RoyalMaroonCard = Color(0xFF360812)
private val AntiqueGold = Color(0xFFD4AF37)
private val AntiqueGoldBright = Color(0xFFF6DE8D)
private val AntiqueGoldShimmer = Color(0xFFFFF1BF)
private val AntiqueGoldDeep = Color(0xFF9F7717)
private val WarmCream = Color(0xFFFFF4DD)
private val DeepMaroonInk = Color(0xFF2B0710)
private val DiyaAmber = Color(0xFFFFA726)
private val DiyaCore = Color(0xFFFFF8D6)
private val DiyaClay = Color(0xFFB55D28)

private val SILK_PANEL_COLORS = listOf(
    Color(0xFF0E6B7B),
    Color(0xFF8C1D5F),
    Color(0xFF9E6B24),
    Color(0xFF2B0E0E),
    Color(0xFF4F6B24)
)

private val PANEL_NUMBERS = listOf("01", "02", "03", "04", "05")

private val WAVEFORM_HEIGHTS = floatArrayOf(
    0.26f, 0.56f, 0.38f, 0.80f, 0.48f, 0.94f, 0.62f, 0.34f,
    0.86f, 0.58f, 0.98f, 0.44f, 0.72f, 0.36f, 0.88f, 0.52f,
    0.68f, 0.30f, 0.76f, 0.46f, 0.84f, 0.40f, 0.60f, 0.28f
)

private const val WELCOME_AUDIO_DURATION_SEC = 15

/**
 * Royal Maroon (#4A0E1B) & Antique Gold (#D4AF37) Grand Welcome Start Gate.
 *
 * Full-screen native Jetpack Compose experience with ornate temple-arch corners,
 * Lord Thimmaraya Swami deity portrait flanked by glowing oil lamps, ornate audio
 * welcome bar, 5-panel 360° portrait turnaround strip, gold-framed Kural card,
 * radiant golden START button, and 4 bottom tabs.
 *
 * Strictly START-only entry: never auto-advances.
 */
@Composable
fun KaadhalAppWithStartGate(
    onStartClicked: () -> Unit = {},
    onPlayWelcomeAudio: (() -> Unit)? = null,
    onOpenCalendar: (() -> Unit)? = null,
    todayBirthdaysCount: Int = 0,
    mainAppContent: (@Composable () -> Unit)? = null,
    deityImageResId: Int? = R.drawable.img_thimmaraya_swami,
    portraitResIds: List<Int> = emptyList(),
    modifier: Modifier = Modifier
) {
    var hasStarted by remember { mutableStateOf(false) }

    if (hasStarted && mainAppContent != null) {
        mainAppContent()
        return
    }

    val enterMainApp: () -> Unit = {
        if (!hasStarted) {
            hasStarted = true
            onStartClicked()
        }
    }

    val fadeAnim = remember { Animatable(0.4f) }
    val scaleAnim = remember { Animatable(0.975f) }
    var isAudioPlaying by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        launch {
            fadeAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
            )
        }
        launch {
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
            )
        }
    }

    // Preserve welcome audio callback on initial welcome entry
    LaunchedEffect(onPlayWelcomeAudio) {
        onPlayWelcomeAudio?.invoke()
    }

    // Visual timer while play button is active (pure UI state; never auto-advances)
    LaunchedEffect(isAudioPlaying) {
        if (!isAudioPlaying) return@LaunchedEffect
        while (isAudioPlaying && elapsedSeconds < WELCOME_AUDIO_DURATION_SEC) {
            delay(1_000L)
            elapsedSeconds += 1
        }
        if (elapsedSeconds >= WELCOME_AUDIO_DURATION_SEC) {
            isAudioPlaying = false
            elapsedSeconds = 0
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(RoyalMaroonMid, RoyalMaroonGlow, RoyalMaroonCenter, RoyalMaroonMid, RoyalMaroonEdge)
                )
            )
            .testTag("start_gate_screen")
    ) {
        // Subtle antique gold mandalas, temple-arch corners, warm bokeh & starlight
        WelcomeMandalaBackdrop(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .graphicsLayer {
                    alpha = fadeAnim.value
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 8.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Top Header: deity portrait + glowing diyas + title + flourish + tagline
                WelcomeHeaderSection(
                    deityImageResId = deityImageResId,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(horizontal = 16.dp)
                )

                // 2. Ornate Gold-Framed Audio Welcome Bar
                WelcomeAudioCard(
                    isPlaying = isAudioPlaying,
                    elapsedSeconds = elapsedSeconds,
                    totalSeconds = WELCOME_AUDIO_DURATION_SEC,
                    onTogglePlay = {
                        if (isAudioPlaying) {
                            isAudioPlaying = false
                        } else {
                            if (elapsedSeconds >= WELCOME_AUDIO_DURATION_SEC) {
                                elapsedSeconds = 0
                            }
                            isAudioPlaying = true
                        }
                        onPlayWelcomeAudio?.invoke()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 540.dp)
                        .padding(horizontal = 18.dp)
                )

                // 3. Ornate 5-Panel 360° Portrait Turnaround Strip
                FivePanelPortraitFrame(
                    portraitResIds = portraitResIds,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                        .padding(horizontal = 8.dp)
                )

                // Subtle birthday celebration badge when today matches a saved birthday
                if (todayBirthdaysCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AntiqueGold.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, AntiqueGoldBright.copy(alpha = 0.85f)),
                        modifier = Modifier.testTag("start_gate_birthday_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Cake,
                                contentDescription = null,
                                tint = AntiqueGoldBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "இன்று $todayBirthdaysCount பிறந்தநாள் வாழ்த்து!",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = WarmCream
                            )
                        }
                    }
                }

                // 4. Ornate Gold-Bordered Thirukkural Quote Card
                WelcomeQuoteCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 540.dp)
                        .padding(horizontal = 20.dp)
                )

                Spacer(modifier = Modifier.height(2.dp))

                // 5. Glowing Golden START Button (strict manual gate)
                GoldStartButton(
                    onClick = enterMainApp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .padding(horizontal = 28.dp, vertical = 2.dp)
                )
            }

            // 6. Bottom 4 Navigation Tabs
            WelcomeBottomNavBar(
                onHomeClick = enterMainApp,
                onCoupletsClick = enterMainApp,
                onOutputClick = {
                    if (onOpenCalendar != null) {
                        onOpenCalendar()
                    } else {
                        enterMainApp()
                    }
                },
                onSettingsClick = enterMainApp
            )
        }
    }
}

@Composable
private fun WelcomeHeaderSection(
    deityImageResId: Int?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        // Lord Thimmaraya Swami small deity portrait icon with subtle golden aura
        if (deityImageResId != null && deityImageResId != 0) {
            Box(
                modifier = Modifier
                    .size(width = 76.dp, height = 70.dp)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    AntiqueGoldBright.copy(alpha = 0.36f),
                                    AntiqueGold.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            ),
                            radius = size.maxDimension * 0.78f
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 64.dp, height = 58.dp)
                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 8.dp, bottomEnd = 8.dp))
                        .border(
                            width = 1.2.dp,
                            brush = Brush.verticalGradient(listOf(AntiqueGoldBright, AntiqueGold.copy(alpha = 0.3f))),
                            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(id = deityImageResId),
                        contentDescription = "Lord Thimmaraya Swami deity portrait",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Flanking glowing oil lamps (diyas) around "திம்மராய சுவாமி துணை"
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            GlowingDiyaLamp(modifier = Modifier.size(width = 30.dp, height = 24.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "திம்மராய சுவாமி துணை",
                fontFamily = TamilSerifFontFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = AntiqueGoldBright,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge.copy(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.65f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 6f
                    )
                )
            )
            Spacer(modifier = Modifier.width(6.dp))
            GlowingDiyaLamp(modifier = Modifier.size(width = 30.dp, height = 24.dp))
        }

        // Hero title with corner starlight flares
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            SparkleStar(modifier = Modifier.size(16.dp))
            Text(
                text = "காதல் திருக்குறள்",
                fontFamily = TamilSerifFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 31.sp,
                lineHeight = 38.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.headlineLarge.copy(
                    brush = Brush.verticalGradient(
                        listOf(AntiqueGoldShimmer, AntiqueGoldBright, AntiqueGold, AntiqueGoldDeep)
                    ),
                    shadow = Shadow(
                        color = AntiqueGold.copy(alpha = 0.55f),
                        offset = Offset(0f, 2f),
                        blurRadius = 18f
                    )
                ),
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            SparkleStar(modifier = Modifier.size(18.dp))
        }

        Text(
            text = "KADHAL THIRUKKURAL • 360° Turnaround Screen",
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp
            ),
            color = AntiqueGoldBright.copy(alpha = 0.94f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        OrnateGoldFlourish(
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .height(14.dp)
        )

        Text(
            text = "அன்பும் காதலும் நிறைந்த தமிழ் குறள்கள்",
            fontFamily = TamilSerifFontFamily,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            color = WarmCream,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WelcomeAudioCard(
    isPlaying: Boolean,
    elapsedSeconds: Int,
    totalSeconds: Int,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = (elapsedSeconds.toFloat() / totalSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
    val durationLabel = "0:%02d / 0:%02d".format(elapsedSeconds.coerceIn(0, totalSeconds), totalSeconds)

    Box(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(10.dp), spotColor = AntiqueGold.copy(alpha = 0.3f))
            .testTag("start_gate_audio_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF420B16), RoyalMaroonCard, Color(0xFF2D060F))
                    )
                )
                .border(1.4.dp, AntiqueGold, RoundedCornerShape(10.dp))
                .padding(3.dp)
                .border(0.7.dp, AntiqueGoldBright.copy(alpha = 0.55f), RoundedCornerShape(7.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "காதல் திருக்குறளுக்கு உங்களை வரவேற்கிறது மகிழ்ச்சி!",
                    fontFamily = TamilSerifFontFamily,
                    fontSize = 11.2.sp,
                    fontWeight = FontWeight.Bold,
                    color = AntiqueGoldBright,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = AntiqueGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "குரல் வரவேற்பு • Audio Welcome",
                        fontSize = 10.8.sp,
                        color = WarmCream.copy(alpha = 0.9f),
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Keep outer IconButton unsized so touch target stays >= 48.dp
                    IconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier.testTag("start_gate_audio_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(AntiqueGoldShimmer, AntiqueGold, AntiqueGoldDeep)
                                    )
                                )
                                .border(0.8.dp, AntiqueGoldShimmer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause welcome audio" else "Play welcome audio",
                                tint = DeepMaroonInk,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    // Gold waveform bars + progress slider track
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp)
                            .padding(end = 6.dp)
                    ) {
                        val count = WAVEFORM_HEIGHTS.size
                        val waveformWidth = size.width * 0.45f
                        val barStep = waveformWidth / count
                        val barWidth = (barStep * 0.52f).coerceAtLeast(2f)
                        val midY = size.height / 2f

                        for (i in 0 until count) {
                            val barProgress = i.toFloat() / count
                            val isActive = if (isPlaying || elapsedSeconds > 0) {
                                barProgress <= progress
                            } else {
                                i < 5
                            }
                            val barHeight = size.height * WAVEFORM_HEIGHTS[i] * 0.9f
                            drawRoundRect(
                                color = if (isActive) AntiqueGoldShimmer else AntiqueGold.copy(alpha = 0.52f),
                                topLeft = Offset(i * barStep, midY - barHeight / 2f),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                            )
                        }

                        val trackStartX = waveformWidth + 8f
                        val trackEndX = size.width
                        if (trackEndX > trackStartX) {
                            val knobX = trackStartX + ((trackEndX - trackStartX) * progress)
                            drawLine(
                                color = AntiqueGold.copy(alpha = 0.38f),
                                start = Offset(trackStartX, midY),
                                end = Offset(trackEndX, midY),
                                strokeWidth = 2.8f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = AntiqueGoldShimmer,
                                start = Offset(trackStartX, midY),
                                end = Offset(knobX, midY),
                                strokeWidth = 2.8f,
                                cap = StrokeCap.Round
                            )
                            drawCircle(
                                color = AntiqueGoldBright.copy(alpha = 0.4f),
                                radius = 9f,
                                center = Offset(knobX, midY)
                            )
                            drawCircle(
                                color = AntiqueGoldShimmer,
                                radius = 5f,
                                center = Offset(knobX, midY)
                            )
                        }
                    }

                    Text(
                        text = durationLabel,
                        fontSize = 10.5.sp,
                        color = WarmCream.copy(alpha = 0.88f),
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
            }
        }

        // Ornate corner filigree brackets overlaid delicately on frame corners
        OrnateCornerBrackets(
            modifier = Modifier.matchParentSize(),
            bracketSizeDp = 18f,
            strokeWidth = 2.0f
        )
    }
}

@Composable
private fun FivePanelPortraitFrame(
    portraitResIds: List<Int>,
    modifier: Modifier = Modifier
) {
    val frameShape = RoundedCornerShape(10.dp)
    val hasIndividualResIds = portraitResIds.any { it != 0 }

    Box(
        modifier = modifier
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .shadow(16.dp, frameShape, spotColor = AntiqueGold.copy(alpha = 0.55f))
            .testTag("start_gate_portrait_frame")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(frameShape)
                .background(
                    Brush.linearGradient(
                        listOf(AntiqueGoldDeep, AntiqueGoldBright, AntiqueGold, AntiqueGoldShimmer, AntiqueGoldDeep)
                    )
                )
                .padding(3.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(RoyalMaroonEdge)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1344f / 640f)
            ) {
                // Base silk colors for optional per-panel drawables
                Row(modifier = Modifier.fillMaxSize()) {
                    SILK_PANEL_COLORS.forEachIndexed { index, silkColor ->
                        val resId = portraitResIds.getOrNull(index)?.takeIf { it != 0 }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(silkColor)
                        ) {
                            if (resId != null) {
                                Image(
                                    painter = painterResource(id = resId),
                                    contentDescription = "Portrait panel ${PANEL_NUMBERS[index]}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                // Exact ornate 5-panel turnaround portrait cropped from user's grand design
                if (!hasIndividualResIds) {
                    Image(
                        painter = painterResource(id = R.drawable.img_grand_turnaround_ornate),
                        contentDescription = "Kaadhal Thirukkural 360 degree 5-panel ornate portrait",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Gold panel dividers + subtle bottom scrim + panel numbers 01..05
                Row(modifier = Modifier.fillMaxSize()) {
                    PANEL_NUMBERS.forEachIndexed { index, numberLabel ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            if (index > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .fillMaxHeight()
                                        .width(1.3.dp)
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(AntiqueGoldShimmer, AntiqueGold, AntiqueGoldDeep)
                                            )
                                        )
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(32.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.58f))
                                        )
                                    ),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Text(
                                    text = numberLabel,
                                    color = WarmCream,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 4.dp),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        shadow = Shadow(
                                            color = Color.Black.copy(alpha = 0.9f),
                                            offset = Offset(0f, 1f),
                                            blurRadius = 4f
                                        )
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sculpted antique gold temple corner flourishes around the 5-panel frame
        OrnateCornerBrackets(
            modifier = Modifier.matchParentSize(),
            bracketSizeDp = 24f,
            strokeWidth = 2.6f
        )
    }
}

@Composable
private fun WelcomeQuoteCard(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(12.dp), spotColor = AntiqueGold.copy(alpha = 0.25f))
            .testTag("start_gate_quote_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF420B16), RoyalMaroonCard, Color(0xFF2B060F))
                    )
                )
                .border(1.4.dp, AntiqueGold, RoundedCornerShape(12.dp))
                .padding(4.dp)
                .border(0.7.dp, AntiqueGoldBright.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OrnateGoldFlourish(
                    modifier = Modifier
                        .fillMaxWidth(0.54f)
                        .height(10.dp)
                )

                Text(
                    text = "அன்பிலார் எல்லாம் தமக்குரியர் அன்புடையார்\nஎன்பும் உரியர் பிறர்க்கு.",
                    fontFamily = TamilSerifFontFamily,
                    fontSize = 13.5.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WarmCream,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "(Thirukkural on Love)",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = AntiqueGoldBright.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center
                )

                OrnateGoldFlourish(
                    modifier = Modifier
                        .fillMaxWidth(0.54f)
                        .height(10.dp)
                )
            }
        }

        OrnateCornerBrackets(
            modifier = Modifier.matchParentSize(),
            bracketSizeDp = 22f,
            strokeWidth = 2.2f
        )
    }
}

@Composable
private fun GoldStartButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OrnateGoldFlourish(
            modifier = Modifier
                .fillMaxWidth(0.45f)
                .height(10.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    // Radiant left & right starburst glow flares behind START button
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(AntiqueGoldShimmer.copy(alpha = 0.55f), Color.Transparent)
                        ),
                        radius = size.height * 0.95f,
                        center = Offset(14f, size.height / 2f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(AntiqueGoldShimmer.copy(alpha = 0.55f), Color.Transparent)
                        ),
                        radius = size.height * 0.95f,
                        center = Offset(size.width - 14f, size.height / 2f)
                    )
                }
                .heightIn(min = 54.dp)
                .shadow(16.dp, shape, spotColor = AntiqueGoldBright.copy(alpha = 0.7f))
                .clip(shape)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            AntiqueGoldDeep,
                            AntiqueGoldBright,
                            AntiqueGoldShimmer,
                            AntiqueGold,
                            AntiqueGoldShimmer,
                            AntiqueGoldBright,
                            AntiqueGoldDeep
                        )
                    )
                )
                .border(1.8.dp, AntiqueGoldShimmer, shape)
                .padding(3.dp)
                .border(0.9.dp, AntiqueGoldDeep.copy(alpha = 0.72f), RoundedCornerShape(9.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = DeepMaroonInk.copy(alpha = 0.2f)),
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .testTag("start_gate_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "தொடங்கு / START  →",
                fontFamily = TamilSerifFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                color = DeepMaroonInk,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        OrnateGoldFlourish(
            modifier = Modifier
                .fillMaxWidth(0.45f)
                .height(10.dp)
        )
    }
}

@Composable
private fun WelcomeBottomNavBar(
    onHomeClick: () -> Unit,
    onCoupletsClick: () -> Unit,
    onOutputClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Surface(
        color = RoyalMaroonEdge.copy(alpha = 0.98f),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("start_gate_bottom_nav")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.3.dp, color = AntiqueGold.copy(alpha = 0.85f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WelcomeNavTab(
                    icon = Icons.Outlined.Home,
                    tamilLabel = "முகப்பு",
                    englishLabel = "Home",
                    highlighted = false,
                    onClick = onHomeClick,
                    tag = "start_gate_tab_home",
                    modifier = Modifier.weight(1f)
                )
                WelcomeNavTab(
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                    tamilLabel = "குறள்கள்",
                    englishLabel = "Couplets",
                    highlighted = false,
                    onClick = onCoupletsClick,
                    tag = "start_gate_tab_couplets",
                    modifier = Modifier.weight(1f)
                )
                WelcomeNavTab(
                    icon = Icons.Outlined.Article,
                    tamilLabel = "அவுட்புட்",
                    englishLabel = "Output",
                    highlighted = true,
                    onClick = onOutputClick,
                    tag = "start_gate_calendar_button",
                    modifier = Modifier.weight(1f)
                )
                WelcomeNavTab(
                    icon = Icons.Outlined.Settings,
                    tamilLabel = "அமைப்புகள்",
                    englishLabel = "Settings",
                    highlighted = false,
                    onClick = onSettingsClick,
                    tag = "start_gate_tab_settings",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun WelcomeNavTab(
    icon: ImageVector,
    tamilLabel: String,
    englishLabel: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    val bgBrush = if (highlighted) {
        Brush.verticalGradient(
            listOf(AntiqueGoldBright.copy(alpha = 0.36f), RoyalMaroonCenter.copy(alpha = 0.96f))
        )
    } else {
        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
    }
    val tint = if (highlighted) AntiqueGoldShimmer else WarmCream.copy(alpha = 0.8f)

    Box(
        modifier = modifier
            .heightIn(min = 60.dp)
            .background(bgBrush)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = AntiqueGold.copy(alpha = 0.3f)),
                role = Role.Tab,
                onClick = onClick
            )
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        if (highlighted) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(AntiqueGoldShimmer)
            )
        }
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "$tamilLabel / $englishLabel",
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = tamilLabel,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = englishLabel,
                fontSize = 9.5.sp,
                lineHeight = 11.sp,
                color = tint.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun GlowingDiyaLamp(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val flameY = size.height * 0.34f

        // Warm outer amber aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(DiyaAmber.copy(alpha = 0.72f), DiyaAmber.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(cx, flameY),
                radius = size.minDimension * 0.65f
            ),
            radius = size.minDimension * 0.65f,
            center = Offset(cx, flameY)
        )

        // Outer flame teardrop
        val flamePath = Path().apply {
            moveTo(cx, size.height * 0.04f)
            cubicTo(
                cx + size.width * 0.18f, size.height * 0.30f,
                cx + size.width * 0.13f, size.height * 0.56f,
                cx, size.height * 0.56f
            )
            cubicTo(
                cx - size.width * 0.13f, size.height * 0.56f,
                cx - size.width * 0.18f, size.height * 0.30f,
                cx, size.height * 0.04f
            )
            close()
        }
        drawPath(
            path = flamePath,
            brush = Brush.verticalGradient(listOf(DiyaCore, DiyaAmber, Color(0xFFE65100)))
        )

        // Bright flame core
        drawOval(
            color = DiyaCore,
            topLeft = Offset(cx - size.width * 0.055f, size.height * 0.28f),
            size = Size(size.width * 0.11f, size.height * 0.24f)
        )

        // Clay-gold diya bowl
        val bowlPath = Path().apply {
            moveTo(cx - size.width * 0.38f, size.height * 0.58f)
            quadraticTo(cx, size.height * 1.02f, cx + size.width * 0.38f, size.height * 0.58f)
            quadraticTo(cx, size.height * 0.68f, cx - size.width * 0.38f, size.height * 0.58f)
            close()
        }
        drawPath(
            path = bowlPath,
            brush = Brush.horizontalGradient(listOf(DiyaClay, AntiqueGoldBright, DiyaClay))
        )
        drawOval(
            color = AntiqueGold.copy(alpha = 0.7f),
            topLeft = Offset(cx - size.width * 0.34f, size.height * 0.53f),
            size = Size(size.width * 0.68f, size.height * 0.12f),
            style = Stroke(width = 1.2f)
        )
    }
}

@Composable
private fun SparkleStar(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension / 2f
        val inner = r * 0.24f
        val path = Path().apply {
            moveTo(cx, cy - r)
            quadraticTo(cx + inner, cy - inner, cx + r, cy)
            quadraticTo(cx + inner, cy + inner, cx, cy + r)
            quadraticTo(cx - inner, cy + inner, cx - r, cy)
            quadraticTo(cx - inner, cy - inner, cx, cy - r)
            close()
        }
        drawCircle(
            brush = Brush.radialGradient(
                listOf(AntiqueGoldShimmer.copy(alpha = 0.65f), Color.Transparent)
            ),
            radius = r * 1.35f,
            center = Offset(cx, cy)
        )
        drawPath(path = path, color = AntiqueGoldShimmer)
    }
}

@Composable
private fun OrnateGoldFlourish(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        val cx = size.width / 2f
        val wingW = size.width * 0.44f

        // Left & right tapered gold lines
        drawLine(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, AntiqueGold, AntiqueGoldBright)),
            start = Offset(cx - wingW, midY),
            end = Offset(cx - 14f, midY),
            strokeWidth = 1.4f,
            cap = StrokeCap.Round
        )
        drawLine(
            brush = Brush.horizontalGradient(listOf(AntiqueGoldBright, AntiqueGold, Color.Transparent)),
            start = Offset(cx + 14f, midY),
            end = Offset(cx + wingW, midY),
            strokeWidth = 1.4f,
            cap = StrokeCap.Round
        )

        // Small decorative curls flanking the center diamond
        val curlPathLeft = Path().apply {
            moveTo(cx - 12f, midY)
            cubicTo(cx - 22f, midY - size.height * 0.45f, cx - 32f, midY + size.height * 0.35f, cx - 40f, midY)
        }
        val curlPathRight = Path().apply {
            moveTo(cx + 12f, midY)
            cubicTo(cx + 22f, midY - size.height * 0.45f, cx + 32f, midY + size.height * 0.35f, cx + 40f, midY)
        }
        drawPath(curlPathLeft, color = AntiqueGoldBright.copy(alpha = 0.85f), style = Stroke(width = 1.3f))
        drawPath(curlPathRight, color = AntiqueGoldBright.copy(alpha = 0.85f), style = Stroke(width = 1.3f))

        // Center diamond jewel
        val d = 5.5f
        val diamond = Path().apply {
            moveTo(cx, midY - d)
            lineTo(cx + d, midY)
            lineTo(cx, midY + d)
            lineTo(cx - d, midY)
            close()
        }
        drawPath(diamond, color = AntiqueGoldShimmer)
        drawCircle(color = AntiqueGold, radius = 2.6f, center = Offset(cx - 11f, midY))
        drawCircle(color = AntiqueGold, radius = 2.6f, center = Offset(cx + 11f, midY))
    }
}

@Composable
private fun OrnateCornerBrackets(
    modifier: Modifier = Modifier,
    bracketSizeDp: Float = 22f,
    strokeWidth: Float = 2.2f
) {
    Canvas(modifier = modifier) {
        val b = bracketSizeDp * density
        val gold = AntiqueGoldBright
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)

        // Helper draws a sculpted antique-gold corner scroll pointing inward
        fun drawCorner(ox: Float, oy: Float, sx: Float, sy: Float) {
            val path = Path().apply {
                moveTo(ox, oy + sy * b)
                cubicTo(ox, oy + sy * b * 0.3f, ox + sx * b * 0.3f, oy, ox + sx * b, oy)
            }
            drawPath(path, color = gold, style = stroke)

            val innerScroll = Path().apply {
                moveTo(ox + sx * 3f, oy + sy * b * 0.58f)
                quadraticTo(ox + sx * b * 0.4f, oy + sy * b * 0.4f, ox + sx * b * 0.58f, oy + sy * 3f)
            }
            drawPath(innerScroll, color = AntiqueGold, style = Stroke(width = strokeWidth * 0.72f))
            drawCircle(color = AntiqueGoldShimmer, radius = strokeWidth * 1.4f, center = Offset(ox + sx * 2f, oy + sy * 2f))
            drawCircle(color = gold, radius = strokeWidth * 0.9f, center = Offset(ox + sx * b * 0.92f, oy + sy * 1f))
            drawCircle(color = gold, radius = strokeWidth * 0.9f, center = Offset(ox + sx * 1f, oy + sy * b * 0.92f))
        }

        drawCorner(0f, 0f, 1f, 1f)
        drawCorner(size.width, 0f, -1f, 1f)
        drawCorner(0f, size.height, 1f, -1f)
        drawCorner(size.width, size.height, -1f, -1f)
    }
}

@Composable
private fun WelcomeMandalaBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val goldSoft = AntiqueGold.copy(alpha = 0.21f)
        val goldFaint = AntiqueGold.copy(alpha = 0.12f)
        val sparkleGlow = AntiqueGoldShimmer.copy(alpha = 0.34f)

        // Corner mandalas
        drawMandalaMotif(
            center = Offset(size.width * 0.94f, size.height * 0.03f),
            baseRadius = size.minDimension * 0.44f,
            gold = goldSoft
        )
        drawMandalaMotif(
            center = Offset(size.width * 0.06f, size.height * 0.03f),
            baseRadius = size.minDimension * 0.32f,
            gold = goldFaint
        )
        drawMandalaMotif(
            center = Offset(size.width * 0.04f, size.height * 0.94f),
            baseRadius = size.minDimension * 0.40f,
            gold = goldSoft
        )
        drawMandalaMotif(
            center = Offset(size.width * 0.96f, size.height * 0.94f),
            baseRadius = size.minDimension * 0.34f,
            gold = goldFaint
        )

        // Ornate temple-arch top corner curves & vertical gold filigree border
        val archGold = AntiqueGold.copy(alpha = 0.45f)
        val archStroke = Stroke(width = 2.0f, cap = StrokeCap.Round)
        val archSpan = size.width * 0.28f
        val leftArch = Path().apply {
            moveTo(14f, size.height * 0.16f)
            cubicTo(14f, size.height * 0.055f, archSpan * 0.42f, 22f, archSpan, 22f)
        }
        val rightArch = Path().apply {
            moveTo(size.width - 14f, size.height * 0.16f)
            cubicTo(size.width - 14f, size.height * 0.055f, size.width - archSpan * 0.42f, 22f, size.width - archSpan, 22f)
        }
        drawPath(leftArch, color = archGold, style = archStroke)
        drawPath(rightArch, color = archGold, style = archStroke)

        // Subtle side border hairlines
        drawLine(
            color = AntiqueGold.copy(alpha = 0.18f),
            start = Offset(14f, size.height * 0.16f),
            end = Offset(14f, size.height * 0.88f),
            strokeWidth = 1.2f
        )
        drawLine(
            color = AntiqueGold.copy(alpha = 0.18f),
            start = Offset(size.width - 14f, size.height * 0.16f),
            end = Offset(size.width - 14f, size.height * 0.88f),
            strokeWidth = 1.2f
        )

        // Soft floating golden dust bokeh particles
        val sparkles = listOf(
            0.09f to 0.09f, 0.20f to 0.13f, 0.81f to 0.10f, 0.91f to 0.19f,
            0.06f to 0.26f, 0.94f to 0.28f, 0.92f to 0.63f, 0.09f to 0.68f,
            0.87f to 0.76f, 0.18f to 0.81f, 0.74f to 0.84f, 0.28f to 0.86f
        )
        sparkles.forEachIndexed { idx, (fx, fy) ->
            val radius = if (idx % 3 == 0) 4.4f else 2.8f
            val pt = Offset(size.width * fx, size.height * fy)
            drawCircle(
                brush = Brush.radialGradient(listOf(sparkleGlow, Color.Transparent)),
                radius = radius * 3.0f,
                center = pt
            )
            drawCircle(
                color = sparkleGlow,
                radius = radius,
                center = pt
            )
        }
    }
}

private fun DrawScope.drawMandalaMotif(
    center: Offset,
    baseRadius: Float,
    gold: Color
) {
    val stroke = Stroke(width = 1.6f)
    drawCircle(color = gold, radius = baseRadius, center = center, style = stroke)
    drawCircle(color = gold, radius = baseRadius * 0.82f, center = center, style = Stroke(width = 1.2f))
    drawCircle(color = gold, radius = baseRadius * 0.62f, center = center, style = stroke)
    drawCircle(color = gold, radius = baseRadius * 0.42f, center = center, style = Stroke(width = 1.0f))
    val petals = 18
    for (i in 0 until petals) {
        val angle = (2.0 * Math.PI * i) / petals
        val inner = Offset(
            x = center.x + (cos(angle) * baseRadius * 0.42f).toFloat(),
            y = center.y + (sin(angle) * baseRadius * 0.42f).toFloat()
        )
        val mid = Offset(
            x = center.x + (cos(angle + Math.PI / petals) * baseRadius * 0.78f).toFloat(),
            y = center.y + (sin(angle + Math.PI / petals) * baseRadius * 0.78f).toFloat()
        )
        val outer = Offset(
            x = center.x + (cos(angle) * baseRadius).toFloat(),
            y = center.y + (sin(angle) * baseRadius).toFloat()
        )
        drawLine(color = gold, start = inner, end = outer, strokeWidth = 1.1f)
        drawCircle(color = gold, radius = 3.6f, center = outer)
        drawCircle(color = gold, radius = 2.4f, center = mid)
    }
}
