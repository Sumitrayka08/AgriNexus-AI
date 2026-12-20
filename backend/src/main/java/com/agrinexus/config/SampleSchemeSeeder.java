package com.agrinexus.config;

import com.agrinexus.entity.Scheme;
import com.agrinexus.repository.SchemeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * Seeds clearly labelled SAMPLE demonstration scheme entries only when the schemes table is empty.
 * Never invents or seeds unverified MSP price records.
 */
@Component
@Order(50)
public class SampleSchemeSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SampleSchemeSeeder.class);

    private final SchemeRepository schemeRepository;

    public SampleSchemeSeeder(SchemeRepository schemeRepository) {
        this.schemeRepository = schemeRepository;
    }

    @Override
    public void run(String... args) {
        if (schemeRepository.count() > 0) {
            return;
        }
        LocalDate today = LocalDate.now();
        List<Scheme> samples = List.of(
                buildSample(
                        "SAMPLE-PMKISAN",
                        "SAMPLE - PM-KISAN Direct Income Support (verify at the official portal)",
                        "ALL", null, null, null, 0.0, 20.0, "SMALL_MARGINAL",
                        today.plusDays(45), false, null,
                        "https://pmkisan.gov.in/",
                        "SAMPLE - verify at the official portal (demo placeholder until admin uploads verified dates)",
                        "SAMPLE record: Check eligibility and eKYC status directly on pmkisan.gov.in before submission."
                ),
                buildSample(
                        "SAMPLE-PMFBY",
                        "SAMPLE - PMFBY Crop Insurance Loss Intimation (verify at the official portal)",
                        "ALL", null, null, null, 0.0, null, "ALL",
                        today.plusDays(10), true, 3,
                        "https://pmfby.gov.in/",
                        "SAMPLE - verify at the official portal (crop-loss intimation window must be confirmed per state notification)",
                        "SAMPLE record: Crop insurance post-calamity intimation & claim portal. Verify cutoff dates on pmfby.gov.in."
                ),
                buildSample(
                        "SAMPLE-TG-RYTHUBHAROSA",
                        "SAMPLE - Telangana Farmer Investment Support Example (verify at the official portal)",
                        "Telangana", null, null, null, 0.1, 25.0, "ALL",
                        today.plusDays(2), false, null,
                        "https://agri.telangana.gov.in/",
                        "SAMPLE - verify at the official portal (state portal notice & deadline must be entered by Admin)",
                        "SAMPLE record for Telangana state matching demonstration. Confirm exact rules on agri.telangana.gov.in."
                )
        );
        schemeRepository.saveAll(samples);
        log.info("Seeded {} clearly labelled SAMPLE scheme templates (MSP table intentionally left empty).", samples.size());
    }

    private Scheme buildSample(String code, String name, String state, String district, String crop,
                               String season, Double minAcres, Double maxAcres, String category,
                               LocalDate deadline, boolean isInsurance, Integer windowDays,
                               String officialUrl, String sourceNote, String benefitSummary) {
        Scheme s = new Scheme();
        s.setCode(code);
        s.setName(name);
        s.setState(state);
        s.setDistrict(district);
        s.setCrop(crop);
        s.setSeason(season);
        s.setMinLandAcres(minAcres);
        s.setMaxLandAcres(maxAcres);
        s.setFarmerCategory(category);
        s.setDeadlineDate(deadline);
        s.setIsInsurance(isInsurance);
        s.setLossIntimationWindowDays(windowDays);
        s.setOfficialUrl(officialUrl);
        s.setSourceNote(sourceNote);
        s.setLastVerifiedOn(null);
        s.setStatus("ACTIVE");
        s.setIsSample(true);
        s.setBenefitSummary(benefitSummary);
        return s;
    }
}
