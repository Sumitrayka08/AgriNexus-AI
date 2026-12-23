package com.agrinexus.service;

import com.agrinexus.dto.AlertDtos.AlertItem;
import com.agrinexus.dto.PhaseHDtos.SchemeMatchDto;
import com.agrinexus.entity.*;
import com.agrinexus.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class SchemeEligibilityService implements SchemeAlertSource {

    private static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");

    private final SchemeRepository schemeRepository;
    private final FarmerProfileRepository profileRepository;
    private final FarmRepository farmRepository;
    private final CropRepository cropRepository;

    public SchemeEligibilityService(SchemeRepository schemeRepository,
                                    FarmerProfileRepository profileRepository,
                                    FarmRepository farmRepository,
                                    CropRepository cropRepository) {
        this.schemeRepository = schemeRepository;
        this.profileRepository = profileRepository;
        this.farmRepository = farmRepository;
        this.cropRepository = cropRepository;
    }

    @Transactional(readOnly = true)
    public List<SchemeMatchDto> getMatchedSchemesForUser(User user, String lang) {
        FarmerProfile profile = profileRepository.findByUser(user).orElse(null);
        List<Farm> farms = farmRepository.findByUser(user);
        List<Crop> crops = cropRepository.findByFarmUserId(user.getId());
        LocalDate today = LocalDate.now(IST_ZONE);

        return schemeRepository.findAllByOrderByDeadlineDateAscIdAsc().stream()
                .filter(s -> !"DRAFT".equalsIgnoreCase(s.getStatus()))
                .map(s -> evaluateEligibility(s, profile, farms, crops, today, lang))
                .sorted(Comparator
                        .comparing((SchemeMatchDto d) -> d.isEligible() ? 0 : ("NEEDS_PROFILE".equals(d.getMatchState()) ? 1 : 2))
                        .thenComparing(d -> d.getDaysUntilDeadline() != null ? d.getDaysUntilDeadline() : 9999L))
                .toList();
    }

    /**
     * Pure deterministic eligibility evaluation function for a farmer + multi-farm + multi-crop profile.
     */
    public SchemeMatchDto evaluateEligibility(Scheme scheme,
                                              FarmerProfile profile,
                                              List<Farm> farms,
                                              List<Crop> crops,
                                              LocalDate todayIst,
                                              String lang) {
        SchemeMatchDto dto = toBaseDto(scheme);
        List<String> missingFields = new ArrayList<>();
        List<String> reasons = new ArrayList<>();
        boolean failed = false;

        // 1. Scheme lifecycle status & deadline
        if (!"ACTIVE".equalsIgnoreCase(scheme.getStatus())) {
            failed = true;
            reasons.add(msgInactive(scheme.getStatus(), lang));
        }

        Long daysUntil = null;
        if (scheme.getDeadlineDate() != null) {
            daysUntil = ChronoUnit.DAYS.between(todayIst, scheme.getDeadlineDate());
            if (daysUntil < 0) {
                failed = true;
                reasons.add(msgDeadlinePassed(scheme.getDeadlineDate(), lang));
            }
        }
        dto.setDaysUntilDeadline(daysUntil);

        String urgency;
        if (daysUntil != null && daysUntil >= 0 && daysUntil <= 3) {
            urgency = "RED";
        } else if (daysUntil != null && daysUntil >= 0 && daysUntil <= 14) {
            urgency = "YELLOW";
        } else {
            urgency = "GREEN";
        }
        dto.setUrgency(urgency);
        dto.setUrgencyLabel(urgencyLabel(daysUntil, urgency, lang));

        // 2. State & District matching
        String farmerState = profile != null && notBlank(profile.getState()) ? profile.getState().trim() : null;
        String farmerDistrict = profile != null && notBlank(profile.getDistrict()) ? profile.getDistrict().trim() : null;

        if (!isWildcard(scheme.getState())) {
            if (farmerState == null) {
                missingFields.add("state");
            } else if (!farmerState.equalsIgnoreCase(scheme.getState().trim())) {
                failed = true;
                reasons.add(msgStateMismatch(scheme.getState(), farmerState, lang));
            } else {
                reasons.add(msgStateMatched(farmerState, lang));
            }
        }

        if (!isWildcard(scheme.getDistrict())) {
            if (farmerDistrict == null) {
                missingFields.add("district");
            } else if (!farmerDistrict.equalsIgnoreCase(scheme.getDistrict().trim())) {
                failed = true;
                reasons.add(msgDistrictMismatch(scheme.getDistrict(), lang));
            }
        }

        // 3. Total land area across profile or registered farms
        Double effectiveAcres = resolveLandAcres(profile, farms);
        if (scheme.getMinLandAcres() != null || scheme.getMaxLandAcres() != null) {
            if (effectiveAcres == null) {
                missingFields.add("landArea");
            } else {
                if (scheme.getMinLandAcres() != null && effectiveAcres < scheme.getMinLandAcres()) {
                    failed = true;
                    reasons.add(msgLandTooSmall(scheme.getMinLandAcres(), effectiveAcres, lang));
                }
                if (scheme.getMaxLandAcres() != null && effectiveAcres > scheme.getMaxLandAcres()) {
                    failed = true;
                    reasons.add(msgLandTooLarge(scheme.getMaxLandAcres(), effectiveAcres, lang));
                }
            }
        }

        // 4. Farmer category check (MARGINAL <= 2.5 acres, SMALL <= 5.0 acres, SMALL_MARGINAL <= 5.0 acres)
        if (!isWildcard(scheme.getFarmerCategory())) {
            String cat = scheme.getFarmerCategory().trim().toUpperCase(Locale.ROOT);
            if ("MARGINAL".equals(cat) || "SMALL".equals(cat) || "SMALL_MARGINAL".equals(cat)) {
                if (effectiveAcres == null) {
                    if (!missingFields.contains("landArea")) missingFields.add("landArea");
                } else {
                    double cap = "MARGINAL".equals(cat) ? 2.5 : 5.0;
                    if (effectiveAcres > cap) {
                        failed = true;
                        reasons.add(msgCategoryExceeded(cat, cap, lang));
                    }
                }
            }
        }

        // 5. Crop & season checks across multi-farm planted crops + preferredCrops
        Set<String> farmerCrops = new HashSet<>();
        Set<String> farmerSeasons = new HashSet<>();
        if (crops != null) {
            for (Crop c : crops) {
                if (notBlank(c.getCropName())) farmerCrops.add(c.getCropName().trim().toLowerCase(Locale.ROOT));
                if (notBlank(c.getSeason())) farmerSeasons.add(c.getSeason().trim().toLowerCase(Locale.ROOT));
            }
        }
        if (profile != null && notBlank(profile.getPreferredCrops())) {
            for (String piece : profile.getPreferredCrops().split(",")) {
                if (notBlank(piece)) farmerCrops.add(piece.trim().toLowerCase(Locale.ROOT));
            }
        }

        if (!isWildcard(scheme.getCrop())) {
            if (farmerCrops.isEmpty()) {
                missingFields.add("crops");
            } else {
                boolean cropMatch = Arrays.stream(scheme.getCrop().split(","))
                        .map(s -> s.trim().toLowerCase(Locale.ROOT))
                        .anyMatch(farmerCrops::contains);
                if (!cropMatch) {
                    failed = true;
                    reasons.add(msgCropMismatch(scheme.getCrop(), lang));
                }
            }
        }

        if (!isWildcard(scheme.getSeason())) {
            if (farmerSeasons.isEmpty()) {
                missingFields.add("season");
            } else {
                boolean seasonMatch = Arrays.stream(scheme.getSeason().split(","))
                        .map(s -> s.trim().toLowerCase(Locale.ROOT))
                        .anyMatch(farmerSeasons::contains);
                if (!seasonMatch) {
                    failed = true;
                    reasons.add(msgSeasonMismatch(scheme.getSeason(), lang));
                }
            }
        }

        dto.setMissingFields(missingFields);
        if (failed) {
            dto.setEligible(false);
            dto.setMatchState("INELIGIBLE");
        } else if (!missingFields.isEmpty()) {
            dto.setEligible(false);
            dto.setMatchState("NEEDS_PROFILE");
            reasons.add(msgNeedsProfile(missingFields, lang));
        } else {
            dto.setEligible(true);
            dto.setMatchState("ELIGIBLE");
            if (reasons.isEmpty()) {
                reasons.add(msgEligibleDefault(lang));
            }
        }
        dto.setReasons(reasons);
        return dto;
    }

    @Override
    public List<AlertItem> buildUpcomingSchemeAlerts(User user, String lang) {
        LocalDate today = LocalDate.now(IST_ZONE);
        return getMatchedSchemesForUser(user, lang).stream()
                .filter(s -> "ACTIVE".equalsIgnoreCase(s.getStatus()))
                .filter(s -> !"INELIGIBLE".equals(s.getMatchState()))
                .filter(s -> s.getDaysUntilDeadline() != null && s.getDaysUntilDeadline() >= 0 && s.getDaysUntilDeadline() <= 14)
                .map(s -> new AlertItem(
                        "scheme:" + s.getCode() + ":" + s.getDeadlineDate(),
                        s.getDaysUntilDeadline() <= 3 ? "RED" : "YELLOW",
                        "award",
                        s.getUrgencyLabel(),
                        "SCHEME",
                        s.getName(),
                        s.getSourceNote(),
                        s.getDeadlineDate() != null ? s.getDeadlineDate() : today,
                        "/farmer/schemes",
                        false
                ))
                .toList();
    }

    private Double resolveLandAcres(FarmerProfile profile, List<Farm> farms) {
        double farmTotal = 0.0;
        boolean hasFarmArea = false;
        if (farms != null) {
            for (Farm f : farms) {
                if (f.getArea() != null && f.getArea() > 0) {
                    farmTotal += f.getArea();
                    hasFarmArea = true;
                }
            }
        }
        if (hasFarmArea) return farmTotal;
        if (profile != null && profile.getLandArea() != null && profile.getLandArea() > 0) {
            return profile.getLandArea();
        }
        return null;
    }

    private boolean isWildcard(String val) {
        return val == null || val.isBlank() || "ALL".equalsIgnoreCase(val.trim());
    }

    private boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    private SchemeMatchDto toBaseDto(Scheme s) {
        SchemeMatchDto d = new SchemeMatchDto();
        d.setId(s.getId());
        d.setCode(s.getCode());
        d.setName(s.getName());
        d.setState(s.getState());
        d.setDistrict(s.getDistrict());
        d.setCrop(s.getCrop());
        d.setSeason(s.getSeason());
        d.setMinLandAcres(s.getMinLandAcres());
        d.setMaxLandAcres(s.getMaxLandAcres());
        d.setFarmerCategory(s.getFarmerCategory());
        d.setDeadlineDate(s.getDeadlineDate());
        d.setIsInsurance(s.getIsInsurance());
        d.setLossIntimationWindowDays(s.getLossIntimationWindowDays());
        d.setOfficialUrl(s.getOfficialUrl());
        d.setSourceNote(s.getSourceNote());
        d.setLastVerifiedOn(s.getLastVerifiedOn());
        d.setStatus(s.getStatus());
        d.setIsSample(s.getIsSample());
        d.setBenefitSummary(s.getBenefitSummary());
        return d;
    }

    private String urgencyLabel(Long days, String urgency, String lang) {
        if (days == null) {
            if ("hi".equals(lang)) return "कोई अंतिम तिथि नहीं — पोर्टल देखें";
            if ("te".equals(lang)) return "గడువు లేదు — పోర్టల్ చూడండి";
            return "Open / verify deadline on portal";
        }
        if (days < 0) {
            if ("hi".equals(lang)) return "समय-सीमा समाप्त";
            if ("te".equals(lang)) return "గడువు ముగిసింది";
            return "Deadline closed";
        }
        if ("hi".equals(lang)) {
            return "RED".equals(urgency) ? days + " दिन शेष (तत्काल)" : ("YELLOW".equals(urgency) ? days + " दिन शेष" : days + " दिन शेष");
        }
        if ("te".equals(lang)) {
            return "RED".equals(urgency) ? days + " రోజులు మిగిలాయి (అత్యవసరం)" : days + " రోజులు మిగిలాయి";
        }
        return "RED".equals(urgency) ? days + "d left (Urgent)" : days + "d left";
    }

    private String msgInactive(String st, String lang) {
        if ("hi".equals(lang)) return "योजना स्थिति सक्रिय नहीं है (" + st + ")।";
        if ("te".equals(lang)) return "పథకం స్థితి యాక్టివ్‌లో లేదు (" + st + ").";
        return "Scheme status is not ACTIVE (" + st + ").";
    }

    private String msgDeadlinePassed(LocalDate d, String lang) {
        if ("hi".equals(lang)) return "आवेदन की अंतिम तिथि (" + d + ") समाप्त हो चुकी है।";
        if ("te".equals(lang)) return "దరఖాస్తు గడువు (" + d + ") ముగిసింది.";
        return "Deadline passed on " + d + ".";
    }

    private String msgStateMismatch(String expected, String actual, String lang) {
        if ("hi".equals(lang)) return "केवल " + expected + " राज्य के लिए (आपका राज्य: " + actual + ")।";
        if ("te".equals(lang)) return expected + " రాష్ట్రానికి మాత్రమే (మీ రాష్ట్రం: " + actual + ").";
        return "Restricted to " + expected + " (your profile state: " + actual + ").";
    }

    private String msgStateMatched(String state, String lang) {
        if ("hi".equals(lang)) return "राज्य मेल खाया: " + state + "।";
        if ("te".equals(lang)) return "రాష్ట్రం సరిపోయింది: " + state + ".";
        return "Matches your state (" + state + ").";
    }

    private String msgDistrictMismatch(String dist, String lang) {
        if ("hi".equals(lang)) return "केवल " + dist + " जिले के लिए।";
        if ("te".equals(lang)) return dist + " జిల్లాకు మాత్రమే.";
        return "Restricted to district " + dist + ".";
    }

    private String msgLandTooSmall(double min, double actual, String lang) {
        if ("hi".equals(lang)) return "न्यूनतम भूमि " + min + " एकड़ आवश्यक (दर्ज: " + actual + ")।";
        if ("te".equals(lang)) return "కనీస భూమి " + min + " ఎకరాలు అవసరం (మీది: " + actual + ").";
        return "Minimum land required: " + min + " acres (yours: " + actual + ").";
    }

    private String msgLandTooLarge(double max, double actual, String lang) {
        if ("hi".equals(lang)) return "अधिकतम भूमि सीमा " + max + " एकड़ (दर्ज: " + actual + ")।";
        if ("te".equals(lang)) return "గరిష్ట భూమి పరిమితి " + max + " ఎకరాలు (మీది: " + actual + ").";
        return "Maximum land limit: " + max + " acres (yours: " + actual + ").";
    }

    private String msgCategoryExceeded(String cat, double cap, String lang) {
        if ("hi".equals(lang)) return cat + " किसान श्रेणी में अधिकतम " + cap + " एकड़ पात्र है।";
        if ("te".equals(lang)) return cat + " రైతు వర్గానికి గరిష్టంగా " + cap + " ఎకరాలు అర్హత ఉంది.";
        return "Farmer category " + cat + " applies up to " + cap + " acres.";
    }

    private String msgCropMismatch(String reqCrop, String lang) {
        if ("hi".equals(lang)) return "यह योजना केवल " + reqCrop + " फसल के लिए है।";
        if ("te".equals(lang)) return "ఈ పథకం " + reqCrop + " పంటకు మాత్రమే.";
        return "Requires crop: " + reqCrop + ".";
    }

    private String msgSeasonMismatch(String reqSeason, String lang) {
        if ("hi".equals(lang)) return "यह योजना केवल " + reqSeason + " मौसम के लिए है।";
        if ("te".equals(lang)) return "ఈ పథకం " + reqSeason + " సీజన్‌కు మాత్రమే.";
        return "Requires season: " + reqSeason + ".";
    }

    private String msgNeedsProfile(List<String> missing, String lang) {
        String fields = String.join(", ", missing);
        if ("hi".equals(lang)) return "सटीक जांच के लिए प्रोफाइल/खेत में यह जोड़ें: " + fields + "।";
        if ("te".equals(lang)) return "ఖచ్చితమైన తనిఖీ కోసం ప్రొఫైల్/పొలంలో ఇవి చేర్చండి: " + fields + ".";
        return "Complete profile/farm fields to confirm: " + fields + ".";
    }

    private String msgEligibleDefault(String lang) {
        if ("hi".equals(lang)) return "आपकी दर्ज जानकारी के अनुसार प्रारंभिक शर्तें पूरी होती हैं।";
        if ("te".equals(lang)) return "మీ వివరాల ప్రకారం ప్రాథమిక అర్హత సరిపోతోంది.";
        return "Meets current profile and farm criteria.";
    }
}
