package com.agrinexus.config;

import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.KnowledgeBaseService;
import com.agrinexus.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final UserService userService;
    private final KnowledgeBaseService knowledgeBaseService;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    @Value("${ADMIN_PASSWORD:}")
    private String adminPassword;

    @Value("${EXPERT_PASSWORD:}")
    private String expertPassword;

    @Value("${FARMER_PASSWORD:}")
    private String farmerPassword;

    @Value("${SEED_DEMO_USERS:false}")
    private boolean seedDemoUsers;

    public DataInitializer(UserRepository userRepository,
                           UserService userService,
                           KnowledgeBaseService knowledgeBaseService,
                           PasswordEncoder passwordEncoder,
                           Environment environment) {
        this.userRepository = userRepository;
        this.userService = userService;
        this.knowledgeBaseService = knowledgeBaseService;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
    }

    @Override
    public void run(String... args) {
        try {
            boolean isDev = environment.acceptsProfiles(Profiles.of("dev"));
            boolean isProd = environment.acceptsProfiles(Profiles.of("prod"));
            boolean allowDemoUsers = isDev || seedDemoUsers;

            // Seed Admin user in any profile only if missing and ADMIN_PASSWORD is provided
            if (!userRepository.existsByEmail("admin@agrinexus.com")) {
                if (adminPassword != null && !adminPassword.isBlank()) {
                    userRepository.save(new User(
                            "AgriNexus Administrator",
                            "admin@agrinexus.com",
                            passwordEncoder.encode(adminPassword),
                            Role.ADMIN
                    ));
                    log.info("Seeded default admin account: admin@agrinexus.com");
                } else if (isProd) {
                    log.warn("PRODUCTION SAFETY WARNING: ADMIN_PASSWORD is not set; admin@agrinexus.com was NOT created.");
                } else {
                    log.warn("ADMIN_PASSWORD not set; skipping creation of default admin account.");
                }
            }

            if (allowDemoUsers) {
                // Seed default Expert user only if missing and EXPERT_PASSWORD is provided
                if (!userRepository.existsByEmail("expert@agrinexus.com")) {
                    if (expertPassword != null && !expertPassword.isBlank()) {
                        userRepository.save(new User(
                                "Dr. Ramesh Sharma (Agronomist)",
                                "expert@agrinexus.com",
                                passwordEncoder.encode(expertPassword),
                                Role.EXPERT
                        ));
                        log.info("Seeded default expert account: expert@agrinexus.com");
                    } else {
                        log.warn("EXPERT_PASSWORD not set; skipping creation of default expert account.");
                    }
                }

                // Seed default Farmer user only if missing and FARMER_PASSWORD is provided
                if (!userRepository.existsByEmail("farmer@agrinexus.com")) {
                    if (farmerPassword != null && !farmerPassword.isBlank()) {
                        userService.registerUser("Suresh Kumar", "farmer@agrinexus.com", farmerPassword, "FARMER");
                        log.info("Seeded default farmer account: farmer@agrinexus.com");
                    } else {
                        log.warn("FARMER_PASSWORD not set; skipping creation of default farmer account.");
                    }
                }
            } else {
                log.info("Demo user seeding skipped (active only in 'dev' profile or when SEED_DEMO_USERS=true).");
            }

            // Seed RAG Agricultural Knowledge Base
            if (knowledgeBaseService.getAllDocuments().isEmpty()) {
                knowledgeBaseService.addDocument(
                        "Rice Paddy Cultivation & Water Management",
                        "CROP_MANAGEMENT",
                        "Rice requires warm temperatures (20-38°C), high humidity (>70%), and standing water of 2-5cm during vegetative growth. Apply nitrogen in split doses at tillering and panicle initiation. Soil pH between 5.5 and 7.2 is optimal. Monitor regularly for stem borer and bacterial leaf blight.",
                        "ICAR Agricultural Extension Bulletin"
                );

                knowledgeBaseService.addDocument(
                        "Wheat Crop Management & Irrigation Guidelines",
                        "CROP_MANAGEMENT",
                        "Wheat is a Rabi crop requiring cool temperatures (10-25°C) and moderate rainfall (35-100mm). Critical irrigation stages include Crown Root Initiation (CRI at 20-25 days post-sowing), Tillering, Flowering, and Dough stage. Apply 120kg N, 60kg P2O5, and 40kg K2O per hectare.",
                        "National Agronomy Manual"
                );

                knowledgeBaseService.addDocument(
                        "Soil Health, pH & Fertilizer Management",
                        "SOIL_HEALTH",
                        "Soil pH measures acidity or alkalinity on a scale of 0-14. Soil pH of 6.0-7.5 provides maximum nutrient availability for most crops. Acidic soils (pH < 6.0) require agricultural lime (calcium carbonate) application. Alkaline soils (pH > 7.5) benefit from gypsum or organic mulch incorporation.",
                        "Soil Science Society Handbook"
                );

                knowledgeBaseService.addDocument(
                        "Tomato Leaf Disease Prevention & Treatment",
                        "DISEASE_MANAGEMENT",
                        "Common tomato leaf diseases include Early Blight (Alternaria solani), Late Blight (Phytophthora infestans), and Bacterial Spot. Prevent blight by pruning lower leaves touching soil, practicing crop rotation, and applying copper-based fungicides or mancozeb at early symptom onset.",
                        "Plant Pathology & Protection Guide"
                );

                log.info("Seeded RAG Agricultural Knowledge Base and indexed vector chunks.");
            }
        } catch (Exception e) {
            log.warn("Non-fatal warning during initial data seeding: {}", e.getMessage());
        }
    }
}
