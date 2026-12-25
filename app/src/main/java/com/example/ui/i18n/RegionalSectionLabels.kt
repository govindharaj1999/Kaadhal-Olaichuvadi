package com.example.ui.i18n

import com.example.data.KuralSection

/**
 * Native-script display labels for all 13 sections in Telugu, Kannada,
 * Malayalam, Marathi, Gujarati, and Bengali.
 * Original Tamil strings in KuralSection remain strictly untouched.
 */
internal val TeluguSectionLabels: Map<String, LocalizedSectionLabels> = mapOf(
    KuralSection.ORIG_KAADHAL.id to LocalizedSectionLabels(
        title = "ప్రేమ",
        subtitle = "ఒక చూపు మరియు చిరునవ్వుతో హృదయంలో విత్తిన మధురమైన ప్రేమ",
        chapterSummary = "మొదటి చూపు, నమ్మకం, పరస్పర అనురాగం (133 కురళ్‌లు)"
    ),
    KuralSection.ORIG_KAADHAL_THOLVI.id to LocalizedSectionLabels(
        title = "ప్రేమ వైఫల్యం",
        subtitle = "విరిగిన కలల మధ్యలోనూ మనసు నేర్చుకునే ఆత్మబలం",
        chapterSummary = "తీరని ప్రేమ, మనసు బాధ, మళ్లీ నిలబడే ధైర్యం (133 కురళ్‌లు)"
    ),
    KuralSection.ORIG_PIRIVU.id to LocalizedSectionLabels(
        title = "విరహం",
        subtitle = "దూరం పెరిగినా హృదయంలో మారని సాన్నిహిత్యం",
        chapterSummary = "విడిపోయే బాధ, మౌన నిరీక్షణ, దూరపు ప్రేమ (133 కురళ్‌లు)"
    ),
    KuralSection.ORIG_YEKKAM.id to LocalizedSectionLabels(
        title = "ఆరాటం / తపన",
        subtitle = "మళ్లీ కలుసుకోవాలని ఎదురుచూసే కళ్ల లోతైన నిరీక్షణ",
        chapterSummary = "ఎదురుచూపు, నిద్రలేని రాత్రులు, దర్శన తపన (133 కురళ్‌లు)"
    ),
    KuralSection.ORIG_NINAIVUGAL.id to LocalizedSectionLabels(
        title = "జ్ఞాపకాలు",
        subtitle = "కాలం చెరపలేని మధురమైన మనసు ముద్రలు",
        chapterSummary = "పాత జ్ఞాపకాలు, తీపి క్షణాలు, చెరిగిపోని తలపులు (133 కురళ్‌లు)"
    ),
    KuralSection.ORIG_UNARVUGAL.id to LocalizedSectionLabels(
        title = "భావనలు",
        subtitle = "మాటలు చెప్పడానికి సంకోచించే హృదయ స్పందన",
        chapterSummary = "మౌన భాష, సున్నితమైన భావనలు, అంతరంగపు కోమలత్వం (133 కురళ్‌లు)"
    ),
    KuralSection.ORIG_MANAVUNARVU.id to LocalizedSectionLabels(
        title = "మనోభావాలు",
        subtitle = "సంతోషం, కోపం, కన్నీరు మరియు మనశ్శాంతి లోతులు",
        chapterSummary = "అంతర్యుద్ధం, భావోద్వేగ సమతుల్యం, మనసు స్పష్టత (133 కురళ్‌లు)"
    ),
    KuralSection.ORIG_PAASAM.id to LocalizedSectionLabels(
        title = "ఆప్యాయత",
        subtitle = "ఎలాంటి ఆశ లేకుండా హత్తుకునే నిస్వార్థ అనురాగం",
        chapterSummary = "శ్రద్ధ, ఆప్యాయత, నిశ్చలమైన ప్రేమ (133 కురళ్‌లు)"
    ),
    KuralSection.ORIG_URAVUGAL.id to LocalizedSectionLabels(
        title = "బంధాలు",
        subtitle = "క్షమ మరియు అవగాహనతో నిలిచే శాశ్వత అనుబంధాలు",
        chapterSummary = "అవగాహన, నమ్మకం, కుటుంబం మరియు స్నేహం (133 కురళ్‌లు)"
    ),
    KuralSection.ORIG_VAAZHKKAI.id to LocalizedSectionLabels(
        title = "జీవితం",
        subtitle = "బాధ మరియు అనుభవాలను వెలుగుగా మార్చే ప్రయాణం",
        chapterSummary = "ఆశ, పట్టుదల, కృతజ్ఞత మరియు జీవన జ్ఞానం (133 కురళ్‌లు)"
    ),
    KuralSection.TV_ARATHUPPAL.id to LocalizedSectionLabels(
        title = "ధర్మం (అరత్తుప్పాల్)",
        subtitle = "నీతి, గృహస్థ జీవితం, ప్రేమ మరియు దయ యొక్క నియమాలు",
        chapterSummary = "దైవ ప్రార్థన నుండి విధి వరకు (కురళ్‌లు 1 – 380)"
    ),
    KuralSection.TV_PORUTPAL.id to LocalizedSectionLabels(
        title = "అర్థం (పొరుట్పాల్)",
        subtitle = "జ్ఞానం, స్నేహం, పరిశ్రమ మరియు ప్రజాజీవిత ఔన్నత్యం",
        chapterSummary = "నాయకత్వ గొప్పతనం నుండి నీచత్వం వరకు (కురళ్‌లు 381 – 1080)"
    ),
    KuralSection.TV_KAMATHUPPAL.id to LocalizedSectionLabels(
        title = "కామం / ప్రేమ (ఇన్బం)",
        subtitle = "తిరువళ్ళువర్ రచించిన రహస్య మరియు దాంపత్య ప్రేమ కావ్యం",
        chapterSummary = "సౌందర్య వీక్షణం నుండి ప్రణయ కోపం వరకు (కురళ్‌లు 1081 – 1330)"
    )
)

internal val KannadaSectionLabels: Map<String, LocalizedSectionLabels> = mapOf(
    KuralSection.ORIG_KAADHAL.id to LocalizedSectionLabels(
        title = "ಪ್ರೇಮ",
        subtitle = "ಒಂದು ನೋಟ ಮತ್ತು ಮುಗುಳ್ನಗೆಯಿಂದ ಹೃದಯದಲ್ಲಿ ಬಿತ್ತಿದ ಮಧುರ ಪ್ರೀತಿ",
        chapterSummary = "ಮೊದಲ ನೋಟ, ನಂಬಿಕೆ, ಪರಸ್ಪರ ಒಲವು (133 ಕುರಳ್‌ಗಳು)"
    ),
    KuralSection.ORIG_KAADHAL_THOLVI.id to LocalizedSectionLabels(
        title = "ಪ್ರೇಮ ವಿಫಲತೆ",
        subtitle = "ಒಡೆದ ಕನಸುಗಳ ನಡುವೆಯೂ ಮನಸ್ಸು ಕಲಿಯುವ ಆತ್ಮಬಲ",
        chapterSummary = "ಈಡೇರದ ಪ್ರೀತಿ, ಮನದ ನೋವು, ಮತ್ತೆ ಎದ್ದು ನಿಲ್ಲುವ ಧೈರ್ಯ (133 ಕುರಳ್‌ಗಳು)"
    ),
    KuralSection.ORIG_PIRIVU.id to LocalizedSectionLabels(
        title = "ವಿರಹ",
        subtitle = "ದೂರ ಹೆಚ್ಚಾದರೂ ಹೃದಯದಲ್ಲಿ ಬದಲಾಗದ ಸಾಮೀಪ್ಯ",
        chapterSummary = "ಅಗಲಿಕೆಯ ನೋವು, ಮೌನ ನಿರೀಕ್ಷೆ, ದೂರದ ಪ್ರೀತಿ (133 ಕುರಳ್‌ಗಳು)"
    ),
    KuralSection.ORIG_YEKKAM.id to LocalizedSectionLabels(
        title = "ಹಂಬಲ / ತವಕ",
        subtitle = "ಮತ್ತೆ ಭೇಟಿಯಾಗಲು ಕಾಯುತ್ತಿರುವ ಕಣ್ಣುಗಳ ಆಳವಾದ ಹಂಬಲ",
        chapterSummary = "ಕಾಯುವಿಕೆ, ನಿದ್ರೆಯಿಲ್ಲದ ರಾತ್ರಿಗಳು, ದರ್ಶನದ ತವಕ (133 ಕುರಳ್‌ಗಳು)"
    ),
    KuralSection.ORIG_NINAIVUGAL.id to LocalizedSectionLabels(
        title = "ನೆನಪುಗಳು",
        subtitle = "ಕಾಲವೂ ಅಳಿಸಲಾಗದ ಸಿಹಿ ಮನದ ಗುರುತುಗಳು",
        chapterSummary = "ಹಳೆಯ ನೆನಪುಗಳು, ಮಧುರ ಕ್ಷಣಗಳು, ಅಳಿಯದ ಯೋಚನೆಗಳು (133 ಕುರಳ್‌ಗಳು)"
    ),
    KuralSection.ORIG_UNARVUGAL.id to LocalizedSectionLabels(
        title = "ಭಾವನೆಗಳು",
        subtitle = "ಮಾತುಗಳು ಹೇಳಲು ಹಿಂಜರಿಯುವ ಹೃದಯದ ಕೋಮಲ ಮಿಡಿತ",
        chapterSummary = "ಮೌನ ಭಾಷೆ, ಸೂಕ್ಷ್ಮ ಭಾವನೆಗಳು, ಅಂತರಾಳದ ಮೃದುತ್ವ (133 ಕುರಳ್‌ಗಳು)"
    ),
    KuralSection.ORIG_MANAVUNARVU.id to LocalizedSectionLabels(
        title = "ಮನೋಭಾವಗಳು",
        subtitle = "ಸಂತೋಷ, ಕೋಪ, ಕಣ್ಣೀರು ಮತ್ತು ಮನಃಶಾಂತಿಯ ಆಳ",
        chapterSummary = "ಅಂತರ್ಯುದ್ಧ, ಭಾವನಾತ್ಮಕ ಸಮತೋಲನ, ಮನದ ಸ್ಪಷ್ಟತೆ (133 ಕುರಳ್‌ಗಳು)"
    ),
    KuralSection.ORIG_PAASAM.id to LocalizedSectionLabels(
        title = "ವಾತ್ಸಲ್ಯ / ಆತ್ಮೀಯತೆ",
        subtitle = "ಯಾವುದೇ ನಿರೀಕ್ಷೆಯಿಲ್ಲದೆ ಅಪ್ಪಿಕೊಳ್ಳುವ ನಿಸ್ವಾರ್ಥ ಪ್ರೀತಿ",
        chapterSummary = "ಕಾಳಜಿ, ಆತ್ಮೀಯತೆ, ನಿಷ್ಕಲ್ಮಶ ಸ್ನೇಹ (133 ಕುರಳ್‌ಗಳು)"
    ),
    KuralSection.ORIG_URAVUGAL.id to LocalizedSectionLabels(
        title = "ಸಂಬಂಧಗಳು",
        subtitle = "ಕ್ಷಮೆ ಮತ್ತು ಅರ್ಥಮಾಡಿಕೊಳ್ಳುವಿಕೆಯಿಂದ ಬೆಳೆಯುವ ಶಾಶ್ವತ ಬಂಧ",
        chapterSummary = "ತಿಳುವಳಿಕೆ, ನಂಬಿಕೆ, ಕುಟುಂಬ ಮತ್ತು ಸ್ನೇಹ (133 ಕುರಳ್‌ಗಳು)"
    ),
    KuralSection.ORIG_VAAZHKKAI.id to LocalizedSectionLabels(
        title = "ಜೀವನ",
        subtitle = "ನೋವು ಮತ್ತು ಅನುಭವಗಳನ್ನು ಬೆಳಕಾಗಿ ಬದಲಾಯಿಸುವ ಪಯಣ",
        chapterSummary = "ಭರವಸೆ, ಧೈರ್ಯ, ಕೃತಜ್ಞತೆ ಮತ್ತು ಜೀವನ ಜ್ಞಾನ (133 ಕುರಳ್‌ಗಳು)"
    ),
    KuralSection.TV_ARATHUPPAL.id to LocalizedSectionLabels(
        title = "ಧರ್ಮ (ಅರತ್ತುಪ್ಪಾಲ್)",
        subtitle = "ನೀತಿ, ಗೃಹಸ್ಥ ಜೀವನ, ಪ್ರೇಮ ಮತ್ತು ಕರುಣೆಯ ತತ್ವಗಳು",
        chapterSummary = "ದೈವ ವಂದನೆಯಿಂದ ವಿಧಿಯವರೆಗೆ (ಕುರಳ್‌ಗಳು 1 – 380)"
    ),
    KuralSection.TV_PORUTPAL.id to LocalizedSectionLabels(
        title = "ಅರ್ಥ (ಪೊರುಟ್ಪಾಲ್)",
        subtitle = "ಜ್ಞಾನ, ಸ್ನೇಹ, ಪ್ರಯತ್ನ ಮತ್ತು ಸಾರ್ವಜನಿಕ ಜೀವನದ ಉನ್ನತಿ",
        chapterSummary = "ನಾಯಕತ್ವದ ಹಿರಿಮೆಯಿಂದ ನೀಚತ್ವದವರೆಗೆ (ಕುರಳ್‌ಗಳು 381 – 1080)"
    ),
    KuralSection.TV_KAMATHUPPAL.id to LocalizedSectionLabels(
        title = "ಕಾಮ / ಪ್ರೇಮ (ಇನ್ಬಂ)",
        subtitle = "ತಿರುವಳ್ಳುವರ್ ಅವರ ರಹಸ್ಯ ಮತ್ತು ದಾಂಪತ್ಯ ಪ್ರೇಮದ ಕಾವ್ಯ",
        chapterSummary = "ಸೌಂದರ್ಯ ದರ್ಶನದಿಂದ ಪ್ರಣಯ ಕೋಪದವರೆಗೆ (ಕುರಳ್‌ಗಳು 1081 – 1330)"
    )
)

internal val MalayalamSectionLabels: Map<String, LocalizedSectionLabels> = mapOf(
    KuralSection.ORIG_KAADHAL.id to LocalizedSectionLabels(
        title = "പ്രണയം",
        subtitle = "ഒരു നോട്ടവും പുഞ്ചിരിയും കൊണ്ട് ഹൃദയത്തിൽ വിതച്ച മധുരസ്നേഹം",
        chapterSummary = "ആദ്യനോട്ടം, വിശ്വാസം, പരസ്പര സ്നേഹം (133 കുറളുകൾ)"
    ),
    KuralSection.ORIG_KAADHAL_THOLVI.id to LocalizedSectionLabels(
        title = "പ്രണയനൈരാശ്യം",
        subtitle = "തകർന്ന സ്വപ്നങ്ങൾക്കിടയിലും മനസ്സ് പഠിക്കുന്ന ആത്മബലം",
        chapterSummary = "സഫലമാകാത്ത പ്രണയം, മനസ്സുനോവ്, വീണ്ടുമുണരുന്ന ധൈര്യം (133 കുറളുകൾ)"
    ),
    KuralSection.ORIG_PIRIVU.id to LocalizedSectionLabels(
        title = "വിരഹം",
        subtitle = "ദൂരം കൂടിയാലും ഹൃദയത്തിൽ മാറാത്ത സാമീപ്യം",
        chapterSummary = "വേർപാടിന്റെ വേദന, മൗനമായ കാത്തിരിപ്പ്, ദൂരപ്രണയം (133 കുറളുകൾ)"
    ),
    KuralSection.ORIG_YEKKAM.id to LocalizedSectionLabels(
        title = "ആഗ്രഹം / കാത്തിരിപ്പ്",
        subtitle = "വീണ്ടും കാണാൻ കൊതിക്കുന്ന കണ്ണുകളുടെ ആഴമുള്ള കാത്തിരിപ്പ്",
        chapterSummary = "കാവലിരിപ്പ്, ഉറക്കമില്ലാത്ത രാത്രികൾ, ദർശനക്കൊതി (133 കുറളുകൾ)"
    ),
    KuralSection.ORIG_NINAIVUGAL.id to LocalizedSectionLabels(
        title = "ഓർമ്മകൾ",
        subtitle = "കാലം മായ്ക്കാത്ത മനസ്സിലെ മധുരമായ മുദ്രകൾ",
        chapterSummary = "പഴയ ഓർമ്മകൾ, മനോഹര നിമിഷങ്ങൾ, മായാത്ത ചിന്തകൾ (133 കുറളുകൾ)"
    ),
    KuralSection.ORIG_UNARVUGAL.id to LocalizedSectionLabels(
        title = "വികാരങ്ങൾ",
        subtitle = "വാക്കുകൾ പറയാൻ മടിക്കുന്ന ഹൃദയത്തിന്റെ കോമള സ്പന്ദനം",
        chapterSummary = "മൗനഭാഷ, സൂക്ഷ്മ വികാരങ്ങൾ, ഉള്ളിലെ മൃദുത്വം (133 കുറളുകൾ)"
    ),
    KuralSection.ORIG_MANAVUNARVU.id to LocalizedSectionLabels(
        title = "മനോഭാവങ്ങൾ",
        subtitle = "സന്തോഷം, കോപം, കണ്ണീർ, മനസ്സമാധാനം എന്നിവയുടെ ആഴം",
        chapterSummary = "അന്തർസംഘർഷം, വൈകാരിക സമതുലിതാവസ്ഥ, മനസ്സിന്റെ വ്യക്തത (133 കുറളുകൾ)"
    ),
    KuralSection.ORIG_PAASAM.id to LocalizedSectionLabels(
        title = "വാത്സല്യം / സ്നേഹം",
        subtitle = "പ്രതീക്ഷകളില്ലാതെ ചേർത്തുപിടിക്കുന്ന നിസ്സ്വാർത്ഥ സ്നേഹം",
        chapterSummary = "കരുതൽ, സ്നേഹം, നിഷ്കളങ്കമായ വാത്സല്യം (133 കുറളുകൾ)"
    ),
    KuralSection.ORIG_URAVUGAL.id to LocalizedSectionLabels(
        title = "ബന്ധങ്ങൾ",
        subtitle = "ക്ഷമയും ധാരണയും കൊണ്ട് വളരുന്ന ശാശ്വത ബന്ധങ്ങൾ",
        chapterSummary = "ധാരണ, വിശ്വാസം, കുടുംബം, സൗഹൃദം (133 കുറളുകൾ)"
    ),
    KuralSection.ORIG_VAAZHKKAI.id to LocalizedSectionLabels(
        title = "ജീവിതം",
        subtitle = "വേദനയും അനുഭവങ്ങളും വെളിച്ചമാക്കി മാറ്റുന്ന യാത്ര",
        chapterSummary = "പ്രതീക്ഷ, സ്ഥിരോത്സാഹം, കൃതജ്ഞത, ജീവിതജ്ഞാനം (133 കുറളുകൾ)"
    ),
    KuralSection.TV_ARATHUPPAL.id to LocalizedSectionLabels(
        title = "ധർമ്മം (അറത്തുപ്പാൽ)",
        subtitle = "നീതി, ഗൃഹസ്ഥജീവിതം, സ്നേഹം, കരുണ എന്നിവയുടെ തത്ത്വങ്ങൾ",
        chapterSummary = "ഈശ്വരപ്രാർത്ഥന മുതൽ വിധി വരെ (കുറളുകൾ 1 – 380)"
    ),
    KuralSection.TV_PORUTPAL.id to LocalizedSectionLabels(
        title = "അർത്ഥം (പൊരുട്ട്പാൽ)",
        subtitle = "ജ്ഞാനം, സൗഹൃദം, പ്രയത്നം, സാമൂഹിക ജീവിതമഹത്വം",
        chapterSummary = "നേതൃത്വത്തിന്റെ മഹിമ മുതൽ നീചത്വം വരെ (കുറളുകൾ 381 – 1080)"
    ),
    KuralSection.TV_KAMATHUPPAL.id to LocalizedSectionLabels(
        title = "കാമം / പ്രണയം (ഇൻബം)",
        subtitle = "തിരുവള്ളുവരുടെ പ്രണയത്തിന്റെയും ദാമ്പത്യത്തിന്റെയും കാവ്യവഴി",
        chapterSummary = "സൗന്ദര്യദർശനം മുതൽ പ്രണയകലഹം വരെ (കുറളുകൾ 1081 – 1330)"
    )
)

internal val MarathiSectionLabels: Map<String, LocalizedSectionLabels> = mapOf(
    KuralSection.ORIG_KAADHAL.id to LocalizedSectionLabels(
        title = "प्रेम",
        subtitle = "एका नजरेने आणि हास्याने हृदयात पेरलेला मधुर स्नेह",
        chapterSummary = "पहिली नजर, विश्वास आणि परस्पर प्रेम (133 कुरळे)"
    ),
    KuralSection.ORIG_KAADHAL_THOLVI.id to LocalizedSectionLabels(
        title = "प्रेमभंग",
        subtitle = "तुटलेल्या स्वप्नांमध्येही मनाने शिकलेले आत्मबळ",
        chapterSummary = "अपूर्ण प्रेम, मनाची वेदना आणि पुन्हा उभे राहण्याचे धैर्य (133 कुरळे)"
    ),
    KuralSection.ORIG_PIRIVU.id to LocalizedSectionLabels(
        title = "विरह",
        subtitle = "अंतर वाढले तरी हृदयात न बदलणारी जवळीक",
        chapterSummary = "दुराव्याची वेदना, मूक प्रतीक्षा आणि दूरचे प्रेम (133 कुरळे)"
    ),
    KuralSection.ORIG_YEKKAM.id to LocalizedSectionLabels(
        title = "ओढ / व्याकुळता",
        subtitle = "पुन्हा भेटण्यासाठी आतुर झालेल्या डोळ्यांची खोल प्रतीक्षा",
        chapterSummary = "वाट पाहणे, निद्राहीन रात्री आणि भेटीची ओढ (133 कुरळे)"
    ),
    KuralSection.ORIG_NINAIVUGAL.id to LocalizedSectionLabels(
        title = "आठवणी",
        subtitle = "काळही पुसू शकणार नाही अशा गोड मनाच्या खुणा",
        chapterSummary = "जुन्या आठवणी, गोड क्षण आणि अखंड विचार (133 कुरळे)"
    ),
    KuralSection.ORIG_UNARVUGAL.id to LocalizedSectionLabels(
        title = "भावना",
        subtitle = "शब्द बोलायला संकोचणारे हृदयाचे कोमल स्पंदन",
        chapterSummary = "मूक भाषा, सूक्ष्म भावना आणि अंतर्मनाची कोमलता (133 कुरळे)"
    ),
    KuralSection.ORIG_MANAVUNARVU.id to LocalizedSectionLabels(
        title = "मनोभाव",
        subtitle = "आनंद, राग, अश्रू आणि मानसिक शांतीची खोली",
        chapterSummary = "अंतर्द्वंद्व, भावनिक समतोल आणि मनाची स्पष्टता (133 कुरळे)"
    ),
    KuralSection.ORIG_PAASAM.id to LocalizedSectionLabels(
        title = "माया / जिव्हाळा",
        subtitle = "कोणत्याही अपेक्षेशिवाय जवळ घेणारा निःस्वार्थ स्नेह",
        chapterSummary = "काळजी, जिव्हाळा आणि निखळ आपुलकी (133 कुरळे)"
    ),
    KuralSection.ORIG_URAVUGAL.id to LocalizedSectionLabels(
        title = "नाती",
        subtitle = "क्षमा आणि समजूतदारपणाने टिकणारे चिरंतन बंध",
        chapterSummary = "समज, विश्वास, कुटुंब आणि मैत्री (133 कुरळे)"
    ),
    KuralSection.ORIG_VAAZHKKAI.id to LocalizedSectionLabels(
        title = "जीवन",
        subtitle = "वेदना आणि अनुभवांचे प्रकाशात रूपांतर करणारा प्रवास",
        chapterSummary = "आशा, चिकाटी, कृतज्ञता आणि जीवनज्ञान (133 कुरळे)"
    ),
    KuralSection.TV_ARATHUPPAL.id to LocalizedSectionLabels(
        title = "धर्म (अरत्तुप्पाल)",
        subtitle = "नीतिधर्म, गृहस्थ जीवन, प्रेम आणि करुणेची तत्त्वे",
        chapterSummary = "ईश्वर वंदनापासून प्रारब्धापर्यंत (कुरळे 1 – 380)"
    ),
    KuralSection.TV_PORUTPAL.id to LocalizedSectionLabels(
        title = "अर्थ (पोरुत्पाल)",
        subtitle = "ज्ञान, मैत्री, प्रयत्न आणि लोकजीवनातील श्रेष्ठता",
        chapterSummary = "नेतृत्वाच्या मोठेपणापासून नीचतेपर्यंत (कुरळे 381 – 1080)"
    ),
    KuralSection.TV_KAMATHUPPAL.id to LocalizedSectionLabels(
        title = "काम / प्रेम (इन्बम)",
        subtitle = "तिरुवल्लुवर यांचा गुप्त आणि वैवाहिक प्रेमाचा काव्यमार्ग",
        chapterSummary = "सौंदर्य दर्शनापासून प्रणय रुसव्यापर्यंत (कुरळे 1081 – 1330)"
    )
)

internal val GujaratiSectionLabels: Map<String, LocalizedSectionLabels> = mapOf(
    KuralSection.ORIG_KAADHAL.id to LocalizedSectionLabels(
        title = "પ્રેમ",
        subtitle = "એક નજર અને સ્મિતથી હૃદયમાં રોપાયેલો મધુર સ્નેહ",
        chapterSummary = "પહેલી નજર, વિશ્વાસ અને પરસ્પર પ્રેમ (133 કુરળ)"
    ),
    KuralSection.ORIG_KAADHAL_THOLVI.id to LocalizedSectionLabels(
        title = "પ્રેમભંગ",
        subtitle = "તૂટેલા સપનાઓ વચ્ચે પણ મને શીખેલું આત્મબળ",
        chapterSummary = "અધૂરો પ્રેમ, મનની પીડા અને ફરી ઊભા થવાની હિંમત (133 કુરળ)"
    ),
    KuralSection.ORIG_PIRIVU.id to LocalizedSectionLabels(
        title = "વિરહ",
        subtitle = "અંતર વધે છતાં હૃદયમાં અવિચળ રહેતી નિકટતા",
        chapterSummary = "વિદાયનું દુઃખ, મૌન પ્રતીક્ષા અને દૂરનો પ્રેમ (133 કુરળ)"
    ),
    KuralSection.ORIG_YEKKAM.id to LocalizedSectionLabels(
        title = "ઝંખના / તડપ",
        subtitle = "ફરી મળવા માટે આતુર આંખોની ઊંડી પ્રતીક્ષા",
        chapterSummary = "રાહ જોવી, નિદ્રાહીન રાતો અને મિલનની ઝંખના (133 કુરળ)"
    ),
    KuralSection.ORIG_NINAIVUGAL.id to LocalizedSectionLabels(
        title = "યાદો",
        subtitle = "સમય પણ ભૂંસી ન શકે તેવી મધુર મનની છાપ",
        chapterSummary = "જૂની યાદો, મીઠી પળો અને અવિસ્મરણીય વિચારો (133 કુરળ)"
    ),
    KuralSection.ORIG_UNARVUGAL.id to LocalizedSectionLabels(
        title = "લાગણીઓ",
        subtitle = "શબ્દો કહેતા અચકાય તેવું હૃદયનું કોમળ સ્પંદન",
        chapterSummary = "મૌન ભાષા, સૂક્ષ્મ લાગણીઓ અને અંતરની કોમળતા (133 કુરળ)"
    ),
    KuralSection.ORIG_MANAVUNARVU.id to LocalizedSectionLabels(
        title = "મનોભાવો",
        subtitle = "આનંદ, ક્રોધ, આંસુ અને માનસિક શાંતિનું ઊંડાણ",
        chapterSummary = "અંતર્દ્વંદ્વ, ભાવનાત્મક સંતુલન અને મનની સ્પષ્ટતા (133 કુરળ)"
    ),
    KuralSection.ORIG_PAASAM.id to LocalizedSectionLabels(
        title = "વ્હાલ / સ્નેહ",
        subtitle = "કોઈ અપેક્ષા વિના અપનાવતો નિઃસ્વાર્થ સ્નેહ",
        chapterSummary = "કાળજી, હૂંફ અને નિષ્કપટ વ્હાલ (133 કુરળ)"
    ),
    KuralSection.ORIG_URAVUGAL.id to LocalizedSectionLabels(
        title = "સંબંધો",
        subtitle = "ક્ષમા અને સમજણથી ટકતું ચિરંજીવ બંધન",
        chapterSummary = "સમજણ, વિશ્વાસ, પરિવાર અને મિત્રતા (133 કુરળ)"
    ),
    KuralSection.ORIG_VAAZHKKAI.id to LocalizedSectionLabels(
        title = "જીવન",
        subtitle = "પીડા અને અનુભવોને પ્રકાશમાં ફેરવતી યાત્રા",
        chapterSummary = "આશા, ધૈર્ય, કૃતજ્ઞતા અને જીવનજ્ઞાન (133 કુરળ)"
    ),
    KuralSection.TV_ARATHUPPAL.id to LocalizedSectionLabels(
        title = "ધર્મ (અરત્તુપ્પાલ)",
        subtitle = "નીતિ, ગૃહસ્થ જીવન, પ્રેમ અને દયાના સિદ્ધાંતો",
        chapterSummary = "ઈશ્વર વંદનાથી પ્રારબ્ધ સુધી (કુરળ 1 – 380)"
    ),
    KuralSection.TV_PORUTPAL.id to LocalizedSectionLabels(
        title = "અર્થ (પોરુત્પાલ)",
        subtitle = "જ્ઞાન, મિત્રતા, પુરુષાર્થ અને જાહેર જીવનની શ્રેષ્ઠતા",
        chapterSummary = "નેતૃત્વની મહાનતાથી નીચતા સુધી (કુરળ 381 – 1080)"
    ),
    KuralSection.TV_KAMATHUPPAL.id to LocalizedSectionLabels(
        title = "કામ / પ્રેમ (ઇન્બમ)",
        subtitle = "તિરુવલ્લુવરનો પ્રણય અને દાંપત્ય પ્રેમનો કાવ્યમાર્ગ",
        chapterSummary = "સૌંદર્ય દર્શનથી પ્રણય રિસામણા સુધી (કુરળ 1081 – 1330)"
    )
)

internal val BengaliSectionLabels: Map<String, LocalizedSectionLabels> = mapOf(
    KuralSection.ORIG_KAADHAL.id to LocalizedSectionLabels(
        title = "প্রেম",
        subtitle = "এক দৃষ্টি ও হাসিতে হৃদয়ে বোনা মধুর ভালোবাসা",
        chapterSummary = "প্রথম দৃষ্টি, বিশ্বাস এবং পারস্পরিক স্নেহ (১৩৩ কুরাল)"
    ),
    KuralSection.ORIG_KAADHAL_THOLVI.id to LocalizedSectionLabels(
        title = "প্রেমভঙ্গ",
        subtitle = "ভাঙা স্বপ্নের মাঝেও মন যে আত্মবল শেখে",
        chapterSummary = "অপূর্ণ প্রেম, মনের ব্যথা ও আবার উঠে দাঁড়ানোর সাহস (১৩৩ কুরাল)"
    ),
    KuralSection.ORIG_PIRIVU.id to LocalizedSectionLabels(
        title = "বিরহ",
        subtitle = "দূরত্ব বাড়লেও হৃদয়ে অমলিন নৈকট্য",
        chapterSummary = "বিচ্ছেদের বেদনা, নীরব প্রতীক্ষা ও দূরের প্রেম (১৩৩ কুরাল)"
    ),
    KuralSection.ORIG_YEKKAM.id to LocalizedSectionLabels(
        title = "আকুলতা / প্রতীক্ষা",
        subtitle = "আবার দেখার জন্য ব্যাকুল চোখের গভীর অপেক্ষা",
        chapterSummary = "পথ চেয়ে থাকা, নির্ঘুম রাত ও মিলনের আকুলতা (১৩৩ কুরাল)"
    ),
    KuralSection.ORIG_NINAIVUGAL.id to LocalizedSectionLabels(
        title = "স্মৃতি",
        subtitle = "সময়ও মুছতে পারে না এমন মধুর মনের ছাপ",
        chapterSummary = "পুরনো স্মৃতি, মিষ্টি মুহূর্ত ও অমলিন ভাবনা (১৩৩ কুরাল)"
    ),
    KuralSection.ORIG_UNARVUGAL.id to LocalizedSectionLabels(
        title = "অনুভূতি",
        subtitle = "কথা বলতে দ্বিধা করে এমন হৃদয়ের কোমল স্পন্দন",
        chapterSummary = "নীরব ভাষা, সূক্ষ্ম অনুভূতি ও অন্তরের কোমলতা (১৩৩ কুরাল)"
    ),
    KuralSection.ORIG_MANAVUNARVU.id to LocalizedSectionLabels(
        title = "মনোভাব",
        subtitle = "আনন্দ, ক্রোধ, অশ্রু ও মানসিক শান্তির গভীরতা",
        chapterSummary = "অন্তর্দ্বন্দ্ব, আবেগের ভারসাম্য ও মনের স্বচ্ছতা (১৩৩ কুরাল)"
    ),
    KuralSection.ORIG_PAASAM.id to LocalizedSectionLabels(
        title = "স্নেহ / মমতা",
        subtitle = "কোনো প্রত্যাশা ছাড়াই আঁকড়ে ধরা নিঃস্বার্থ ভালোবাসা",
        chapterSummary = "যত্ন, মমতা ও নিষ্কলঙ্ক স্নেহ (১৩৩ কুরাল)"
    ),
    KuralSection.ORIG_URAVUGAL.id to LocalizedSectionLabels(
        title = "সম্পর্ক",
        subtitle = "ক্ষমা ও বোঝাপড়ায় গড়ে ওঠা চিরন্তন বন্ধন",
        chapterSummary = "বোঝাপড়া, বিশ্বাস, পরিবার ও বন্ধুত্ব (১৩৩ কুরাল)"
    ),
    KuralSection.ORIG_VAAZHKKAI.id to LocalizedSectionLabels(
        title = "জীবন",
        subtitle = "বেদনা ও অভিজ্ঞতাকে আলোয় রূপান্তরের যাত্রা",
        chapterSummary = "আশা, অধ্যবসায়, কৃতজ্ঞতা ও জীবনদর্শন (১৩৩ কুরাল)"
    ),
    KuralSection.TV_ARATHUPPAL.id to LocalizedSectionLabels(
        title = "ধর্ম (আরত্তুপ্পাল)",
        subtitle = "নীতি, গার্হস্থ্য জীবন, প্রেম ও দয়ার আদর্শ",
        chapterSummary = "ঈশ্বর বন্দনা থেকে ভাগ্য পর্যন্ত (কুরাল ১ – ৩৮০)"
    ),
    KuralSection.TV_PORUTPAL.id to LocalizedSectionLabels(
        title = "অর্থ (পোরুৎপাল)",
        subtitle = "জ্ঞান, বন্ধুত্ব, অধ্যবসায় ও সামাজিক উৎকর্ষ",
        chapterSummary = "নেতৃত্বের মহিমা থেকে নীচতা পর্যন্ত (কুরাল ৩৮১ – ১০৮০)"
    ),
    KuralSection.TV_KAMATHUPPAL.id to LocalizedSectionLabels(
        title = "কাম / প্রেম (ইনবম)",
        subtitle = "তিরুভাল্লুভারের গোপন ও দাম্পত্য প্রেমের কাব্যপথ",
        chapterSummary = "সৌন্দর্য দর্শন থেকে মান-অভিমান পর্যন্ত (কুরাল ১০৮১ – ১৩৩০)"
    )
)
