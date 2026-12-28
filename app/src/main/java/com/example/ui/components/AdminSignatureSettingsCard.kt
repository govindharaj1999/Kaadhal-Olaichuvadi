package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.share.ShareSignatureStore

/**
 * Owner-only Signature Settings card rendered STRICTLY inside `AdminAccessState.Authorized`.
 * Lets the verified owner configure a signature text and optional signature image
 * that are automatically appended/stamped on every Kural copy and share action.
 */
@Composable
fun AdminSignatureSettingsCard(
    onSaveSignatureText: (String) -> Unit,
    onPickSignatureImage: () -> Unit,
    onRemoveSignatureImage: () -> Unit,
    onClearAllSignature: () -> Unit,
    statusMessage: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val revision by ShareSignatureStore.revision.collectAsStateWithLifecycle()

    val savedText = remember(revision) { ShareSignatureStore.getSignatureText(context) }
    val signatureBitmap = remember(revision) {
        ShareSignatureStore.getSignatureBitmap(context, maxWidth = 420, maxHeight = 140)
    }

    var textInput by remember { mutableStateOf(savedText) }
    LaunchedEffect(savedText) {
        if (textInput != savedText) {
            textInput = savedText
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_signature_settings_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Draw,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.admin_signature_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.admin_signature_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = textInput,
                onValueChange = { if (it.length <= 160) textInput = it },
                label = { Text(text = stringResource(R.string.admin_signature_text_label)) },
                placeholder = { Text(text = stringResource(R.string.admin_signature_text_placeholder)) },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_signature_text_input")
            )

            Button(
                onClick = { onSaveSignatureText(textInput) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_signature_save_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Save,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.admin_signature_save_button))
            }

            // Signature image preview box
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_signature_preview_box")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .background(Color.White.copy(alpha = 0.85f))
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (signatureBitmap != null) {
                        Image(
                            bitmap = signatureBitmap.asImageBitmap(),
                            contentDescription = stringResource(R.string.admin_signature_image_preview_cd),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.admin_signature_no_image),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onPickSignatureImage,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_signature_upload_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Image,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.admin_signature_upload_button),
                        maxLines = 1
                    )
                }

                if (signatureBitmap != null) {
                    OutlinedButton(
                        onClick = onRemoveSignatureImage,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_signature_remove_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.admin_signature_remove_image_button),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (savedText.isNotBlank() || signatureBitmap != null) {
                OutlinedButton(
                    onClick = {
                        textInput = ""
                        onClearAllSignature()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_signature_clear_button")
                ) {
                    Text(text = stringResource(R.string.admin_signature_clear_all_button))
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.admin_signature_local_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
