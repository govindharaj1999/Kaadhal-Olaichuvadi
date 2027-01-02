package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.R
import com.example.ui.theme.TamilSerifFontFamily
import java.io.File
import java.io.FileOutputStream
import org.json.JSONArray

data class GvPoemEntry(
    val id: Int,
    val title: String,
    val kind: String,
    val body: String
)

private const val OWNER_SIGNATURE = "— என்றும் அன்புடன் உங்களவன்\nGovindharaj"

private fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        }
    }.getOrNull()
}

private fun sharePoemAsImage(
    context: Context,
    entry: GvPoemEntry,
    customBgBitmap: Bitmap? = null,
    signatureBitmap: Bitmap? = null
) {
    runCatching {
        val width = 1080
        val height = 1080
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val destRect = Rect(0, 0, width, height)
        if (customBgBitmap != null && !customBgBitmap.isRecycled) {
            canvas.drawBitmap(customBgBitmap, null, destRect, null)
        } else {
            val bgBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.kural_bg_color)
            if (bgBitmap != null) {
                canvas.drawBitmap(bgBitmap, null, destRect, null)
                bgBitmap.recycle()
            } else {
                canvas.drawColor(AndroidColor.rgb(26, 16, 36))
            }
        }

        val overlayPaint = Paint().apply {
            color = AndroidColor.argb(125, 0, 0, 0)
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), overlayPaint)

        val contentWidth = width - 160

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(255, 195, 113)
            textSize = 46f
            isFakeBoldText = true
        }
        val titleLayout = StaticLayout.Builder
            .obtain(entry.title, 0, entry.title.length, titlePaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            textSize = 42f
        }
        val bodyLayout = StaticLayout.Builder
            .obtain(entry.body, 0, entry.body.length, bodyPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(12f, 1.15f)
            .build()

        val sigText = "$OWNER_SIGNATURE  ✓ Verified"
        val sigPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(255, 195, 113)
            textSize = 30f
            isFakeBoldText = true
        }
        val sigLayout = StaticLayout.Builder
            .obtain(sigText, 0, sigText.length, sigPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()

        val hasSigImg = signatureBitmap != null && !signatureBitmap.isRecycled
        val sigImgHeight = if (hasSigImg) 120 else 0
        val totalHeight = titleLayout.height + 44 + bodyLayout.height + 48 + sigImgHeight + (if (hasSigImg) 16 else 0) + sigLayout.height
        var currentY = (height - totalHeight) / 2f

        canvas.save()
        canvas.translate(80f, currentY)
        titleLayout.draw(canvas)
        canvas.restore()
        currentY += titleLayout.height + 44f

        canvas.save()
        canvas.translate(80f, currentY)
        bodyLayout.draw(canvas)
        canvas.restore()
        currentY += bodyLayout.height + 48f

        if (hasSigImg && signatureBitmap != null) {
            val maxW = 340
            val maxH = 120
            val ratio = minOf(maxW.toFloat() / signatureBitmap.width, maxH.toFloat() / signatureBitmap.height)
            val drawW = (signatureBitmap.width * ratio).toInt()
            val drawH = (signatureBitmap.height * ratio).toInt()
            val left = (width - drawW) / 2
            val sigDest = Rect(left, currentY.toInt(), left + drawW, currentY.toInt() + drawH)
            canvas.drawBitmap(signatureBitmap, null, sigDest, null)
            currentY += drawH + 16f
        }

        canvas.save()
        canvas.translate(80f, currentY)
        sigLayout.draw(canvas)
        canvas.restore()

        val shareDir = File(context.cacheDir, "shared_images").apply { mkdirs() }
        val file = File(shareDir, "gv_poem_${entry.id}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "${entry.title}\n\n${entry.body}\n\n$OWNER_SIGNATURE")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "போட்டோவாகப் பகிர்"))
    }.onFailure {
        val shareText = "${entry.title}\n\n${entry.body}\n\n$OWNER_SIGNATURE"
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "பகிர்"))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GvAlbumScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val entries = remember(context) {
        runCatching {
            val json = context.assets.open("entries.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                GvPoemEntry(
                    id = obj.optInt("id", i + 1),
                    title = obj.optString("title"),
                    kind = obj.optString("kind"),
                    body = obj.optString("body")
                )
            }
        }.getOrDefault(emptyList())
    }

    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    var customBgBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var signatureBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val bgPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            customBgBitmap = loadBitmapFromUri(context, uri)
        }
    }

    val signaturePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            signatureBitmap = loadBitmapFromUri(context, uri)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        val pickedBg = customBgBitmap
        if (pickedBg != null) {
            Image(
                bitmap = pickedBg.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.kural_bg_color),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f))
        )

        val activeIndex = selectedIndex
        if (activeIndex != null && entries.isNotEmpty() && activeIndex in entries.indices) {
            val entry = entries[activeIndex]
            BackHandler { selectedIndex = null }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = entry.kind,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${activeIndex + 1} / ${entries.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { selectedIndex = null }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White
                                )
                            }
                        },
                        actions = {
                            IconButton(onClick = { bgPickerLauncher.launch("image/*") }) {
                                Icon(
                                    imageVector = Icons.Filled.AddPhotoAlternate,
                                    contentDescription = "Upload Photo",
                                    tint = Color.White
                                )
                            }
                            IconButton(onClick = { signaturePickerLauncher.launch("image/*") }) {
                                Icon(
                                    imageVector = Icons.Filled.Draw,
                                    contentDescription = "Upload Signature",
                                    tint = Color.White
                                )
                            }
                            IconButton(
                                onClick = {
                                    sharePoemAsImage(context, entry, customBgBitmap, signatureBitmap)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "Share",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent
                        )
                    )
                },
                content = { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center
                        ) {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(22.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = entry.title,
                                        fontFamily = TamilSerifFontFamily,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center
                                    )
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                    )
                                    Text(
                                        text = entry.body,
                                        fontFamily = TamilSerifFontFamily,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val sigImg = signatureBitmap
                                    if (sigImg != null) {
                                        Image(
                                            bitmap = sigImg.asImageBitmap(),
                                            contentDescription = "Signature",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .height(52.dp)
                                                .fillMaxWidth(0.55f)
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = "Verified",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = OWNER_SIGNATURE,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { if (activeIndex > 0) selectedIndex = activeIndex - 1 },
                                enabled = activeIndex > 0,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Previous"
                                )
                                Text(text = " முந்தையது")
                            }
                            Button(
                                onClick = {
                                    if (activeIndex < entries.lastIndex) selectedIndex = activeIndex + 1
                                },
                                enabled = activeIndex < entries.lastIndex,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = "அடுத்து ")
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Next"
                                )
                            }
                        }
                    }
                }
            )
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = "GV Love Failure",
                                    fontFamily = TamilSerifFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "தனிப்பட்ட ஆல்பம் (${entries.size})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White
                                )
                            }
                        },
                        actions = {
                            IconButton(onClick = { bgPickerLauncher.launch("image/*") }) {
                                Icon(
                                    imageVector = Icons.Filled.AddPhotoAlternate,
                                    contentDescription = "Upload Photo",
                                    tint = Color.White
                                )
                            }
                            IconButton(onClick = { signaturePickerLauncher.launch("image/*") }) {
                                Icon(
                                    imageVector = Icons.Filled.Draw,
                                    contentDescription = "Upload Signature",
                                    tint = Color.White
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent
                        )
                    )
                },
                content = { innerPadding ->
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(entries, key = { _, item -> item.id }) { index, entry ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedIndex = index }
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = entry.kind,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        IconButton(
                                            onClick = {
                                                sharePoemAsImage(context, entry, customBgBitmap, signatureBitmap)
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Share,
                                                contentDescription = "Share",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Text(
                                        text = entry.title,
                                        fontFamily = TamilSerifFontFamily,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = entry.body,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }
    }
}
