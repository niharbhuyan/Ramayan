package com.example.localization

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.example.data.Kanda

/**
 * Metadata controlling crisp script rendering for Indic writing systems.
 * Indic scripts (Devanagari, Tamil, Telugu, Bengali, Gujarati, Kannada,
 * Malayalam, Gurmukhi, Odia) use complex ligatures and taller matras/viramas;
 * disabling letter-spacing and applying a generous line-height multiplier with
 * Android's system Noto Sans Indic fallback prevents clipping and broken conjuncts.
 */
data class ScriptTypographySpec(
    val languageCode: String,
    val nativeLabel: String,
    val englishLabel: String,
    val scriptFamily: String,
    val lineHeightMultiplier: Float,
    val useNativeIndicFallback: Boolean,
    val layoutDirection: LayoutDirection = LayoutDirection.Ltr
)

/**
 * Localized UI labels and epic headings for core Ramayan workflows.
 */
data class LocalizedUiStrings(
    val readEpisode: String,
    val watchTheater: String,
    val listenAudio: String,
    val stopAudio: String,
    val episodeOverview: String,
    val episodeWord: String,
    val openingShloka: String,
    val dharmaReflection: String,
    val keyCharacters: String,
    val writeFullEpisode: String,
    val rewrite: String,
    val markDone: String,
    val completed: String,
    val allKandas: String,
    val continuePrefix: String,
    val audioTrack: String,
    val subtitles: String,
    val tracksAndStreams: String,
    val epicProgress: String,
    val chooseLanguage: String,
    val videoStream: String,
    val voiceoverNarration: String,
    val offlineSaved: String,
    val translateAction: String,
    val autoTranslate: String
)

/**
 * Localization module providing script-aware typography, authentic UI strings,
 * and Kanda titles/subtitles across Hindi, Sanskrit, Tamil, Telugu, Bengali,
 * Marathi, Gujarati, Kannada, Malayalam, Punjabi, Odia, and English.
 */
object RamayanLocalizationModule {

    val coreIndicCodes: List<String> = listOf(
        "hi", "sa", "ta", "te", "bn", "mr", "gu", "kn", "ml", "pa", "or"
    )

    val quickSwitchCodes: List<String> = listOf(
        "hi", "sa", "ta", "te", "bn", "mr", "gu", "kn", "ml", "pa", "or", "en"
    )

    private val scriptSpecs: Map<String, ScriptTypographySpec> = mapOf(
        "en" to ScriptTypographySpec("en", "English", "English", "Latin", 1.45f, false),
        "hi" to ScriptTypographySpec("hi", "हिन्दी", "Hindi", "Devanagari", 1.62f, true),
        "mr" to ScriptTypographySpec("mr", "मराठी", "Marathi", "Devanagari", 1.62f, true),
        "sa" to ScriptTypographySpec("sa", "संस्कृतम्", "Sanskrit", "Devanagari", 1.65f, true),
        "ta" to ScriptTypographySpec("ta", "தமிழ்", "Tamil", "Tamil", 1.66f, true),
        "te" to ScriptTypographySpec("te", "తెలుగు", "Telugu", "Telugu", 1.70f, true),
        "bn" to ScriptTypographySpec("bn", "বাংলা", "Bengali", "Bengali", 1.64f, true),
        "gu" to ScriptTypographySpec("gu", "ગુજરાતી", "Gujarati", "Gujarati", 1.62f, true),
        "kn" to ScriptTypographySpec("kn", "ಕನ್ನಡ", "Kannada", "Kannada", 1.70f, true),
        "ml" to ScriptTypographySpec("ml", "മലയാളം", "Malayalam", "Malayalam", 1.72f, true),
        "pa" to ScriptTypographySpec("pa", "ਪੰਜਾਬੀ", "Punjabi", "Gurmukhi", 1.62f, true),
        "or" to ScriptTypographySpec("or", "ଓଡ଼ିଆ", "Odia", "Odia", 1.70f, true),
        "as" to ScriptTypographySpec("as", "অসমীয়া", "Assamese", "Bengali-Assamese", 1.64f, true),
        "ur" to ScriptTypographySpec("ur", "اردو", "Urdu", "Perso-Arabic", 1.68f, true, LayoutDirection.Rtl),
        "ks" to ScriptTypographySpec("ks", "कॉशुर", "Kashmiri", "Devanagari/Arabic", 1.65f, true),
        "sd" to ScriptTypographySpec("sd", "सिन्धी", "Sindhi", "Devanagari/Arabic", 1.65f, true),
        "ne" to ScriptTypographySpec("ne", "नेपाली", "Nepali", "Devanagari", 1.62f, true),
        "mai" to ScriptTypographySpec("mai", "मैथिली", "Maithili", "Devanagari", 1.62f, true),
        "doi" to ScriptTypographySpec("doi", "डोगरी", "Dogri", "Devanagari", 1.62f, true),
        "kok" to ScriptTypographySpec("kok", "कोंकणी", "Konkani", "Devanagari", 1.62f, true),
        "brx" to ScriptTypographySpec("brx", "बड़ो", "Bodo", "Devanagari", 1.62f, true),
        "mni" to ScriptTypographySpec("mni", "মৈতৈলোন্", "Manipuri", "Bengali/Meitei", 1.64f, true),
        "sat" to ScriptTypographySpec("sat", "ᱥᱟᱱᱛᱟᱲᱤ", "Santali", "Ol Chiki", 1.62f, true)
    )

    fun scriptSpec(languageCode: String): ScriptTypographySpec =
        scriptSpecs[languageCode] ?: ScriptTypographySpec(
            languageCode = languageCode,
            nativeLabel = languageCode.uppercase(),
            englishLabel = languageCode,
            scriptFamily = "Unicode",
            lineHeightMultiplier = 1.62f,
            useNativeIndicFallback = languageCode != "en"
        )

    /**
     * Adjusts a Material 3 [TextStyle] so Indic scripts render cleanly with intact
     * ligatures/conjuncts and ample vertical clearance for vowel signs (matras).
     */
    fun adaptTextStyle(base: TextStyle, languageCode: String): TextStyle {
        val spec = scriptSpec(languageCode)
        if (!spec.useNativeIndicFallback) return base
        val sizeSp = if (base.fontSize.isSp) base.fontSize.value else 16f
        return base.copy(
            fontFamily = FontFamily.SansSerif,
            letterSpacing = 0.sp,
            lineHeight = (sizeSp * spec.lineHeightMultiplier).sp
        )
    }

    fun isCoreIndicLanguage(languageCode: String): Boolean = languageCode in coreIndicCodes

    fun strings(languageCode: String): LocalizedUiStrings =
        uiStringsByLang[languageCode] ?: defaultEnglishStrings

    fun localizedKandaTitle(kanda: Kanda, languageCode: String): String =
        kandaTitles[languageCode]?.get(kanda) ?: kanda.englishTitle

    fun localizedKandaSubtitle(kanda: Kanda, languageCode: String): String =
        kandaSubtitles[languageCode]?.get(kanda) ?: kanda.subtitle

    fun formatEpisodeHeading(episodeNumber: Int, languageCode: String): String {
        val word = strings(languageCode).episodeWord
        return "$word $episodeNumber"
    }

    private val defaultEnglishStrings = LocalizedUiStrings(
        readEpisode = "Read Episode",
        watchTheater = "Watch",
        listenAudio = "Listen",
        stopAudio = "Stop Audio",
        episodeOverview = "Episode Overview",
        episodeWord = "Episode",
        openingShloka = "Opening Shloka",
        dharmaReflection = "Dharma Reflection",
        keyCharacters = "Key Characters",
        writeFullEpisode = "Write Full Episode",
        rewrite = "Rewrite",
        markDone = "Mark Done",
        completed = "Completed",
        allKandas = "All Kandas",
        continuePrefix = "Continue",
        audioTrack = "Audio Track",
        subtitles = "Subtitles",
        tracksAndStreams = "Tracks & Streams",
        epicProgress = "Epic Journey Progress",
        chooseLanguage = "Choose Language",
        videoStream = "Video Stream",
        voiceoverNarration = "Voiceover Narration",
        offlineSaved = "Saved offline",
        translateAction = "Translate",
        autoTranslate = "Auto-Translate"
    )

    private val uiStringsByLang: Map<String, LocalizedUiStrings> = mapOf(
        "en" to defaultEnglishStrings,
        "hi" to LocalizedUiStrings(
            readEpisode = "अध्याय पढ़ें",
            watchTheater = "देखें",
            listenAudio = "सुनें",
            stopAudio = "ऑडियो रोकें",
            episodeOverview = "प्रसंग परिचय",
            episodeWord = "अध्याय",
            openingShloka = "मंगल श्लोक",
            dharmaReflection = "धर्म चिंतन",
            keyCharacters = "प्रमुख पात्र",
            writeFullEpisode = "पूर्ण प्रसंग लिखें",
            rewrite = "पुनः लिखें",
            markDone = "पूर्ण चिह्नित करें",
            completed = "पूर्ण",
            allKandas = "सभी काण्ड",
            continuePrefix = "आगे पढ़ें",
            audioTrack = "ऑडियो ट्रैक",
            subtitles = "उपशीर्षक",
            tracksAndStreams = "ट्रैक व स्ट्रीम",
            epicProgress = "महाकाव्य यात्रा प्रगति",
            chooseLanguage = "भाषा चुनें",
            videoStream = "वीडियो स्ट्रीम",
            voiceoverNarration = "स्वर वर्णन",
            offlineSaved = "ऑफ़लाइन सहेजा गया",
            translateAction = "अनुवाद करें",
            autoTranslate = "स्वतः अनुवाद"
        ),
        "sa" to LocalizedUiStrings(
            readEpisode = "अध्यायं पठतु",
            watchTheater = "पश्यतु",
            listenAudio = "शृणोतु",
            stopAudio = "विरामः",
            episodeOverview = "प्रसंग परिचयः",
            episodeWord = "सर्गः",
            openingShloka = "मंगल श्लोकः",
            dharmaReflection = "धर्म चिन्तनम्",
            keyCharacters = "प्रमुख पात्राणि",
            writeFullEpisode = "संपूर्ण प्रसंगं लिखतु",
            rewrite = "पुनः लिखतु",
            markDone = "पूर्णं कुरु",
            completed = "पूर्णम्",
            allKandas = "सर्वकाण्डानि",
            continuePrefix = "अनुवर्तयतु",
            audioTrack = "ध्वनिमार्गः",
            subtitles = "उपशीर्षकाणि",
            tracksAndStreams = "ध्वनि-दृश्य मार्गाः",
            epicProgress = "महाकाव्य यात्रा प्रगतिः",
            chooseLanguage = "भाषां चिनुत",
            videoStream = "दृश्यप्रवाहः",
            voiceoverNarration = "स्वरकथनम्",
            offlineSaved = "स्थानीय संरक्षितम्",
            translateAction = "अनुवादं कुरु",
            autoTranslate = "स्वतः अनुवादः"
        ),
        "ta" to LocalizedUiStrings(
            readEpisode = "அத்தியாயம் படி",
            watchTheater = "பார்",
            listenAudio = "கேள்",
            stopAudio = "நிறுத்து",
            episodeOverview = "அத்தியாய அறிமுகம்",
            episodeWord = "பாகம்",
            openingShloka = "தொடக்க ஸ்லோகம்",
            dharmaReflection = "தர்ம சிந்தனை",
            keyCharacters = "முக்கிய பாத்திரங்கள்",
            writeFullEpisode = "முழு அத்தியாயம் எழுது",
            rewrite = "மீண்டும் எழுது",
            markDone = "முடிந்ததாக குறி",
            completed = "முடிந்தது",
            allKandas = "அனைத்து காண்டங்கள்",
            continuePrefix = "தொடர்",
            audioTrack = "ஒலித்தடம்",
            subtitles = "வசனவரிகள்",
            tracksAndStreams = "தடங்கள் & ஸ்ட்ரீம்",
            epicProgress = "காவியப் பயண முன்னேற்றம்",
            chooseLanguage = "மொழி தேர்வு",
            videoStream = "காணொலி ஸ்ட்ரீம்",
            voiceoverNarration = "குரல் விவரிப்பு",
            offlineSaved = "ஆஃப்லைனில் சேமிப்பு",
            translateAction = "மொழிபெயர்",
            autoTranslate = "தானியங்கி மொழிபெயர்ப்பு"
        ),
        "te" to LocalizedUiStrings(
            readEpisode = "అధ్యాయం చదవండి",
            watchTheater = "చూడండి",
            listenAudio = "వినండి",
            stopAudio = "ఆపండి",
            episodeOverview = "అధ్యాయ పరిచయం",
            episodeWord = "ఘట్టం",
            openingShloka = "ప్రారంభ శ్లోకం",
            dharmaReflection = "ధర్మ చింతన",
            keyCharacters = "ముఖ్య పాత్రలు",
            writeFullEpisode = "పూర్తి అధ్యాయం రాయండి",
            rewrite = "మళ్ళీ రాయండి",
            markDone = "పూర్తిగా గుర్తించు",
            completed = "పూర్తయింది",
            allKandas = "అన్ని కాండలు",
            continuePrefix = "కొనసాగించు",
            audioTrack = "ఆడియో ట్రాక్",
            subtitles = "ఉపశీర్షికలు",
            tracksAndStreams = "ట్రాక్స్ & స్ట్రీమ్",
            epicProgress = "మహాకావ్య ప్రయాణ పురోగతి",
            chooseLanguage = "భాష ఎంచుకోండి",
            videoStream = "వీడియో స్ట్రీమ్",
            voiceoverNarration = "స్వర వ్యాఖ్యానం",
            offlineSaved = "ఆఫ్‌లైన్‌లో సేవ్",
            translateAction = "అనువదించు",
            autoTranslate = "స్వయంచాలక అనువాదం"
        ),
        "bn" to LocalizedUiStrings(
            readEpisode = "পর্ব পড়ুন",
            watchTheater = "দেখুন",
            listenAudio = "শুনুন",
            stopAudio = "অডিও থামান",
            episodeOverview = "পর্বের সংক্ষিপ্তসার",
            episodeWord = "পর্ব",
            openingShloka = "মঙ্গল শ্লোক",
            dharmaReflection = "ধর্ম চিন্তা",
            keyCharacters = "মূল চরিত্রসমূহ",
            writeFullEpisode = "সম্পূর্ণ পর্ব লিখুন",
            rewrite = "পুনরায় লিখুন",
            markDone = "সমাপ্ত চিহ্নিত করুন",
            completed = "সমাপ্ত",
            allKandas = "সকল কাণ্ড",
            continuePrefix = "পড়া চালিয়ে যান",
            audioTrack = "অডিও ট্র্যাক",
            subtitles = "সাবটাইটেল",
            tracksAndStreams = "ট্র্যাক ও স্ট্রিম",
            epicProgress = "মহাকাব্য যাত্রার অগ্রগতি",
            chooseLanguage = "ভাষা নির্বাচন",
            videoStream = "ভিডিও স্ট্রিম",
            voiceoverNarration = "কণ্ঠ বর্ণনা",
            offlineSaved = "অফলাইনে সংরক্ষিত",
            translateAction = "অনুবাদ করুন",
            autoTranslate = "স্বয়ংক্রিয় অনুবাদ"
        ),
        "gu" to LocalizedUiStrings(
            readEpisode = "અધ્યાય વાંચો",
            watchTheater = "જુઓ",
            listenAudio = "સાંભળો",
            stopAudio = "ઓડિયો બંધ કરો",
            episodeOverview = "પ્રસંગ પરિચય",
            episodeWord = "અધ્યાય",
            openingShloka = "મંગલ શ્લોક",
            dharmaReflection = "ધર્મ ચિંતન",
            keyCharacters = "મુખ્ય પાત્રો",
            writeFullEpisode = "સંપૂર્ણ પ્રસંગ લખો",
            rewrite = "ફરીથી લખો",
            markDone = "પૂર્ણ ચિહ્નિત કરો",
            completed = "પૂર્ણ",
            allKandas = "બધા કાંડ",
            continuePrefix = "આગળ વાંચો",
            audioTrack = "ઓડિયો ટ્રેક",
            subtitles = "સબટાઈટલ",
            tracksAndStreams = "ટ્રેક અને સ્ટ્રીમ",
            epicProgress = "મહાકાવ્ય યાત્રા પ્રગતિ",
            chooseLanguage = "ભાષા પસંદ કરો",
            videoStream = "વિડિયો સ્ટ્રીમ",
            voiceoverNarration = "અવાજ વર્ણન",
            offlineSaved = "ઓફલાઈન સાચવેલ",
            translateAction = "અનુવાદ કરો",
            autoTranslate = "ઓટો-અનુવાદ"
        ),
        "mr" to LocalizedUiStrings(
            readEpisode = "अध्याय वाचा",
            watchTheater = "पहा",
            listenAudio = "ऐका",
            stopAudio = "ऑडिओ थांबवा",
            episodeOverview = "प्रसंग परिचय",
            episodeWord = "अध्याय",
            openingShloka = "मंगल श्लोक",
            dharmaReflection = "धर्म चिंतन",
            keyCharacters = "प्रमुख पात्रे",
            writeFullEpisode = "पूर्ण प्रसंग लिहा",
            rewrite = "पुन्हा लिहा",
            markDone = "पूर्ण म्हणून चिन्हांकित करा",
            completed = "पूर्ण",
            allKandas = "सर्व काण्ड",
            continuePrefix = "पुढे वाचा",
            audioTrack = "ऑडिओ ट्रॅक",
            subtitles = "उपशीर्षके",
            tracksAndStreams = "ट्रॅक आणि स्ट्रीम",
            epicProgress = "महाकाव्य प्रवास प्रगती",
            chooseLanguage = "भाषा निवडा",
            videoStream = "व्हिडिओ स्ट्रीम",
            voiceoverNarration = "स्वर निवेदन",
            offlineSaved = "ऑफलाइन जतन केले",
            translateAction = "भाषांतर करा",
            autoTranslate = "स्वयं भाषांतर"
        ),
        "kn" to LocalizedUiStrings(
            readEpisode = "ಅಧ್ಯಾಯ ಓದಿ",
            watchTheater = "ನೋಡಿ",
            listenAudio = "ಕೇಳಿ",
            stopAudio = "ನಿಲ್ಲಿಸಿ",
            episodeOverview = "ಅಧ್ಯಾಯ ಪರಿಚಯ",
            episodeWord = "ಭಾಗ",
            openingShloka = "ಮಂಗಳ ಶ್ಲೋಕ",
            dharmaReflection = "ಧರ್ಮ ಚಿಂತನೆ",
            keyCharacters = "ಪ್ರಮುಖ ಪಾತ್ರಗಳು",
            writeFullEpisode = "ಪೂರ್ಣ ಅಧ್ಯಾಯ ಬರೆಯಿರಿ",
            rewrite = "ಮತ್ತೆ ಬರೆಯಿರಿ",
            markDone = "ಪೂರ್ಣವೆಂದು ಗುರುತಿಸಿ",
            completed = "ಪೂರ್ಣ",
            allKandas = "ಎಲ್ಲಾ ಕಾಂಡಗಳು",
            continuePrefix = "ಮುಂದುವರಿಸಿ",
            audioTrack = "ಆಡಿಯೋ ಟ್ರ್ಯಾಕ್",
            subtitles = "ಉಪಶೀರ್ಷಿಕೆಗಳು",
            tracksAndStreams = "ಟ್ರ್ಯಾಕ್ & ಸ್ಟ್ರೀಮ್",
            epicProgress = "ಮಹಾಕಾವ್ಯ ಪ್ರಯಾಣ ಪ್ರಗತಿ",
            chooseLanguage = "ಭಾಷೆ ಆಯ್ಕೆಮಾಡಿ",
            videoStream = "ವೀಡಿಯೊ ಸ್ಟ್ರೀಮ್",
            voiceoverNarration = "ಧ್ವನಿ ನಿರೂಪಣೆ",
            offlineSaved = "ಆಫ್‌ಲೈನ್ ಉಳಿಸಲಾಗಿದೆ",
            translateAction = "ಅನುವಾದಿಸಿ",
            autoTranslate = "ಸ್ವಯಂ ಅನುವಾದ"
        ),
        "ml" to LocalizedUiStrings(
            readEpisode = "അധ്യായം വായിക്കുക",
            watchTheater = "കാണുക",
            listenAudio = "കേൾക്കുക",
            stopAudio = "നിർത്തുക",
            episodeOverview = "അധ്യായ സംഗ്രഹം",
            episodeWord = "ഭാഗം",
            openingShloka = "മംഗള ശ്ലോകം",
            dharmaReflection = "ധർമ്മ ചിന്തനം",
            keyCharacters = "പ്രധാന കഥാപാത്രങ്ങൾ",
            writeFullEpisode = "പൂർണ്ണ അധ്യായം എഴുതുക",
            rewrite = "വീണ്ടും എഴുതുക",
            markDone = "പൂർത്തിയായി അടയാളപ്പെടുത്തുക",
            completed = "പൂർത്തിയായി",
            allKandas = "എല്ലാ കാണ്ഡങ്ങളും",
            continuePrefix = "തുടരുക",
            audioTrack = "ഓഡിയോ ട്രാക്ക്",
            subtitles = "ഉപശീർഷകങ്ങൾ",
            tracksAndStreams = "ട്രാക്ക് & സ്ട്രീം",
            epicProgress = "ഇതിഹാസ യാത്രാ പുരോഗതി",
            chooseLanguage = "ഭാഷ തിരഞ്ഞെടുക്കുക",
            videoStream = "വീഡിയോ സ്ട്രീം",
            voiceoverNarration = "ശബ്ദ ആഖ്യാനം",
            offlineSaved = "ഓഫ്‌ലൈൻ സംരക്ഷിച്ചു",
            translateAction = "വിവർത്തനം ചെയ്യുക",
            autoTranslate = "ഓട്ടോ വിവർത്തനം"
        ),
        "pa" to LocalizedUiStrings(
            readEpisode = "ਅਧਿਆਇ ਪੜ੍ਹੋ",
            watchTheater = "ਵੇਖੋ",
            listenAudio = "ਸੁਣੋ",
            stopAudio = "ਆਡੀਓ ਰੋਕੋ",
            episodeOverview = "ਪ੍ਰਸੰਗ ਜਾਣ-ਪਛਾਣ",
            episodeWord = "ਅਧਿਆਇ",
            openingShloka = "ਮੰਗਲ ਸ਼ਲੋਕ",
            dharmaReflection = "ਧਰਮ ਚਿੰਤਨ",
            keyCharacters = "ਮੁੱਖ ਪਾਤਰ",
            writeFullEpisode = "ਪੂਰਾ ਪ੍ਰਸੰਗ ਲਿਖੋ",
            rewrite = "ਦੁਬਾਰਾ ਲਿਖੋ",
            markDone = "ਪੂਰਾ ਨਿਸ਼ਾਨਬੱਧ ਕਰੋ",
            completed = "ਪੂਰਾ ਹੋਇਆ",
            allKandas = "ਸਾਰੇ ਕਾਂਡ",
            continuePrefix = "ਜਾਰੀ ਰੱਖੋ",
            audioTrack = "ਆਡੀਓ ਟ੍ਰੈਕ",
            subtitles = "ਉਪ-ਸਿਰਲੇਖ",
            tracksAndStreams = "ਟ੍ਰੈਕ ਅਤੇ ਸਟ੍ਰੀਮ",
            epicProgress = "ਮਹਾਂਕਾਵਿ ਯਾਤਰਾ ਪ੍ਰਗਤੀ",
            chooseLanguage = "ਭਾਸ਼ਾ ਚੁਣੋ",
            videoStream = "ਵੀਡੀਓ ਸਟ੍ਰੀਮ",
            voiceoverNarration = "ਆਵਾਜ਼ ਵਰਣਨ",
            offlineSaved = "ਆਫ਼ਲਾਈਨ ਸੁਰੱਖਿਅਤ",
            translateAction = "ਅਨੁਵਾਦ ਕਰੋ",
            autoTranslate = "ਆਟੋ-ਅਨੁਵਾਦ"
        ),
        "or" to LocalizedUiStrings(
            readEpisode = "ଅଧ୍ୟାୟ ପଢ଼ନ୍ତୁ",
            watchTheater = "ଦେଖନ୍ତୁ",
            listenAudio = "ଶୁଣନ୍ତୁ",
            stopAudio = "ଅଡିଓ ବନ୍ଦ କରନ୍ତୁ",
            episodeOverview = "ପ୍ରସଙ୍ଗ ପରିଚୟ",
            episodeWord = "ଅଧ୍ୟାୟ",
            openingShloka = "ମଙ୍ଗଳ ଶ୍ଳୋକ",
            dharmaReflection = "ଧର୍ମ ଚିନ୍ତନ",
            keyCharacters = "ମୁଖ୍ୟ ଚରିତ୍ର",
            writeFullEpisode = "ସମ୍ପୂର୍ଣ୍ଣ ପ୍ରସଙ୍ଗ ଲେଖନ୍ତୁ",
            rewrite = "ପୁନଃ ଲେଖନ୍ତୁ",
            markDone = "ସମ୍ପୂର୍ଣ୍ଣ ଚିହ୍ନିତ କରନ୍ତୁ",
            completed = "ସମ୍ପୂର୍ଣ୍ଣ",
            allKandas = "ସମସ୍ତ କାଣ୍ଡ",
            continuePrefix = "ଆଗକୁ ପଢ଼ନ୍ତୁ",
            audioTrack = "ଅଡିଓ ଟ୍ରାକ୍",
            subtitles = "ଉପଶୀର୍ଷକ",
            tracksAndStreams = "ଟ୍ରାକ୍ ଓ ଷ୍ଟ୍ରିମ୍",
            epicProgress = "ମହାକାବ୍ୟ ଯାତ୍ରା ଅଗ୍ରଗତି",
            chooseLanguage = "ଭାଷା ଚୟନ କରନ୍ତୁ",
            videoStream = "ଭିଡିଓ ଷ୍ଟ୍ରିମ୍",
            voiceoverNarration = "ସ୍ୱର ବର୍ଣ୍ଣନା",
            offlineSaved = "ଅଫଲାଇନରେ ସଞ୍ଚିତ",
            translateAction = "ଅନୁବାଦ କରନ୍ତୁ",
            autoTranslate = "ସ୍ୱୟଂ ଅନୁବାଦ"
        )
    )

    private val kandaTitles: Map<String, Map<Kanda, String>> = mapOf(
        "hi" to mapOf(
            Kanda.BALA to "बालकाण्ड", Kanda.AYODHYA to "अयोध्याकाण्ड", Kanda.ARANYA to "अरण्यकाण्ड",
            Kanda.KISHKINDHA to "किष्किन्धाकाण्ड", Kanda.SUNDARA to "सुन्दरकाण्ड", Kanda.YUDDHA to "युद्धकाण्ड", Kanda.UTTARA to "उत्तरकाण्ड"
        ),
        "sa" to mapOf(
            Kanda.BALA to "बालकाण्डम्", Kanda.AYODHYA to "अयोध्याकाण्डम्", Kanda.ARANYA to "अरण्यकाण्डम्",
            Kanda.KISHKINDHA to "किष्किन्धाकाण्डम्", Kanda.SUNDARA to "सुन्दरकाण्डम्", Kanda.YUDDHA to "युद्धकाण्डम्", Kanda.UTTARA to "उत्तरकाण्डम्"
        ),
        "mr" to mapOf(
            Kanda.BALA to "बालकाण्ड", Kanda.AYODHYA to "अयोध्याकाण्ड", Kanda.ARANYA to "अरण्यकाण्ड",
            Kanda.KISHKINDHA to "किष्किन्धाकाण्ड", Kanda.SUNDARA to "सुन्दरकाण्ड", Kanda.YUDDHA to "युद्धकाण्ड", Kanda.UTTARA to "उत्तरकाण्ड"
        ),
        "ta" to mapOf(
            Kanda.BALA to "பால காண்டம்", Kanda.AYODHYA to "அயோத்தியா காண்டம்", Kanda.ARANYA to "ஆரண்ய காண்டம்",
            Kanda.KISHKINDHA to "கிஷ்கிந்தா காண்டம்", Kanda.SUNDARA to "சுந்தர காண்டம்", Kanda.YUDDHA to "யுத்த காண்டம்", Kanda.UTTARA to "உத்தர காண்டம்"
        ),
        "te" to mapOf(
            Kanda.BALA to "బాలకాండ", Kanda.AYODHYA to "అయోధ్యకాండ", Kanda.ARANYA to "అరణ్యకాండ",
            Kanda.KISHKINDHA to "కిష్కింధాకాండ", Kanda.SUNDARA to "సుందరకాండ", Kanda.YUDDHA to "యుద్ధకాండ", Kanda.UTTARA to "ఉత్తరకాండ"
        ),
        "bn" to mapOf(
            Kanda.BALA to "বালকাণ্ড", Kanda.AYODHYA to "অযোধ্যাকাণ্ড", Kanda.ARANYA to "অরণ্যকাণ্ড",
            Kanda.KISHKINDHA to "কিষ্কিন্ধ্যাকাণ্ড", Kanda.SUNDARA to "সুন্দরকাণ্ড", Kanda.YUDDHA to "যুদ্ধকাণ্ড", Kanda.UTTARA to "উত্তরকাণ্ড"
        ),
        "gu" to mapOf(
            Kanda.BALA to "બાલકાંડ", Kanda.AYODHYA to "અયોધ્યાકાંડ", Kanda.ARANYA to "અરણ્યકાંડ",
            Kanda.KISHKINDHA to "કિષ્કિંધાકાંડ", Kanda.SUNDARA to "સુંદરકાંડ", Kanda.YUDDHA to "યુદ્ધકાંડ", Kanda.UTTARA to "ઉત્તરકાંડ"
        ),
        "kn" to mapOf(
            Kanda.BALA to "ಬಾಲಕಾಂಡ", Kanda.AYODHYA to "ಅಯೋಧ್ಯಾಕಾಂಡ", Kanda.ARANYA to "ಅರಣ್ಯಕಾಂಡ",
            Kanda.KISHKINDHA to "ಕಿಷ್ಕಿಂಧಾಕಾಂಡ", Kanda.SUNDARA to "ಸುಂದರಕಾಂಡ", Kanda.YUDDHA to "ಯುದ್ಧಕಾಂಡ", Kanda.UTTARA to "ಉತ್ತರಕಾಂಡ"
        ),
        "ml" to mapOf(
            Kanda.BALA to "ബാലകാണ്ഡം", Kanda.AYODHYA to "അയോദ്ധ്യാകാണ്ഡം", Kanda.ARANYA to "ആരണ്യകാണ്ഡം",
            Kanda.KISHKINDHA to "കിഷ്കിന്ധാകാണ്ഡം", Kanda.SUNDARA to "സുന്ദരകാണ്ഡം", Kanda.YUDDHA to "യുദ്ധകാണ്ഡം", Kanda.UTTARA to "ഉത്തരകാണ്ഡം"
        ),
        "pa" to mapOf(
            Kanda.BALA to "ਬਾਲਕਾਂਡ", Kanda.AYODHYA to "ਅਯੋਧਿਆਕਾਂਡ", Kanda.ARANYA to "ਅਰਣਯਕਾਂਡ",
            Kanda.KISHKINDHA to "ਕਿਸ਼ਕਿੰਧਾਕਾਂਡ", Kanda.SUNDARA to "ਸੁੰਦਰਕਾਂਡ", Kanda.YUDDHA to "ਯੁੱਧਕਾਂਡ", Kanda.UTTARA to "ਉੱਤਰਕਾਂਡ"
        ),
        "or" to mapOf(
            Kanda.BALA to "ବାଳକାଣ୍ଡ", Kanda.AYODHYA to "ଅଯୋଧ୍ୟାକାଣ୍ଡ", Kanda.ARANYA to "ଅରଣ୍ୟକାଣ୍ଡ",
            Kanda.KISHKINDHA to "କିଷ୍କିନ୍ଧ୍ୟାକାଣ୍ଡ", Kanda.SUNDARA to "ସୁନ୍ଦରକାଣ୍ଡ", Kanda.YUDDHA to "ଯୁଦ୍ଧକାଣ୍ଡ", Kanda.UTTARA to "ଉତ୍ତରକାଣ୍ଡ"
        )
    )

    private val kandaSubtitles: Map<String, Map<Kanda, String>> = mapOf(
        "hi" to mapOf(
            Kanda.BALA to "श्री राम के बाल्यकाल व पावन आरंभ की गाथा",
            Kanda.AYODHYA to "धर्म, वचन पालन व चौदह वर्ष वनवास",
            Kanda.ARANYA to "दण्डकारण्य व पंचवटी के दिव्य प्रसंग",
            Kanda.KISHKINDHA to "हनुमान मिलन व मित्रता का पावन बंधन",
            Kanda.SUNDARA to "वीर हनुमान के साहस व भक्ति का अध्याय",
            Kanda.YUDDHA to "अधर्म पर सत्य व धर्म की महाविजय",
            Kanda.UTTARA to "रामराज्य, आदर्श एवं शाश्वत विरासत"
        ),
        "sa" to mapOf(
            Kanda.BALA to "श्रीरामस्य बालचरितं पावनारम्भश्च",
            Kanda.AYODHYA to "धर्मः सत्यप्रतिज्ञा चतुर्दशवर्षवनवासश्च",
            Kanda.ARANYA to "दण्डकारण्यं पञ्चवटीप्रसङ्गाश्च",
            Kanda.KISHKINDHA to "हनुमत्समागमः सख्यबन्धनं च",
            Kanda.SUNDARA to "श्रीमत्हनुमतः शौर्यं भक्तिश्च",
            Kanda.YUDDHA to "अधर्मस्योपरि सत्यधर्मयोर्महाविजयः",
            Kanda.UTTARA to "रामराज्यं शाश्वतादर्शश्च"
        ),
        "ta" to mapOf(
            Kanda.BALA to "இளமைப் பருவமும் புனிதத் தொடக்கமும்",
            Kanda.AYODHYA to "தர்மமும் பதினான்கு ஆண்டு வனவாசமும்",
            Kanda.ARANYA to "தண்டகாரண்யமும் பஞ்சவடியும்",
            Kanda.KISHKINDHA to "அனுமன் சந்திப்பும் புனித நட்பும்",
            Kanda.SUNDARA to "அனுமனின் வீரமும் பக்தியும்",
            Kanda.YUDDHA to "அதர்மத்தின் மீது தர்மத்தின் வெற்றி",
            Kanda.UTTARA to "இராமராஜ்யமும் நித்திய மரபும்"
        ),
        "te" to mapOf(
            Kanda.BALA to "శ్రీరాముని బాల్యం మరియు పవిత్ర ఆరంభం",
            Kanda.AYODHYA to "ధర్మం మరియు పద్నాలుగు ఏళ్ల వనవాసం",
            Kanda.ARANYA to "దండకారణ్యం మరియు పంచవటి ఘట్టాలు",
            Kanda.KISHKINDHA to "హనుమంతుని కలయిక మరియు మైత్రి",
            Kanda.SUNDARA to "హనుమంతుని ధైర్యం, భక్తి మరియు సౌందర్యం",
            Kanda.YUDDHA to "మహా యుద్ధం మరియు ధర్మ విజయం",
            Kanda.UTTARA to "రామరాజ్యం మరియు శాశ్వత వారసత్వం"
        ),
        "bn" to mapOf(
            Kanda.BALA to "বাল্যকাল ও পবিত্র সূচনার গাথা",
            Kanda.AYODHYA to "ধর্ম, সত্যপালন ও চোদ্দ বছরের বনবাস",
            Kanda.ARANYA to "দণ্ডকারণ্য ও পঞ্চবটীর কাহিনী",
            Kanda.KISHKINDHA to "হনুমান মিলন ও পবিত্র মৈত্রী",
            Kanda.SUNDARA to "হনুমানের সাহস ও ভক্তির অধ্যায়",
            Kanda.YUDDHA to "মহাযুদ্ধ ও ধর্মের চিরন্তন বিজয়",
            Kanda.UTTARA to "রামরাজ্য ও অমর উত্তরাধিকার"
        ),
        "gu" to mapOf(
            Kanda.BALA to "બાળપણ અને પવિત્ર આરંભની ગાથા",
            Kanda.AYODHYA to "ધર્મ અને ચૌદ વર્ષનો વનવાસ",
            Kanda.ARANYA to "દંડકારણ્ય અને પંચવટીના પ્રસંગો",
            Kanda.KISHKINDHA to "હનુમાન મિલન અને પવિત્ર મૈત્રી",
            Kanda.SUNDARA to "હનુમાનના સાહસ અને ભક્તિનો અધ્યાય",
            Kanda.YUDDHA to "મહાયુદ્ધ અને ધર્મનો મહાવિજય",
            Kanda.UTTARA to "રામરાજ્ય અને શાશ્વત વારસો"
        ),
        "mr" to mapOf(
            Kanda.BALA to "बालपण आणि पवित्र आरंभाची कथा",
            Kanda.AYODHYA to "धर्म, सत्यवचन आणि चौदा वर्षांचा वनवास",
            Kanda.ARANYA to "दंडकारण्य आणि पंचवटीचे प्रसंग",
            Kanda.KISHKINDHA to "हनुमान भेट आणि पवित्र मैत्री",
            Kanda.SUNDARA to "हनुमानाचे धैर्य आणि भक्तीचे पर्व",
            Kanda.YUDDHA to "महायुद्ध आणि धर्माचा महाविजय",
            Kanda.UTTARA to "रामराज्य आणि शाश्वत वारसा"
        ),
        "kn" to mapOf(
            Kanda.BALA to "ಬಾಲ್ಯ ಮತ್ತು ಪವಿತ್ರ ಆರಂಭದ ಕಥೆ",
            Kanda.AYODHYA to "ಧರ್ಮ ಮತ್ತು ಹದಿನಾಲ್ಕು ವರ್ಷಗಳ ವನವಾಸ",
            Kanda.ARANYA to "ದಂಡಕಾರಣ್ಯ ಮತ್ತು ಪಂಚವಟಿ ಪ್ರಸಂಗಗಳು",
            Kanda.KISHKINDHA to "ಹನುಮಂತನ ಭೇಟಿ ಮತ್ತು ಪವಿತ್ರ ಮೈತ್ರಿ",
            Kanda.SUNDARA to "ಹನುಮಂತನ ಧೈರ್ಯ ಮತ್ತು ಭಕ್ತಿ",
            Kanda.YUDDHA to "ಮಹಾಯುದ್ಧ ಮತ್ತು ಧರ್ಮದ ವಿಜಯ",
            Kanda.UTTARA to "ರಾಮರಾಜ್ಯ ಮತ್ತು ಶಾಶ್ವತ ಪರಂಪರೆ"
        ),
        "ml" to mapOf(
            Kanda.BALA to "ബാല്യവും പവിത്രമായ തുടക്കവും",
            Kanda.AYODHYA to "ധർമ്മവും പതിനാല് വർഷത്തെ വനവാസവും",
            Kanda.ARANYA to "ദണ്ഡകാരണ്യവും പഞ്ചവടി പ്രസംഗങ്ങളും",
            Kanda.KISHKINDHA to "ഹനുമാൻ സംഗമവും പവിത്ര സൗഹൃദവും",
            Kanda.SUNDARA to "ഹനുമാന്റെ ധീരതയും ഭക്തിയും",
            Kanda.YUDDHA to "മഹായുദ്ധവും ധർമ്മവിജയവും",
            Kanda.UTTARA to "രാമരാജ്യവും ശാശ്വത പൈതൃകവും"
        ),
        "pa" to mapOf(
            Kanda.BALA to "ਬਚਪਨ ਅਤੇ ਪਵਿੱਤਰ ਸ਼ੁਰੂਆਤ ਦੀ ਕਥਾ",
            Kanda.AYODHYA to "ਧਰਮ ਅਤੇ ਚੌਦਾਂ ਸਾਲ ਦਾ ਬਨਵਾਸ",
            Kanda.ARANYA to "ਦੰਡਕਾਰਣਯ ਅਤੇ ਪੰਚਵਟੀ ਦੇ ਪ੍ਰਸੰਗ",
            Kanda.KISHKINDHA to "ਹਨੁਮਾਨ ਮਿਲਾਪ ਅਤੇ ਪਵਿੱਤਰ ਦੋਸਤੀ",
            Kanda.SUNDARA to "ਹਨੁਮਾਨ ਦੀ ਬਹਾਦਰੀ ਅਤੇ ਭਗਤੀ",
            Kanda.YUDDHA to "ਮਹਾਂਯੁੱਧ ਅਤੇ ਧਰਮ ਦੀ ਜਿੱਤ",
            Kanda.UTTARA to "ਰਾਮਰਾਜ ਅਤੇ ਸਦੀਵੀ ਵਿਰਾਸਤ"
        ),
        "or" to mapOf(
            Kanda.BALA to "ବାଲ୍ୟକାଳ ଓ ପବିତ୍ର ଆରମ୍ଭର ଗାଥା",
            Kanda.AYODHYA to "ଧର୍ମ ଓ ଚଉଦ ବର୍ଷ ବନବାସ",
            Kanda.ARANYA to "ଦଣ୍ଡକାରଣ୍ୟ ଓ ପଞ୍ଚବଟୀର ପ୍ରସଙ୍ଗ",
            Kanda.KISHKINDHA to "ହନୁମାନ ମିଳନ ଓ ପବିତ୍ର ମୈତ୍ରୀ",
            Kanda.SUNDARA to "ହନୁମାନଙ୍କ ସାହସ ଓ ଭକ୍ତିର ଅଧ୍ୟାୟ",
            Kanda.YUDDHA to "ମହାଯୁଦ୍ଧ ଓ ଧର୍ମର ବିଜୟ",
            Kanda.UTTARA to "ରାମରାଜ୍ୟ ଓ ଶାଶ୍ୱତ ପରମ୍ପରା"
        )
    )
}
