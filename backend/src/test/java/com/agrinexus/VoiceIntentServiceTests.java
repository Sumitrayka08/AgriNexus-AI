package com.agrinexus;

import com.agrinexus.service.LocalizationService;
import com.agrinexus.service.VoiceIntentService;
import com.agrinexus.service.VoiceIntentService.Intent;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VoiceIntentServiceTests {

    private final VoiceIntentService voiceIntentService = new VoiceIntentService(
            null,
            null,
            null,
            null,
            null,
            new LocalizationService()
    );

    @ParameterizedTest(name = "[{index}] \"{0}\" -> {1}")
    @CsvSource(delimiter = '|', value = {
            // SPRAY_WINDOW (En, Hi, Te, Hinglish)
            "When should I spray pesticide today? | SPRAY_WINDOW",
            "Is there a safe spray window tomorrow? | SPRAY_WINDOW",
            "Can I use fungicide now? | SPRAY_WINDOW",
            "Kal chhidkav kar sakte hain kya? | SPRAY_WINDOW",
            "आज छिड़काव करना सुरक्षित है क्या? | SPRAY_WINDOW",
            "दवाई स्प्रे कब करें? | SPRAY_WINDOW",
            "ఈరోజు పిచికారీ చేయవచ్చా? | SPRAY_WINDOW",
            "పంటకు మందు కొట్టడానికి మంచి సమయం ఏది? | SPRAY_WINDOW",

            // OPEN_SCANNER
            "Scan my tomato leaf disease | OPEN_SCANNER",
            "Take photo of leaf spot blight | OPEN_SCANNER",
            "मेरी पत्ती में बीमारी लग गई है जांच करें | OPEN_SCANNER",
            "टमाटर के पत्ता का स्कैन खोलें | OPEN_SCANNER",
            "నా ఆకు తెగులు స్కాన్ చేయండి | OPEN_SCANNER",
            "ఆకు మీద మచ్చల వ్యాధి చూపించు | OPEN_SCANNER",

            // LOSS_REPORT
            "My crop suffered hail loss report damage | LOSS_REPORT",
            "Flood crop damage claim photo | LOSS_REPORT",
            "ओला और बाढ़ से फसल नुकसान रिपोर्ट दर्ज करें | LOSS_REPORT",
            "मेरी फसल की क्षति हुई है | LOSS_REPORT",
            "వరద వలన పంట నష్టం నివేదిక నమోదు చేయండి | LOSS_REPORT",
            "వడగళ్ళు పడి పంట నష్టం జరిగింది | LOSS_REPORT",

            // SCHEMES
            "Which government scheme and subsidy am I eligible for? | SCHEMES",
            "Check PM Kisan and crop insurance MSP | SCHEMES",
            "सरकारी योजना और फसल बीमा बताओ | SCHEMES",
            "पीएम किसान सब्सिडी और एमएसपी | SCHEMES",
            "ప్రభుత్వ పథకాలు మరియు సబ్సిడీ వివరాలు | SCHEMES",
            "రైతు భరోసా బీమా ఎంఎస్పి చెప్పండి | SCHEMES",

            // EQUIPMENT
            "Need tractor or drone for rent | EQUIPMENT",
            "Join harvest transport pool | EQUIPMENT",
            "किराये पर ट्रैक्टर और उपकरण चाहिए | EQUIPMENT",
            "कटाई के लिए मशीन दिखाओ | EQUIPMENT",
            "ట్రాక్టర్ అద్దెకు కావాలి | EQUIPMENT",
            "హార్వెస్టర్ యంత్రం బుక్ చేయండి | EQUIPMENT",

            // ALERTS
            "Show urgent farm alerts and reminders | ALERTS",
            "Today farm brief notification | ALERTS",
            "मेरे ताजा अलर्ट और चेतावनी दिखाएं | ALERTS",
            "ఆరోగ్య మరియు పంట హెచ్చరికలు చూపించు | ALERTS",

            // IRRIGATION
            "When should I irrigate and check soil moisture? | IRRIGATION",
            "sinchai ke liye paani kab dein | IRRIGATION",
            "सिंचाई और पानी की सलाह दिखाएं | IRRIGATION",
            "పొలానికి నీరు ఎప్పుడు పెట్టాలి? | IRRIGATION",

            // WEATHER
            "Will it rain and what is wind temperature? | WEATHER",
            "Aaj ka mausam aur barish batao | WEATHER",
            "आज बारिश और मौसम कैसा रहेगा? | WEATHER",
            "ఈరోజు వాతావరణం మరియు వర్షం ఎలా ఉంది? | WEATHER",

            // TODAY
            "Go to today home | TODAY",
            "आज का होम पेज खोलें | TODAY",
            "ఈరోజు హోమ్ పేజీ తెరవండి | TODAY",

            // RAG_FALLBACK
            "Tell me about organic compost preparation | RAG_FALLBACK",
            "How deep should tomato beds be raised? | RAG_FALLBACK"
    })
    void classifiesMultilingualFarmerUtterancesAccurately(String utterance, Intent expectedIntent) {
        assertEquals(expectedIntent, voiceIntentService.detectIntent(utterance));
    }
}
