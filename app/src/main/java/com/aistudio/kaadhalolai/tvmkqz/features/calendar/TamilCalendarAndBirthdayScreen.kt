package com.aistudio.kaadhalolai.tvmkqz.features.calendar

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aistudio.kaadhalolai.tvmkqz.features.birthdays.BirthdayDateMatcher
import com.aistudio.kaadhalolai.tvmkqz.features.birthdays.BirthdayEntry
import com.aistudio.kaadhalolai.tvmkqz.features.birthdays.BirthdayStore
import com.example.R
import com.example.ui.theme.TamilSerifFontFamily
import kotlinx.coroutines.delay

private val RoyalMaroon = Color(0xFF4A0E1B)
private val RoyalMaroonDark = Color(0xFF2B060E)
private val AntiqueGold = Color(0xFFD4AF37)
private val AntiqueGoldLight = Color(0xFFF3D982)
private val WarmGoldTint = Color(0xFFFFF6DE)

/**
 * Combined Tamil Daily Calendar & Birthday Wishes screen.
 *
 * - Birthday wishes strictly match today's local `dd-MM` date and auto-refresh
 *   at local midnight (00:00) so yesterday's wishes vanish automatically.
 * - The Admin Birthday Manager card is strictly visible ONLY when
 *   [isAuthorizedAdmin] is true (verified `govindharaj716@gmail.com`).
 * - Displays the structured [TamilCalendarDay] (1-1-2027 layout) honestly marked
 *   as sample layout data until a live JSON/API source is connected.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TamilCalendarAndBirthdayScreen(
    calendarDay: TamilCalendarDay,
    allBirthdays: List<BirthdayEntry>,
    isAuthorizedAdmin: Boolean,
    onBack: () -> Unit,
    onPickBirthdayPhoto: () -> Unit = {},
    selectedPhotoUri: Uri? = null,
    onClearSelectedPhoto: () -> Unit = {},
    onAddBirthday: (name: String, dateDdMm: String, wish: String) -> Unit = { _, _, _ -> },
    onDeleteBirthday: (String) -> Unit = {},
    adminStatusMessage: String? = null,
    overrideTodayDdMm: String? = null, // useful for deterministic tests
    modifier: Modifier = Modifier
) {
    var todayDdMm by remember(overrideTodayDdMm) {
        mutableStateOf(overrideTodayDdMm ?: BirthdayDateMatcher.formatTodayDdMm())
    }

    // Automatically roll over at local midnight so expired birthday wishes vanish without restart
    LaunchedEffect(todayDdMm, overrideTodayDdMm) {
        if (overrideTodayDdMm != null) return@LaunchedEffect
        val waitMs = BirthdayDateMatcher.millisUntilNextMidnight()
        delay(waitMs)
        todayDdMm = BirthdayDateMatcher.formatTodayDdMm()
    }

    val todaysBirthdays = remember(allBirthdays, todayDdMm) {
        BirthdayDateMatcher.filterMatchingToday(allBirthdays, todayDdMm)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.calendar_screen_title),
                            fontFamily = TamilSerifFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = calendarDay.dateKey,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("calendar_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .testTag("calendar_birthday_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Today's Birthday Wishes (strict dd-MM match; auto-clears at midnight)
                item(key = "todays_birthdays_header") {
                    TodaysBirthdaysCard(
                        todayDdMm = todayDdMm,
                        birthdays = todaysBirthdays
                    )
                }

                // 2. Admin-only Birthday Manager (completely hidden for non-admin & signed-out users)
                if (isAuthorizedAdmin) {
                    item(key = "birthday_admin_card") {
                        AdminBirthdayManagerCard(
                            allBirthdays = allBirthdays,
                            selectedPhotoUri = selectedPhotoUri,
                            onPickPhoto = onPickBirthdayPhoto,
                            onClearSelectedPhoto = onClearSelectedPhoto,
                            onSaveBirthday = onAddBirthday,
                            onDeleteBirthday = onDeleteBirthday,
                            statusMessage = adminStatusMessage
                        )
                    }
                }

                // 3. Tamil Daily Calendar Hero Date Banner
                item(key = "tamil_calendar_hero") {
                    TamilCalendarHeroBanner(day = calendarDay)
                }

                // 4. Auspicious & Inauspicious Timings
                item(key = "tamil_calendar_timings") {
                    TamilCalendarTimingsCard(day = calendarDay)
                }

                // 5. 12 Rasi Palan Heading
                item(key = "rasi_palan_header") {
                    Text(
                        text = stringResource(R.string.calendar_rasi_palan_title),
                        fontFamily = TamilSerifFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                // 6. All 12 Rasi Palan cards
                items(
                    items = calendarDay.rasiPalanList,
                    key = { it.rasiEnglish }
                ) { rasi ->
                    RasiPalanCard(item = rasi)
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun TodaysBirthdaysCard(
    todayDdMm: String,
    birthdays: List<BirthdayEntry>
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.5.dp, AntiqueGold),
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(colors = listOf(RoyalMaroon, RoyalMaroonDark)),
                RoundedCornerShape(20.dp)
            )
            .testTag("todays_birthdays_section")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = AntiqueGold.copy(alpha = 0.22f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Cake,
                            contentDescription = null,
                            tint = AntiqueGoldLight,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.birthday_today_title),
                        fontFamily = TamilSerifFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = AntiqueGoldLight
                    )
                    Text(
                        text = stringResource(R.string.birthday_today_date_format, todayDdMm),
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmGoldTint.copy(alpha = 0.8f)
                    )
                }
            }

            if (birthdays.isEmpty()) {
                Text(
                    text = stringResource(R.string.birthday_none_today),
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmGoldTint.copy(alpha = 0.85f),
                    modifier = Modifier.testTag("birthday_empty_today")
                )
            } else {
                birthdays.forEach { entry ->
                    val bitmap = remember(entry.photoPath) {
                        BirthdayStore.decodePhotoBitmap(entry.photoPath, maxDim = 220)
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(0.8.dp, AntiqueGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("birthday_wish_item_${entry.dateDdMm}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = entry.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = AntiqueGold.copy(alpha = 0.25f),
                                    modifier = Modifier.size(52.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = entry.name.take(1),
                                            fontWeight = FontWeight.Bold,
                                            color = AntiqueGoldLight,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = entry.name,
                                    fontFamily = TamilSerifFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AntiqueGoldLight
                                )
                                Text(
                                    text = entry.wishMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmGoldTint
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
private fun AdminBirthdayManagerCard(
    allBirthdays: List<BirthdayEntry>,
    selectedPhotoUri: Uri?,
    onPickPhoto: () -> Unit,
    onClearSelectedPhoto: () -> Unit,
    onSaveBirthday: (name: String, dateDdMm: String, wish: String) -> Unit,
    onDeleteBirthday: (String) -> Unit,
    statusMessage: String?
) {
    var name by remember { mutableStateOf("") }
    var dateDdMm by remember { mutableStateOf("") }
    var wish by remember { mutableStateOf("") }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("birthday_admin_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PersonAdd,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.birthday_admin_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.birthday_name_label)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("birthday_name_input")
            )

            OutlinedTextField(
                value = dateDdMm,
                onValueChange = { dateDdMm = it },
                label = { Text(stringResource(R.string.birthday_date_label)) },
                placeholder = { Text("01-01-2000") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("birthday_date_input")
            )

            OutlinedTextField(
                value = wish,
                onValueChange = { wish = it },
                label = { Text(stringResource(R.string.birthday_wish_label)) },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("birthday_wish_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPickPhoto,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("birthday_photo_pick_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Image,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (selectedPhotoUri != null) {
                            stringResource(R.string.birthday_photo_selected)
                        } else {
                            stringResource(R.string.birthday_photo_upload)
                        },
                        maxLines = 1
                    )
                }
                if (selectedPhotoUri != null) {
                    OutlinedButton(
                        onClick = onClearSelectedPhoto,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(text = stringResource(R.string.birthday_clear_photo))
                    }
                }
            }

            Button(
                onClick = {
                    val canClear = name.isNotBlank() &&
                        BirthdayDateMatcher.parseDobInput(dateDdMm) != null
                    onSaveBirthday(name, dateDdMm, wish)
                    if (canClear) {
                        name = ""
                        dateDdMm = ""
                        wish = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalMaroon,
                    contentColor = AntiqueGoldLight
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("birthday_save_button")
            ) {
                Text(text = stringResource(R.string.birthday_save_button), fontWeight = FontWeight.Bold)
            }

            if (!statusMessage.isNullOrBlank()) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            if (allBirthdays.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = stringResource(R.string.birthday_saved_list_title, allBirthdays.size),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                allBirthdays.forEach { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${entry.name} (${entry.dobFull.ifBlank { entry.dateDdMm }})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onDeleteBirthday(entry.id) },
                            modifier = Modifier.testTag("birthday_delete_${entry.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.birthday_delete_cd),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TamilCalendarHeroBanner(day: TamilCalendarDay) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tamil_calendar_hero_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.calendar_daily_heading),
                    fontFamily = TamilSerifFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = day.tamilDateLabel,
                fontFamily = TamilSerifFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

                    Text(
                text = "${day.dateKey} • ${when (java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK)) { 1 -> "ஞாயிற்றுக்கிழமை"; 2 -> "திங்கட்கிழமை"; 3 -> "செவ்வாய்க்கிழமை"; 4 -> "புதன்கிழமை"; 5 -> "வியாழக்கிழமை"; 6 -> "வெள்ளிக்கிழமை"; 7 -> "சனிக்கிழமை"; else -> day.weekdayTamil }}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            if (day.isSampleData) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.testTag("calendar_sample_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.calendar_sample_data_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TamilCalendarTimingsCard(day: TamilCalendarDay) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tamil_calendar_timings_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TimingRow(label = stringResource(R.string.calendar_tithi), value = day.tithi)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            TimingRow(label = stringResource(R.string.calendar_nakshatram), value = day.nakshatram)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            TimingRow(label = stringResource(R.string.calendar_nalla_neram), value = day.nallaNeram, highlight = true)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            TimingRow(label = stringResource(R.string.calendar_gowri_neram), value = day.gowriNeram, highlight = true)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            TimingRow(label = stringResource(R.string.calendar_rahu_kalam), value = day.rahuKalam)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            TimingRow(label = stringResource(R.string.calendar_yamagandam), value = day.yamagandam)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            TimingRow(label = stringResource(R.string.calendar_kuligai), value = day.kuligai)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            TimingRow(label = stringResource(R.string.calendar_chandrashtamam), value = day.chandrashtamam)
            if (day.hijriDate.isNotBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                TimingRow(label = stringResource(R.string.calendar_hijri_date), value = day.hijriDate)
            }
            if (day.yoga.isNotBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                TimingRow(label = stringResource(R.string.calendar_yoga), value = day.yoga)
            }
            if (day.soolam.isNotBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                TimingRow(
                    label = stringResource(R.string.calendar_soolam_parigaram),
                    value = "${day.soolam} / ${day.parigaram}"
                )
            }
        }
    }
}

@Composable
private fun TimingRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun RasiPalanCard(item: RasiPalanItem) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.6.dp, AntiqueGold.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rasi_palan_${item.rasiEnglish.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.rasiTamil,
                    fontFamily = TamilSerifFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = item.rasiEnglish,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = item.prediction,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (item.luckyHint.isNotBlank()) {
                Text(
                    text = item.luckyHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}
