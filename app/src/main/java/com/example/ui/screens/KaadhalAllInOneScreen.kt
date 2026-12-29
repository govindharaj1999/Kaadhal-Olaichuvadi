package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

// வண்ணங்கள் (@royal_maroon_gold தீம்)
private val RoyalMaroon = Color(0xFF4A0E1B)
private val AntiqueGold = Color(0xFFD4AF37)
private val WarmIvory = Color(0xFFF7EFE1)
private val BurnishedBronze = Color(0xFF8C6239)

// 1. பிறந்தநாள் டேட்டா அமைப்பு
data class BirthdayWish(
    val id: String = "",
    val name: String = "",
    val dob: String = "",      // Format: DD-MM-YYYY
    val photoUrl: String = "",
    val showDate: String = ""  // Format: DD-MM (அன்றைய தேதி மட்டும்)
)

// 2. நள்ளிரவு 12:00 மணிக்குத் தேதி மாறியவுடன் தானாக மறைக்கும் லாஜிக் (API 24+ safe)
fun getTodaysBirthdays(allWishes: List<BirthdayWish>): List<BirthdayWish> {
    val cal = Calendar.getInstance()
    val todayDayMonth = "%02d-%02d".format(
        cal.get(Calendar.DAY_OF_MONTH),
        cal.get(Calendar.MONTH) + 1
    )
    return allWishes.filter { it.showDate == todayDayMonth }
}

// 3. தமிழ் தினசரி காலண்டர் டேட்டா அமைப்பு (1-1-2027 போட்டோ மாதிரி)
data class TamilCalendarDay(
    val gregorianDate: String = "1-1-2027",
    val tamilYearMonthDay: String = "ஸ்ரீ பராபவ மார்கழி 17",
    val dayAndMonth: String = "வெள்ளி ஜனவரி",
    val hijriMonthDay: String = "ரஜப் 22",
    val tithiDetails: String = "நவமி 29.18 • சித்திரை 39.36 • சித்தயோகம்",
    val nallaNeram: String = "காலை: 9.30-10.30 | மாலை: 4.30-5.30",
    val gowriNeram: String = "பகல்: 12.30-1.30 | இரவு: 6.30-7.30",
    val rahuKalam: String = "10.30-12.00",
    val yamagandam: String = "3.00-4.30",
    val kuligai: String = "7.30-9.00",
    val chandrashtamam: String = "பூரட்டாதி, உத்திரட்டாதி",
    val rasiPalan: List<Pair<String, String>> = listOf(
        "மேஷம்" to "உற்சாகம்",
        "ரிஷபம்" to "இன்பம்",
        "மிதுனம்" to "பொறுமை",
        "கடகம்" to "சுகம்",
        "சிம்மம்" to "பக்தி",
        "கன்னி" to "ஆக்கம்",
        "துலாம்" to "முயற்சி",
        "விருச்சி" to "வரவு",
        "தனுசு" to "சாந்தம்",
        "மகரம்" to "மேன்மை",
        "கும்பம்" to "தனம்",
        "மீனம்" to "புகழ்"
    )
)

/**
 * பகுதி 1: முகப்புத் திரை (நீங்கள் அனுப்பிய காதல் திருக்குறள் போட்டோ வடிவமைப்பு)
 * ஆப் திறந்ததும் தானாக உள்ளே போகாது; 'தொடங்கு / START' பட்டன் அழுத்தினால் மட்டுமே உள்ளே செல்லும்.
 */
@Composable
fun KaadhalGrandWelcomeScreen(
    onPlayWelcomeAudio: () -> Unit,
    onStartClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RoyalMaroon)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(12.dp))
            // வெங்கடாஜலபதி சாமி + திம்மராய சுவாமி துணை
            Text(
                text = "🪔 திம்மராய சுவாமி துணை 🪔",
                color = AntiqueGold,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "காதல் திருக்குறள்",
                color = AntiqueGold,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "KADHAL THIRUKKURAL • 360° Turnaround Screen",
                color = WarmIvory,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(14.dp))

            // ஆடியோ வரவேற்புப் பெட்டி (Audio Welcome)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF3A0A14)),
                border = BorderStroke(1.5.dp, AntiqueGold),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "காதல் திருக்குறளுக்கு உங்களை வரவேற்கிறது மகிழ்ச்சி!",
                        color = AntiqueGold,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        IconButton(
                            onClick = onPlayWelcomeAudio,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(AntiqueGold)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Play Welcome Audio", tint = RoyalMaroon)
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Default.VolumeUp, contentDescription = null, tint = WarmIvory, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("குரல் வரவேற்பு • Audio Welcome (0:15)", color = WarmIvory, fontSize = 12.sp)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // 5 படங்கள் (பட்டு உடைகளுடன், மேலே பழைய டைப்பிங் இல்லாமல், கீழே 01-05 மட்டும்)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .border(2.dp, AntiqueGold, RoundedCornerShape(8.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                listOf("01", "02", "03", "04", "05").forEachIndexed { index, num ->
                    val bgColor = when (index) {
                        0 -> Color(0xFF0E6B7B)
                        1 -> Color(0xFF8C1D5F)
                        2 -> Color(0xFF9E6B24)
                        3 -> Color(0xFF1E1E1E)
                        else -> Color(0xFF4F6B24)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(bgColor),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Text(
                            text = num,
                            color = WarmIvory,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // குறள் பெட்டி
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF3A0A14)),
                border = BorderStroke(1.dp, BurnishedBronze)
            ) {
                Text(
                    text = "அன்பிலார் எல்லாம் தமக்குரியர் அன்புடையார்\nஎன்பும் உரியர் பிறர்க்கு.\n(Thirukkural on Love)",
                    color = WarmIvory,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                )
            }
        }

        // உள்ளே நுழையும் 'தொடங்கு / START →' பட்டன்
        Button(
            onClick = onStartClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold, contentColor = RoyalMaroon),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text("தொடங்கு / START →", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

/**
 * பகுதி 2: தமிழ் காலண்டர் + பிறந்தநாள் (அட்மின் அப்லோட் & நள்ளிரவு 12 மணி தானியங்கி மறைவு)
 */
@Composable
fun BirthdayAndCalendarScreen(
    isAdmin: Boolean = false,
    onPickPhoto: () -> Unit = {},
    onSaveBirthday: (name: String, dob: String) -> Unit = { _, _ -> },
    todaysBirthdays: List<BirthdayWish> = emptyList(),
    calendarDay: TamilCalendarDay = TamilCalendarDay()
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RoyalMaroon)
            .verticalScroll(scrollState)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- தமிழ் தினசரி காலண்டர் ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = WarmIvory),
            border = BorderStroke(2.dp, AntiqueGold)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = calendarDay.gregorianDate,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1A237E),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                HorizontalDivider(thickness = 1.5.dp, color = BurnishedBronze)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(calendarDay.tamilYearMonthDay, fontWeight = FontWeight.Bold, color = Color(0xFF1B5E20), fontSize = 13.sp)
                    Text(calendarDay.dayAndMonth, fontWeight = FontWeight.Bold, color = Color(0xFFB71C1C), fontSize = 13.sp)
                    Text(calendarDay.hijriMonthDay, fontWeight = FontWeight.Bold, color = Color(0xFF1B5E20), fontSize = 13.sp)
                }
                HorizontalDivider(thickness = 1.dp, color = AntiqueGold)

                Text(
                    text = calendarDay.tithiDetails,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 6.dp)
                )

                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1.2f)) {
                        Text("நல்ல நேரம்: ${calendarDay.nallaNeram}", fontSize = 11.sp)
                        Text("கௌரி: ${calendarDay.gowriNeram}", fontSize = 11.sp)
                        Text("இராகு: ${calendarDay.rahuKalam}", fontSize = 11.sp, color = Color(0xFFB71C1C))
                        Text("எம: ${calendarDay.yamagandam}", fontSize = 11.sp)
                        Text("குளிகை: ${calendarDay.kuligai}", fontSize = 11.sp)
                        Text("சந்திராஷ்டமம்: ${calendarDay.chandrashtamam}", fontSize = 11.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(Color(0xFFFFF3E0))
                            .padding(6.dp)
                    ) {
                        Text("இராசிபலன்", fontWeight = FontWeight.Bold, color = Color(0xFFB71C1C), fontSize = 12.sp)
                        calendarDay.rasiPalan.forEach { (rasi, palan) ->
                            Text("$rasi: $palan", fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        // --- இன்றைய பிறந்தநாள் வாழ்த்து (அன்றைய நாள் மட்டும் காட்டும்) ---
        val activeBirthdays = getTodaysBirthdays(todaysBirthdays)
        if (activeBirthdays.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = WarmIvory),
                border = BorderStroke(2.dp, AntiqueGold)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        "🎉 இன்றைய பிறந்தநாள் வாழ்த்துகள்!",
                        fontWeight = FontWeight.Bold,
                        color = RoyalMaroon,
                        fontSize = 16.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    activeBirthdays.forEach { wish ->
                        Text("• ${wish.name} (${wish.dob})", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // --- அட்மினுக்கு மட்டும் தெரியும் பிறந்தநாள் அப்லோட் படிவம் ---
        if (isAdmin) {
            var name by remember { mutableStateOf("") }
            var dob by remember { mutableStateOf("") }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = WarmIvory),
                border = BorderStroke(2.dp, AntiqueGold)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("அட்மின்: பிறந்தநாள் வாழ்த்து சேர்க்க", fontWeight = FontWeight.Bold, color = RoyalMaroon)

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("பிறந்தநாள் காண்பவரின் பெயர்") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = dob,
                        onValueChange = { dob = it },
                        label = { Text("பிறந்த தேதி (DD-MM-YYYY)") },
                        placeholder = { Text("எ.கா: 01-01-2000") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedButton(
                        onClick = onPickPhoto,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("பிறந்தநாள் போட்டோ அப்லோட் செய்க")
                    }

                    Button(
                        onClick = { onSaveBirthday(name, dob) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = name.isNotBlank() && dob.isNotBlank()
                    ) {
                        Text("சேமிக்க (பிறந்தநாள் அன்று மட்டும் காட்டும்)")
                    }
                }
            }
        }
    }
}
