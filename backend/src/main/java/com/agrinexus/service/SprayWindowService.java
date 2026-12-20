package com.agrinexus.service;

import com.agrinexus.config.SprayWindowProperties;
import com.agrinexus.dto.SprayWindowResponse;
import com.agrinexus.dto.SprayWindowResponse.HourlySlot;
import com.agrinexus.dto.SprayWindowResponse.RecommendedBlock;
import com.agrinexus.entity.Farm;
import com.agrinexus.entity.User;
import com.agrinexus.service.OpenMeteoClient.HourlyForecastPoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Evaluates 72-hour weather-based spray timing windows using configurable agronomic heuristics.
 * Provides timing guidance only — never recommends specific chemicals or dosages.
 */
@Service
public class SprayWindowService {

    private static final Logger log = LoggerFactory.getLogger(SprayWindowService.class);
    private static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter IST_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'IST'");

    private final OpenMeteoClient openMeteoClient;
    private final FarmService farmService;
    private final LocalizationService localizationService;
    private final SprayWindowProperties props;

    public SprayWindowService(OpenMeteoClient openMeteoClient,
                              FarmService farmService,
                              LocalizationService localizationService,
                              SprayWindowProperties props) {
        this.openMeteoClient = openMeteoClient;
        this.farmService = farmService;
        this.localizationService = localizationService;
        this.props = props;
    }

    public SprayWindowResponse getSprayWindowForUser(User user, Long farmId, String crop, String lang) {
        String code = localizationService.normalizeLang(lang);
        Farm farm = resolveTargetFarm(user, farmId);
        if (farm == null) {
            return buildNoFarmResponse(crop, code);
        }

        Double lat = farm.getLatitude();
        Double lon = farm.getLongitude();
        if ((lat == null || lon == null) && farm.getLocation() != null && !farm.getLocation().isBlank()) {
            try {
                OpenMeteoClient.GeoPoint resolved = openMeteoClient.geocode(farm.getLocation());
                if (resolved != null) {
                    lat = resolved.latitude();
                    lon = resolved.longitude();
                    farmService.updateCoordinates(farm, lat, lon);
                }
            } catch (Exception ex) {
                log.warn("Geocoding failed while computing spray window for farm {}: {}", farm.getId(), ex.getMessage());
            }
        }

        boolean fallbackUsed = false;
        String source = "OPEN_METEO_HOURLY";
        List<HourlyForecastPoint> hourlyPoints;

        if (lat == null || lon == null) {
            fallbackUsed = true;
            source = "FALLBACK_BASELINE";
            hourlyPoints = buildFallbackHourlyPoints(ZonedDateTime.now(IST_ZONE).toLocalDateTime());
        } else {
            try {
                hourlyPoints = openMeteoClient.fetchHourlyForecast(lat, lon);
                if (hourlyPoints == null || hourlyPoints.isEmpty()) {
                    fallbackUsed = true;
                    source = "FALLBACK_BASELINE";
                    hourlyPoints = buildFallbackHourlyPoints(ZonedDateTime.now(IST_ZONE).toLocalDateTime());
                }
            } catch (Exception ex) {
                log.warn("Hourly forecast unavailable for farm {}: {}", farm.getId(), ex.getMessage());
                fallbackUsed = true;
                source = "FALLBACK_BASELINE";
                hourlyPoints = buildFallbackHourlyPoints(ZonedDateTime.now(IST_ZONE).toLocalDateTime());
            }
        }

        SprayWindowResponse response = evaluateHourlyWindows(
                hourlyPoints,
                crop,
                code,
                ZonedDateTime.now(IST_ZONE).toLocalDateTime(),
                fallbackUsed
        );
        response.setFarmId(farm.getId());
        response.setFarmName(farm.getFarmName());
        response.setLocation(farm.getLocation());
        response.setSource(source);
        return response;
    }

    public SprayWindowResponse evaluateHourlyWindows(List<HourlyForecastPoint> points,
                                                     String crop,
                                                     String lang,
                                                     LocalDateTime nowIst,
                                                     boolean fallbackUsed) {
        String code = localizationService.normalizeLang(lang);
        int maxSlots = Math.min(72, points.size());
        List<HourlySlot> slots = new ArrayList<>(maxSlots);

        for (int i = 0; i < maxSlots; i++) {
            HourlyForecastPoint p = points.get(i);
            slots.add(evaluateSingleSlot(p, points, i, code));
        }

        List<HourlySlot> futureSlots = slots.stream()
                .filter(s -> isSlotAtOrAfterCurrentHour(s.getTimeIso(), nowIst))
                .toList();
        if (futureSlots.isEmpty()) {
            futureSlots = slots;
        }

        HourlySlot current = futureSlots.isEmpty() ? null : futureSlots.get(0);
        String currentStatus = current != null ? current.getStatus() : "YELLOW";
        List<RecommendedBlock> blocks = buildRecommendedBlocks(futureSlots, code);
        String rainTomorrowAnswer = buildRainTomorrowAnswer(futureSlots, blocks, nowIst.toLocalDate(), code);
        String summary = buildSummary(current, blocks, crop, fallbackUsed, code);

        SprayWindowResponse response = new SprayWindowResponse();
        response.setCrop(crop != null && !crop.isBlank() ? crop.trim() : null);
        response.setCurrentStatus(currentStatus);
        response.setCurrentIcon(iconForStatus(currentStatus));
        response.setCurrentStatusLabel(labelForStatus(currentStatus, code));
        response.setSummary(summary);
        response.setRainTomorrowAnswer(rainTomorrowAnswer);
        response.setDisclaimer(disclaimer(code));
        response.setFallbackUsed(fallbackUsed);
        response.setSource(fallbackUsed ? "FALLBACK_BASELINE" : "OPEN_METEO_HOURLY");
        response.setGeneratedAtIst(nowIst.atZone(IST_ZONE).format(IST_FORMATTER));
        response.setRecommendedWindows(blocks);
        response.setHourlySlots(slots);
        return response;
    }

    private HourlySlot evaluateSingleSlot(HourlyForecastPoint p, List<HourlyForecastPoint> allPoints, int idx, String lang) {
        double rainMm = p.precipitationMm() != null ? p.precipitationMm() : 0.0;
        int rainProb = p.rainProbabilityPercent() != null ? p.rainProbabilityPercent() : 0;
        double wind = p.windSpeedKmh() != null ? p.windSpeedKmh() : 0.0;
        double temp = p.temperatureC() != null ? p.temperatureC() : 25.0;
        double humidity = p.humidityPercent() != null ? p.humidityPercent() : 60.0;

        boolean hasRed = false;
        boolean hasYellow = false;
        List<String> reasons = new ArrayList<>();

        if (rainMm >= props.getRainMmAvoid() || rainProb >= props.getRainProbAvoidPercent()) {
            hasRed = true;
            reasons.add(reasonRainNow(rainProb, rainMm, lang));
        } else if (rainProb >= props.getRainProbCautionPercent()) {
            hasYellow = true;
            reasons.add(reasonRainChance(rainProb, lang));
        }

        // Washout lookahead: avoid spraying if heavy rain arrives within lookahead window
        if (!hasRed) {
            int lookaheadEnd = Math.min(allPoints.size(), idx + 1 + props.getWashoutLookaheadHours());
            for (int j = idx + 1; j < lookaheadEnd; j++) {
                HourlyForecastPoint next = allPoints.get(j);
                double nextMm = next.precipitationMm() != null ? next.precipitationMm() : 0.0;
                int nextProb = next.rainProbabilityPercent() != null ? next.rainProbabilityPercent() : 0;
                if (nextMm >= props.getRainMmAvoid() || nextProb >= props.getRainProbAvoidPercent()) {
                    hasRed = true;
                    reasons.add(reasonRainLookahead(j - idx, lang));
                    break;
                }
            }
        }

        if (wind > props.getWindAvoidKmh()) {
            hasRed = true;
            reasons.add(reasonHighWind(wind, lang));
        } else if (wind >= props.getWindCautionKmh()) {
            hasYellow = true;
            reasons.add(reasonModerateWind(wind, lang));
        }

        if (temp > props.getTempMaxAvoidC() || temp < props.getTempMinAvoidC()) {
            hasRed = true;
            reasons.add(reasonExtremeTemp(temp, lang));
        } else if (humidity < props.getHumidityMinCautionPercent()) {
            hasYellow = true;
            reasons.add(reasonLowHumidity(humidity, lang));
        }

        String status = hasRed ? "RED" : (hasYellow ? "YELLOW" : "GREEN");
        if (reasons.isEmpty()) {
            reasons.add(reasonCalmConditions(lang));
        }

        HourlySlot slot = new HourlySlot();
        slot.setTimeIso(p.timeIso());
        slot.setStatus(status);
        slot.setIcon(iconForStatus(status));
        slot.setStatusLabel(labelForStatus(status, lang));
        slot.setTemperatureC(p.temperatureC());
        slot.setHumidityPercent(p.humidityPercent());
        slot.setPrecipitationMm(rainMm);
        slot.setRainProbabilityPercent(rainProb);
        slot.setWindSpeedKmh(p.windSpeedKmh());
        slot.setReasons(reasons);
        return slot;
    }

    private List<RecommendedBlock> buildRecommendedBlocks(List<HourlySlot> futureSlots, String lang) {
        List<RecommendedBlock> blocks = collectBlocksForStatus(futureSlots, "GREEN", 2, lang);
        if (blocks.isEmpty()) {
            blocks = collectBlocksForStatus(futureSlots, "YELLOW", 2, lang);
        }
        return blocks.stream().limit(4).toList();
    }

    private List<RecommendedBlock> collectBlocksForStatus(List<HourlySlot> slots, String targetStatus, int minLen, String lang) {
        List<RecommendedBlock> blocks = new ArrayList<>();
        int start = -1;
        for (int i = 0; i < slots.size(); i++) {
            HourlySlot s = slots.get(i);
            boolean daylightPreferred = isPracticalSprayHour(s.getTimeIso());
            if (targetStatus.equals(s.getStatus()) && daylightPreferred) {
                if (start == -1) start = i;
            } else {
                if (start != -1 && (i - start) >= minLen) {
                    blocks.add(toBlock(slots.get(start), slots.get(i - 1), i - start, targetStatus, lang));
                }
                start = -1;
            }
        }
        if (start != -1 && (slots.size() - start) >= minLen) {
            blocks.add(toBlock(slots.get(start), slots.get(slots.size() - 1), slots.size() - start, targetStatus, lang));
        }
        return blocks;
    }

    private RecommendedBlock toBlock(HourlySlot start, HourlySlot end, int count, String status, String lang) {
        RecommendedBlock b = new RecommendedBlock();
        b.setStartTimeIso(start.getTimeIso());
        b.setEndTimeIso(end.getTimeIso());
        b.setStatus(status);
        b.setIcon(iconForStatus(status));
        b.setStatusLabel(labelForStatus(status, lang));
        b.setHoursCount(count);
        b.setNote("GREEN".equals(status) ? blockNoteGreen(count, lang) : blockNoteYellow(count, lang));
        return b;
    }

    private String buildRainTomorrowAnswer(List<HourlySlot> futureSlots,
                                           List<RecommendedBlock> blocks,
                                           LocalDate todayIst,
                                           String lang) {
        LocalDate tomorrow = todayIst.plusDays(1);
        List<HourlySlot> tomorrowSlots = futureSlots.stream()
                .filter(s -> s.getTimeIso() != null && s.getTimeIso().startsWith(tomorrow.toString()))
                .toList();

        boolean rainTomorrow = tomorrowSlots.stream().anyMatch(s ->
                (s.getPrecipitationMm() != null && s.getPrecipitationMm() >= props.getRainMmAvoid()) ||
                        (s.getRainProbabilityPercent() != null && s.getRainProbabilityPercent() >= props.getRainProbAvoidPercent())
        );

        RecommendedBlock firstGreen = blocks.stream()
                .filter(b -> "GREEN".equals(b.getStatus()))
                .findFirst()
                .orElse(blocks.isEmpty() ? null : blocks.get(0));

        String windowText = firstGreen != null
                ? formatWindowLabel(firstGreen.getStartTimeIso(), firstGreen.getEndTimeIso())
                : null;

        if ("hi".equals(lang)) {
            if (rainTomorrow) {
                return windowText != null
                        ? "कल बारिश की संभावना है। बारिश से धुलने से बचने के लिए सुरक्षित समय (" + windowText + ") चुनें, या बारिश रुकने और पत्तियां सूखने तक प्रतीक्षा करें।"
                        : "कल बारिश की संभावना है। अगले 72 घंटों में अभी कोई स्पष्ट सूखा छिड़काव समय नहीं दिख रहा—कृपया बारिश थमने तक प्रतीक्षा करें।";
            }
            return windowText != null
                    ? "कल भारी बारिश का बड़ा खतरा नहीं दिख रहा, फिर भी अगर बारिश होती है तो बारिश से कम से कम 6 घंटे पहले (" + windowText + ") छिड़काव करें।"
                    : "कल हल्की मौसमी सावधानी बरतें; तेज हवा या संभावित बारिश टालकर शांत सुबह या शाम चुनें।";
        }
        if ("te".equals(lang)) {
            if (rainTomorrow) {
                return windowText != null
                        ? "రేపు వర్షం పడే అవకాశం ఉంది. మందు కొట్టుకుపోకుండా ఉండటానికి సురక్షిత సమయం (" + windowText + ") ఎంచుకోండి, లేదా వర్షం ఆగి ఆకులు ఆరేవరకు వేచి ఉండండి."
                        : "రేపు వర్షం పడే అవకాశం ఉంది. రాబోయే 72 గంటల్లో పూర్తిగా సురక్షిత సమయం లేదు—దయచేసి వర్షం తగ్గే వరకు వేచి ఉండండి.";
            }
            return windowText != null
                    ? "రేపు పెద్ద వర్ష సూచన లేదు; ఒకవేళ వర్షం వస్తే కనీసం 6 గంటల ముందు (" + windowText + ") పిచికారీ చేయడం సురక్షితం."
                    : "రేపు గాలి మరియు వర్షాన్ని గమనించి ప్రశాంతమైన ఉదయం లేదా సాయంత్రం సమయంలోనే పిచికారీ చేయండి.";
        }
        if (rainTomorrow) {
            return windowText != null
                    ? "Rain is expected tomorrow. To avoid wash-off, use the safe window (" + windowText + "), or wait until rain stops and leaves dry."
                    : "Rain is expected tomorrow and no clear dry 72-hour window is open yet. Wait until showers pass and foliage dries.";
        }
        return windowText != null
                ? "Tomorrow looks mostly dry, but if rain arrives later, spray at least 6 hours before rain during " + windowText + "."
                : "Watch local showers and choose calm morning or late-afternoon hours before rain arrives.";
    }

    private String buildSummary(HourlySlot current, List<RecommendedBlock> blocks, String crop, boolean fallbackUsed, String lang) {
        String cropPrefix = (crop != null && !crop.isBlank()) ? crop.trim() + ": " : "";
        String nextWindow = blocks.isEmpty() ? null : formatWindowLabel(blocks.get(0).getStartTimeIso(), blocks.get(0).getEndTimeIso());
        String status = current != null ? current.getStatus() : "YELLOW";

        if ("hi".equals(lang)) {
            String base = switch (status) {
                case "GREEN" -> cropPrefix + "अभी छिड़काव के लिए अनुकूल मौसम है।";
                case "RED" -> cropPrefix + "अभी छिड़काव न करें (बारिश, तेज हवा या अधिक गर्मी का जोखिम)।";
                default -> cropPrefix + "सावधानी से छिड़काव करें; हल्की हवा या बदलते मौसम की जांच करें।";
            };
            if (nextWindow != null) base += " अगला सर्वोत्तम समय: " + nextWindow + "।";
            if (fallbackUsed) base += " (ऑफ़लाइन मौसमी अनुमान)";
            return base;
        }
        if ("te".equals(lang)) {
            String base = switch (status) {
                case "GREEN" -> cropPrefix + "ఇప్పుడు పిచికారీ చేయడానికి అనుకూలమైన వాతావరణం ఉంది.";
                case "RED" -> cropPrefix + "ఇప్పుడు పిచికారీ చేయవద్దు (వర్షం, బలమైన గాలి లేదా ఎక్కువ వేడి ప్రమాదం).";
                default -> cropPrefix + "జాగ్రత్తగా పిచికారీ చేయండి; గాలి లేదా తేమ పరిస్థితులను పరిశీలించండి.";
            };
            if (nextWindow != null) base += " తదుపరి ఉత్తమ సమయం: " + nextWindow + ".";
            if (fallbackUsed) base += " (ఆఫ్‌లైన్ అంచనా)";
            return base;
        }
        String base = switch (status) {
            case "GREEN" -> cropPrefix + "Current weather conditions are suitable for spraying.";
            case "RED" -> cropPrefix + "Avoid spraying right now due to rain, high wind drift, or heat risk.";
            default -> cropPrefix + "Spray only with caution due to moderate wind, humidity, or rain chance.";
        };
        if (nextWindow != null) base += " Next recommended window: " + nextWindow + ".";
        if (fallbackUsed) base += " (Using offline baseline estimate.)";
        return base;
    }

    private Farm resolveTargetFarm(User user, Long farmId) {
        if (farmId != null) {
            return farmService.getFarmByIdAndUser(farmId, user);
        }
        List<Farm> farms = farmService.getFarmsByUser(user);
        return farms.isEmpty() ? null : farms.get(0);
    }

    private SprayWindowResponse buildNoFarmResponse(String crop, String lang) {
        SprayWindowResponse res = new SprayWindowResponse();
        res.setCrop(crop);
        res.setCurrentStatus("YELLOW");
        res.setCurrentIcon("alert-triangle");
        res.setCurrentStatusLabel(labelForStatus("YELLOW", lang));
        res.setFallbackUsed(true);
        res.setSource("NO_FARM_REGISTERED");
        res.setGeneratedAtIst(ZonedDateTime.now(IST_ZONE).format(IST_FORMATTER));
        res.setRecommendedWindows(List.of());
        res.setHourlySlots(List.of());
        res.setDisclaimer(disclaimer(lang));

        if ("hi".equals(lang)) {
            res.setSummary("अपने खेत के स्थान के आधार पर सटीक छिड़काव समय देखने के लिए पहले एक खेत जोड़ें।");
            res.setRainTomorrowAnswer("खेत का स्थान जोड़ने के बाद बारिश-पूर्व सुरक्षित छिड़काव समय दिखाया जाएगा।");
        } else if ("te".equals(lang)) {
            res.setSummary("మీ పొలం స్థానం ఆధారంగా పిచికారీ సమయాన్ని చూడటానికి ముందుగా ఒక పొలం వివరాలు నమోదు చేయండి.");
            res.setRainTomorrowAnswer("పొలం స్థానం చేర్చిన తర్వాత వర్షానికి ముందు సురక్షిత పిచికారీ సమయం చూపబడుతుంది.");
        } else {
            res.setSummary("Add a farm with a village or location first to see localized 72-hour spray windows.");
            res.setRainTomorrowAnswer("Register your farm location to get rain-safe spray timing guidance.");
        }
        return res;
    }

    private List<HourlyForecastPoint> buildFallbackHourlyPoints(LocalDateTime startIst) {
        List<HourlyForecastPoint> points = new ArrayList<>(72);
        LocalDateTime base = startIst.withMinute(0).withSecond(0).withNano(0);
        for (int i = 0; i < 72; i++) {
            LocalDateTime t = base.plusHours(i);
            int hour = t.getHour();
            double temp = (hour >= 11 && hour <= 15) ? 33.0 : 25.0;
            double wind = (hour >= 11 && hour <= 15) ? 12.0 : 7.0;
            points.add(new HourlyForecastPoint(
                    t.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                    temp,
                    60.0,
                    0.0,
                    10,
                    wind,
                    1
            ));
        }
        return points;
    }

    private boolean isSlotAtOrAfterCurrentHour(String timeIso, LocalDateTime nowIst) {
        try {
            LocalDateTime dt = LocalDateTime.parse(timeIso);
            return !dt.isBefore(nowIst.withMinute(0).withSecond(0).withNano(0));
        } catch (Exception e) {
            return true;
        }
    }

    private boolean isPracticalSprayHour(String timeIso) {
        try {
            int hour = LocalDateTime.parse(timeIso).getHour();
            return (hour >= 5 && hour <= 10) || (hour >= 16 && hour <= 19);
        } catch (Exception e) {
            return true;
        }
    }

    private String formatWindowLabel(String startIso, String endIso) {
        try {
            LocalDateTime s = LocalDateTime.parse(startIso);
            LocalDateTime e = LocalDateTime.parse(endIso);
            return s.format(DateTimeFormatter.ofPattern("dd MMM HH:mm")) + "–" + e.format(DateTimeFormatter.ofPattern("HH:mm"));
        } catch (Exception ex) {
            return startIso + " - " + endIso;
        }
    }

    private String iconForStatus(String status) {
        return switch (status) {
            case "GREEN" -> "check-circle";
            case "RED" -> "ban";
            default -> "alert-triangle";
        };
    }

    private String labelForStatus(String status, String lang) {
        if ("hi".equals(lang)) {
            return switch (status) {
                case "GREEN" -> "सुरक्षित समय";
                case "RED" -> "बचें / न छिड़कें";
                default -> "सावधानी बरतें";
            };
        }
        if ("te".equals(lang)) {
            return switch (status) {
                case "GREEN" -> "సురక్షిత సమయం";
                case "RED" -> "పిచికారీ వద్దు";
                default -> "జాగ్రత్త అవసరం";
            };
        }
        return switch (status) {
            case "GREEN" -> "Safe to spray";
            case "RED" -> "Avoid spraying";
            default -> "Caution advised";
        };
    }

    private String disclaimer(String lang) {
        if ("hi".equals(lang)) {
            return "केवल मौसम आधारित सामान्य समय मार्गदर्शन। यहां कोई रसायन नाम या मात्रा नहीं बताई जाती; हमेशा उत्पाद लेबल और कृषि अधिकारी की सलाह लें।";
        }
        if ("te".equals(lang)) {
            return "ఇది కేవలం వాతావరణ ఆధారిత సమయ సూచన మాత్రమే. మందు పేర్లు లేదా మోతాదు ఇవ్వబడవు; ఎల్లప్పుడూ ప్యాకెట్ సూచనలు మరియు వ్యవసాయ అధికారి సలహా పాటించండి.";
        }
        return "Weather-based timing guidance only. No chemical names or dosages are prescribed; always follow product labels and local agriculture officer advice.";
    }

    private String reasonRainNow(int prob, double mm, String lang) {
        if ("hi".equals(lang)) return "बारिश का जोखिम (" + prob + "%, " + String.format("%.1f", mm) + " मिमी)";
        if ("te".equals(lang)) return "వర్షం ప్రమాదం (" + prob + "%, " + String.format("%.1f", mm) + " మి.మీ)";
        return "Rain risk (" + prob + "%, " + String.format("%.1f", mm) + " mm)";
    }

    private String reasonRainChance(int prob, String lang) {
        if ("hi".equals(lang)) return "हल्की बारिश की संभावना (" + prob + "%)";
        if ("te".equals(lang)) return "తేలికపాటి వర్షం అవకాశం (" + prob + "%)";
        return "Moderate rain chance (" + prob + "%)";
    }

    private String reasonRainLookahead(int hoursAhead, String lang) {
        if ("hi".equals(lang)) return hoursAhead + " घंटे के भीतर बारिश से धुलने का खतरा";
        if ("te".equals(lang)) return hoursAhead + " గంటల్లో వర్షంతో మందు కొట్టుకుపోయే ప్రమాదం";
        return "Wash-off risk: rain expected within " + hoursAhead + "h";
    }

    private String reasonHighWind(double wind, String lang) {
        if ("hi".equals(lang)) return "तेज़ हवा (" + Math.round(wind) + " किमी/घं) — छिड़काव उड़ने का डर";
        if ("te".equals(lang)) return "బలమైన గాలి (" + Math.round(wind) + " కి.మీ/గం) — మందు పక్కకు కొట్టుకుపోవచ్చు";
        return "High wind drift risk (" + Math.round(wind) + " km/h)";
    }

    private String reasonModerateWind(double wind, String lang) {
        if ("hi".equals(lang)) return "मध्यम हवा (" + Math.round(wind) + " किमी/घं)";
        if ("te".equals(lang)) return "మధ్యస్థ గాలి (" + Math.round(wind) + " కి.మీ/గం)";
        return "Moderate breeze (" + Math.round(wind) + " km/h)";
    }

    private String reasonExtremeTemp(double temp, String lang) {
        if ("hi".equals(lang)) return "अत्यधिक तापमान (" + Math.round(temp) + "°C)";
        if ("te".equals(lang)) return "అధిక లేదా తక్కువ ఉష్ణోగ్రత (" + Math.round(temp) + "°C)";
        return "Unfavorable temperature (" + Math.round(temp) + "°C)";
    }

    private String reasonLowHumidity(double humidity, String lang) {
        if ("hi".equals(lang)) return "कम नमी (" + Math.round(humidity) + "%) — तेज़ वाष्पीकरण";
        if ("te".equals(lang)) return "తక్కువ తేమ (" + Math.round(humidity) + "%) — త్వరగా ఆవిరయ్యే అవకాశం";
        return "Low humidity (" + Math.round(humidity) + "%) increases evaporation";
    }

    private String reasonCalmConditions(String lang) {
        if ("hi".equals(lang)) return "शांत हवा, बारिश नहीं और उपयुक्त तापमान";
        if ("te".equals(lang)) return "నిలకడైన గాలి, వర్షం లేదు మరియు అనుకూల ఉష్ణోగ్రత";
        return "Calm wind, dry foliage, and mild temperature";
    }

    private String blockNoteGreen(int hours, String lang) {
        if ("hi".equals(lang)) return hours + " घंटे की सुरक्षित छिड़काव अवधि";
        if ("te".equals(lang)) return hours + " గంటల సురక్షిత పిచికారీ సమయం";
        return hours + "-hour clear spray window";
    }

    private String blockNoteYellow(int hours, String lang) {
        if ("hi".equals(lang)) return hours + " घंटे की सावधानी अवधि (सर्वोत्तम उपलब्ध)";
        if ("te".equals(lang)) return hours + " గంటల జాగ్రత్త సమయం (అందుబాటులో ఉన్న ఉత్తమం)";
        return hours + "-hour caution window (best available)";
    }
}
