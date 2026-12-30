package com.aistudio.kaadhalolai.tvmkqz.features.launch

import androidx.annotation.StringRes
import com.aistudio.kaadhalolai.tvmkqz.AutoWelcomeVoiceEffect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

const val GRAND_LAUNCH_DURATION_MS = 5500

private val MaroonCenter = Color(0xFF4A0E1B)
private val MaroonMid = Color(0xFF2E0810)
private val MaroonEdge = Color(0xFF1D050A)
private val GoldBright = Color(0xFFF7DC88)
private val GoldPrimary = Color(0xFFD4AF37)
private val GoldDeep = Color(0xFFC5962C)
private val GoldCream = Color(0xFFE8CFA0)
private val QuoteTextColor = Color(0xFFFFF5DF)
private val ButtonInkColor = Color(0xFF2C0810)

private data class TurnaroundMoodPanel(
    val numberLabel: String,
    @StringRes val moodRes: Int,
    val headerTint: Color
)

private val TURNAROUND_PANELS = listOf(
    TurnaroundMoodPanel("01", R.string.grand_launch_mood_1, Color(0xFF0E747C)),
    TurnaroundMoodPanel("02", R.string.grand_launch_mood_2, Color(0xFFA31F65)),
    TurnaroundMoodPanel("03", R.string.grand_launch_mood_3, Color(0xFFA67827)),
    TurnaroundMoodPanel("04", R.string.grand_launch_mood_4, Color(0xFF2A1710)),
    TurnaroundMoodPanel("05", R.string.grand_launch_mood_5, Color(0xFF5F7332))
)

/**
 * Native Jetpack Compose Grand Launch Screen under com.aistudio.kaadhalolai.tvmkqz
 * featuring a 5.5-second smooth fade + scale entrance over the real drawable
 * R.drawable.img_grand_turnaround, auto-advancing once to Home after 5.5 seconds
 * (or immediately on Confirm/Start).
 */
@Composable
fun GrandLaunchScreen(
    onConfirm: (selectedPanelIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    AutoWelcomeVoiceEffect()
    val alphaAnim = remember { Animatable(0.25f) }
    val scaleAnim = remember { Animatable(0.94f) }
    var selectedIndex by remember { mutableIntStateOf(2) }
    var hasNavigated by remember { mutableStateOf(false) }
    val currentOnConfirm by rememberUpdatedState(onConfirm)

    val navigateOnce: (Int) -> Unit = { panelIndex ->
        if (!hasNavigated) {
            hasNavigated = true
            currentOnConfirm(panelIndex)
        }
    }

    LaunchedEffect(Unit) {
        launch {
            alphaAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 1800,
                    easing = FastOutSlowInEasing
                )
            )
        }
        launch {
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = GRAND_LAUNCH_DURATION_MS,
                    easing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)
                )
            )
        }
        delay(GRAND_LAUNCH_DURATION_MS.toLong())
        navigateOnce(selectedIndex)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(MaroonCenter, MaroonMid, MaroonEdge),
                    radius = 1600f
                )
            )
            .testTag("grand_launch_screen")
    ) {
        GoldFiligreeBackdrop(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .graphicsLayer {
                    alpha = alphaAnim.value
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
        ) {
            GrandLaunchHeader()

            TurnaroundShowcaseCard(
                selectedIndex = selectedIndex,
                onSelectPanel = { selectedIndex = it }
            )

            SelectedMoodChip(panel = TURNAROUND_PANELS[selectedIndex])

            QuoteCard()

            GrandLaunchConfirmButton(
                onClick = { navigateOnce(selectedIndex) }
            )

            GrandLaunchSecondaryButton(
                onClick = { navigateOnce(selectedIndex) }
            )

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun GrandLaunchHeader() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        OrnamentalDivider(widthFraction = 0.58f)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.grand_launch_title),
            style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 30.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.ExtraBold,
                shadow = Shadow(
                    color = GoldPrimary.copy(alpha = 0.45f),
                    offset = Offset(0f, 2f),
                    blurRadius = 18f
                )
            ),
            color = GoldBright,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("grand_launch_title")
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.grand_launch_subtitle),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                letterSpacing = 0.8.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = GoldCream,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("grand_launch_subtitle")
        )
        Spacer(modifier = Modifier.height(6.dp))
        OrnamentalDivider(widthFraction = 0.44f)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.grand_launch_tagline),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.2.sp
            ),
            color = GoldPrimary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TurnaroundShowcaseCard(
    selectedIndex: Int,
    onSelectPanel: (Int) -> Unit
) {
    val cardShape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = cardShape,
                ambientColor = GoldPrimary.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.65f)
            )
            .clip(cardShape)
            .background(MaroonEdge)
            .border(width = 2.dp, color = GoldPrimary, shape = cardShape)
            .testTag("grand_launch_showcase")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Native crisp Tamil mood labels strip matching each panel's tint
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
            ) {
                TURNAROUND_PANELS.forEachIndexed { index, panel ->
                    val isSelected = index == selectedIndex
                    val moodText = stringResource(panel.moodRes)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(panel.headerTint)
                            .border(
                                width = if (isSelected) 1.5.dp else 0.5.dp,
                                color = if (isSelected) GoldBright else GoldPrimary.copy(alpha = 0.4f)
                            )
                            .padding(horizontal = 3.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = moodText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                lineHeight = 12.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                            ),
                            color = if (isSelected) GoldBright else Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Edge-to-edge 5-panel turnaround portrait artwork with interactive column overlays
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_grand_turnaround),
                    contentDescription = stringResource(R.string.grand_launch_cd_turnaround),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    TURNAROUND_PANELS.forEachIndexed { index, panel ->
                        val isSelected = index == selectedIndex
                        val moodLabel = stringResource(panel.moodRes)
                        val panelCd = stringResource(R.string.grand_launch_panel_cd, panel.numberLabel, moodLabel)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .minimumInteractiveComponentSize()
                                .selectable(
                                    selected = isSelected,
                                    role = Role.RadioButton,
                                    onClick = { onSelectPanel(index) }
                                )
                                .semantics {
                                    contentDescription = panelCd
                                }
                                .background(
                                    if (isSelected) Color.Transparent else Color.Black.copy(alpha = 0.16f)
                                )
                                .border(
                                    width = if (isSelected) 2.2.dp else 0.6.dp,
                                    color = if (isSelected) GoldBright else GoldPrimary.copy(alpha = 0.45f)
                                )
                                .testTag("grand_launch_panel_$index"),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Surface(
                                color = if (isSelected) {
                                    MaroonCenter.copy(alpha = 0.92f)
                                } else {
                                    Color.Black.copy(alpha = 0.58f)
                                },
                                shape = CircleShape,
                                border = BorderStroke(
                                    width = if (isSelected) 1.2.dp else 0.7.dp,
                                    color = if (isSelected) GoldBright else GoldCream.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier.padding(bottom = 7.dp)
                            ) {
                                Text(
                                    text = panel.numberLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isSelected) GoldBright else Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedMoodChip(panel: TurnaroundMoodPanel) {
    val moodLabel = stringResource(panel.moodRes)
    Surface(
        color = panel.headerTint.copy(alpha = 0.42f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f))
    ) {
        Text(
            text = stringResource(R.string.grand_launch_selected_status, panel.numberLabel, moodLabel),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = GoldCream,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 5.dp)
                .testTag("grand_launch_selected_status")
        )
    }
}

@Composable
private fun QuoteCard() {
    Surface(
        color = Color.White.copy(alpha = 0.045f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.78f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("grand_launch_quote_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.grand_launch_quote),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = QuoteTextColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun GrandLaunchConfirmButton(onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = GoldPrimary.copy(alpha = 0.4f),
                spotColor = GoldBright.copy(alpha = 0.35f)
            )
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(GoldDeep, GoldBright, GoldDeep)
                )
            )
            .border(width = 1.dp, color = GoldBright, shape = shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("grand_launch_confirm_button"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.grand_launch_confirm),
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.4.sp
            ),
            color = ButtonInkColor,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun GrandLaunchSecondaryButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaroonMid.copy(alpha = 0.85f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.72f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("grand_launch_start_button")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = stringResource(R.string.grand_launch_view_all_start),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.2.sp
                ),
                color = GoldCream,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun OrnamentalDivider(widthFraction: Float) {
    Row(
        modifier = Modifier.fillMaxWidth(widthFraction),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, GoldPrimary.copy(alpha = 0.85f))
                    )
                )
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .height(6.dp)
                .width(6.dp)
                .background(GoldBright.copy(alpha = 0.9f), CircleShape)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(GoldPrimary.copy(alpha = 0.85f), Color.Transparent)
                    )
                )
        )
    }
}

@Composable
private fun GoldFiligreeBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val filigreeColor = GoldPrimary.copy(alpha = 0.13f)
        val dotColor = GoldBright.copy(alpha = 0.22f)
        val cornerRadius = size.minDimension * 0.42f

        // Top-right corner mandala motif
        val topRight = Offset(size.width * 0.96f, size.height * 0.04f)
        drawMandalaCorner(topRight, cornerRadius, filigreeColor)

        // Bottom-left corner mandala motif
        val bottomLeft = Offset(size.width * 0.04f, size.height * 0.96f)
        drawMandalaCorner(bottomLeft, cornerRadius, filigreeColor)

        // Subtle stardust dots across backdrop
        val starCoords = listOf(
            0.09f to 0.12f, 0.22f to 0.08f, 0.78f to 0.14f, 0.88f to 0.24f,
            0.06f to 0.34f, 0.93f to 0.42f, 0.11f to 0.66f, 0.91f to 0.72f,
            0.16f to 0.82f, 0.84f to 0.86f, 0.48f to 0.06f, 0.64f to 0.93f
        )
        starCoords.forEachIndexed { idx, (fx, fy) ->
            drawCircle(
                color = dotColor,
                radius = if (idx % 3 == 0) 3.6f else 2.2f,
                center = Offset(size.width * fx, size.height * fy)
            )
        }
    }
}

private fun DrawScope.drawMandalaCorner(
    center: Offset,
    maxRadius: Float,
    color: Color
) {
    val rings = listOf(0.45f, 0.68f, 0.9f, 1.0f)
    rings.forEach { factor ->
        drawCircle(
            color = color,
            radius = maxRadius * factor,
            center = center,
            style = Stroke(width = if (factor == 0.9f) 2.2f else 1.2f)
        )
    }
    val petalCount = 16
    for (i in 0 until petalCount) {
        val angle = (i * (360f / petalCount)) * (Math.PI / 180.0)
        val inner = Offset(
            x = center.x + (maxRadius * 0.45f * cos(angle)).toFloat(),
            y = center.y + (maxRadius * 0.45f * sin(angle)).toFloat()
        )
        val outer = Offset(
            x = center.x + (maxRadius * 0.9f * cos(angle)).toFloat(),
            y = center.y + (maxRadius * 0.9f * sin(angle)).toFloat()
        )
        drawLine(color = color, start = inner, end = outer, strokeWidth = 1.2f)
        drawCircle(color = color, radius = 3.2f, center = outer)
    }
}
