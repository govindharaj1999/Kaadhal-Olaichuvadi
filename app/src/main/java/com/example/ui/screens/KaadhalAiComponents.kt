package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AiChatRole
import com.example.data.AppLanguage
import com.example.data.KuralCollection
import com.example.data.KuralEntity
import com.example.ui.KaadhalAiMessage
import com.example.ui.i18n.sansFontFamilyFor
import com.example.ui.i18n.serifFontFamilyFor
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Dark slate & sky-blue palette scoped cleanly to Ask Kaadhal AI.
 */
internal object AiSlatePalette {
    val BgTop = Color(0xFF0B1220)
    val BgMid = Color(0xFF0F172A)
    val BgBottom = Color(0xFF172538)
    val Surface = Color(0xFF1E293B)
    val SurfaceElevated = Color(0xFF263449)
    val SurfaceHeader = Color(0xE60F172A)
    val SkyAccent = Color(0xFF38BDF8)
    val SkyBright = Color(0xFF7DD3FC)
    val SkyDeep = Color(0xFF0284C7)
    val SkyContainer = Color(0x2438BDF8)
    val BorderSubtle = Color(0x4738BDF8)
    val BorderMuted = Color(0xFF334155)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFCBD5E1)
    val TextMuted = Color(0xFF94A3B8)
    val ErrorBg = Color(0xFF3B1A22)
    val ErrorBorder = Color(0xFFEF4444)
    val ErrorText = Color(0xFFFECACA)
}

internal data class KaadhalAiUiText(
    val title: String,
    val subtitle: String,
    val replyLangBadgePrefix: String,
    val welcomeTitle: String,
    val welcomeBody: String,
    val offlineNote: String,
    val inputPlaceholder: String,
    val thinkingLabel: String,
    val retryLabel: String,
    val clearChatCd: String,
    val backCd: String,
    val sendCd: String,
    val attachPhotoCd: String,
    val removePhotoCd: String,
    val attachedPhotoLabel: String,
    val generateCardLabel: String,
    val generatingCardLabel: String,
    val saveCardLabel: String,
    val shareCardLabel: String,
    val featureBadges: List<String>,
    val suggestedPrompts: List<String>,
    val homeCardTitle: String,
    val homeCardSubtitle: String,
    val homeCardCta: String
)

internal fun aiChatStringsFor(language: AppLanguage): KaadhalAiUiText = when (language) {
    AppLanguage.TAMIL -> KaadhalAiUiText(
        title = "காதல் AI துணை",
        subtitle = "இரு திருக்குறள் தொகுப்புகள் • படம் • ஆலோசனை",
        replyLangBadgePrefix = "பதில்:",
        welcomeTitle = "வணக்கம், மனதில் உள்ளதைப் பகிருங்கள்",
        welcomeBody = "காதல் திருக்குறள் (கோவிந்தராஜன்) & திருவள்ளுவர் திருக்குறள் சந்தேகங்கள், தனிப்பட்ட சூழல் ஆலோசனை, புகைப்படப் பகுப்பாய்வு மற்றும் பகிரும் குறள் பட அட்டைகள் — அனைத்தும் இங்கே!",
        offlineNote = "குறிப்பு: 2,660 குறள்களும் இணையமின்றி இயங்கும். AI பகுப்பாய்வுக்கு மட்டும் இணைய இணைப்பு தேவை.",
        inputPlaceholder = "கேள்வி, உணர்வு அல்லது படத்தைப் பற்றி எழுதுங்கள்…",
        thinkingLabel = "குறள்களுடன் ஆராய்கிறது…",
        retryLabel = "மீண்டும் முயற்சி",
        clearChatCd = "உரையாடலை அழி",
        backCd = "பின்செல்",
        sendCd = "அனுப்பு",
        attachPhotoCd = "படம் இணை",
        removePhotoCd = "படத்தை நீக்கு",
        attachedPhotoLabel = "படம் இணைக்கப்பட்டது",
        generateCardLabel = "படமாக உருவாக்கு",
        generatingCardLabel = "படம் உருவாகிறது…",
        saveCardLabel = "சேமி",
        shareCardLabel = "பகிர்",
        featureBadges = listOf(
            "இரு திருக்குறள் Q&A",
            "உணர்வு ஆலோசனை",
            "படம் பகுப்பாய்வு",
            "குறள் பட அட்டை"
        ),
        suggestedPrompts = listOf(
            "காதல் திருக்குறள் குறள் 1-ஐ எளிய தமிழில் விளக்கவும்",
            "திருவள்ளுவர் குறள் 1081-ன் காதல் உணர்வு என்ன?",
            "நண்பருடன் கருத்து வேறுபாடு; மன அமைதிக்கு ஆலோசனையும் குறளும் தாருங்கள்",
            "பிரிவின் வலியை ஆற்றும் குறளைப் படமாக உருவாக்குங்கள்"
        ),
        homeCardTitle = "காதல் AI துணை",
        homeCardSubtitle = "திருக்குறள், உணர்வு & படப் பகுப்பாய்வு",
        homeCardCta = "கேள்"
    )

    AppLanguage.TANGLISH -> KaadhalAiUiText(
        title = "Kaadhal AI Companion",
        subtitle = "Dual Thirukkural • Photo • Guidance",
        replyLangBadgePrefix = "Reply:",
        welcomeTitle = "Vanakkam! Manasula irukkadha pesungal",
        welcomeBody = "Kaadhal Thirukkural & Thiruvalluvar doubts, personal situation advice, photo analysis, and shareable kural image cards.",
        offlineNote = "Note: Ellaa 2,660 kurals-um offline-la padikkalam. AI chat-ku mattum internet venum.",
        inputPlaceholder = "Kelvi, feeling illa photo pathi type pannunga…",
        thinkingLabel = "Yosikkudhu…",
        retryLabel = "Retry",
        clearChatCd = "Chat clear pannu",
        backCd = "Back",
        sendCd = "Send",
        attachPhotoCd = "Photo attach pannu",
        removePhotoCd = "Photo remove pannu",
        attachedPhotoLabel = "Photo attached",
        generateCardLabel = "படமாக உருவாக்கு",
        generatingCardLabel = "Creating card…",
        saveCardLabel = "Save",
        shareCardLabel = "Share",
        featureBadges = listOf("Dual Q&A", "Situation Advice", "Photo Analysis", "Image Card"),
        suggestedPrompts = listOf(
            "Kaadhal Thirukkural 1 meaning-ai sollunga",
            "Thiruvalluvar Kural 1081 explain pannunga",
            "Love-la oodal vandha eppadi anbaa solve panradhu?",
            "Pirivu valiyai kurakka oru kural card create pannunga"
        ),
        homeCardTitle = "Ask Kaadhal AI",
        homeCardSubtitle = "Thirukkural, photo & guidance",
        homeCardCta = "Ask"
    )

    AppLanguage.HINDI -> KaadhalAiUiText(
        title = "कादल AI साथी",
        subtitle = "दो तिरुक्कुरल संग्रह • फ़ोटो • मार्गदर्शन",
        replyLangBadgePrefix = "उत्तर:",
        welcomeTitle = "नमस्ते, अपने मन की बात साझा करें",
        welcomeBody = "कादल तिरुक्कुरल और तिरुवल्लुवर के प्रश्न, व्यक्तिगत परिस्थिति विश्लेषण, फ़ोटो विश्लेषण और साझा करने योग्य कुरल कार्ड।",
        offlineNote = "नोट: सभी 2,660 कुरल ऑफ़लाइन उपलब्ध हैं। केवल AI चैट के लिए इंटरनेट आवश्यक है।",
        inputPlaceholder = "प्रश्न, भावना या फ़ोटो के बारे में लिखें…",
        thinkingLabel = "सोच रहा है…",
        retryLabel = "फिर से प्रयास करें",
        clearChatCd = "चैट साफ़ करें",
        backCd = "वापस",
        sendCd = "भेजें",
        attachPhotoCd = "फ़ोटो जोड़ें",
        removePhotoCd = "फ़ोटो हटाएँ",
        attachedPhotoLabel = "फ़ोटो जोड़ा गया",
        generateCardLabel = "படமாக உருவாக்கு",
        generatingCardLabel = "कार्ड बन रहा है…",
        saveCardLabel = "सहेजें",
        shareCardLabel = "शेयर करें",
        featureBadges = listOf("दोहरा Q&A", "स्थिति विश्लेषण", "फ़ोटो विश्लेषण", "कुरल कार्ड"),
        suggestedPrompts = listOf(
            "कादल तिरुक्कुरल 1 का अर्थ सरल हिन्दी में समझाएँ",
            "तिरुवल्लुवर कुरल 1081 का भाव क्या है?",
            "वियोग के दर्द में तिरुक्कुरल क्या सलाह देता है?",
            "मन की शांति के लिए एक कुरल कार्ड बनाएँ"
        ),
        homeCardTitle = "कादल AI से पूछें",
        homeCardSubtitle = "तिरुक्कुरल, फ़ोटो और मार्गदर्शन",
        homeCardCta = "पूछें"
    )

    AppLanguage.TELUGU -> KaadhalAiUiText(
        title = "కాదల్ AI మిత్రుడు",
        subtitle = "రెండు తిరుక్కురళ్ • ఫోటో • మార్గదర్శనం",
        replyLangBadgePrefix = "జవాబు:",
        welcomeTitle = "నమస్కారం, మీ మనసులోని మాట పంచుకోండి",
        welcomeBody = "కాదల్ తిరుక్కురళ్ & తిరువళ్ళువర్ ప్రశ్నలు, వ్యక్తిగత సలహా, ఫోటో విశ్లేషణ మరియు కురళ్ ఇమేజ్ కార్డులు.",
        offlineNote = "గమనిక: 2,660 కురళ్ళు ఆఫ్‌లైన్‌లో అందుబాటులో ఉంటాయి. AI చాట్‌కు మాత్రమే ఇంటర్నెట్ అవసరం.",
        inputPlaceholder = "ప్రశ్న లేదా భావన రాయండి…",
        thinkingLabel = "ఆలోచిస్తోంది…",
        retryLabel = "మళ్లీ ప్రయత్నించండి",
        clearChatCd = "చాట్ క్లియర్ చేయండి",
        backCd = "వెనుకకు",
        sendCd = "పంపండి",
        attachPhotoCd = "ఫోటో జోడించండి",
        removePhotoCd = "ఫోటో తొలగించండి",
        attachedPhotoLabel = "ఫోటో జతచేయబడింది",
        generateCardLabel = "படமாக உருவாக்கு",
        generatingCardLabel = "కార్డు తయారవుతోంది…",
        saveCardLabel = "సేవ్",
        shareCardLabel = "షేర్",
        featureBadges = listOf("Q&A", "సలహా", "ఫోటో విశ్లేషణ", "ఇమేజ్ కార్డ్"),
        suggestedPrompts = listOf(
            "కురళ్ 1081 భావాన్ని తెలుగులో వివరించండి",
            "విరహ బాధను తగ్గించే తిరుక్కురళ్ ఏమిటి?",
            "ప్రేమలో చిన్న అలకను ప్రేమగా ఎలా తీర్చుకోవాలి?",
            "మనశ్శాంతి కోసం కురళ్ కార్డ్ రూపొందించండి"
        ),
        homeCardTitle = "కాదల్ AIని అడగండి",
        homeCardSubtitle = "తిరుక్కురళ్, ఫోటో & మార్గదర్శనం",
        homeCardCta = "అడగండి"
    )

    AppLanguage.MALAYALAM -> KaadhalAiUiText(
        title = "കാതൽ AI കൂട്ടുകാരൻ",
        subtitle = "ഇരട്ട തിരുക്കുറൾ • ഫോട്ടോ • വഴികാട്ടി",
        replyLangBadgePrefix = "മറുപടി:",
        welcomeTitle = "നമസ്കാരം, മനസ്സിലുള്ളത് പങ്കുവയ്ക്കൂ",
        welcomeBody = "കാതൽ തിരുക്കുറളും തിരുവള്ളുവർ തിരുക്കുറളും സംശയങ്ങൾ, വ്യക്തിപരമായ ഉപദേശം, ഫോട്ടോ വിശകലനം, കുറൾ കാർഡുകൾ.",
        offlineNote = "കുറിപ്പ്: 2,660 കുറളുകളും ഓഫ്‌ലൈനായി വായിക്കാം. AI ചാറ്റിന് മാത്രം ഇന്റർനെറ്റ് ആവശ്യമാണ്.",
        inputPlaceholder = "ചോദ്യമോ വികാരമോ എഴുതൂ…",
        thinkingLabel = "ചിന്തിക്കുന്നു…",
        retryLabel = "വീണ്ടും ശ്രമിക്കുക",
        clearChatCd = "ചാറ്റ് മായ്ക്കുക",
        backCd = "തിരികെ",
        sendCd = "അയയ്ക്കുക",
        attachPhotoCd = "ഫോട്ടോ ചേർക്കുക",
        removePhotoCd = "ഫോട്ടോ നീക്കം ചെയ്യുക",
        attachedPhotoLabel = "ഫോട്ടോ ചേർത്തു",
        generateCardLabel = "படமாக உருவாக்கு",
        generatingCardLabel = "കാർഡ് തയ്യാറാകുന്നു…",
        saveCardLabel = "സേവ്",
        shareCardLabel = "ഷെയർ",
        featureBadges = listOf("Q&A", "ഉപദേശം", "ഫോട്ടോ വിശകലനം", "കാർഡ്"),
        suggestedPrompts = listOf(
            "കുറൾ 1081 ലളിതമായ മലയാളത്തിൽ വിശദീകരിക്കൂ",
            "വിരഹവേദനയ്ക്ക് തിരുക്കുറൾ നൽകുന്ന ആശ്വാസം എന്താണ്?",
            "പ്രണയത്തിലെ ചെറിയ പിണക്കം സ്നേഹത്തോടെ എങ്ങനെ മാറ്റാം?",
            "മനസ്സമാധാനത്തിന് ഒരു കുറൾ കാർഡ് നിർമ്മിക്കൂ"
        ),
        homeCardTitle = "കാതൽ AI-യോട് ചോദിക്കൂ",
        homeCardSubtitle = "തിരുക്കുറൾ, ഫോട്ടോ & ഉപദേശം",
        homeCardCta = "ചോദിക്കൂ"
    )

    AppLanguage.KANNADA -> KaadhalAiUiText(
        title = "ಕಾದಲ್ AI ಸಂಗಾತಿ",
        subtitle = "ಜೋಡಿ ತಿರುಕ್ಕುರಳ್ • ಫೋಟೋ • ಮಾರ್ಗದರ್ಶನ",
        replyLangBadgePrefix = "ಉತ್ತರ:",
        welcomeTitle = "ನಮಸ್ಕಾರ, ನಿಮ್ಮ ಮನಸ್ಸಿನ ಮಾತು ಹಂಚಿಕೊಳ್ಳಿ",
        welcomeBody = "ಕಾದಲ್ ತಿರುಕ್ಕುರಳ್ & ತಿರುವಳ್ಳುವರರ ಪ್ರಶ್ನೆಗಳು, ವೈಯಕ್ತಿಕ ಸಲಹೆ, ಫೋಟೋ ವಿಶ್ಲೇಷಣೆ ಮತ್ತು ಕುರಳ್ ಕಾರ್ಡ್‌ಗಳು.",
        offlineNote = "ಸೂಚನೆ: 2,660 ಕುರಳ್‌ಗಳನ್ನೂ ಆಫ್‌ಲೈನ್‌ನಲ್ಲಿ ಓದಬಹುದು. AI ಚಾಟ್‌ಗೆ ಮಾತ್ರ ಇಂಟರ್ನೆಟ್ ಬೇಕು.",
        inputPlaceholder = "ನಿಮ್ಮ ಪ್ರಶ್ನೆ ಅಥವಾ ಭಾವನೆ ಬರೆಯಿರಿ…",
        thinkingLabel = "ಆಲೋಚಿಸುತ್ತಿದೆ…",
        retryLabel = "ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ",
        clearChatCd = "ಚಾಟ್ ಅಳಿಸಿ",
        backCd = "ಹಿಂದೆ",
        sendCd = "ಕಳುಹಿಸಿ",
        attachPhotoCd = "ಫೋಟೋ ಸೇರಿಸಿ",
        removePhotoCd = "ಫೋಟೋ ತೆಗೆದುಹಾಕಿ",
        attachedPhotoLabel = "ಫೋಟೋ ಸೇರಿಸಲಾಗಿದೆ",
        generateCardLabel = "படமாக உருவாக்கு",
        generatingCardLabel = "ಕಾರ್ಡ್ ಸಿದ್ಧವಾಗುತ್ತಿದೆ…",
        saveCardLabel = "ಉಳಿಸಿ",
        shareCardLabel = "ಹಂಚಿಕೊಳ್ಳಿ",
        featureBadges = listOf("Q&A", "ಸಲಹೆ", "ಫೋಟೋ ವಿಶ್ಲೇಷಣೆ", "ಕಾರ್ಡ್"),
        suggestedPrompts = listOf(
            "ಕುರಳ್ 1081 ಅರ್ಥವನ್ನು ಸರಳ ಕನ್ನಡದಲ್ಲಿ ತಿಳಿಸಿ",
            "ವಿರಹದ ನೋವಿಗೆ ತಿರುಕ್ಕುರಳ್ ನೀಡುವ ಸಾಂತ್ವನ ಯಾವುದು?",
            "ಪ್ರೀತಿಯಲ್ಲಿ ಹುಸಿಮುನಿಸನ್ನು ಮಮತೆಯಿಂದ ಬಗೆಹರಿಸುವುದು ಹೇಗೆ?",
            "ಮನಃಶಾಂತಿಗಾಗಿ ಒಂದು ಕುರಳ್ ಕಾರ್ಡ್ ರಚಿಸಿ"
        ),
        homeCardTitle = "ಕಾದಲ್ AI ಕೇಳಿ",
        homeCardSubtitle = "ತಿರುಕ್ಕುರಳ್, ಫೋಟೋ & ಮಾರ್ಗದರ್ಶನ",
        homeCardCta = "ಕೇಳಿ"
    )

    else -> KaadhalAiUiText(
        title = "Ask Kaadhal AI",
        subtitle = "Dual Thirukkural • Photo • Advice",
        replyLangBadgePrefix = "Reply:",
        welcomeTitle = "Hello! Share what's on your heart",
        welcomeBody = "Ask about Kaadhal Thirukkural (Govindharaj) & Thiruvalluvar Thirukkural, share personal situations for empathetic advice, upload photos for analysis, or generate shareable Kural image cards.",
        offlineNote = "Note: All 2,660 kurals stay available offline. Internet is needed only for AI chat.",
        inputPlaceholder = "Ask a question, share feelings, or attach a photo…",
        thinkingLabel = "Thinking with Thirukkural…",
        retryLabel = "Retry",
        clearChatCd = "Clear chat",
        backCd = "Back",
        sendCd = "Send",
        attachPhotoCd = "Attach photo",
        removePhotoCd = "Remove photo",
        attachedPhotoLabel = "Photo attached",
        generateCardLabel = "படமாக உருவாக்கு",
        generatingCardLabel = "Generating card…",
        saveCardLabel = "Save",
        shareCardLabel = "Share",
        featureBadges = listOf("Dual Q&A", "Emotion Advice", "Photo Analysis", "Kural Card"),
        suggestedPrompts = listOf(
            "Explain Kural 1 from Kaadhal Thirukkural",
            "Explain the emotion in Thiruvalluvar Kural 1081",
            "I had a misunderstanding with someone I care about — what helps?",
            "Create a calming Kural image card for peace of mind"
        ),
        homeCardTitle = "Ask Kaadhal AI",
        homeCardSubtitle = "Thirukkural, photo & guidance",
        homeCardCta = "Ask"
    )
}

@Composable
internal fun AiChatBubble(
    message: KaadhalAiMessage,
    selectedLanguage: AppLanguage,
    strings: KaadhalAiUiText,
    onGenerateCard: (String) -> Unit,
    onSaveCard: (String) -> Unit,
    onShareCard: (String) -> Unit
) {
    val isUser = message.role == AiChatRole.USER

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(if (isUser) "ai_chat_user_bubble" else "ai_chat_assistant_bubble"),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!isUser) {
            Surface(
                shape = CircleShape,
                color = AiSlatePalette.SkyContainer,
                border = BorderStroke(1.dp, AiSlatePalette.SkyAccent.copy(alpha = 0.65f)),
                modifier = Modifier
                    .padding(end = 8.dp, top = 2.dp)
                    .size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = AiSlatePalette.SkyBright,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Column(
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = if (isUser) 20.dp else 6.dp,
                    topEnd = if (isUser) 6.dp else 20.dp,
                    bottomStart = 20.dp,
                    bottomEnd = 20.dp
                ),
                color = if (isUser) AiSlatePalette.SkyDeep else AiSlatePalette.Surface,
                shadowElevation = if (isUser) 3.dp else 2.dp,
                border = if (isUser) {
                    BorderStroke(0.8.dp, AiSlatePalette.SkyBright.copy(alpha = 0.35f))
                } else {
                    BorderStroke(0.9.dp, AiSlatePalette.BorderSubtle)
                }
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                    if (isUser && !message.attachedImageUri.isNullOrBlank()) {
                        AttachedUriThumbnail(
                            uriString = message.attachedImageUri,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .padding(bottom = 8.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }

                    if (!isUser && message.groundedKural != null && !message.isStreaming) {
                        GroundedKuralChip(kural = message.groundedKural)
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    if (!isUser && message.text.isEmpty() && message.isStreaming) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 2.dp)
                        ) {
                            CircularProgressIndicator(
                                color = AiSlatePalette.SkyAccent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = strings.thinkingLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = AiSlatePalette.TextSecondary
                            )
                        }
                    } else {
                        Text(
                            text = message.text,
                            fontFamily = if (isUser) {
                                sansFontFamilyFor(selectedLanguage)
                            } else {
                                serifFontFamilyFor(selectedLanguage)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isUser) Color.White else AiSlatePalette.TextPrimary,
                            lineHeight = 23.sp
                        )
                    }
                }
            }

            // Action row + generated shareable Kural card on completed assistant replies
            if (!isUser && !message.isStreaming && message.text.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                if (message.generatedCardPath.isNullOrBlank()) {
                    TextButton(
                        onClick = { onGenerateCard(message.id) },
                        enabled = !message.isGeneratingCard,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = AiSlatePalette.SkyBright
                        ),
                        modifier = Modifier.testTag("ai_chat_generate_card_button")
                    ) {
                        if (message.isGeneratingCard) {
                            CircularProgressIndicator(
                                color = AiSlatePalette.SkyAccent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.generatingCardLabel,
                                style = MaterialTheme.typography.labelMedium
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Image,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.generateCardLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    GeneratedKuralCardInline(
                        cardPath = message.generatedCardPath,
                        statusMessage = message.cardStatusMessage,
                        saveLabel = strings.saveCardLabel,
                        shareLabel = strings.shareCardLabel,
                        onSave = { onSaveCard(message.id) },
                        onShare = { onShareCard(message.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GroundedKuralChip(kural: KuralEntity) {
    val collectionLabel = when (kural.collection) {
        KuralCollection.ORIGINAL_KAADHAL -> "காதல் திருக்குறள்"
        KuralCollection.THIRUVALLUVAR -> "திருவள்ளுவர் திருக்குறள்"
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = AiSlatePalette.SkyContainer,
        border = BorderStroke(0.8.dp, AiSlatePalette.SkyAccent.copy(alpha = 0.5f)),
        modifier = Modifier.testTag("ai_chat_grounded_chip")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.MenuBook,
                contentDescription = null,
                tint = AiSlatePalette.SkyBright,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "$collectionLabel • குறள் ${kural.kuralNumber}",
                style = MaterialTheme.typography.labelSmall,
                color = AiSlatePalette.SkyBright,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GeneratedKuralCardInline(
    cardPath: String,
    statusMessage: String?,
    saveLabel: String,
    shareLabel: String,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    var previewBitmap by remember(cardPath) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(cardPath) {
        previewBitmap = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(cardPath)
                if (!file.exists()) return@runCatching null
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
            }.getOrNull()
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AiSlatePalette.SurfaceElevated,
        border = BorderStroke(1.dp, AiSlatePalette.SkyAccent.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_chat_generated_card")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap!!,
                    contentDescription = "உருவாக்கப்பட்ட திருக்குறள் பட அட்டை",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 5f)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AiSlatePalette.BgMid)
                ) {
                    CircularProgressIndicator(
                        color = AiSlatePalette.SkyAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSave,
                    border = BorderStroke(1.dp, AiSlatePalette.SkyAccent.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = AiSlatePalette.SkyBright
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_save_card_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(saveLabel, style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onShare,
                    border = BorderStroke(1.dp, AiSlatePalette.SkyAccent),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = AiSlatePalette.SkyContainer,
                        contentColor = AiSlatePalette.TextPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_share_card_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(shareLabel, style = MaterialTheme.typography.labelMedium)
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = AiSlatePalette.SkyBright,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

@Composable
internal fun AttachedImagePreviewBar(
    uriString: String,
    label: String,
    removeCd: String,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AiSlatePalette.SurfaceElevated,
        border = BorderStroke(0.9.dp, AiSlatePalette.SkyAccent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("ai_chat_attached_image_preview")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            AttachedUriThumbnail(
                uriString = uriString,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = AiSlatePalette.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier.testTag("ai_chat_remove_image_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = removeCd,
                    tint = AiSlatePalette.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun AttachedUriThumbnail(
    uriString: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(uriString) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(uriString) {
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriString)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bytes = stream.readBytes()
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    var sample = 1
                    while (maxOf(bounds.outWidth / sample, bounds.outHeight / sample) > 512) {
                        sample *= 2
                    }
                    BitmapFactory.decodeByteArray(
                        bytes,
                        0,
                        bytes.size,
                        BitmapFactory.Options().apply { inSampleSize = sample }
                    )?.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!,
            contentDescription = "இணைக்கப்பட்ட புகைப்படம்",
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.background(AiSlatePalette.BgMid)
        ) {
            Icon(
                imageVector = Icons.Filled.Image,
                contentDescription = null,
                tint = AiSlatePalette.SkyAccent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
