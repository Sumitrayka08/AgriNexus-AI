package com.agrinexus.service;

import com.agrinexus.dto.CropRecommendationResponse;
import com.agrinexus.dto.IrrigationAdviceResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Map;

@Service
public class LocalizationService {

    public String resolveLang(String langParam, HttpServletRequest request) {
        if (langParam != null && !langParam.isBlank()) {
            return normalizeLang(langParam);
        }
        if (request != null) {
            String header = request.getHeader("Accept-Language");
            if (header != null && !header.isBlank()) {
                // Take highest priority tag (e.g. "hi-IN,hi;q=0.9,en;q=0.8")
                String primary = header.split(",")[0].split(";")[0].trim();
                return normalizeLang(primary);
            }
        }
        return "en";
    }

    public String normalizeLang(String raw) {
        if (raw == null || raw.isBlank()) {
            return "en";
        }
        String lower = raw.trim().toLowerCase(Locale.ROOT);
        if (lower.startsWith("hi")) return "hi";
        if (lower.startsWith("te")) return "te";
        return "en";
    }

    public String localizeAiWakingUpMessage(String lang) {
        String code = normalizeLang(lang);
        if ("hi".equals(code)) {
            return "AI सेवा अभी शुरू हो रही है, कृपया लगभग एक मिनट बाद पुनः प्रयास करें।";
        }
        if ("te".equals(code)) {
            return "AI సేవ ప్రారంభమవుతోంది, దయచేసి సుమారు ఒక నిమిషం తర్వాత మళ్లీ ప్రయత్నించండి.";
        }
        return "The AI service is waking up, please try again in about a minute";
    }

    public String localizeDiseaseRemedy(String disease, String englishRemedy, String lang) {
        String code = normalizeLang(lang);
        if ("en".equals(code)) {
            return englishRemedy;
        }
        String safeDisease = disease != null ? disease.replace("_", " ") : "";
        String lower = safeDisease.toLowerCase(Locale.ROOT);

        if ("hi".equals(code)) {
            if (lower.contains("healthy")) {
                return "फसल स्वस्थ प्रतीत होती है। नियमित सिंचाई, संतुलित उर्वरक और कीट निगरानी जारी रखें।";
            }
            if (lower.contains("early blight")) {
                return "अर्ली ब्लाइट (अगेती झुलसा) पाया गया है। संक्रमित निचली पत्तियां हटाएं, ऊपर से सिंचाई से बचें और अनुशंसित फफूंदनाशी का छिड़काव करें।";
            }
            if (lower.contains("late blight")) {
                return "लेट ब्लाइट (पछेती झुलसा) पाया गया है। प्रभावित पौधों के हिस्से हटाएं, खेत में जल निकासी सुधारें और तुरंत उपयुक्त फफूंदनाशी उपचार अपनाएं।";
            }
            if (lower.contains("apple scab")) {
                return "सेब स्कैब रोग पाया गया है। संक्रमित पत्तियां व फल नष्ट करें, हवा का संचार बढ़ाएं और कृषि विशेषज्ञ की सलाह से फफूंदनाशी उपयोग करें।";
            }
            if (lower.contains("black rot")) {
                return "ब्लैक रॉट रोग पाया गया है। रोगग्रस्त टहनियां व फल हटाकर खेत की स्वच्छता रखें और उपयुक्त फफूंदनाशी का प्रयोग करें।";
            }
            if (lower.contains("bacterial spot")) {
                return "बैक्टीरियल स्पॉट (जीवाणु धब्बा) पाया गया है। प्रभावित पत्तियां हटाएं, ऊपरी सिंचाई से बचें और कॉपर-आधारित उपचार के लिए विशेषज्ञ से परामर्श लें।";
            }
            if (lower.contains("powdery mildew")) {
                return "पाउडरी मिल्ड्यू (चूर्णिल आसिता) पाया गया है। पौधों के बीच हवा का प्रवाह सुधारें, अत्यधिक नमी से बचें और सल्फर/फफूंदनाशी उपचार करें।";
            }
            if (lower.contains("rust")) {
                return "रस्ट (रतुआ) रोग पाया गया है। संक्रमित पत्तियां हटाएं, खेत में नमी नियंत्रित करें और अनुशंसित फफूंदनाशी उपचार करें।";
            }
            return "पहचाना गया रोग (" + safeDisease + "): प्रभावित फसल का सावधानीपूर्वक निरीक्षण करें, संक्रमित भाग अलग करें और कृषि विशेषज्ञ की सलाह से उपचार करें।";
        }

        // Telugu ("te")
        if (lower.contains("healthy")) {
            return "పంట ఆరోగ్యంగా ఉంది. సాధారణ నీటిపారుదల, సమతుల్య ఎరువులు మరియు పురుగుల పర్యవేక్షణ కొనసాగించండి.";
        }
        if (lower.contains("early blight")) {
            return "ఎర్లీ బ్లైట్ (ముందస్తు ఆకుమాడు తెగులు) గుర్తించబడింది. వ్యాధి సోకిన క్రింది ఆకులను తొలగించి, పైనుండి నీరు పోయడం మాని సిఫార్సు చేసిన శిలీంధ్రనాశిని పిచికారీ చేయండి.";
        }
        if (lower.contains("late blight")) {
            return "లేట్ బ్లైట్ (ఆలస్య ఆకుమాడు తెగులు) గుర్తించబడింది. వ్యాధి సోకిన మొక్క భాగాలను తొలగించి, నీరు నిలవకుండా చూసి వెంటనే తగిన శిలీంధ్రనాశిని చికిత్స చేయండి.";
        }
        if (lower.contains("apple scab")) {
            return "యాపిల్ స్కాబ్ తెగులు గుర్తించబడింది. వ్యాధి సోకిన ఆకులు మరియు కాయలను తొలగించి, గాలి ప్రసరణ పెంచి తగిన శిలీంధ్రనాశిని వాడండి.";
        }
        if (lower.contains("black rot")) {
            return "బ్లాక్ రాట్ తెగులు గుర్తించబడింది. వ్యాధి సోకిన భాగాలను నాశనం చేసి పొలం పరిశుభ్రంగా ఉంచండి మరియు తగిన శిలీంధ్రనాశిని వాడండి.";
        }
        if (lower.contains("bacterial spot")) {
            return "బ్యాక్టీరియల్ స్పాట్ (బాక్టీరియా మచ్చ తెగులు) గుర్తించబడింది. వ్యాధి సోకిన ఆకులను తొలగించి పైనుండి నీటిపారుదల తగ్గించి వ్యవసాయ నిపుణులను సంప్రదించండి.";
        }
        if (lower.contains("powdery mildew")) {
            return "పౌడరీ మిల్డ్యూ (బూడిద తెగులు) గుర్తించబడింది. మొక్కల మధ్య గాలి ప్రసరణ పెంచి, అధిక తేమను నివారించి తగిన శిలీంధ్రనాశిని పిచికారీ చేయండి.";
        }
        if (lower.contains("rust")) {
            return "రస్ట్ (తుప్పు తెగులు) గుర్తించబడింది. వ్యాధి సోకిన ఆకులను తొలగించి సిఫార్సు చేసిన శిలీంధ్రనాశిని చికిత్స చేయండి.";
        }
        return "గుర్తించిన తెగులు (" + safeDisease + "): ప్రభావిత పంటను జాగ్రత్తగా పరిశీలించి, వ్యాధి సోకిన భాగాలను వేరు చేసి వ్యవసాయ నిపుణుల సూచన మేరకు చికిత్స చేయండి.";
    }

    public CropRecommendationResponse localizeCropRecommendation(CropRecommendationResponse response, String lang) {
        String code = normalizeLang(lang);
        if ("en".equals(code) || response == null) {
            return response;
        }

        String crop = response.getRecommendedCrop() != null ? response.getRecommendedCrop() : "";
        String localizedCropName = localizeCropName(crop, code);
        String note = response.getWeatherAdjustmentNote();

        if ("hi".equals(code)) {
            response.setReason("अनुशंसित फसल: " + localizedCropName + "। मिट्टी के पीएच, एन-पी-के स्तर और जलवायु मापदंडों के आधार पर यह फसल सर्वोत्तम है।");
            response.setGuidance(localizedCropName + " की खेती के लिए समय पर सिंचाई, संतुलित पोषक तत्व प्रबंधन और नियमित कीट निगरानी अपनाएं।");
            if (note != null && !note.isBlank()) {
                response.setWeatherAdjustmentNote("मौसम समायोजन प्रभाव: लाइव/पूर्वानुमानित तापमान, आर्द्रता और 7-दिन की वर्षा को फसल चयन में शामिल किया गया है।");
            }
        } else if ("te".equals(code)) {
            response.setReason("సిఫార్సు చేసిన పంట: " + localizedCropName + ". నేల pH, NPK పోషకాలు మరియు వాతావరణ పరిస్థితుల ఆధారంగా ఈ పంట అత్యంత అనుకూలంగా ఉంది.");
            response.setGuidance(localizedCropName + " సాగుకు సరైన సమయంలో నీటిపారుదల, సమతుల్య ఎరువుల యాజమాన్యం మరియు నియమిత పంట పర్యవేక్షణ పాటించండి.");
            if (note != null && !note.isBlank()) {
                response.setWeatherAdjustmentNote("వాతావరణ ప్రభావ వివరణ: పొలం ప్రస్తుత ఉష్ణోగ్రత, తేమ మరియు 7-రోజుల వర్షపాతం అంచనాను పంట సిఫార్సులో కలిపాము.");
            }
        }
        response.setRecommendedCrop(localizedCropName);
        return response;
    }

    public IrrigationAdviceResponse localizeIrrigationAdvice(IrrigationAdviceResponse advice, String lang) {
        String code = normalizeLang(lang);
        if ("en".equals(code) || advice == null) {
            return advice;
        }
        if ("hi".equals(code)) {
            if (!advice.isIrrigationNeededToday()) {
                advice.setRecommendedAction("आज सिंचाई रोकें या मात्रा कम करें और खेत की जल निकासी जांचें।");
                advice.setWeatherImpactReason("आगामी 3 दिनों में वर्षा (" + advice.getThreeDayRainMm() + " मिमी) और " + advice.getForecastHumidityPercent() + "% आर्द्रता के कारण सिंचाई की आवश्यकता कम है।");
            } else {
                advice.setRecommendedAction("सुबह या शाम के समय मानक सिंचाई चक्र चलाएं।");
                advice.setWeatherImpactReason("तापमान (" + advice.getForecastTemperatureC() + "°C) और कम वर्षा (" + advice.getThreeDayRainMm() + " मिमी) के कारण मिट्टी में नमी बनाए रखना आवश्यक है।");
            }
        } else if ("te".equals(code)) {
            if (!advice.isIrrigationNeededToday()) {
                advice.setRecommendedAction("ఈరోజు నీటిపారుదలను నిలిపివేయండి లేదా తగ్గించి పొలంలో నీరు నిలవకుండా చూడండి.");
                advice.setWeatherImpactReason("రాబోయే 3 రోజుల్లో వర్షపాతం (" + advice.getThreeDayRainMm() + " మి.మీ) మరియు " + advice.getForecastHumidityPercent() + "% తేమ కారణంగా నీటి అవసరం తక్కువగా ఉంది.");
            } else {
                advice.setRecommendedAction("ఉదయం లేదా సాయంత్రం సమయంలో సాధారణ నీటిపారుదల షెడ్యూల్‌ను పాటించండి.");
                advice.setWeatherImpactReason("ఉష్ణోగ్రత (" + advice.getForecastTemperatureC() + "°C) మరియు తక్కువ వర్షపాతం (" + advice.getThreeDayRainMm() + " మి.మీ) కారణంగా నేల తేమను కాపాడుకోవడం అవసరం.");
            }
        }
        return advice;
    }

    private static final Map<String, String> HI_CROPS = Map.of(
            "Rice", "धान (चावल)",
            "Wheat", "गेहूं",
            "Maize (Corn)", "मक्का",
            "Cotton", "कपास",
            "Chickpea (Gram)", "चना",
            "Watermelon", "तरबूज",
            "Sorghum / Pearl Millet", "ज्वार / बाजरा"
    );

    private static final Map<String, String> TE_CROPS = Map.of(
            "Rice", "వరి",
            "Wheat", "గోధుమ",
            "Maize (Corn)", "మొక్కజొన్న",
            "Cotton", "పత్తి",
            "Chickpea (Gram)", "శనగలు",
            "Watermelon", "పుచ్చకాయ",
            "Sorghum / Pearl Millet", "జొన్న / సజ్జ"
    );

    public String localizeValidationFailed(String lang) {
        String code = normalizeLang(lang);
        if ("hi".equals(code)) {
            return "अनुरोध सत्यापन विफल रहा। कृपया दर्ज किए गए विवरण जांचें।";
        }
        if ("te".equals(code)) {
            return "అభ్యర్థన ధృవీకరణ విఫలమైంది. దయచేసి నమోదు చేసిన వివరాలను తనిఖీ చేయండి.";
        }
        return "Request validation failed";
    }

    public String localizeMaxUploadExceeded(String lang) {
        String code = normalizeLang(lang);
        if ("hi".equals(code)) {
            return "छवि फ़ाइल अधिकतम अनुमत आकार 5 MB से अधिक है।";
        }
        if ("te".equals(code)) {
            return "చిత్రం ఫైల్ గరిష్ట అనుమతించబడిన 5 MB పరిమాణాన్ని మించిపోయింది.";
        }
        return "Image file exceeds maximum allowed size of 5 MB";
    }

    public String localizeMalformedPayload(String lang) {
        String code = normalizeLang(lang);
        if ("hi".equals(code)) {
            return "अमान्य अनुरोध डेटा प्रारूप। कृपया सभी फ़ील्ड सही से भरें।";
        }
        if ("te".equals(code)) {
            return "చెల్లని అభ్యర్థన డేటా ఫార్మాట్. దయచేసి అన్ని వివరాలను సరిగ్గా నమోదు చేయండి.";
        }
        return "Invalid request payload format";
    }

    private String localizeCropName(String englishCrop, String lang) {
        if ("hi".equals(lang)) return HI_CROPS.getOrDefault(englishCrop, englishCrop);
        if ("te".equals(lang)) return TE_CROPS.getOrDefault(englishCrop, englishCrop);
        return englishCrop;
    }
}
