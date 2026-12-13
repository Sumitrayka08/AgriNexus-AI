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

            Farm karimnagarFarm = new Farm("Manair Delta Paddy Plot", "Karimnagar, Telangana", 5.2, "Alluvial", "Canal / Flood", farmer);
            karimnagarFarm.setLatitude(18.4386);
            karimnagarFarm.setLongitude(79.1288);
            karimnagarFarm = farmRepository.save(karimnagarFarm);

            Farm nizamabadFarm = new Farm("Godavari Black Soil Farm", "Nizamabad, Telangana", 4.0, "Black Cotton", "Drip Irrigation", farmer);
            nizamabadFarm.setLatitude(18.6725);
            nizamabadFarm.setLongitude(78.0941);
            nizamabadFarm = farmRepository.save(nizamabadFarm);

            Farm siddipetFarm = new Farm("Siddipet Red Loam Orchard", "Siddipet, Telangana", 2.8, "Red Soil", "Drip Irrigation", farmer);
            siddipetFarm.setLatitude(18.1019);
            siddipetFarm.setLongitude(78.8521);
            siddipetFarm = farmRepository.save(siddipetFarm);

            Farm warangalFarm = new Farm("Warangal Maize & Chilli Block", "Warangal, Telangana", 3.5, "Sandy Loam", "Sprinkler System", farmer);
            warangalFarm.setLatitude(17.9689);
            warangalFarm.setLongitude(79.5941);
            warangalFarm = farmRepository.save(warangalFarm);

            cropRepository.saveAll(List.of(
                    new Crop("Paddy (Rice)", "Telangana Sona (RNR 15048)", "Kharif", LocalDate.now().minusDays(42), LocalDate.now().plusDays(72), "VEGETATIVE", "Active tillering stage; maintain 3 cm standing water", karimnagarFarm),
                    new Crop("Cotton", "Bt Hybrid BG-II", "Kharif", LocalDate.now().minusDays(55), LocalDate.now().plusDays(65), "FLOWERING", "Boll formation stage; monitor moisture and pink bollworm traps", nizamabadFarm),
                    new Crop("Tomato", "Arka Vikas", "Rabi", LocalDate.now().minusDays(32), LocalDate.now().plusDays(48), "VEGETATIVE", "Mulched drip rows with staked trellises", siddipetFarm),
                    new Crop("Maize", "DHM-117", "Rabi", LocalDate.now().minusDays(22), LocalDate.now().plusDays(78), "PLANTED", "Basal NPK applied; watching leaf whorls for fall armyworm", warangalFarm)
            ));

            soilRepository.saveAll(List.of(
                    new SoilInformation(karimnagarFarm, "Alluvial", 6.8, 108.0, 48.0, 54.0, 3.1, 68.0),
                    new SoilInformation(nizamabadFarm, "Black Cotton", 7.3, 84.0, 42.0, 62.0, 2.4, 46.0),
                    new SoilInformation(siddipetFarm, "Red Soil", 6.4, 92.0, 38.0, 46.0, 2.7, 50.0)
            ));

            irrigationRepository.saveAll(List.of(
                    new IrrigationInformation(
                            nizamabadFarm, "Drip Irrigation", "Every 3 days", "Borewell",
                            LocalDate.now().minusDays(2), LocalDate.now().plusDays(1), "Morning 90-minute drip fertigation cycle"
                    ),
                    new IrrigationInformation(
                            siddipetFarm, "Drip Irrigation", "Every 2 days", "Farm Pond",
                            LocalDate.now().minusDays(1), LocalDate.now().plusDays(1), "Dawn cycle at 40 PSI before midday heat"
                    )
            ));

            CropImageAnalysis a1 = new CropImageAnalysis(
                    farmer, "siddipet-tomato-early-blight.jpg", "Tomato___Early_blight", 89.4,
                    "Remove infected lower leaves, avoid overhead watering, and apply mancozeb as advised."
            );
            a1.setSelectedCrop("Tomato");
            a1.setCreatedAt(LocalDateTime.now().minusDays(4));
            a1.setLowConfidence(false);
            a1.setTopPredictionsJson("[{\"disease\":\"Tomato___Early_blight\",\"confidence\":89.4},{\"disease\":\"Tomato___Late_blight\",\"confidence\":6.8},{\"disease\":\"Tomato___healthy\",\"confidence\":2.1}]");

            CropImageAnalysis a2 = new CropImageAnalysis(
                    farmer, "siddipet-tomato-healthy.jpg", "Tomato___healthy", 94.8,
                    "Crop appears healthy. Continue regular irrigation, fertilization and pest monitoring."
            );
            a2.setSelectedCrop("Tomato");
            a2.setCreatedAt(LocalDateTime.now().minusDays(2));
            a2.setLowConfidence(false);
            a2.setTopPredictionsJson("[{\"disease\":\"Tomato___healthy\",\"confidence\":94.8},{\"disease\":\"Tomato___Bacterial_spot\",\"confidence\":3.1},{\"disease\":\"Tomato___Early_blight\",\"confidence\":1.2}]");

            CropImageAnalysis a3 = new CropImageAnalysis(
                    farmer, "warangal-maize-rust.jpg", "Corn_(maize)___Common_rust_", 86.2,
                    "Apply triazole-based fungicide spray and remove heavily rusted lower leaves to reduce spread."
            );
            a3.setSelectedCrop("Corn (maize)");
            a3.setCreatedAt(LocalDateTime.now().minusDays(1));
            a3.setLowConfidence(false);
            a3.setTopPredictionsJson("[{\"disease\":\"Corn_(maize)___Common_rust_\",\"confidence\":86.2},{\"disease\":\"Corn_(maize)___Northern_Leaf_Blight\",\"confidence\":9.4},{\"disease\":\"Corn_(maize)___healthy\",\"confidence\":4.4}]");

            analysisRepository.saveAll(List.of(a1, a2, a3));

            queryRepository.saveAll(List.of(
                    new ExpertQuery(farmer, "In Siddipet red soil, my lower tomato leaves have concentric brown rings after yesterday's dew — should I spray copper oxychloride or mancozeb first?"),
                    new ExpertQuery(farmer, "My Telangana Sona paddy crop in Karimnagar is 42 days old; how much urea top-dressing should I apply before panicle initiation?")
            ));
            log.info("Seeded Telangana dev sample farms, crops, soil/irrigation metrics, disease scans, and expert queries.");
        } catch (Exception e) {
            log.warn("Dev sample data seeder skipped: {}", e.getMessage());
        }
    }
}
