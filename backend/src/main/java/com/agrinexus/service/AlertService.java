package com.agrinexus.service;

import com.agrinexus.dto.AlertDtos.AlertItem;
import com.agrinexus.dto.AlertDtos.AlertsListResponse;
import com.agrinexus.dto.AlertDtos.DailyBriefResponse;
import com.agrinexus.dto.SprayWindowResponse;
import com.agrinexus.dto.WeatherResponse;
import com.agrinexus.entity.*;
import com.agrinexus.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class AlertService {

    private static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter IST_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'IST'");

    private final FarmService farmService;
    private final CropRepository cropRepository;
    private final IrrigationInformationRepository irrigationRepository;
    private final CropImageAnalysisRepository scanRepository;
    private final ExpertQueryRepository expertQueryRepository;
    private final AlertDismissalRepository dismissalRepository;
    private final EquipmentBookingRepository equipmentBookingRepository;
    private final SprayWindowService sprayWindowService;
    private final WeatherService weatherService;
    private final LocalizationService localizationService;
    private final List<SchemeAlertSource> schemeAlertSources;

    public AlertService(FarmService farmService,
                        CropRepository cropRepository,
                        IrrigationInformationRepository irrigationRepository,
                        CropImageAnalysisRepository scanRepository,
                        ExpertQueryRepository expertQueryRepository,
                        AlertDismissalRepository dismissalRepository,
                        EquipmentBookingRepository equipmentBookingRepository,
                        SprayWindowService sprayWindowService,
                        WeatherService weatherService,
                        LocalizationService localizationService,
                        List<SchemeAlertSource> schemeAlertSources) {
        this.farmService = farmService;
        this.cropRepository = cropRepository;
        this.irrigationRepository = irrigationRepository;
        this.scanRepository = scanRepository;
        this.expertQueryRepository = expertQueryRepository;
        this.dismissalRepository = dismissalRepository;
        this.equipmentBookingRepository = equipmentBookingRepository;
        this.sprayWindowService = sprayWindowService;
        this.weatherService = weatherService;
        this.localizationService = localizationService;
        this.schemeAlertSources = schemeAlertSources != null ? schemeAlertSources : List.of();
    }

    @Transactional(readOnly = true)
    public AlertsListResponse getAlertsForUser(User user, String lang, boolean includeDismissed) {
        String code = localizationService.normalizeLang(lang);
        LocalDate today = LocalDate.now(IST_ZONE);

        Set<String> dismissedKeys = new HashSet<>();
        for (AlertDismissal d : dismissalRepository.findByUser(user)) {
            if (d.getExpiresAt() == null || d.getExpiresAt().isAfter(LocalDateTime.now(IST_ZONE))) {
                dismissedKeys.add(d.getAlertKey());
            }
        }

        List<AlertItem> allAlerts = new ArrayList<>();
        collectFarmAndIrrigationAlerts(user, today, code, allAlerts);
        collectCropHarvestAlerts(user, today, code, allAlerts);
        collectSprayAlert(user, today, code, allAlerts);
        collectScanAlerts(user, today, code, allAlerts);
        collectExpertAlerts(user, code, allAlerts);
        collectEquipmentBookingAlerts(user, today, code, allAlerts);
        for (SchemeAlertSource source : schemeAlertSources) {
            List<AlertItem> schemeAlerts = source.buildUpcomingSchemeAlerts(user, code);
            if (schemeAlerts != null) {
                allAlerts.addAll(schemeAlerts);
            }
        }

        for (AlertItem item : allAlerts) {
            item.setDismissed(dismissedKeys.contains(item.getAlertKey()));
        }

        allAlerts.sort(Comparator.comparingInt((AlertItem a) -> severityOrder(a.getSeverity()))
                .thenComparing(a -> a.getDueDate() != null ? a.getDueDate() : today.plusYears(10)));

        long urgentCount = allAlerts.stream().filter(a -> !a.isDismissed() && "RED".equals(a.getSeverity())).count();
        long cautionCount = allAlerts.stream().filter(a -> !a.isDismissed() && "YELLOW".equals(a.getSeverity())).count();
        long activeCount = allAlerts.stream().filter(a -> !a.isDismissed()).count();
        long dismissedCount = allAlerts.stream().filter(AlertItem::isDismissed).count();

        List<AlertItem> visible = includeDismissed
                ? allAlerts
                : allAlerts.stream().filter(a -> !a.isDismissed()).toList();

        AlertsListResponse res = new AlertsListResponse();
        res.setAlerts(visible);
        res.setUrgentCount(urgentCount);
        res.setCautionCount(cautionCount);
        res.setActiveCount(activeCount);
        res.setDismissedCount(dismissedCount);
        res.setGeneratedAtIst(ZonedDateTime.now(IST_ZONE).format(IST_FMT));
        return res;
    }

    @Transactional
    public AlertDismissal dismissAlert(User user, String alertKey) {
        String cleanKey = alertKey.trim();
        Optional<AlertDismissal> existing = dismissalRepository.findByUserAndAlertKey(user, cleanKey);
        if (existing.isPresent()) {
            return existing.get();
        }
        AlertDismissal dismissal = new AlertDismissal(
                user,
                cleanKey,
                LocalDateTime.now(IST_ZONE),
                LocalDateTime.now(IST_ZONE).plusDays(7)
        );
        return dismissalRepository.save(dismissal);
    }

    @Transactional(readOnly = true)
    public DailyBriefResponse getDailyBrief(User user, Long farmId, String lang) {
        String code = localizationService.normalizeLang(lang);
        LocalDate today = LocalDate.now(IST_ZONE);

        List<Farm> farms = farmService.getFarmsByUser(user);
        Farm targetFarm = null;
        if (farmId != null) {
            targetFarm = farmService.getFarmByIdAndUser(farmId, user);
        } else if (!farms.isEmpty()) {
            targetFarm = farms.get(0);
        }

        String weatherLine;
        if (targetFarm != null) {
            WeatherResponse weather = weatherService.getWeatherForFarm(targetFarm);
            Double temp = weather.getCurrent() != null ? weather.getCurrent().getTemperatureC() : null;
            Double rain = weather.getCurrent() != null ? weather.getCurrent().getPrecipitationMm() : null;
            weatherLine = buildWeatherLine(targetFarm.getFarmName(), temp, rain, code);
        } else {
            weatherLine = buildNoFarmWeatherLine(code);
        }

        SprayWindowResponse spray = sprayWindowService.getSprayWindowForUser(
                user, targetFarm != null ? targetFarm.getId() : null, null, code);

        AlertsListResponse alerts = getAlertsForUser(user, code, false);
        long schemeCount = alerts.getAlerts().stream()
                .filter(a -> "SCHEME".equals(a.getSource()))
                .count();

        String alertsLine = buildAlertsLine(alerts.getUrgentCount(), alerts.getCautionCount(), code);
        String schemesLine = buildSchemesLine(schemeCount, code);
        String spokenText = String.join(" ", List.of(weatherLine, spray.getSummary(), alertsLine, schemesLine)).trim();

        DailyBriefResponse brief = new DailyBriefResponse();
        brief.setLang(code);
        brief.setDateIst(today.toString());
        brief.setWeatherLine(weatherLine);
        brief.setSprayStatus(spray.getCurrentStatus());
        brief.setSprayLine(spray.getSummary());
        brief.setAlertsLine(alertsLine);
        brief.setSchemesLine(schemesLine);
        brief.setUrgentAlertsCount(alerts.getUrgentCount());
        brief.setUpcomingSchemeCount(schemeCount);
        brief.setTopAlerts(alerts.getAlerts().stream().limit(4).toList());
        brief.setSpokenText(spokenText);
        return brief;
    }

    private void collectFarmAndIrrigationAlerts(User user, LocalDate today, String lang, List<AlertItem> out) {
        List<Farm> farms = farmService.getFarmsByUser(user);
        if (farms.isEmpty()) {
            out.add(new AlertItem(
                    "onboarding:add-farm",
                    "YELLOW",
                    "alert-triangle",
                    severityLabel("YELLOW", lang),
                    "IRRIGATION",
                    titleAddFarm(lang),
                    msgAddFarm(lang),
                    today,
                    "/farmer/farms",
                    false
            ));
            return;
        }
        for (Farm farm : farms) {
            List<IrrigationInformation> plans = irrigationRepository.findByFarmId(farm.getId());
            for (IrrigationInformation plan : plans) {
                if (plan.getNextIrrigationDate() == null) continue;
                long days = ChronoUnit.DAYS.between(today, plan.getNextIrrigationDate());
                if (days <= 0) {
                    out.add(new AlertItem(
                            "irrigation:due:" + plan.getId() + ":" + plan.getNextIrrigationDate(),
                            "RED",
                            "droplet",
                            severityLabel("RED", lang),
                            "IRRIGATION",
                            titleIrrigationDue(farm.getFarmName(), lang),
                            msgIrrigationDue(farm.getFarmName(), plan.getNextIrrigationDate(), lang),
                            plan.getNextIrrigationDate(),
                            "/farmer/irrigation",
                            false
                    ));
                } else if (days <= 2) {
                    out.add(new AlertItem(
                            "irrigation:soon:" + plan.getId() + ":" + plan.getNextIrrigationDate(),
                            "YELLOW",
                            "droplet",
                            severityLabel("YELLOW", lang),
                            "IRRIGATION",
                            titleIrrigationSoon(farm.getFarmName(), lang),
                            msgIrrigationSoon(farm.getFarmName(), days, lang),
                            plan.getNextIrrigationDate(),
                            "/farmer/irrigation",
                            false
                    ));
                }
            }
        }
    }

    private void collectCropHarvestAlerts(User user, LocalDate today, String lang, List<AlertItem> out) {
        List<Crop> crops = cropRepository.findByFarmUserId(user.getId());
        for (Crop crop : crops) {
            if (crop.getExpectedHarvestDate() == null) continue;
            long days = ChronoUnit.DAYS.between(today, crop.getExpectedHarvestDate());
            if (days >= 0 && days <= 7) {
                String sev = days <= 2 ? "RED" : "YELLOW";
                out.add(new AlertItem(
                        "crop:harvest:" + crop.getId() + ":" + crop.getExpectedHarvestDate(),
                        sev,
                        sev.equals("RED") ? "alert-triangle" : "sparkles",
                        severityLabel(sev, lang),
                        "CROP",
                        titleHarvestWindow(crop.getCropName(), lang),
                        msgHarvestWindow(crop.getCropName(), crop.getExpectedHarvestDate(), lang),
                        crop.getExpectedHarvestDate(),
                        "/farmer/crops",
                        false
                ));
            } else if (days >= 8 && days <= 10) {
                out.add(new AlertItem(
                        "crop:pool:" + crop.getId() + ":" + crop.getExpectedHarvestDate(),
                        "GREEN",
                        "sparkles",
                        severityLabel("GREEN", lang),
                        "POOL",
                        titleHarvestPoolPrep(crop.getCropName(), lang),
                        msgHarvestPoolPrep(crop.getCropName(), crop.getExpectedHarvestDate(), lang),
                        crop.getExpectedHarvestDate(),
                        "/farmer/equipment",
                        false
                ));
            }
        }
    }

    private void collectSprayAlert(User user, LocalDate today, String lang, List<AlertItem> out) {
        SprayWindowResponse spray = sprayWindowService.getSprayWindowForUser(user, null, null, lang);
        String status = spray.getCurrentStatus();
        String sev = ("GREEN".equals(status) || "RED".equals(status)) ? status : "YELLOW";
        out.add(new AlertItem(
                "spray:" + today + ":" + sev,
                sev,
                spray.getCurrentIcon(),
                severityLabel(sev, lang),
                "SPRAY",
                titleSprayAlert(sev, lang),
                spray.getSummary(),
                today,
                "/farmer/spray-window",
                false
        ));
    }

    private void collectScanAlerts(User user, LocalDate today, String lang, List<AlertItem> out) {
        List<CropImageAnalysis> scans = scanRepository.findByUser(user);
        LocalDateTime cutoff = today.minusDays(14).atStartOfDay();
        scans.stream()
                .filter(s -> s.getCreatedAt() != null && s.getCreatedAt().isAfter(cutoff))
                .filter(s -> s.getDisease() != null && !s.getDisease().toLowerCase(Locale.ROOT).contains("healthy"))
                .max(Comparator.comparing(CropImageAnalysis::getCreatedAt))
                .ifPresent(latest -> out.add(new AlertItem(
                        "scan:disease:" + latest.getId(),
                        "RED",
                        "camera",
                        severityLabel("RED", lang),
                        "SCAN",
                        titleDiseaseScanAlert(latest.getDisease(), lang),
                        msgDiseaseScanAlert(latest.getDisease(), latest.getConfidence(), lang),
                        latest.getCreatedAt().toLocalDate(),
                        "/farmer/queries",
                        false
                )));
    }

    private void collectExpertAlerts(User user, String lang, List<AlertItem> out) {
        List<ExpertQuery> queries = expertQueryRepository.findByFarmerOrderByCreatedAtDesc(user);
        queries.stream()
                .filter(q -> "ANSWERED".equalsIgnoreCase(q.getStatus()) && q.getResponse() != null)
                .findFirst()
                .ifPresent(q -> out.add(new AlertItem(
                        "expert:answered:" + q.getId(),
                        "GREEN",
                        "check-circle",
                        severityLabel("GREEN", lang),
                        "EXPERT",
                        titleExpertReply(lang),
                        q.getQuestion(),
                        q.getUpdatedAt() != null ? q.getUpdatedAt().toLocalDate() : LocalDate.now(IST_ZONE),
                        "/farmer/queries",
                        false
                )));
    }

    private void collectEquipmentBookingAlerts(User user, LocalDate today, String lang, List<AlertItem> out) {
        if (equipmentBookingRepository == null || user == null || user.getId() == null) return;
        List<EquipmentBooking> bookings = equipmentBookingRepository.findByRenterIdOrOwnerIdOrderByCreatedAtDesc(
                user.getId(), user.getId()
        );
        for (EquipmentBooking b : bookings) {
            LocalDate startDate = b.getStartTime() != null ? b.getStartTime().toLocalDate() : today;
            if (b.getOwner() != null && user.getId().equals(b.getOwner().getId())
                    && "REQUESTED".equalsIgnoreCase(b.getStatus())) {
                out.add(new AlertItem(
                        "equipment:request:" + b.getId(),
                        "YELLOW",
                        "alert-triangle",
                        severityLabel("YELLOW", lang),
                        "BOOKING_REQUEST",
                        titleBookingRequest(b.getEquipment() != null ? b.getEquipment().getTitle() : "Equipment", lang),
                        msgBookingRequest(startDate, lang),
                        startDate,
                        "/farmer/equipment",
                        false
                ));
            } else if (b.getRenter() != null && user.getId().equals(b.getRenter().getId())
                    && "ACCEPTED".equalsIgnoreCase(b.getStatus())) {
                long daysUntil = ChronoUnit.DAYS.between(today, startDate);
                if (daysUntil >= 0 && daysUntil <= 3) {
                    out.add(new AlertItem(
                            "equipment:accepted:" + b.getId(),
                            "GREEN",
                            "check-circle",
                            severityLabel("GREEN", lang),
                            "BOOKING_ACCEPTED",
                            titleBookingAccepted(b.getEquipment() != null ? b.getEquipment().getTitle() : "Equipment", lang),
                            msgBookingAccepted(startDate, lang),
                            startDate,
                            "/farmer/equipment",
                            false
                    ));
                }
            }
        }
    }

    private int severityOrder(String severity) {
        return switch (severity) {
            case "RED" -> 0;
            case "YELLOW" -> 1;
            default -> 2;
        };
    }

    private String severityLabel(String severity, String lang) {
        if ("hi".equals(lang)) {
            return switch (severity) {
                case "RED" -> "तत्काल ध्यान दें";
                case "YELLOW" -> "आगामी कार्य";
                default -> "अनुकूल / अद्यतन";
            };
        }
        if ("te".equals(lang)) {
            return switch (severity) {
                case "RED" -> "తక్షణ శ్రద్ధ";
                case "YELLOW" -> "రాబోయే పని";
                default -> "బాగుంది / అప్‌డేట్";
            };
        }
        return switch (severity) {
            case "RED" -> "Urgent";
            case "YELLOW" -> "Upcoming";
            default -> "Good";
        };
    }

    private String buildWeatherLine(String farmName, Double tempC, Double rainMm, String lang) {
        String tempStr = tempC != null ? Math.round(tempC) + "°C" : "--";
        String rainStr = rainMm != null ? String.format("%.1f mm", rainMm) : "0 mm";
        if ("hi".equals(lang)) {
            return farmName + " का आज का मौसम: तापमान " + tempStr + ", वर्तमान वर्षा " + rainStr + "।";
        }
        if ("te".equals(lang)) {
            return farmName + " ఈరోజు వాతావరణం: ఉష్ణోగ్రత " + tempStr + ", వర్షపాతం " + rainStr + ".";
        }
        return "Today's weather for " + farmName + ": " + tempStr + ", rain " + rainStr + ".";
    }

    private String buildNoFarmWeatherLine(String lang) {
        if ("hi".equals(lang)) return "स्थानीय मौसम व सलाह पाने के लिए अपना खेत जोड़ें।";
        if ("te".equals(lang)) return "స్థానిక వాతావరణ సూచన కోసం మీ పొలాన్ని నమోదు చేయండి.";
        return "Add your farm location to get local weather briefings.";
    }

    private String buildAlertsLine(long urgent, long caution, String lang) {
        if ("hi".equals(lang)) {
            return "सक्रिय अलर्ट: " + urgent + " तत्काल और " + caution + " आगामी।";
        }
        if ("te".equals(lang)) {
            return "అలర్ట్‌లు: " + urgent + " అత్యవసర మరియు " + caution + " రాబోయే పనులు ఉన్నాయి.";
        }
        return "Alerts: " + urgent + " urgent and " + caution + " upcoming reminders.";
    }

    private String buildSchemesLine(long schemeCount, String lang) {
        if ("hi".equals(lang)) {
            return schemeCount > 0
                    ? "अगले 14 दिनों में " + schemeCount + " सरकारी योजना समय-सीमा आ रही है।"
                    : "अगले 14 दिनों में कोई नई योजना समय-सीमा नहीं है।";
        }
        if ("te".equals(lang)) {
            return schemeCount > 0
                    ? "రాబోయే 14 రోజుల్లో " + schemeCount + " ప్రభుత్వ పథకం గడువులు ఉన్నాయి."
                    : "రాబోయే 14 రోజుల్లో కొత్త పథకం గడువులు లేవు.";
        }
        return schemeCount > 0
                ? schemeCount + " government scheme deadline(s) closing within 14 days."
                : "No government scheme deadlines closing within 14 days.";
    }

    private String titleAddFarm(String lang) {
        if ("hi".equals(lang)) return "खेत का स्थान जोड़ें";
        if ("te".equals(lang)) return "పొలం స్థానం జోడించండి";
        return "Add your farm location";
    }

    private String msgAddFarm(String lang) {
        if ("hi".equals(lang)) return "खेत जोड़ने पर मौसम, छिड़काव समय और सिंचाई अलर्ट सक्रिय हो जाते हैं।";
        if ("te".equals(lang)) return "పొలం వివరాలు చేర్చితే వాతావరణం, పిచికారీ మరియు నీటి అలర్ట్‌లు అందుతాయి.";
        return "Register a farm to unlock local spray timing and irrigation reminders.";
    }

    private String titleIrrigationDue(String farmName, String lang) {
        if ("hi".equals(lang)) return farmName + ": सिंचाई का समय आ गया है";
        if ("te".equals(lang)) return farmName + ": నీరు పెట్టే సమయం అయింది";
        return farmName + ": Irrigation due";
    }

    private String msgIrrigationDue(String farmName, LocalDate date, String lang) {
        if ("hi".equals(lang)) return farmName + " में " + date + " की निर्धारित सिंचाई की जांच करें।";
        if ("te".equals(lang)) return farmName + " లో " + date + " నాటి నీటి తడిని తనిఖీ చేయండి.";
        return "Scheduled irrigation for " + farmName + " on " + date + " requires attention.";
    }

    private String titleIrrigationSoon(String farmName, String lang) {
        if ("hi".equals(lang)) return farmName + ": आगामी सिंचाई";
        if ("te".equals(lang)) return farmName + ": త్వరలో నీటి తడి";
        return farmName + ": Irrigation coming up";
    }

    private String msgIrrigationSoon(String farmName, long days, String lang) {
        if ("hi".equals(lang)) return farmName + " में " + days + " दिन में सिंचाई निर्धारित है।";
        if ("te".equals(lang)) return farmName + " లో " + days + " రోజుల్లో నీరు పెట్టాల్సి ఉంది.";
        return "Irrigation for " + farmName + " is scheduled in " + days + " day(s).";
    }

    private String titleHarvestWindow(String cropName, String lang) {
        if ("hi".equals(lang)) return cropName + ": कटाई का समय निकट";
        if ("te".equals(lang)) return cropName + ": కోత సమయం దగ్గరపడింది";
        return cropName + ": Harvest window near";
    }

    private String msgHarvestWindow(String cropName, LocalDate date, String lang) {
        if ("hi".equals(lang)) return cropName + " की संभावित कटाई तिथि " + date + " है।";
        if ("te".equals(lang)) return cropName + " అంచనా కోత తేదీ " + date + ".";
        return "Expected harvest date for " + cropName + " is " + date + ".";
    }

    private String titleSprayAlert(String sev, String lang) {
        if ("hi".equals(lang)) {
            return "GREEN".equals(sev) ? "छिड़काव के लिए सुरक्षित समय" : ("RED".equals(sev) ? "अभी छिड़काव न करें" : "छिड़काव में सावधानी");
        }
        if ("te".equals(lang)) {
            return "GREEN".equals(sev) ? "పిచికారీ సురక్షిత సమయం" : ("RED".equals(sev) ? "ఇప్పుడు పిచికారీ వద్దు" : "పిచికారీలో జాగ్రత్త");
        }
        return "GREEN".equals(sev) ? "Safe Spray Window" : ("RED".equals(sev) ? "Avoid Spraying Now" : "Spray With Caution");
    }

    private String titleDiseaseScanAlert(String disease, String lang) {
        String clean = disease.replace("_", " ");
        if ("hi".equals(lang)) return "हाल की पत्ती जांच: " + clean;
        if ("te".equals(lang)) return "తాజా ఆకు పరీక్ష: " + clean;
        return "Recent leaf scan: " + clean;
    }

    private String msgDiseaseScanAlert(String disease, Double conf, String lang) {
        String pct = conf != null ? Math.round(conf) + "%" : "";
        if ("hi".equals(lang)) return disease.replace("_", " ") + " (" + pct + ") का पता चला। आवश्यकता हो तो कृषि विशेषज्ञ से पूछें।";
        if ("te".equals(lang)) return disease.replace("_", " ") + " (" + pct + ") గుర్తించబడింది. అవసరమైతే నిపుణులను సంప్రదించండి.";
        return "Detected " + disease.replace("_", " ") + " (" + pct + "). Follow up with an expert if spread continues.";
    }

    private String titleExpertReply(String lang) {
        if ("hi".equals(lang)) return "कृषि विशेषज्ञ का उत्तर प्राप्त हुआ";
        if ("te".equals(lang)) return "వ్యవసాయ నిపుణుల సమాధానం వచ్చింది";
        return "Expert answered your question";
    }

    private String titleHarvestPoolPrep(String cropName, String lang) {
        if ("hi".equals(lang)) return cropName + ": कटाई व साझा परिवहन योजना बनाएं";
        if ("te".equals(lang)) return cropName + ": కోత మరియు ఉమ్మడి రవాణా ప్లాన్ చేయండి";
        return cropName + ": Plan harvest & shared transport";
    }

    private String msgHarvestPoolPrep(String cropName, LocalDate date, String lang) {
        if ("hi".equals(lang)) return cropName + " की कटाई " + date + " को संभावित है। आसपास के किसानों के साथ ट्रक पूल या उपकरण बुक करें।";
        if ("te".equals(lang)) return cropName + " కోత " + date + " నాటికి వస్తుంది. ట్రాక్టర్ లేదా ఉమ్మడి రవాణా పూల్ తనిఖీ చేయండి.";
        return cropName + " is nearing harvest (" + date + "). Check Equipment & Harvest Pool to share transport.";
    }

    private String titleBookingRequest(String title, String lang) {
        if ("hi".equals(lang)) return "उपकरण बुकिंग अनुरोध: " + title;
        if ("te".equals(lang)) return "యంత్రం బుకింగ్ అభ్యర్థన: " + title;
        return "Equipment booking request: " + title;
    }

    private String msgBookingRequest(LocalDate date, String lang) {
        if ("hi".equals(lang)) return date + " के लिए नया किराया अनुरोध प्रतीक्षारत है। उपकरण पृष्ठ पर स्वीकार या अस्वीकार करें।";
        if ("te".equals(lang)) return date + " తేదీ కోసం కొత్త అద్దె అభ్యర్థన వేచి ఉంది. యంత్రాల పేజీలో ఆమోదించండి.";
        return "New booking request for " + date + ". Accept or decline on Equipment & Pool.";
    }

    private String titleBookingAccepted(String title, String lang) {
        if ("hi".equals(lang)) return "आगामी स्वीकृत बुकिंग: " + title;
        if ("te".equals(lang)) return "ఆమోదించిన బుకింగ్: " + title;
        return "Upcoming accepted booking: " + title;
    }

    private String msgBookingAccepted(LocalDate date, String lang) {
        if ("hi".equals(lang)) return date + " को आपकी उपकरण बुकिंग स्वीकृत है।";
        if ("te".equals(lang)) return date + " న మీ యంత్రం బుకింగ్ ఖరారైంది.";
        return "Your equipment booking is confirmed for " + date + ".";
    }
}
