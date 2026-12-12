package com.agrinexus.config;

import com.agrinexus.entity.*;
import com.agrinexus.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Dev-only (or explicit SEED_DEMO_USERS=true) idempotent sample data seeder for local demos.
 * Relies on accounts seeded by DataInitializer using environment-variable passwords.
 */
@Configuration
@Order(2)
public class DevSampleDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevSampleDataSeeder.class);

    private final UserRepository userRepository;
    private final FarmRepository farmRepository;
    private final CropRepository cropRepository;
    private final SoilInformationRepository soilRepository;
    private final IrrigationInformationRepository irrigationRepository;
    private final CropImageAnalysisRepository analysisRepository;
    private final ExpertQueryRepository queryRepository;
    private final Environment environment;

    @Value("${SEED_DEMO_USERS:false}")
    private boolean seedDemoUsers;

    public DevSampleDataSeeder(
            UserRepository userRepository,
            FarmRepository farmRepository,
            CropRepository cropRepository,
            SoilInformationRepository soilRepository,
            IrrigationInformationRepository irrigationRepository,
            CropImageAnalysisRepository analysisRepository,
            ExpertQueryRepository queryRepository,
            Environment environment) {
        this.userRepository = userRepository;
        this.farmRepository = farmRepository;
        this.cropRepository = cropRepository;
        this.soilRepository = soilRepository;
        this.irrigationRepository = irrigationRepository;
        this.analysisRepository = analysisRepository;
        this.queryRepository = queryRepository;
        this.environment = environment;
    }

    @Override
    public void run(String... args) {
        if (!environment.acceptsProfiles(Profiles.of("dev")) && !seedDemoUsers) {
            return;
        }
        try {
            Optional<User> farmerOpt = userRepository.findByEmail("farmer@agrinexus.com");
            if (farmerOpt.isEmpty()) {
                return;
            }
            User farmer = farmerOpt.get();
            if (!farmRepository.findByUser(farmer).isEmpty()) {
                return;
            }

            Farm puneFarm = new Farm("Sahyadri Valley Plot", "Pune, Maharashtra", 4.5, "Loamy", "Drip Irrigation", farmer);
            puneFarm.setLatitude(18.5204);
            puneFarm.setLongitude(73.8567);
            puneFarm = farmRepository.save(puneFarm);

            Farm nashikFarm = new Farm("Godavari Organic Orchard", "Nashik, Maharashtra", 3.2, "Black Cotton", "Sprinkler System", farmer);
            nashikFarm.setLatitude(19.9975);
            nashikFarm.setLongitude(73.7898);
            nashikFarm = farmRepository.save(nashikFarm);

            cropRepository.saveAll(List.of(
                    new Crop("Tomato", "Arka Rakshak", "Kharif", LocalDate.now().minusDays(35), LocalDate.now().plusDays(45), "GROWING", "Mulched drip rows", puneFarm),
                    new Crop("Wheat", "HD-2967", "Rabi", LocalDate.now().minusDays(20), LocalDate.now().plusDays(85), "PLANTED", "Crown root stage approaching", nashikFarm)
            ));

            soilRepository.save(new SoilInformation(puneFarm, "Loamy", 6.6, 88.0, 44.0, 48.0, 2.8, 52.0));
            irrigationRepository.save(new IrrigationInformation(
                    puneFarm, "Drip Irrigation", "Every 3 days", "Farm Pond",
                    LocalDate.now().minusDays(2), LocalDate.now().plusDays(1), "Morning cycle 45 mins"
            ));

            CropImageAnalysis a1 = new CropImageAnalysis(
                    farmer, "tomato-leaf-1.jpg", "Tomato___Early_blight", 89.4,
                    "Remove infected lower leaves, avoid overhead watering, and apply mancozeb as advised."
            );
            a1.setCreatedAt(LocalDateTime.now().minusDays(3));
            a1.setLowConfidence(false);
            a1.setTopPredictionsJson("[{\"disease\":\"Tomato___Early_blight\",\"confidence\":89.4},{\"disease\":\"Tomato___Late_blight\",\"confidence\":6.8},{\"disease\":\"Tomato___healthy\",\"confidence\":2.1}]");

            CropImageAnalysis a2 = new CropImageAnalysis(
                    farmer, "tomato-leaf-2.jpg", "Tomato___healthy", 94.8,
                    "Crop appears healthy. Continue regular irrigation, fertilization and pest monitoring."
            );
            a2.setCreatedAt(LocalDateTime.now().minusDays(1));
            a2.setLowConfidence(false);
            a2.setTopPredictionsJson("[{\"disease\":\"Tomato___healthy\",\"confidence\":94.8},{\"disease\":\"Tomato___Bacterial_spot\",\"confidence\":3.1},{\"disease\":\"Tomato___Early_blight\",\"confidence\":1.2}]");

            analysisRepository.saveAll(List.of(a1, a2));

            queryRepository.save(new ExpertQuery(farmer, "What is the safest copper fungicide spacing before tomato flowering?"));
            log.info("Seeded dev sample farms, crops, soil/irrigation metrics, disease scans, and expert query.");
        } catch (Exception e) {
            log.warn("Dev sample data seeder skipped: {}", e.getMessage());
        }
    }
}
