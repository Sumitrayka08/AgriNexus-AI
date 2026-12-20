package com.agrinexus.service;

import com.agrinexus.dto.PhaseHDtos.MspPriceRequest;
import com.agrinexus.dto.PhaseHDtos.SchemeRequest;
import com.agrinexus.entity.MspPrice;
import com.agrinexus.entity.Scheme;
import com.agrinexus.repository.MspPriceRepository;
import com.agrinexus.repository.SchemeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class SchemeAndMspService {

    private final SchemeRepository schemeRepository;
    private final MspPriceRepository mspPriceRepository;

    public SchemeAndMspService(SchemeRepository schemeRepository, MspPriceRepository mspPriceRepository) {
        this.schemeRepository = schemeRepository;
        this.mspPriceRepository = mspPriceRepository;
    }

    public List<Scheme> listAllSchemes() {
        return schemeRepository.findAllByOrderByDeadlineDateAscIdAsc();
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
