package com.example

import android.speech.tts.TextToSpeech
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun NewYearFireworksOverlay(
    show: Boolean,
    onFinished: () -> Unit = {}
) {
    if (!show) return

    val context = LocalContext.current
    val rocketY = remember { Animatable(1f) } // 1f = கீழ், 0.35f = மேலே வெடிக்கும் இடம்
    val explosionProgress = remember { Animatable(0f) }
    var exploded by remember { mutableStateOf(false) }
    var showEnglishText by remember { mutableStateOf(false) }
    var showTamilText by remember { mutableStateOf(false) }

    // Text-to-Speech (முதலில் ஆங்கிலம், பிறகு தமிழ்)
    DisposableEffect(Unit) {
        var tts: TextToSpeech? = null
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
            }
        }
        onDispose {
            tts?.stop()
            tts?.shutdown()
        }
    }

    val ttsRef = remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        val tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsRef.value?.setSpeechRate(0.95f)
            }
        }
        ttsRef.value = tts
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val particles = remember {
        List(80) {
            val angle = Random.nextFloat() * 2f * Math.PI.toFloat()
            val speed = Random.nextFloat() * 380f + 120f
            val color = listOf(
                Color(0xFFFFD700), // Gold
                Color(0xFFFF4081), // Pink
                Color(0xFF00E5FF), // Cyan
                Color(0xFFFF6E40), // Orange
                Color(0xFF76FF03)  // Lime
            ).random()
            Triple(angle, speed, color)
        }
    }

    LaunchedEffect(show) {
        // 1. ராக்கெட் கீழிருந்து மேலே போகிறது (புஸ்ஸுனு பறக்கும்)
        rocketY.animateTo(
            targetValue = 0.32f,
            animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
        )

        // 2. மேலே போய் வெடிக்கிறது!
        exploded = true
        showEnglishText = true

        // முதலில் ஆங்கிலத்தில் ஒலிக்கிறது
        ttsRef.value?.let { tts ->
            tts.language = Locale.US
            tts.speak("Happy New Year 2027", TextToSpeech.QUEUE_FLUSH, null, "en_wish")
        }

        launch {
            explosionProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1800, easing = LinearEasing)
            )
        }

        // 3. 2.5 விநாடி கழித்து தமிழில் ஒலிக்கிறது
        delay(2500)
        showTamilText = true
        ttsRef.value?.let { tts ->
            tts.language = Locale("ta", "IN")
            tts.speak("இனிய புத்தாண்டு நல்வாழ்த்துக்கள் 2027", TextToSpeech.QUEUE_ADD, null, "ta_wish")
        }

        delay(4500)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerX = size.width / 2f
            val currentY = size.height * rocketY.value

            if (!exploded) {
                // கீழிருந்து மேலே போகும் ராக்கெட் + வால் நெருப்பு
                drawCircle(
                    color = Color(0xFFFFD700),
                    radius = 12f,
                    center = Offset(centerX, currentY)
                )
                drawLine(
                    color = Color(0xFFFF6E40),
                    start = Offset(centerX, currentY),
                    end = Offset(centerX, currentY + 120f),
                    strokeWidth = 8f
                )
            } else {
                // வெடித்துச் சிதறும் வண்ணப் பொறிகள்
                val p = explosionProgress.value
                val alpha = (1f - p).coerceIn(0f, 1f)
                particles.forEach { (angle, speed, color) ->
                    val dx = cos(angle) * speed * p
                    val dy = sin(angle) * speed * p + (p * p * 180f) // Gravity
                    drawCircle(
                        color = color.copy(alpha = alpha),
                        radius = 10f * (1f - p * 0.5f),
                        center = Offset(centerX + dx, currentY + dy)
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp)
        ) {
            AnimatedVisibility(visible = showEnglishText, enter = fadeIn(), exit = fadeOut()) {
                Text(
                    text = "HAPPY NEW YEAR\n2027",
                    color = Color(0xFFFFD700),
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    lineHeight = 42.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            AnimatedVisibility(visible = showTamilText, enter = fadeIn(), exit = fadeOut()) {
                Text(
                    text = "இனிய புத்தாண்டு\nநல்வாழ்த்துக்கள் 2027",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = 34.sp
                )
            }
        }
    }
}
