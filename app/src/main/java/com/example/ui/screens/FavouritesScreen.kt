package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.data.TranslationStatus
import com.example.ui.components.CollectionSelectorBar
import com.example.ui.components.OpenKuralListItem
import com.example.ui.components.palmLeafScrollGrain
import com.example.ui.i18n.LocalAppUiStrings
import com.example.ui.i18n.serifFontFamilyFor
import com.example.ui.theme.LocalOlaichuvadiColors
import com.example.ui.theme.TamilSerifFontFamily

@Composable
fun FavouritesScreen(
    activeCollection: KuralCollection,
    collectionCounts: Map<String, Int>,
    favourites: List<KuralEntity>,
    onSelectCollection: (KuralCollection) -> Unit,
    onOpenKural: (KuralCollection, Int) -> Unit,
    onToggleFavourite: (KuralEntity) -> Unit,
    onShareImage: (KuralEntity) -> Unit,
    modifier: Modifier = Modifier,
    selectedLanguage: AppLanguage = AppLanguage.TAMIL,
    translationStatusFor: (KuralEntity) -> TranslationStatus = { TranslationStatus.OriginalTamil }
) {
    val olaColors = LocalOlaichuvadiColors.current
    val uiStrings = LocalAppUiStrings.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .palmLeafScrollGrain(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 12.dp)
        ) {
            Text(
                text = uiStrings.navFavourites,
                fontFamily = serifFontFamilyFor(selectedLanguage),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            CollectionSelectorBar(
                activeCollection = activeCollection,
                collectionCounts = collectionCounts,
                onSelectCollection = onSelectCollection,
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            HorizontalDivider(
                thickness = 1.dp,
                color = olaColors.hairline.copy(alpha = 0.65f),
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            if (favourites.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp, vertical = 56.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.FavoriteBorder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = uiStrings.favouritesEmptyTitle,
                        fontFamily = serifFontFamilyFor(selectedLanguage),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = uiStrings.favouritesEmptyDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(
                        items = favourites,
                        key = { it.uid },
                        contentType = { "kural_item" }
                    ) { kural ->
                        OpenKuralListItem(
                            kural = kural,
                            onReadClick = { onOpenKural(kural.collection, kural.kuralNumber) },
                            onToggleFavourite = { onToggleFavourite(kural) },
                            onShareImage = { onShareImage(kural) },
                            selectedLanguage = selectedLanguage,
                            translationStatus = translationStatusFor(kural)
                        )
                    }
                }
            }
        }
    }
}
