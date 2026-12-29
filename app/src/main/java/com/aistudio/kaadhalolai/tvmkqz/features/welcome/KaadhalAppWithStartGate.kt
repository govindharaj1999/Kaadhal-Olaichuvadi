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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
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

private val RoyalMaroonCenter = Color(0xFF4A0E1B)
private val RoyalMaroonMid = Color(0xFF320812)
private val RoyalMaroonEdge = Color(0xFF1E040A)
private val RoyalMaroonCard = Color(0xFF3A0A14)
private val AntiqueGold = Color(0xFFD4AF37)
private val AntiqueGoldBright = Color(0xFFF4DA84)
private val AntiqueGoldDeep = Color(0xFFA8811B)
private val WarmCream = Color(0xFFFFF4DD)
private val DeepMaroonInk = Color(0xFF2B0710)

private val SILK_PANEL_COLORS = listOf(
    Color(0xFF0E6B7B),
    Color(0xFF8C1D5F),
    Color(0xFF9E6B24),
    Color(0xFF2B0E0E),
    Color(0xFF4F6B24)
)

private val PANEL_NUMBERS = listOf("01", "02", "03", "04", "05")

private val WAVEFORM_HEIGHTS = floatArrayOf(
    0.26f, 0.55f, 0.38f, 0.78f, 0.48f, 0.92f, 0.62f, 0.34f,
    0.85f, 0.58f, 0.98f, 0.44f, 0.72f, 0.36f, 0.88f, 0.52f,
    0.66f, 0.30f, 0.74f, 0.46f, 0.82f, 0.40f, 0.60f, 0.28f
)

private const val WELCOME_AUDIO_DURATION_SEC = 15

/**
 * Royal Maroon (#4A0E1B) & Antique Gold (#D4AF37) Grand Welcome Start Gate.
 *
 * Strictly START-only entry: never auto-advances. The main application opens
 * ONLY when the user explicitly taps the START button or a main-app tab.
 * Preserves the `onPlayWelcomeAudio` callback and optional birthday badge.
 */
@Composable
fun KaadhalAppWithStartGate(
    onStartClicked: () -> Unit = {},
    onPlayWelcomeAudio: (() -> Unit)? = null,
    onOpenCalendar: (() -> Unit)? = null,
    todayBirthdaysCount: Int = 0,
    mainAppContent: (@Composable () -> Unit)? = null,
    deityImageResId: Int? = null,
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

    val fadeAnim = remember { Animatable(0.35f) }
    val scaleAnim = remember { Animatable(0.97f) }
    var isAudioPlaying by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        launch {
            fadeAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
            )
        }
        launch {
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1100, easing = FastOutSlowInEasing)
            )
        }
    }

    // Preserve welcome audio callback on initial welcome entry
    LaunchedEffect(onPlayWelcomeAudio) {
        onPlayWelcomeAudio?.invoke()
    }

    // Drive visual progress timer while audio toggle is active (pure UI state; never auto-advances)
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
                Brush.radialGradient(
                    colors = listOf(RoyalMaroonCenter, RoyalMaroonMid, RoyalMaroonEdge),
                    radius = 1650f
                )
            )
            .testTag("start_gate_screen")
    ) {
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
                    .padding(top = 12.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Top Header
                WelcomeHeaderSection(
                    deityImageResId = deityImageResId,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(horizontal = 18.dp)
                )

                // 2. Audio Welcome Card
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
                        .padding(horizontal = 16.dp)
                )

                // 3. 5-Panel 360° Portrait Frame
                FivePanelPortraitFrame(
                    portraitResIds = portraitResIds,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                        .padding(horizontal = 10.dp)
                )

                // Subtle birthday celebration badge when today matches a saved birthday
                if (todayBirthdaysCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AntiqueGold.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, AntiqueGoldBright.copy(alpha = 0.78f)),
                        modifier = Modifier.testTag("start_gate_birthday_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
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

                // 4. Thirukkural Quote Card
                WelcomeQuoteCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 540.dp)
                        .padding(horizontal = 16.dp)
                )

                // 5. Prominent Antique Gold START Button (STRICT manual gate — no auto-advance)
                GoldStartButton(
                    onClick = enterMainApp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .padding(horizontal = 24.dp, vertical = 4.dp)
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
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Optional Venkateswara deity image frame
        if (deityImageResId != null && deityImageResId != 0) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RoyalMaroonCard,
                border = BorderStroke(1.8.dp, AntiqueGold),
                shadowElevation = 8.dp,
                modifier = Modifier.size(width = 58.dp, height = 64.dp)
            ) {
                Image(
                    painter = painterResource(id = deityImageResId),
                    contentDescription = "Venkateswara deity image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
        }

        Text(
            text = "🪔 திம்மராய சுவாமி துணை 🪔",
            fontFamily = TamilSerifFontFamily,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = AntiqueGoldBright,
            textAlign = TextAlign.Center
        )

        Text(
            text = "காதல் திருக்குறள்",
            fontFamily = TamilSerifFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 31.sp,
            lineHeight = 38.sp,
            color = AntiqueGoldBright,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.headlineLarge.copy(
                shadow = Shadow(
                    color = AntiqueGold.copy(alpha = 0.5f),
                    offset = Offset(0f, 2f),
                    blurRadius = 14f
                )
            )
        )

        Text(
            text = "KADHAL THIRUKKURAL • 360° Turnaround Screen",
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp
            ),
            color = AntiqueGoldBright.copy(alpha = 0.92f),
            textAlign = TextAlign.Center
        )

        OrnateGoldDivider(modifier = Modifier.fillMaxWidth(0.56f))

        Text(
            text = "அன்பும் காதலும் நிறைந்த தமிழ் குறள்கள்",
            fontFamily = TamilSerifFontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = WarmCream,
            textAlign = TextAlign.Center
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

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = RoyalMaroonCard.copy(alpha = 0.94f),
        border = BorderStroke(1.3.dp, AntiqueGold.copy(alpha = 0.85f)),
        shadowElevation = 6.dp,
        modifier = modifier.testTag("start_gate_audio_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = "காதல் திருக்குறளுக்கு உங்களை வரவேற்கிறது மகிழ்ச்சி!",
                fontFamily = TamilSerifFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = AntiqueGoldBright,
                textAlign = TextAlign.Center
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = null,
                    tint = AntiqueGold,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "குரல் வரவேற்பு • Audio Welcome",
                    fontSize = 11.5.sp,
                    color = WarmCream.copy(alpha = 0.88f),
                    fontWeight = FontWeight.Medium
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Keep outer IconButton unsized so touch target stays >= 48.dp
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.testTag("start_gate_audio_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(AntiqueGoldBright, AntiqueGoldDeep))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause welcome audio" else "Play welcome audio",
                            tint = DeepMaroonInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Waveform bar + subtle track line
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                        .padding(end = 6.dp)
                ) {
                    val count = WAVEFORM_HEIGHTS.size
                    val waveformWidth = size.width * 0.44f
                    val barStep = waveformWidth / count
                    val barWidth = (barStep * 0.52f).coerceAtLeast(2f)
                    val midY = size.height / 2f

                    for (i in 0 until count) {
                        val barProgress = i.toFloat() / count
                        val isActive = if (isPlaying || elapsedSeconds > 0) {
                            barProgress <= progress
                        } else {
                            i < 4
                        }
                        val barHeight = size.height * WAVEFORM_HEIGHTS[i] * 0.88f
                        drawRoundRect(
                            color = if (isActive) AntiqueGoldBright else AntiqueGold.copy(alpha = 0.45f),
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
                            color = AntiqueGold.copy(alpha = 0.35f),
                            start = Offset(trackStartX, midY),
                            end = Offset(trackEndX, midY),
                            strokeWidth = 3f
                        )
                        drawLine(
                            color = AntiqueGoldBright,
                            start = Offset(trackStartX, midY),
                            end = Offset(knobX, midY),
                            strokeWidth = 3f
                        )
                        drawCircle(
                            color = AntiqueGoldBright,
                            radius = 5.5f,
                            center = Offset(knobX, midY)
                        )
                    }
                }

                Text(
                    text = durationLabel,
                    fontSize = 11.sp,
                    color = WarmCream.copy(alpha = 0.85f),
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun FivePanelPortraitFrame(
    portraitResIds: List<Int>,
    modifier: Modifier = Modifier
) {
    val frameShape = RoundedCornerShape(14.dp)
    val hasIndividualResIds = portraitResIds.any { it != 0 }

    Box(
        modifier = modifier
            .shadow(14.dp, frameShape, spotColor = AntiqueGold.copy(alpha = 0.45f))
            .clip(frameShape)
            .background(RoyalMaroonEdge)
            .border(2.dp, AntiqueGold, frameShape)
            .testTag("start_gate_portrait_frame")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9.2f)
                .padding(3.dp)
                .clip(RoundedCornerShape(11.dp))
        ) {
            // Silk base colors for all 5 equal vertical panels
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

            // When no per-panel drawables are supplied, show the real 5-panel turnaround portrait
            if (!hasIndividualResIds) {
                Image(
                    painter = painterResource(id = R.drawable.img_grand_turnaround),
                    contentDescription = "Kaadhal Thirukkural 360 degree 5-panel portrait",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Crisp antique-gold panel dividers + bottom scrim + numbers 01..05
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
                                    .width(1.2.dp)
                                    .background(AntiqueGoldBright.copy(alpha = 0.72f))
                            )
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(36.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))
                                    )
                                ),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Text(
                                text = numberLabel,
                                color = WarmCream,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 5.dp),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    shadow = Shadow(
                                        color = Color.Black.copy(alpha = 0.85f),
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
}

@Composable
private fun WelcomeQuoteCard(
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = RoyalMaroonCard.copy(alpha = 0.9f),
        border = BorderStroke(1.3.dp, AntiqueGold.copy(alpha = 0.85f)),
        modifier = modifier.testTag("start_gate_quote_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OrnateGoldDivider(modifier = Modifier.fillMaxWidth(0.38f))

            Text(
                text = "அன்பிலார் எல்லாம் தமக்குரியர் அன்புடையார்\nஎன்பும் உரியர் பிறர்க்கு.",
                fontFamily = TamilSerifFontFamily,
                fontSize = 14.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.SemiBold,
                color = WarmCream,
                textAlign = TextAlign.Center
            )

            Text(
                text = "(Thirukkural on Love)",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = AntiqueGoldBright.copy(alpha = 0.9f),
                textAlign = TextAlign.Center
            )

            OrnateGoldDivider(modifier = Modifier.fillMaxWidth(0.38f))
        }
    }
}

@Composable
private fun GoldStartButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .heightIn(min = 54.dp)
            .shadow(12.dp, shape, spotColor = AntiqueGoldBright.copy(alpha = 0.5f))
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(AntiqueGoldDeep, AntiqueGoldBright, AntiqueGold, AntiqueGoldBright, AntiqueGoldDeep)
                )
            )
            .border(1.5.dp, AntiqueGoldBright, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = DeepMaroonInk.copy(alpha = 0.2f)),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 12.dp)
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
}

@Composable
private fun WelcomeBottomNavBar(
    onHomeClick: () -> Unit,
    onCoupletsClick: () -> Unit,
    onOutputClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Surface(
        color = RoyalMaroonEdge.copy(alpha = 0.97f),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("start_gate_bottom_nav")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = AntiqueGold.copy(alpha = 0.72f))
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
            listOf(AntiqueGold.copy(alpha = 0.34f), RoyalMaroonCenter.copy(alpha = 0.92f))
        )
    } else {
        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
    }
    val tint = if (highlighted) AntiqueGoldBright else WarmCream.copy(alpha = 0.8f)

    Column(
        modifier = modifier
            .heightIn(min = 60.dp)
            .background(bgBrush)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = AntiqueGold.copy(alpha = 0.3f)),
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = 4.dp, vertical = 7.dp)
            .testTag(tag),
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
            color = tint.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun OrnateGoldDivider(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, AntiqueGold)))
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(5.dp)
                .background(AntiqueGoldBright, CircleShape)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(AntiqueGold, Color.Transparent)))
        )
    }
}

@Composable
private fun WelcomeMandalaBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val goldLine = AntiqueGold.copy(alpha = 0.13f)
        val dotGlow = AntiqueGoldBright.copy(alpha = 0.24f)

        drawMandalaMotif(
            center = Offset(size.width * 0.94f, size.height * 0.05f),
            baseRadius = size.minDimension * 0.42f,
            gold = goldLine
        )
        drawMandalaMotif(
            center = Offset(size.width * 0.06f, size.height * 0.92f),
            baseRadius = size.minDimension * 0.36f,
            gold = goldLine
        )

        val sparkles = listOf(
            0.12f to 0.08f, 0.24f to 0.14f, 0.80f to 0.11f, 0.90f to 0.20f,
            0.07f to 0.30f, 0.93f to 0.62f, 0.12f to 0.72f, 0.86f to 0.79f,
            0.22f to 0.86f, 0.72f to 0.88f
        )
        sparkles.forEachIndexed { idx, (fx, fy) ->
            drawCircle(
                color = dotGlow,
                radius = if (idx % 2 == 0) 3.4f else 2.2f,
                center = Offset(size.width * fx, size.height * fy)
            )
        }
    }
}

private fun DrawScope.drawMandalaMotif(
    center: Offset,
    baseRadius: Float,
    gold: Color
) {
    val stroke = Stroke(width = 1.5f)
    drawCircle(color = gold, radius = baseRadius, center = center, style = stroke)
    drawCircle(color = gold, radius = baseRadius * 0.76f, center = center, style = stroke)
    drawCircle(color = gold, radius = baseRadius * 0.54f, center = center, style = stroke)
    val petals = 16
    for (i in 0 until petals) {
        val angle = (2.0 * Math.PI * i) / petals
        val inner = Offset(
            x = center.x + (cos(angle) * baseRadius * 0.54f).toFloat(),
            y = center.y + (sin(angle) * baseRadius * 0.54f).toFloat()
        )
        val outer = Offset(
            x = center.x + (cos(angle) * baseRadius).toFloat(),
            y = center.y + (sin(angle) * baseRadius).toFloat()
        )
        drawLine(color = gold, start = inner, end = outer, strokeWidth = 1.1f)
        drawCircle(color = gold, radius = 3.2f, center = outer)
    }
}
