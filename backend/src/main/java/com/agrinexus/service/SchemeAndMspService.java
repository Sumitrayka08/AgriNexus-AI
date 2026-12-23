package com.agrinexus.service;

import com.agrinexus.dto.PhaseHDtos.MspPriceRequest;
import com.agrinexus.dto.PhaseHDtos.SchemeRequest;
import com.agrinexus.entity.MspPrice;
import com.agrinexus.entity.Scheme;
import com.agrinexus.repository.MspPriceRepository;
import com.agrinexus.repository.SchemeRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SchemeAndMspService {

    private static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");

    private final SchemeRepository schemeRepository;
    private final MspPriceRepository mspPriceRepository;
    private final ObjectMapper objectMapper;
    private final int reverifyDays;
    private final String draftsPath;

    @Autowired
    public SchemeAndMspService(SchemeRepository schemeRepository,
                               MspPriceRepository mspPriceRepository,
                               @Value("${agrinexus.schemes.reverify-days:90}") int reverifyDays,
                               @Value("${agrinexus.schemes.drafts-path:docs/DATA-DRAFTS/schemes-draft.json}") String draftsPath) {
        this.schemeRepository = schemeRepository;
        this.mspPriceRepository = mspPriceRepository;
        this.objectMapper = new ObjectMapper();
        this.reverifyDays = Math.max(1, reverifyDays);
        this.draftsPath = draftsPath;
    }

    public List<Scheme> listAllSchemes() {
        return schemeRepository.findAllByOrderByDeadlineDateAscIdAsc();
    }

    public List<Map<String, Object>> listAdminSchemesWithMeta() {
        LocalDate today = LocalDate.now(IST_ZONE);
        return schemeRepository.findAllByOrderByDeadlineDateAscIdAsc().stream()
                .map(s -> toAdminMap(s, today))
                .toList();
    }

    private Map<String, Object> toAdminMap(Scheme s, LocalDate today) {
        boolean stale = "ACTIVE".equalsIgnoreCase(s.getStatus())
                && (s.getLastVerifiedOn() == null || ChronoUnit.DAYS.between(s.getLastVerifiedOn(), today) > reverifyDays);
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", s.getId());
        row.put("code", s.getCode());
        row.put("name", s.getName());
        row.put("state", s.getState());
        row.put("district", s.getDistrict());
        row.put("crop", s.getCrop());
        row.put("season", s.getSeason());
        row.put("minLandAcres", s.getMinLandAcres());
        row.put("maxLandAcres", s.getMaxLandAcres());
        row.put("farmerCategory", s.getFarmerCategory());
        row.put("deadlineDate", s.getDeadlineDate());
        row.put("isInsurance", s.getIsInsurance());
        row.put("lossIntimationWindowDays", s.getLossIntimationWindowDays());
        row.put("officialUrl", s.getOfficialUrl());
        row.put("sourceNote", s.getSourceNote());
        row.put("lastVerifiedOn", s.getLastVerifiedOn());
        row.put("status", s.getStatus());
        row.put("isSample", s.getIsSample());
        row.put("benefitSummary", s.getBenefitSummary());
        row.put("needsReverification", stale);
        row.put("reverifyDaysThreshold", reverifyDays);
        return row;
    }

    @Transactional
    public Map<String, Object> importDraftsFromFile() {
        JsonNode root = readDraftsJson();
        JsonNode schemesNode = root.path("schemes");
        if (!schemesNode.isArray()) {
            throw new IllegalArgumentException("Invalid scheme drafts JSON: 'schemes' array expected");
        }
        int imported = 0;
        int skipped = 0;
        for (JsonNode item : schemesNode) {
            String code = item.path("code").asString("").trim();
            String name = item.path("name").asString("").trim();
            String officialUrl = item.path("officialUrl").asString("").trim();
            String sourceNote = item.path("sourceNote").asString("").trim();
            String benefitSummary = item.path("benefitSummary").asString("").trim();
            if (code.isBlank() || name.isBlank() || officialUrl.isBlank() || benefitSummary.isBlank()) {
                continue;
            }
            if (schemeRepository.findByCode(code).isPresent()) {
                skipped++;
                continue;
            }
            Scheme draft = new Scheme();
            draft.setCode(code);
            draft.setName(name);
            draft.setState(item.path("state").isString() ? item.path("state").asString("ALL") : "ALL");
            draft.setDistrict(textOrNull(item.get("district")));
            draft.setCrop(textOrNull(item.get("crop")));
            draft.setSeason(textOrNull(item.get("season")));
            draft.setMinLandAcres(item.get("minLandAcres") != null && !item.get("minLandAcres").isNull() ? item.get("minLandAcres").asDouble() : null);
            draft.setMaxLandAcres(item.get("maxLandAcres") != null && !item.get("maxLandAcres").isNull() ? item.get("maxLandAcres").asDouble() : null);
            draft.setFarmerCategory(textOrNull(item.get("farmerCategory")));
            draft.setDeadlineDate(item.get("deadlineDate") != null && !item.get("deadlineDate").isNull() ? LocalDate.parse(item.get("deadlineDate").asString()) : null);
            draft.setIsInsurance(item.path("isInsurance").asBoolean(false));
            draft.setLossIntimationWindowDays(item.get("lossIntimationWindowDays") != null && !item.get("lossIntimationWindowDays").isNull() ? item.get("lossIntimationWindowDays").asInt() : null);
            draft.setOfficialUrl(officialUrl);
            draft.setSourceNote(sourceNote.isBlank() ? "Official government portal draft (unverified)" : sourceNote);
            draft.setLastVerifiedOn(null);
            draft.setStatus("DRAFT");
            draft.setIsSample(false);
            draft.setBenefitSummary(benefitSummary);
            schemeRepository.save(draft);
            imported++;
        }
        return Map.of("importedCount", imported, "skippedExisting", skipped, "totalDrafts", schemesNode.size());
    }

    @Transactional
    public Scheme verifyAndActivateScheme(Long id, boolean confirmedOfficialSource, String officialUrl, String sourceNote) {
        if (!confirmedOfficialSource) {
            throw new IllegalArgumentException("You must explicitly confirm verification against the official source before activation");
        }
        Scheme scheme = schemeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Scheme not found: " + id));
        String resolvedUrl = (officialUrl != null && !officialUrl.isBlank()) ? officialUrl.trim() : scheme.getOfficialUrl();
        String resolvedNote = (sourceNote != null && !sourceNote.isBlank()) ? sourceNote.trim() : scheme.getSourceNote();
        if (resolvedUrl == null || !(resolvedUrl.startsWith("https://") || resolvedUrl.startsWith("http://"))) {
            throw new IllegalArgumentException("Valid official portal URL is required before activation");
        }
        if (resolvedNote == null || resolvedNote.isBlank()) {
            throw new IllegalArgumentException("Source citation note is required before activation");
        }
        if (scheme.getName() == null || scheme.getName().isBlank() || scheme.getBenefitSummary() == null || scheme.getBenefitSummary().isBlank()) {
            throw new IllegalArgumentException("Scheme name and benefit summary are required before activation");
        }
        scheme.setOfficialUrl(resolvedUrl);
        scheme.setSourceNote(resolvedNote);
        scheme.setStatus("ACTIVE");
        scheme.setIsSample(false);
        scheme.setLastVerifiedOn(LocalDate.now(IST_ZONE));
        return schemeRepository.save(scheme);
    }

    private JsonNode readDraftsJson() {
        List<Path> candidates = List.of(
                Path.of(draftsPath),
                Path.of("..", draftsPath),
                Path.of("docs", "DATA-DRAFTS", "schemes-draft.json"),
                Path.of("..", "docs", "DATA-DRAFTS", "schemes-draft.json")
        );
        for (Path p : candidates) {
            try {
                if (Files.isRegularFile(p)) {
                    try (InputStream is = Files.newInputStream(p)) {
                        return objectMapper.readTree(is);
                    }
                }
            } catch (Exception ignored) {
                // try next candidate
            }
        }
        try {
            ClassPathResource resource = new ClassPathResource("data/schemes-draft.json");
            if (resource.exists()) {
                try (InputStream is = resource.getInputStream()) {
                    return objectMapper.readTree(is);
                }
            }
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to read bundled scheme drafts JSON", ex);
        }
        throw new IllegalStateException("Scheme drafts file not found");
    }

    private String textOrNull(JsonNode node) {
        if (node == null || node.isNull()) return null;
        String val = node.asString("").trim();
        return val.isBlank() ? null : val;
    }

    public List<MspPrice> listAllMsp() {
        return mspPriceRepository.findAllByOrderByMarketingYearDescCropAsc();
    }

    @Transactional
    public Scheme createOrUpdateScheme(Long id, SchemeRequest req) {
        Scheme scheme = id != null
                ? schemeRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Scheme not found: " + id))
                : schemeRepository.findByCode(req.getCode().trim()).orElseGet(Scheme::new);

        scheme.setCode(req.getCode().trim());
        scheme.setName(req.getName().trim());
        scheme.setState(req.getState() != null && !req.getState().isBlank() ? req.getState().trim() : "ALL");
        scheme.setDistrict(trimToNull(req.getDistrict()));
        scheme.setCrop(trimToNull(req.getCrop()));
        scheme.setSeason(trimToNull(req.getSeason()));
        scheme.setMinLandAcres(req.getMinLandAcres());
        scheme.setMaxLandAcres(req.getMaxLandAcres());
        scheme.setFarmerCategory(trimToNull(req.getFarmerCategory()));
        scheme.setDeadlineDate(req.getDeadlineDate());
        scheme.setIsInsurance(Boolean.TRUE.equals(req.getIsInsurance()));
        scheme.setLossIntimationWindowDays(req.getLossIntimationWindowDays());
        scheme.setOfficialUrl(req.getOfficialUrl().trim());
        scheme.setSourceNote(req.getSourceNote().trim());
        scheme.setLastVerifiedOn(req.getLastVerifiedOn());
        scheme.setStatus(req.getStatus() != null && !req.getStatus().isBlank() ? req.getStatus().trim().toUpperCase() : "ACTIVE");
        scheme.setIsSample(Boolean.TRUE.equals(req.getIsSample()));
        scheme.setBenefitSummary(req.getBenefitSummary().trim());
        return schemeRepository.save(scheme);
    }

    @Transactional
    public void deleteScheme(Long id) {
        Scheme s = schemeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Scheme not found: " + id));
        schemeRepository.delete(s);
    }

    @Transactional
    public MspPrice createMspPrice(MspPriceRequest req) {
        MspPrice msp = new MspPrice();
        msp.setCrop(req.getCrop().trim());
        msp.setSeason(req.getSeason().trim());
        msp.setMarketingYear(req.getMarketingYear().trim());
        msp.setPricePerQuintalInr(req.getPricePerQuintalInr());
        msp.setState(req.getState() != null && !req.getState().isBlank() ? req.getState().trim() : "ALL");
        msp.setOfficialUrl(req.getOfficialUrl().trim());
        msp.setSourceNote(req.getSourceNote().trim());
        msp.setLastVerifiedOn(req.getLastVerifiedOn());
        return mspPriceRepository.save(msp);
    }

    @Transactional
    public void deleteMspPrice(Long id) {
        MspPrice msp = mspPriceRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("MSP record not found: " + id));
        mspPriceRepository.delete(msp);
    }

    @Transactional
    public Map<String, Object> importSchemesFromCsv(String csvContent) {
        String[] lines = csvContent.split("\\r?\\n");
        int imported = 0;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty() || (i == 0 && line.toLowerCase().startsWith("code,"))) continue;
            String[] cols = line.split(",", -1);
            if (cols.length < 7) {
                throw new IllegalArgumentException("Invalid CSV row " + (i + 1) + ": expected at least 7 columns");
            }
            SchemeRequest req = new SchemeRequest();
            req.setCode(cols[0].trim());
            req.setName(cols[1].trim());
            req.setState(cols[2].trim().isEmpty() ? "ALL" : cols[2].trim());
            req.setCrop(trimToNull(cols[3]));
            req.setDeadlineDate(cols[4].trim().isEmpty() ? null : LocalDate.parse(cols[4].trim()));
            req.setOfficialUrl(cols[5].trim());
            req.setSourceNote(cols[6].trim());
            req.setBenefitSummary(cols.length > 7 && !cols[7].trim().isEmpty() ? cols[7].trim() : cols[1].trim());
            req.setIsSample(false);
            req.setLastVerifiedOn(LocalDate.now());
            createOrUpdateScheme(null, req);
            imported++;
        }
        return Map.of("importedCount", imported);
    }

    private String trimToNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }
}
