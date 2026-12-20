package com.agrinexus.service;

import com.agrinexus.dto.AlertDtos.AlertsListResponse;
import com.agrinexus.dto.SprayWindowResponse;
import com.agrinexus.dto.VoiceDtos.VoiceQueryResponse;
import com.agrinexus.entity.Farm;
import com.agrinexus.entity.User;
import com.agrinexus.dto.WeatherResponse;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

/**
 * Deterministic multilingual intent router (English, Hindi, Telugu + Hinglish/Tenglish)
 * backed by live platform data and RAG fallback. Never logs user transcripts.
 */
@Service
public class VoiceIntentService {

    public enum Intent {
        SPRAY_WINDOW,
        WEATHER,
        OPEN_SCANNER,
        SCHEMES,
        IRRIGATION,
        LOSS_REPORT,
        EQUIPMENT,
        ALERTS,
        TODAY,
        RAG_FALLBACK
    }

    private final SprayWindowService sprayWindowService;
    private final WeatherService weatherService;
    private final AlertService alertService;
    private final FarmService farmService;
    private final RagAssistantService ragAssistantService;
    private final LocalizationService localizationService;

    public VoiceIntentService(SprayWindowService sprayWindowService,
                              WeatherService weatherService,
                              AlertService alertService,
                              FarmService farmService,
                              RagAssistantService ragAssistantService,
                              LocalizationService localizationService) {
        this.sprayWindowService = sprayWindowService;
        this.weatherService = weatherService;
        this.alertService = alertService;
        this.farmService = farmService;
        this.ragAssistantService = ragAssistantService;
        this.localizationService = localizationService;
    }

    public Intent detectIntent(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return Intent.TODAY;
        }
        String text = rawText.toLowerCase(Locale.ROOT).trim();

        if (containsAny(text,
                "spray", "pesticide", "fungicide", "insecticide", "chirak", "chhidkav",
                "छिड़काव", "स्प्रे", "दवाई", "కిటనాశక", "పిచికారీ", "మందు కొట్ట")) {
            return Intent.SPRAY_WINDOW;
        }

        if (containsAny(text,
                "scan", "leaf", "disease", "blight", "spot", "photo", "camera",
                "पत्ती", "पत्ता", "रोग", "बीमारी", "स्कैन", "जांच",
                "ఆకు", "వ్యాధి", "తెగులు", "రోగం", "ఫోటో", "స్కాన్")) {
            return Intent.OPEN_SCANNER;
        }

        if (containsAny(text,
                "loss", "damage", "flood", "hail", "drought", "claim",
                "नुकसान", "क्षति", "बाढ़", "ओला",
                "నష్టం", "పంట నష్టం", "వరద", "వడగళ్ళు")) {
            return Intent.LOSS_REPORT;
        }

        if (containsAny(text,
                "scheme", "subsidy", "msp", "insurance", "pm kisan", "pm-kisan", "pmfby", "yojana",
                "योजना", "सब्सिडी", "बीमा", "एमएसपी", "मुआवजा", "स्कीम",
                "పథక", "సబ్సిడీ", "బీమా", "ఎంఎస్పి", "రైతు భరోసా")) {
            return Intent.SCHEMES;
        }

        if (containsAny(text,
                "tractor", "equipment", "rent", "harvester", "drone", "rotavator", "thresher", "pool",
                "ट्रैक्टर", "किराया", "उपकरण", "मशीन",
                "ట్రాక్టర్", "అద్దె", "యంత్రం", "హార్వెస్టర్")) {
            return Intent.EQUIPMENT;
        }

        if (containsAny(text,
                "alert", "alerts", "reminder", "urgent", "notification", "brief",
                "अलर्ट", "सूचना", "चेतावनी", "ताजा",
                "హెచ్చరిక", "సూచన", "సమాచారం")) {
            return Intent.ALERTS;
        }

        if (containsAny(text,
                "irrigate", "irrigation", "water", "moisture", "sinchai", "paani",
                "सिंचाई", "पानी", "नमी",
                "నీరు", "తడి", "నీటిపారుదల")) {
            return Intent.IRRIGATION;
        }

        if (containsAny(text,
                "weather", "rain", "temperature", "wind", "forecast", "mausam", "barish",
                "मौसम", "बारिश", "तापमान", "हवा",
                "వాతావరణం", "వర్షం", "ఉష్ణోగ్రత", "గాలి")) {
            return Intent.WEATHER;
        }

        if (containsAny(text, "today", "home", "dashboard", "आज", "होम", "ఈరోజు", "హోమ్")) {
            return Intent.TODAY;
        }

        return Intent.RAG_FALLBACK;
    }

    public VoiceQueryResponse handleQuery(User user, String text, Long farmId, String lang) {
        String code = localizationService.normalizeLang(lang);
        Intent intent = detectIntent(text);

        VoiceQueryResponse res = new VoiceQueryResponse();
        res.setIntent(intent.name());
        res.setProvider("agrinexus-router");
        res.setFallbackUsed(false);
        res.setSuggestions(defaultSuggestions(code));

        switch (intent) {
            case SPRAY_WINDOW -> {
                SprayWindowResponse spray = sprayWindowService.getSprayWindowForUser(user, farmId, null, code);
                res.setRoute("/farmer/spray-window");
                res.setRouteLabel(routeLabel("SPRAY", code));
                res.setSpokenReply(spray.getRainTomorrowAnswer() + " " + spray.getSummary());
            }
            case OPEN_SCANNER -> {
                res.setRoute("/farmer/image-analysis");
                res.setRouteLabel(routeLabel("SCAN", code));
                res.setSpokenReply(replyScanner(code));
            }
            case WEATHER -> {
                List<Farm> farms = farmService.getFarmsByUser(user);
                Farm farm = farmId != null ? farmService.getFarmByIdAndUser(farmId, user) : (farms.isEmpty() ? null : farms.get(0));
                if (farm != null) {
                    WeatherResponse weather = weatherService.getWeatherForFarm(farm);
                    String temp = weather.getCurrent() != null && weather.getCurrent().getTemperatureC() != null
                            ? Math.round(weather.getCurrent().getTemperatureC()) + "°C" : "--";
                    res.setSpokenReply(replyWeather(farm.getFarmName(), temp, weather.getAdvisorySummary(), code));
                } else {
                    res.setSpokenReply(replyNoFarmWeather(code));
                }
                res.setRoute("/farmer/dashboard");
                res.setRouteLabel(routeLabel("DASHBOARD", code));
            }
            case ALERTS -> {
                AlertsListResponse alerts = alertService.getAlertsForUser(user, code, false);
                res.setRoute("/farmer/alerts");
                res.setRouteLabel(routeLabel("ALERTS", code));
                res.setSpokenReply(replyAlerts(alerts.getUrgentCount(), alerts.getActiveCount(), code));
            }
            case IRRIGATION -> {
                res.setRoute("/farmer/irrigation");
                res.setRouteLabel(routeLabel("IRRIGATION", code));
                res.setSpokenReply(replyIrrigation(code));
            }
            case SCHEMES -> {
                res.setRoute("/farmer/schemes");
                res.setRouteLabel(routeLabel("SCHEMES", code));
                res.setSpokenReply(replySchemes(code));
            }
            case LOSS_REPORT -> {
                res.setRoute("/farmer/loss-report");
                res.setRouteLabel(routeLabel("LOSS", code));
                res.setSpokenReply(replyLoss(code));
            }
            case EQUIPMENT -> {
                res.setRoute("/farmer/equipment");
                res.setRouteLabel(routeLabel("EQUIPMENT", code));
                res.setSpokenReply(replyEquipment(code));
            }
            case TODAY -> {
                res.setRoute("/farmer/today");
                res.setRouteLabel(routeLabel("TODAY", code));
                res.setSpokenReply(replyToday(code));
            }
            case RAG_FALLBACK -> {
                res.setRoute("/farmer/assistant");
                res.setRouteLabel(routeLabel("ASSISTANT", code));
                res.setSpokenReply(ragAssistantService.answerTransientQuestion(text));
            }
        }
        return res;
    }

    private boolean containsAny(String haystack, String... needles) {
        for (String needle : needles) {
            if (haystack.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private List<String> defaultSuggestions(String lang) {
        if ("hi".equals(lang)) {
            return List.of(
                    "कल बारिश हो तो छिड़काव कब करें?",
                    "पत्ती की बीमारी की जांच खोलें",
                    "आज का मौसम और अलर्ट दिखाएं",
                    "सिंचाई और सरकारी योजनाएं"
            );
        }
        if ("te".equals(lang)) {
            return List.of(
                    "రేపు వర్షం పడితే ఎప్పుడు పిచికారీ చేయాలి?",
                    "ఆకు వ్యాధి స్కానర్ తెరవండి",
                    "ఈరోజు వాతావరణం మరియు అలర్ట్‌లు",
                    "నీటిపారుదల మరియు ప్రభుత్వ పథకాలు"
            );
        }
        return List.of(
                "If it rains tomorrow, when should I spray?",
                "Open leaf disease scanner",
                "Show today's weather and alerts",
                "Check irrigation and schemes"
        );
    }

    private String routeLabel(String key, String lang) {
        if ("hi".equals(lang)) {
            return switch (key) {
                case "SPRAY" -> "छिड़काव समय खोलें";
                case "SCAN" -> "पत्ती स्कैनर खोलें";
                case "ALERTS" -> "अलर्ट देखें";
                case "IRRIGATION" -> "सिंचाई खोलें";
                case "SCHEMES" -> "सरकारी योजनाएं";
                case "LOSS" -> "फसल नुकसान रिपोर्ट";
                case "EQUIPMENT" -> "उपकरण व पूल";
                case "TODAY" -> "आज का पेज";
                case "ASSISTANT" -> "फार्म बॉट खोलें";
                default -> "डैशबोर्ड खोलें";
            };
        }
        if ("te".equals(lang)) {
            return switch (key) {
                case "SPRAY" -> "పిచికారీ సమయం చూడండి";
                case "SCAN" -> "ఆకు స్కానర్ తెరవండి";
                case "ALERTS" -> "అలర్ట్‌లు చూడండి";
                case "IRRIGATION" -> "నీటిపారుదల తెరవండి";
                case "SCHEMES" -> "ప్రభుత్వ పథకాలు";
                case "LOSS" -> "పంట నష్టం నివేదిక";
                case "EQUIPMENT" -> "యంత్రాల అద్దె";
                case "TODAY" -> "ఈరోజు హోమ్";
                case "ASSISTANT" -> "ఫార్మ్ బాట్ తెరవండి";
                default -> "డ్యాష్‌బోర్డ్ తెరవండి";
            };
        }
        return switch (key) {
            case "SPRAY" -> "Open Spray Window";
            case "SCAN" -> "Open Disease Scanner";
            case "ALERTS" -> "View Alerts";
            case "IRRIGATION" -> "Open Irrigation";
            case "SCHEMES" -> "Open Schemes & MSP";
            case "LOSS" -> "Open Loss Report";
            case "EQUIPMENT" -> "Open Equipment & Pool";
            case "TODAY" -> "Open Today Home";
            case "ASSISTANT" -> "Open AI Farm Bot";
            default -> "Open Dashboard";
        };
    }

    private String replyScanner(String lang) {
        if ("hi".equals(lang)) return "आप पत्ती की फोटो खींचकर तुरंत रोग जांच कर सकते हैं। नीचे बटन दबाकर स्कैनर खोलें।";
        if ("te".equals(lang)) return "మీరు ఆకు ఫోటో తీసి వెంటనే వ్యాధిని గుర్తించవచ్చు. కింది బటన్‌తో స్కానర్ తెరవండి.";
        return "You can take or upload a leaf photo to detect diseases. Tap below to open the Disease Scanner.";
    }

    private String replyWeather(String farmName, String temp, String summary, String lang) {
        if ("hi".equals(lang)) return farmName + " का तापमान " + temp + " है। " + (summary != null ? summary : "");
        if ("te".equals(lang)) return farmName + " ఉష్ణోగ్రత " + temp + ". " + (summary != null ? summary : "");
        return "Weather for " + farmName + " is " + temp + ". " + (summary != null ? summary : "");
    }

    private String replyNoFarmWeather(String lang) {
        if ("hi".equals(lang)) return "मौसम देखने के लिए पहले अपने खेत का स्थान जोड़ें।";
        if ("te".equals(lang)) return "వాతావరణం చూడటానికి ముందుగా మీ పొలం వివరాలు నమోదు చేయండి.";
        return "Please add a farm location first to fetch your local weather forecast.";
    }

    private String replyAlerts(long urgent, long active, String lang) {
        if ("hi".equals(lang)) return "आपके पास " + urgent + " तत्काल और कुल " + active + " सक्रिय अलर्ट हैं।";
        if ("te".equals(lang)) return "మీకు " + urgent + " అత్యవసర మరియు మొత్తం " + active + " అలర్ట్‌లు ఉన్నాయి.";
        return "You have " + urgent + " urgent alerts and " + active + " total active alerts.";
    }

    private String replyIrrigation(String lang) {
        if ("hi".equals(lang)) return "सिंचाई पृष्ठ पर अपनी अगली सिंचाई तिथि और मौसम आधारित सलाह देखें।";
        if ("te".equals(lang)) return "నీటిపారుదల పేజీలో మీ తదుపరి నీటి తడి తేదీ మరియు వాతావరణ సలహా చూడండి.";
        return "Opening Irrigation schedules and moisture reminders.";
    }

    private String replySchemes(String lang) {
        if ("hi".equals(lang)) return "सरकारी योजनाओं, पात्रता और सत्यापित स्रोतों की जांच करने के लिए योजना पृष्ठ पर जाएं।";
        if ("te".equals(lang)) return "ప్రభుత్వ పథకాలు మరియు అర్హత వివరాలను తనిఖీ చేయడానికి పథకాల పేజీని తెరవండి.";
        return "Open Schemes & MSP to check scheme eligibility and official portal links.";
    }

    private String replyLoss(String lang) {
        if ("hi".equals(lang)) return "फसल नुकसान फोटो और जीपीएस प्रमाण के साथ रिपोर्ट बनाने के लिए नुकसान रिपोर्ट खोलें।";
        if ("te".equals(lang)) return "పంట నష్టం ఫోటోలు మరియు GPS ఆధారంతో నివేదిక తయారు చేయడానికి నష్ట నివేదిక తెరవండి.";
        return "Open Crop Loss Report to document geo-tagged field damage.";
    }

    private String replyEquipment(String lang) {
        if ("hi".equals(lang)) return "किराये के ट्रैक्टर, ड्रोन और साझा परिवहन देखने के लिए उपकरण बाजार खोलें।";
        if ("te".equals(lang)) return "అద్దె ట్రాక్టర్లు మరియు సామాగ్రి పూలింగ్ చూడటానికి యంత్రాల పేజీ తెరవండి.";
        return "Open Equipment & Harvest Pool to browse nearby rentals or share transport.";
    }

    private String replyToday(String lang) {
        if ("hi".equals(lang)) return "आज के मुख्य कृषि कार्य और सारांश होम पेज पर दिखाए जा रहे हैं।";
        if ("te".equals(lang)) return "ఈరోజు ముఖ్యమైన వ్యవసాయ పనులు హోమ్ పేజీలో ఉన్నాయి.";
        return "Showing your Today hub with quick voice actions and farm status.";
    }
}
