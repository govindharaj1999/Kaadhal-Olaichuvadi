package com.aistudio.kaadhalolai.tvmkqz

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.util.Base64
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.isAnyFirebaseAppInitialized
import com.example.isFirebaseInitialized
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val LIVE_CONFIG_TAG = "KaadhalLiveConfig"

// 1. Live config data model
data class AppLiveConfig(
    val bgImageUrl: String = "",
    val backgroundPhotoBase64: String = "",
    val dailyAnnouncement: String = "",
    val showUpdateBanner: Boolean = false,
    val updateMessage: String = "புதிய வெர்ஷன் வந்துள்ளது! அப்டேட் செய்யவும்."
) {
    val hasBackgroundPhoto: Boolean
        get() = backgroundPhotoBase64.isNotBlank() || bgImageUrl.isNotBlank()
}

// 2. Firebase Firestore live config repository (100% Spark-plan free — no Firebase Storage needed)
object AppConfigRepository {
    private const val COLLECTION_APP_SETTINGS = "app_settings"
    private const val DOCUMENT_LIVE_CONFIG = "live_config"
    private const val FIELD_BG_BASE64 = "backgroundPhotoBase64"
    private const val FIELD_BG_URL = "bgImageUrl"
    private const val MAX_BG_WIDTH_PX = 1080
    private const val INITIAL_JPEG_QUALITY = 70
    private const val MAX_BASE64_LENGTH = 900_000

    private fun safeFirestore(context: Context?): FirebaseFirestore? {
        val ready = if (context != null) isFirebaseInitialized(context) else isAnyFirebaseAppInitialized()
        if (!ready) return null
        return runCatching { FirebaseFirestore.getInstance() }.getOrNull()
    }

    fun observeConfig(context: Context? = null): Flow<AppLiveConfig> = callbackFlow {
        val firestore = safeFirestore(context)
        if (firestore == null) {
            trySend(AppLiveConfig())
            awaitClose { }
            return@callbackFlow
        }
        val configDoc = firestore.collection(COLLECTION_APP_SETTINGS).document(DOCUMENT_LIVE_CONFIG)
        val listener = runCatching {
            configDoc.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(LIVE_CONFIG_TAG, "Live config listener unavailable: ${error.message}")
                    trySend(AppLiveConfig())
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    trySend(
                        AppLiveConfig(
                            bgImageUrl = snapshot.getString(FIELD_BG_URL) ?: "",
                            backgroundPhotoBase64 = snapshot.getString(FIELD_BG_BASE64) ?: "",
                            dailyAnnouncement = snapshot.getString("dailyAnnouncement") ?: "",
                            showUpdateBanner = snapshot.getBoolean("showUpdateBanner") ?: false,
                            updateMessage = snapshot.getString("updateMessage")
                                ?: "புதிய வெர்ஷன் வந்துள்ளது! அப்டேட் செய்யவும்."
                        )
                    )
                } else {
                    trySend(AppLiveConfig())
                }
            }
        }.getOrNull()

        if (listener == null) {
            trySend(AppLiveConfig())
            awaitClose { }
            return@callbackFlow
        }
        awaitClose { listener.remove() }
    }

    private fun calculateInSampleSize(rawWidth: Int, rawHeight: Int, reqWidth: Int): Int {
        var inSampleSize = 1
        if (rawWidth > reqWidth) {
            val halfWidth = rawWidth / 2
            while ((halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun readExifRotationDegrees(context: Context, imageUri: Uri): Float {
        return runCatching {
            context.contentResolver.openInputStream(imageUri)?.use { stream ->
                when (ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)
    }

    private fun compressPhotoToBase64(context: Context, imageUri: Uri): String {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(imageUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        } ?: error("தேர்ந்தெடுக்கப்பட்ட போட்டோவைப் படிக்க முடியவில்லை (openInputStream returned null).")

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            error("தேர்ந்தெடுக்கப்பட்ட போட்டோ செல்லுபடியாகவில்லை.")
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_BG_WIDTH_PX)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        var workingBitmap: Bitmap? = context.contentResolver.openInputStream(imageUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, decodeOptions)
        } ?: error("போட்டோவை decode செய்ய முடியவில்லை.")

        var rotatedBitmap: Bitmap? = null
        var scaledBitmap: Bitmap? = null
        try {
            val rotation = readExifRotationDegrees(context, imageUri)
            if (rotation != 0f) {
                val matrix = Matrix().apply { postRotate(rotation) }
                val src = workingBitmap!!
                rotatedBitmap = Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
                if (rotatedBitmap != src) {
                    src.recycle()
                }
                workingBitmap = rotatedBitmap
            }

            val current = workingBitmap!!
            if (current.width > MAX_BG_WIDTH_PX) {
                val targetHeight = (current.height.toFloat() * MAX_BG_WIDTH_PX / current.width)
                    .toInt()
                    .coerceAtLeast(1)
                scaledBitmap = Bitmap.createScaledBitmap(current, MAX_BG_WIDTH_PX, targetHeight, true)
                if (scaledBitmap != current) {
                    current.recycle()
                }
                workingBitmap = scaledBitmap
            }

            val finalBitmap = workingBitmap!!
            val out = ByteArrayOutputStream()
            val qualitySteps = listOf(INITIAL_JPEG_QUALITY, 55, 40)
            var encoded = ""
            for (quality in qualitySteps) {
                out.reset()
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val bytes = out.toByteArray()
                encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                Log.i(LIVE_CONFIG_TAG, "Compressed background photo: ${finalBitmap.width}x${finalBitmap.height}, q=$quality, jpeg=${bytes.size / 1024}KB, base64=${encoded.length} chars")
                if (encoded.length <= MAX_BASE64_LENGTH) {
                    break
                }
            }
            if (encoded.isBlank()) {
                error("போட்டோவை Base64-ஆக compress செய்ய முடியவில்லை.")
            }
            if (encoded.length > MAX_BASE64_LENGTH) {
                error("போட்டோ அளவு Firestore 1MB வரம்பை விட அதிகம் (${encoded.length / 1024} KB). சிறிய போட்டோவைத் தேர்ந்தெடுக்கவும்.")
            }
            return encoded
        } finally {
            runCatching { workingBitmap?.takeIf { !it.isRecycled }?.recycle() }
            runCatching { rotatedBitmap?.takeIf { !it.isRecycled }?.recycle() }
            runCatching { scaledBitmap?.takeIf { !it.isRecycled }?.recycle() }
        }
    }

    suspend fun uploadBackgroundPhoto(
        imageUri: Uri,
        context: Context? = null
    ): Result<String> {
        val ctx = context
            ?: return Result.failure(IllegalStateException("Context is required to read photo bytes."))
        val firestore = safeFirestore(ctx)
            ?: return Result.failure(IllegalStateException("Firebase Firestore is not initialized for this build."))

        return try {
            val base64String = withContext(Dispatchers.IO) {
                compressPhotoToBase64(ctx, imageUri)
            }
            firestore.collection(COLLECTION_APP_SETTINGS)
                .document(DOCUMENT_LIVE_CONFIG)
                .set(
                    mapOf(FIELD_BG_BASE64 to base64String),
                    SetOptions.merge()
                )
                .await()
            Result.success(base64String)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val formatted = "${e.javaClass.simpleName}: ${e.localizedMessage ?: e.message ?: "Upload failed"}"
            Log.e(LIVE_CONFIG_TAG, "Firestore background Base64 save failed: $formatted", e)
            Result.failure(IllegalStateException(formatted, e))
        }
    }

    suspend fun updateAdminControls(
        announcement: String,
        showUpdate: Boolean,
        updateMsg: String = "புதிய வெர்ஷன் வந்துள்ளது! டவுன்லோட் செய்யவும்.",
        context: Context? = null
    ): Result<Unit> {
        val firestore = safeFirestore(context)
            ?: return Result.failure(IllegalStateException("Firebase Firestore is not initialized for this build."))
        val data = mapOf(
            "dailyAnnouncement" to announcement.trim(),
            "showUpdateBanner" to showUpdate,
            "updateMessage" to updateMsg.trim()
        )
        return try {
            firestore.collection(COLLECTION_APP_SETTINGS)
                .document(DOCUMENT_LIVE_CONFIG)
                .set(data, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val formatted = "${e.javaClass.simpleName}: ${e.localizedMessage ?: e.message ?: "Permission denied"}"
            Log.e(LIVE_CONFIG_TAG, "updateAdminControls failed: $formatted", e)
            Result.failure(IllegalStateException(formatted, e))
        }
    }
}

// 3. Tamil TTS Auto-Speaker (with safe lifecycle release)
class TamilWelcomeSpeaker(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = runCatching {
        TextToSpeech(context.applicationContext, this)
    }.getOrNull()
    private var isReady = false
    private var pendingText: String? = null

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            runCatching {
                val result = tts?.setLanguage(Locale("ta", "IN"))
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale.forLanguageTag("ta"))
                }
                tts?.setSpeechRate(0.9f)
            }
            isReady = true
            pendingText?.let {
                speak(it)
                pendingText = null
            }
        }
    }

    fun speak(text: String) {
        if (text.isBlank()) return
        if (isReady) {
            runCatching {
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kaadhal_welcome")
            }
        } else {
            pendingText = text
        }
    }

    fun stop() {
        runCatching { tts?.stop() }
    }

    fun stopAndRelease() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        isReady = false
    }
}

@Composable
fun AutoWelcomeVoiceEffect(
    welcomeText: String = "காதல் திருக்குறளுக்கு உங்களை அன்போடு வரவேற்பதில் மகிழ்ச்சி"
) {
    val context = LocalContext.current
    val speaker = remember(context) { TamilWelcomeSpeaker(context) }
    LaunchedEffect(welcomeText) {
        speaker.speak(welcomeText)
    }
    DisposableEffect(speaker) {
        onDispose { speaker.stopAndRelease() }
    }
}

@Composable
fun ManualVoicePlayButton(
    textToSpeak: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val speaker = remember(context) { TamilWelcomeSpeaker(context) }
    DisposableEffect(speaker) { onDispose { speaker.stopAndRelease() } }
    IconButton(
        onClick = { speaker.speak(textToSpeak) },
        modifier = modifier.testTag("manual_voice_play_button")
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = "வாய்ஸ் கேட்க",
            tint = Color(0xFFFFD54F)
        )
    }
}

// 4. Admin Dashboard live controls (rendered only for verified owner govindharaj716@gmail.com)
@Composable
fun AdminLiveControlsSection(
    currentConfig: AppLiveConfig,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var announcementText by remember(currentConfig.dailyAnnouncement) {
        mutableStateOf(currentConfig.dailyAnnouncement)
    }
    var showUpdate by remember(currentConfig.showUpdateBanner) {
        mutableStateOf(currentConfig.showUpdateBanner)
    }
    var updateMsgText by remember(currentConfig.updateMessage) {
        mutableStateOf(currentConfig.updateMessage)
    }
    var isUploading by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker (Google Play policy compliant)
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null && !isUploading) {
            isUploading = true
            statusMessage = null
            scope.launch {
                try {
                    val result = withTimeout(45_000L) {
                        AppConfigRepository.uploadBackgroundPhoto(uri, context)
                    }
                    if (result.isSuccess) {
                        val ok = "பின்னணி போட்டோ எல்லோருக்கும் அப்டேட் ஆனது!"
                        statusMessage = ok
                        Toast.makeText(context, ok, Toast.LENGTH_LONG).show()
                    } else {
                        val err = "பிழை: ${result.exceptionOrNull()?.message ?: "Upload failed"}"
                        statusMessage = err
                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                    }
                } catch (e: TimeoutCancellationException) {
                    val err = "பிழை: அப்லோட் நேரம் முடிந்தது (Timeout after 45s). Storage Rules / இணைய இணைப்பைச் சரிபார்க்கவும்."
                    statusMessage = err
                    Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val err = "பிழை: ${e.javaClass.simpleName}: ${e.message ?: "Upload failed"}"
                    statusMessage = err
                    Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                } finally {
                    isUploading = false
                }
            }
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_live_controls_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "லைவ் ஆப் கட்டுப்பாடுகள் (அனைவருக்கும்)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                ManualVoicePlayButton(
                    textToSpeak = "காதல் திருக்குறளுக்கு உங்களை அன்போடு வரவேற்பதில் மகிழ்ச்சி"
                )
            }

            Button(
                onClick = {
                    imagePicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !isUploading,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("admin_live_pick_bg_button")
            ) {
                Text(if (isUploading) "அப்லோட் ஆகிறது..." else "பின்னணி போட்டோ மாற்று (Gallery)")
            }

            OutlinedTextField(
                value = announcementText,
                onValueChange = { announcementText = it },
                label = { Text("இன்றைய சிறப்புக் குறள் / அறிவிப்பு") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_live_announcement_input")
            )

            OutlinedTextField(
                value = updateMsgText,
                onValueChange = { updateMsgText = it },
                label = { Text("அப்டேட் பேனர் செய்தி") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_live_update_msg_input")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("புதிய அப்டேட் பேனர் காட்டு")
                Switch(
                    checked = showUpdate,
                    onCheckedChange = { showUpdate = it },
                    modifier = Modifier.testTag("admin_live_update_banner_switch")
                )
            }

            Button(
                onClick = {
                    if (isSaving) return@Button
                    isSaving = true
                    statusMessage = null
                    scope.launch {
                        try {
                            val res = withTimeout(25_000L) {
                                AppConfigRepository.updateAdminControls(
                                    announcement = announcementText,
                                    showUpdate = showUpdate,
                                    updateMsg = updateMsgText.ifBlank { "புதிய வெர்ஷன் வந்துள்ளது! டவுன்லோட் செய்யவும்." },
                                    context = context
                                )
                            }
                            if (res.isSuccess) {
                                val ok = "அனைத்துப் பயனர்களுக்கும் சேமிக்கப்பட்டது!"
                                statusMessage = ok
                                Toast.makeText(context, ok, Toast.LENGTH_SHORT).show()
                            } else {
                                val err = "சேமிப்புப் பிழை: ${res.exceptionOrNull()?.message ?: "Permission denied"}"
                                statusMessage = err
                                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                            }
                        } catch (e: TimeoutCancellationException) {
                            val err = "சேமிப்பு நேரம் முடிந்தது (Timeout after 25s). Firestore Rules / இணைய இணைப்பைச் சரிபார்க்கவும்."
                            statusMessage = err
                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            val err = "சேமிப்புப் பிழை: ${e.javaClass.simpleName}: ${e.message ?: "Save failed"}"
                            statusMessage = err
                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                        } finally {
                            isSaving = false
                        }
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("admin_live_save_button")
            ) {
                Text(if (isSaving) "சேமிக்கிறது..." else "அறிவிப்பை வெளியிடு (Save)")
            }

            if (!statusMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_live_status_message")
                ) {
                    SelectionContainer {
                        Text(
                            text = statusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

// 5. Grand background + animated gold dust particles
@Composable
fun LiveGrandBackground(
    bgImageUrl: String,
    backgroundPhotoBase64: String = "",
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val decodedBitmap = remember(backgroundPhotoBase64) {
        if (backgroundPhotoBase64.isBlank()) {
            null
        } else {
            runCatching {
                val bytes = Base64.decode(backgroundPhotoBase64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(modifier = modifier.fillMaxSize()) {
        when {
            decodedBitmap != null -> {
                Image(
                    bitmap = decodedBitmap,
                    contentDescription = "App Background",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f))
                )
            }
            bgImageUrl.isNotBlank() -> {
                AsyncImage(
                    model = bgImageUrl,
                    contentDescription = "App Background",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f))
                )
            }
        }
        GoldDustParticles()
        content()
    }
}

@Composable
fun GoldDustParticles(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "gold")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "p"
    )
    val points = remember { List(22) { Offset(Random.nextFloat(), Random.nextFloat()) } }
    Canvas(modifier = modifier.fillMaxSize()) {
        points.forEachIndexed { idx, p ->
            val y = ((p.y - progress + (idx * 0.05f)) % 1f + 1f) % 1f
            drawCircle(
                color = Color(0xFFFFD54F).copy(alpha = 0.35f),
                radius = (idx % 3 + 2).toFloat(),
                center = Offset(p.x * size.width, y * size.height)
            )
        }
    }
}

// 6. Olaichuvadi Kural transition card & bouncy heart button
@Composable
fun <T> OlaichuvadiAnimatedCard(
    item: T,
    content: @Composable (T) -> Unit
) {
    AnimatedContent(
        targetState = item,
        transitionSpec = {
            (fadeIn(tween(450)) + slideInHorizontally { it / 3 }) togetherWith
                (fadeOut(tween(250)) + slideOutHorizontally { -it / 3 })
        },
        label = "OlaichuvadiFlip"
    ) { target ->
        content(target)
    }
}

@Composable
fun BounceLikeButton(
    isLiked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isLiked) 1.25f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "heartBounce"
    )
    IconButton(
        onClick = onClick,
        modifier = modifier.testTag("bounce_like_button")
    ) {
        Icon(
            imageVector = Icons.Default.Favorite,
            contentDescription = if (isLiked) "Unlike" else "Like",
            tint = if (isLiked) Color(0xFFE91E63) else Color.White,
            modifier = Modifier.graphicsLayer(scaleX = scale, scaleY = scale)
        )
    }
}
