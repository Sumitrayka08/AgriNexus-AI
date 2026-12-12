package com.agrinexus;

import com.agrinexus.config.CacheConfig;
import com.agrinexus.entity.Farm;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.repository.FarmRepository;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.AgronomicRuleEngine;
import com.agrinexus.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@TestPropertySource(properties = {
        "JWT_SECRET=TestSecretKeyForMavenBuildsWithSufficientLength32Bytes!",
        "spring.datasource.url=jdbc:h2:mem:paginationcachedb;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
class PaginationAndCacheTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FarmRepository farmRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private AgronomicRuleEngine agronomicRuleEngine;

    @Autowired
    private CacheManager cacheManager;

    private MockMvc mockMvc;
    private String farmerToken;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        farmRepository.deleteAll();
        userRepository.deleteAll();

        User farmer = userRepository.save(new User(
                "Paged Farmer",
                "paged-farmer@test.com",
                passwordEncoder.encode("REDACTED"),
                Role.FARMER
        ));
        farmerToken = jwtService.generateToken(farmer.getEmail(), farmer.getRole().name());

        farmRepository.save(new Farm("Alpha Plot", "Pune", 3.0, "Loamy", "Drip", farmer));
        farmRepository.save(new Farm("Beta Plot", "Nashik", 4.5, "Black", "Sprinkler", farmer));
        farmRepository.save(new Farm("Gamma Plot", "Nagpur", 2.0, "Clay", "Flood", farmer));
    }

    @Test
    void farmsEndpointSupportsPaginationAndSorting() throws Exception {
        mockMvc.perform(get("/api/farms")
                        .param("page", "0")
                        .param("size", "2")
                        .param("sort", "farmName,asc")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].farmName").value("Alpha Plot"))
                .andExpect(jsonPath("$.content[1].farmName").value("Beta Plot"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));
    }

    @Test
    void validationErrorReturnsClean400JsonDetails() throws Exception {
        mockMvc.perform(post("/api/farms")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"farmName\":\"\",\"area\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.details.farmName").exists())
                .andExpect(jsonPath("$.details.area").exists());
    }

    @Test
    void agronomicRuleEngineCachesEvaluationsInCaffeine() {
        Cache cache = cacheManager.getCache(CacheConfig.CROP_RECOMMENDATION_RULES_CACHE);
        assertNotNull(cache);
        cache.clear();

        AgronomicRuleEngine.AgronomicResult first =
                agronomicRuleEngine.evaluate(90, 45, 45, 28, 82, 6.5, 220);
        assertEquals("Rice", first.crop());

        Object cachedValue = cache.get("90.0:45.0:45.0:28.0:82.0:6.5:220.0", Object.class);
        assertNotNull(cachedValue);
    }
}
