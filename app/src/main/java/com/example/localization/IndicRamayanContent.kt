package com.example.localization

import com.example.data.Kanda

/**
 * Offline-ready native-script Ramayan invocation, opening excerpt, and dharma
 * reflection across all 10 core Indian languages (Hindi, Tamil, Telugu, Bengali,
 * Gujarati, Marathi, Kannada, Malayalam, Punjabi, Odia) plus English.
 */
data class LocalizedSacredExcerpt(
    val invocation: String,
    val narrativePreview: String,
    val dharmaLine: String,
    val kandaIntro: String
)

object IndicRamayanContent {

    fun excerpt(languageCode: String, kanda: Kanda): LocalizedSacredExcerpt {
        val base = excerpts[languageCode] ?: excerpts.getValue("en")
        val kandaName = RamayanLocalizationModule.localizedKandaTitle(kanda, languageCode)
        val kandaSub = RamayanLocalizationModule.localizedKandaSubtitle(kanda, languageCode)
        return base.copy(kandaIntro = "$kandaName — $kandaSub")
    }

    private val excerpts: Map<String, LocalizedSacredExcerpt> = mapOf(
        "en" to LocalizedSacredExcerpt(
            invocation = "May the radiant story of Sri Rama illuminate every heart with truth, compassion, and steadfast dharma.",
            narrativePreview = "By the quiet banks of the Tamasa River, Sage Valmiki watched the dawn unfold and heard Narada speak of a noble prince whose courage never faltered and whose mercy embraced all beings.",
            dharmaLine = "Truth, humility, and selfless devotion endure longer than every earthly crown.",
            kandaIntro = ""
        ),
        "hi" to LocalizedSacredExcerpt(
            invocation = "श्री रामचंद्र की पावन कथा सत्य, करुणा और सनातन धर्म के प्रकाश से प्रत्येक हृदय को आलोकित करे।",
            narrativePreview = "तमसा नदी के शांत तट पर प्रातःकालीन वेला में महर्षि वाल्मीकि ने देवर्षि नारद से उस आदर्श पुरुष की गाथा सुनी, जो सत्य, मर्यादा और करुणा के साक्षात् स्वरूप हैं।",
            dharmaLine = "सत्य, विनम्रता और निःस्वार्थ भक्ति हर राजसिंहासन से कहीं अधिक अमर है।",
            kandaIntro = ""
        ),
        "sa" to LocalizedSacredExcerpt(
            invocation = "रामो विग्रहवान् धर्मः साधुः सत्यपराक्रमः — श्रीरामकथा सर्वेषां हृदयानि सत्येन करुणया च प्रकाशयतु।",
            narrativePreview = "तमसायाः प्रशान्ततीरे प्रभातवेलायां महर्षिः वाल्मीकिः देवर्षिं नारदं पप्रच्छ, सत्यधर्मपरायणस्य श्रीरामस्य पावनं चरितं च शुश्राव।",
            dharmaLine = "सत्यं नम्रता निष्कामभक्तिश्च सर्वराज्यादपि शाश्वततराणि।",
            kandaIntro = ""
        ),
        "ta" to LocalizedSacredExcerpt(
            invocation = "ஸ்ரீ ராமரின் புனிதக் காவியம் சத்தியம், கருணை மற்றும் தர்மத்தின் ஒளியால் ஒவ்வொரு உள்ளத்தையும் ஒளிரச் செய்யட்டும்.",
            narrativePreview = "தமசா நதிக்கரையில் அமைதியான விடியலில், வால்மீகி முனிவர் நாரதரிடம் சத்தியமும் வீரமும் கருணையும் நிறைந்த உன்னத மன்னரின் கதையைக் கேட்டார்.",
            dharmaLine = "உண்மை, பணிவு மற்றும் தன்னலமற்ற பக்தியே எக்காலத்திலும் நிலைத்து நிற்கும்.",
            kandaIntro = ""
        ),
        "te" to LocalizedSacredExcerpt(
            invocation = "శ్రీరామచంద్రుని పవిత్ర గాథ సత్యం, కరుణ మరియు సనాతన ధర్మ వెలుగుతో ప్రతి హృదయాన్ని ప్రకాశింపజేయుగాక.",
            narrativePreview = "తమసా నదీ తీరాన ప్రశాంత ప్రభాతంలో వాల్మీకి మహర్షి నారదుని వద్ద సత్యం, ధైర్యం మరియు దయ కలిగిన ఆదర్శ పురుషుని చరిత్రను విన్నారు.",
            dharmaLine = "సత్యం, వినయం మరియు నిస్వార్థ భక్తి ఏ రాజ్యానికన్నా శాశ్వతమైనవి.",
            kandaIntro = ""
        ),
        "bn" to LocalizedSacredExcerpt(
            invocation = "শ্রী রামের পবিত্র গাথা সত্য, করুণা ও ধর্মের আলোয় প্রতিটি হৃদয়কে উদ্ভাসিত করুক।",
            narrativePreview = "তমসা নদীর শান্ত তীরে ভোরের আলোয় মহর্ষি বাল্মীকি দেবর্ষি নারদের কাছে সেই আদর্শ পুরুষের কথা শুনলেন, যিনি সত্য, মর্যাদা ও করুণার প্রতীক।",
            dharmaLine = "সত্য, বিনয় এবং নিঃস্বার্থ ভক্তি যেকোনো রাজসিংহাসনের চেয়ে চিরন্তন।",
            kandaIntro = ""
        ),
        "gu" to LocalizedSacredExcerpt(
            invocation = "શ્રી રામચંદ્રની પાવન કથા સત્ય, કરુણા અને ધર્મના પ્રકાશથી દરેક હૃદયને આલોકિત કરે.",
            narrativePreview = "તમસા નદીના શાંત તટે પ્રભાત સમયે મહર્ષિ વાલ્મીકિએ નારદ મુનિ પાસેથી સત્ય, મર્યાદા અને દયાથી પરિપૂર્ણ આદર્શ પુરુષની કથા સાંભળી.",
            dharmaLine = "સત્ય, વિનમ્રતા અને નિઃસ્વાર્થ ભક્તિ દરેક રાજસિંહાસન કરતાં અમર છે.",
            kandaIntro = ""
        ),
        "mr" to LocalizedSacredExcerpt(
            invocation = "श्री रामचंद्रांची पावन कथा सत्य, करुणा आणि धर्माच्या प्रकाशाने प्रत्येक हृदय उजळून टाको.",
            narrativePreview = "तमसा नदीच्या शांत तीरावर पहाटेच्या वेळी महर्षी वाल्मीकींनी नारद मुनींकडून सत्य, संयम आणि दयेचे मूर्तिमंत रूप असलेल्या आदर्श राजाची गाथा ऐकली.",
            dharmaLine = "सत्य, नम्रता आणि निःस्वार्थ भक्ती ही कोणत्याही राजसत्तेपेक्षा चिरंतन आहे.",
            kandaIntro = ""
        ),
        "kn" to LocalizedSacredExcerpt(
            invocation = "ಶ್ರೀರಾಮಚಂದ್ರನ ಪವಿತ್ರ ಕಥೆ ಸತ್ಯ, ಕರುಣೆ ಮತ್ತು ಧರ್ಮದ ಬೆಳಕಿನಿಂದ ಪ್ರತಿಯೊಂದು ಹೃದಯವನ್ನೂ ಬೆಳಗಲಿ.",
            narrativePreview = "ತಮಸಾ ನದಿಯ ಶಾಂತ ತೀರದಲ್ಲಿ ಮುಂಜಾನೆಯ ವೇಳೆ ಮಹರ್ಷಿ ವಾಲ್ಮೀಕಿಯವರು ನಾರದರಿಂದ ಸತ್ಯ, ಧೈರ್ಯ ಮತ್ತು ಕರುಣೆಯ ಪ್ರತಿರೂಪವಾದ ಆದರ್ಶ ಪುರುಷನ ಕಥೆಯನ್ನು ಕೇಳಿದರು.",
            dharmaLine = "ಸತ್ಯ, ವಿನಯ ಮತ್ತು ನಿಸ್ವಾರ್ಥ ಭಕ್ತಿ ಯಾವುದೇ ಸಿಂಹಾಸನಕ್ಕಿಂತ ಶಾಶ್ವತವಾದುದು.",
            kandaIntro = ""
        ),
        "ml" to LocalizedSacredExcerpt(
            invocation = "ശ്രീരാമചന്ദ്രന്റെ പവിത്രമായ കഥ സത്യവും കരുണയും ധർമ്മവും കൊണ്ട് എല്ലാ ഹൃദയങ്ങളെയും പ്രകാശിപ്പിക്കട്ടെ.",
            narrativePreview = "തമസാനദിയുടെ ശാന്തമായ തീരത്ത് പ്രഭാതത്തിൽ വാല്മീകി മഹർഷി നാരദമുനിയിൽ നിന്നും സത്യത്തിന്റെയും ദയയുടെയും പ്രതീകമായ ആദർശപുരുഷന്റെ കഥ കേട്ടു.",
            dharmaLine = "സത്യവും വിനയവും നിസ്സ്വാർത്ഥ ഭക്തിയും ഏത് സിംഹാസനത്തേക്കാളും ശാശ്വതമാണ്.",
            kandaIntro = ""
        ),
        "pa" to LocalizedSacredExcerpt(
            invocation = "ਸ਼੍ਰੀ ਰਾਮਚੰਦਰ ਦੀ ਪਵਿੱਤਰ ਕਥਾ ਸੱਚ, ਦਇਆ ਅਤੇ ਧਰਮ ਦੇ ਪ੍ਰਕਾਸ਼ ਨਾਲ ਹਰ ਹਿਰਦੇ ਨੂੰ ਰੌਸ਼ਨ ਕਰੇ।",
            narrativePreview = "ਤਮਸਾ ਨਦੀ ਦੇ ਸ਼ਾਂਤ ਕੰਢੇ ਸਵੇਰ ਵੇਲੇ ਮਹਾਰਿਸ਼ੀ ਵਾਲਮੀਕਿ ਜੀ ਨੇ ਨਾਰਦ ਮੁਨੀ ਤੋਂ ਸੱਚ, ਸਬਰ ਅਤੇ ਦਇਆ ਦੇ ਪ੍ਰਤੀਕ ਆਦਰਸ਼ ਪੁਰਸ਼ ਦੀ ਗਾਥਾ ਸੁਣੀ।",
            dharmaLine = "ਸੱਚ, ਨਿਮਰਤਾ ਅਤੇ ਨਿਸਵਾਰਥ ਭਗਤੀ ਹਰ ਰਾਜਸਿੰਘਾਸਨ ਨਾਲੋਂ ਅਮਰ ਹੈ।",
            kandaIntro = ""
        ),
        "or" to LocalizedSacredExcerpt(
            invocation = "ଶ୍ରୀରାମଚନ୍ଦ୍ରଙ୍କ ପବିତ୍ର କଥା ସତ୍ୟ, କରୁଣା ଓ ଧର୍ମର ଆଲୋକରେ ପ୍ରତ୍ୟେକ ହୃଦୟକୁ ଉଜ୍ଜ୍ୱଳ କରୁ।",
            narrativePreview = "ତମସା ନଦୀର ଶାନ୍ତ ତଟରେ ପ୍ରଭାତ ବେଳାରେ ମହର୍ଷି ବାଲ୍ମୀକି ଦେବର୍ଷି ନାରଦଙ୍କଠାରୁ ସତ୍ୟ, ମର୍ଯ୍ୟାଦା ଓ ଦୟାର ମୂର୍ତ୍ତିମନ୍ତ ପ୍ରତୀକ ଆଦର୍ଶ ପୁରୁଷଙ୍କ ଗାଥା ଶୁଣିଲେ।",
            dharmaLine = "ସତ୍ୟ, ବିନମ୍ରତା ଓ ନିଃସ୍ୱାର୍ଥ ଭକ୍ତି ଯେକୌଣସି ରାଜସିଂହାସନଠାରୁ ଅଧିକ ଚିରନ୍ତନ।",
            kandaIntro = ""
        )
    )
}
