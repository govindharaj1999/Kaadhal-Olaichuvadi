package com.aistudio.kaadhalolai.tvmkqz.features.welcome

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.TamilSerifFontFamily
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

private val RoyalMaroonCenter = Color(0xFF4A0E1B)
private val RoyalMaroonMid = Color(0xFF2B060E)
private val RoyalMaroonEdge = Color(0xFF190308)
private val AntiqueGold = Color(0xFFD4AF37)
private val AntiqueGoldBright = Color(0xFFF3D982)
private val AntiqueGoldDeep = Color(0xFFA8831E)
private val WarmCream = Color(0xFFFFF5DF)
private val DeepMaroonInk = Color(0xFF2C0810)

/**
 * Royal Maroon (#4A0E1B) & Antique Gold (#D4AF37) Grand Welcome Start Gate.
 *
 * Strictly START-only entry: never auto-advances. The main application opens
 * ONLY when the user explicitly taps the START button. Preserves an optional
 * welcome audio callback so callers can trigger welcome music/narration cleanly.
 */
@Composable
fun KaadhalAppWithStartGate(
    onStartClicked: () -> Unit = {},
    onPlayWelcomeAudio: (() -> Unit)? = null,
    onOpenCalendar: (() -> Unit)? = null,
    todayBirthdaysCount: Int = 0,
    mainAppContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var hasStarted by remember { mutableStateOf(false) }

    if (hasStarted && mainAppContent != null) {
        mainAppContent()
        return
    }

    val fadeAnim = remember { Animatable(0.2f) }
    val scaleAnim = remember { Animatable(0.95f) }

    LaunchedEffect(Unit) {
        launch {
            fadeAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1100, easing = FastOutSlowInEasing)
            )
        }
        launch {
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1400, easing = FastOutSlowInEasing)
            )
        }
    }

    // Preserve welcome audio callback on initial welcome entry
    LaunchedEffect(onPlayWelcomeAudio) {
        onPlayWelcomeAudio?.invoke()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(RoyalMaroonCenter, RoyalMaroonMid, RoyalMaroonEdge),
                    radius = 1600f
                )
            )
            .testTag("start_gate_screen")
    ) {
        // Subtle Antique Gold mandala & filigree backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawWelcomeMandala(
                center = Offset(size.width * 0.5f, size.height * 0.24f),
                baseRadius = size.minDimension * 0.42f,
                gold = AntiqueGold.copy(alpha = 0.14f)
            )
            drawWelcomeMandala(
                center = Offset(size.width * 0.12f, size.height * 0.90f),
                baseRadius = size.minDimension * 0.26f,
                gold = AntiqueGold.copy(alpha = 0.10f)
            )
            drawWelcomeMandala(
                center = Offset(size.width * 0.90f, size.height * 0.86f),
                baseRadius = size.minDimension * 0.22f,
                gold = AntiqueGold.copy(alpha = 0.10f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp)
                .widthIn(max = 540.dp)
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    alpha = fadeAnim.value
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // Ornamental top header emblem
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 1.dp)
                        .background(AntiqueGold.copy(alpha = 0.7f))
                )
                Text(
                    text = stringResource(R.string.start_gate_eyebrow),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AntiqueGoldBright,
                    letterSpacing = 1.5.sp
                )
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 1.dp)
                        .background(AntiqueGold.copy(alpha = 0.7f))
                )
            }

            // Main Tamil Title
            Text(
                text = stringResource(R.string.grand_launch_title),
                fontFamily = TamilSerifFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                lineHeight = 38.sp,
                textAlign = TextAlign.Center,
                color = AntiqueGoldBright,
                style = MaterialTheme.typography.headlineLarge.copy(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.65f),
                        offset = Offset(0f, 3f),
                        blurRadius = 8f
                    )
                )
            )

            Text(
                text = stringResource(R.string.start_gate_tagline),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = WarmCream.copy(alpha = 0.88f)
            )

            // Antique Gold framed hero artwork
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = RoyalMaroonMid,
                border = BorderStroke(2.dp, AntiqueGold),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_grand_turnaround),
                    contentDescription = stringResource(R.string.grand_launch_cd_turnaround),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(20.dp))
                )
            }

            // Classic Thirukkural quote card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = RoyalMaroonCenter.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.grand_launch_quote),
                        fontFamily = TamilSerifFontFamily,
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 24.sp,
                        textAlign = TextAlign.Center,
                        color = WarmCream
                    )
                    Text(
                        text = stringResource(R.string.official_creator_display),
                        style = MaterialTheme.typography.labelMedium,
                        color = AntiqueGoldBright
                    )
                }
            }

            // Subtle birthday celebration badge when today matches a saved birthday
            if (todayBirthdaysCount > 0) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AntiqueGold.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, AntiqueGoldBright.copy(alpha = 0.7f)),
                    modifier = Modifier.testTag("start_gate_birthday_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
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
                            text = stringResource(R.string.start_gate_birthday_today_format, todayBirthdaysCount),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = WarmCream
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Primary Antique Gold START Button (STRICT manual gate — no auto-advance)
            Button(
                onClick = {
                    if (!hasStarted) {
                        hasStarted = true
                        onStartClicked()
                    }
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AntiqueGold,
                    contentColor = DeepMaroonInk
                ),
                border = BorderStroke(1.5.dp, AntiqueGoldBright),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .shadow(10.dp, RoundedCornerShape(50), spotColor = AntiqueGold.copy(alpha = 0.4f))
                    .testTag("start_gate_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = DeepMaroonInk,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.start_gate_cta),
                    fontFamily = TamilSerifFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = DeepMaroonInk
                )
            }

            // Secondary row: Welcome Audio Replay & Tamil Daily Calendar shortcut
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onPlayWelcomeAudio != null) {
                    OutlinedButton(
                        onClick = onPlayWelcomeAudio,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = AntiqueGoldBright
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("start_gate_audio_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = stringResource(R.string.start_gate_audio_cd),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.start_gate_audio_label),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                if (onOpenCalendar != null) {
                    OutlinedButton(
                        onClick = onOpenCalendar,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = AntiqueGoldBright
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("start_gate_calendar_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = stringResource(R.string.start_gate_calendar_cd),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.start_gate_calendar_label),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Ornamental bottom divider
            Box(
                modifier = Modifier
                    .size(width = 120.dp, height = 1.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, AntiqueGoldDeep, AntiqueGoldBright, AntiqueGoldDeep, Color.Transparent)
                        )
                    )
            )
            Text(
                text = stringResource(R.string.start_gate_footer_hint),
                style = MaterialTheme.typography.labelSmall,
                color = WarmCream.copy(alpha = 0.65f),
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun DrawScope.drawWelcomeMandala(
    center: Offset,
    baseRadius: Float,
    gold: Color
) {
    val stroke = Stroke(width = 1.6f)
    drawCircle(color = gold, radius = baseRadius, center = center, style = stroke)
    drawCircle(color = gold, radius = baseRadius * 0.78f, center = center, style = stroke)
    drawCircle(color = gold, radius = baseRadius * 0.56f, center = center, style = stroke)
    val petals = 16
    for (i in 0 until petals) {
        val angle = (2.0 * Math.PI * i) / petals
        val outer = Offset(
            x = center.x + (cos(angle) * baseRadius).toFloat(),
            y = center.y + (sin(angle) * baseRadius).toFloat()
        )
        val inner = Offset(
            x = center.x + (cos(angle) * baseRadius * 0.56f).toFloat(),
            y = center.y + (sin(angle) * baseRadius * 0.56f).toFloat()
        )
        drawLine(color = gold, start = inner, end = outer, strokeWidth = 1.2f)
        drawCircle(color = gold, radius = 3.5f, center = outer)
    }
}
