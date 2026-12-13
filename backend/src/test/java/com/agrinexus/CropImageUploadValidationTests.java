package com.agrinexus;

import com.agrinexus.dto.CropImageAnalysisResponse;
import com.agrinexus.entity.CropImageAnalysis;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.exception.AiServiceUnavailableException;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.CropImageAnalysisService;
import com.agrinexus.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@TestPropertySource(properties = {
    "JWT_SECRET=TestSecretKeyForMavenBuildsWithSufficientLength32Bytes!",
    "spring.datasource.url=jdbc:h2:mem:uploadtestdb;DB_CLOSE_DELAY=-1;MODE=MySQL",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
    "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class CropImageUploadValidationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private CropImageAnalysisService cropImageAnalysisService;

    private MockMvc mockMvc;
    private String farmerToken;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        User farmer = userRepository.findByEmail("upload-farmer@test.com")
                .orElseGet(() -> userRepository.save(new User("Upload Farmer", "upload-farmer@test.com", passwordEncoder.encode("REDACTED"), Role.FARMER)));
        farmerToken = jwtService.generateToken(farmer.getEmail(), farmer.getRole().name());

        when(cropImageAnalysisService.analyzeImage(any(User.class), anyString(), any(Path.class), anyBoolean()))
                .thenAnswer(invocation -> {
                    User u = invocation.getArgument(0);
                    String serverName = invocation.getArgument(1);
                    Path savedPath = invocation.getArgument(2);
                    Files.deleteIfExists(savedPath);
                    CropImageAnalysis analysis = new CropImageAnalysis(u, serverName, "Tomato___healthy", 99.1, "Healthy");
                    analysis.setId(1L);
                    return analysis;
                });

        when(cropImageAnalysisService.toResponse(any(CropImageAnalysis.class)))
                .thenAnswer(invocation -> {
                    CropImageAnalysis a = invocation.getArgument(0);
                    CropImageAnalysisResponse dto = new CropImageAnalysisResponse();
                    dto.setId(a.getId());
                    dto.setImageName(a.getImageName());
                    dto.setDisease(a.getDisease());
                    dto.setConfidence(a.getConfidence());
                    dto.setRecommendation(a.getRecommendation());
                    dto.setLowConfidence(Boolean.TRUE.equals(a.getLowConfidence()));
                    dto.setCreatedAt(a.getCreatedAt());
                    return dto;
                });
    }

    @Test
    void rejectsOversizedFileOver5MB() throws Exception {
        byte[] oversized = new byte[(5 * 1024 * 1024) + 1];
        oversized[0] = (byte) 0xFF;
        oversized[1] = (byte) 0xD8;
        oversized[2] = (byte) 0xFF;

        MockMultipartFile file = new MockMultipartFile("file", "big.jpg", "image/jpeg", oversized);
        mockMvc.perform(multipart("/api/crop-image/analyze")
                        .file(file)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsDisallowedExtensionAndContentTypeAndSpoofedMagicBytes() throws Exception {
        byte[] jpegBytes = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
        MockMultipartFile badExt = new MockMultipartFile("file", "leaf.gif", "image/jpeg", jpegBytes);
        mockMvc.perform(multipart("/api/crop-image/analyze")
                        .file(badExt)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isBadRequest());

        MockMultipartFile badMime = new MockMultipartFile("file", "leaf.jpg", "text/plain", jpegBytes);
        mockMvc.perform(multipart("/api/crop-image/analyze")
                        .file(badMime)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isBadRequest());

        MockMultipartFile spoofedBytes = new MockMultipartFile("file", "leaf.jpg", "image/jpeg", "not-an-image".getBytes());
        mockMvc.perform(multipart("/api/crop-image/analyze")
                        .file(spoofedBytes)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void acceptsValidJpegAndPngWithServerGeneratedUuidFilename() throws Exception {
        byte[] jpegBytes = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
        MockMultipartFile validJpeg = new MockMultipartFile("file", "../../evil-name.jpeg", "image/jpeg", jpegBytes);

        mockMvc.perform(multipart("/api/crop-image/analyze")
                        .file(validJpeg)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageName").value(not("../../evil-name.jpeg")))
                .andExpect(jsonPath("$.imageName").value(endsWith(".jpg")));

        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00};
        MockMultipartFile validPng = new MockMultipartFile("file", "my-leaf.png", "image/png", pngBytes);

        mockMvc.perform(multipart("/api/crop-image/analyze")
                        .file(validPng)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageName").value(not("my-leaf.png")))
                .andExpect(jsonPath("$.imageName").value(endsWith(".png")));
    }

    @Test
    void returnsSanitized503WithRetryAfterAndLocalizedMessageWhenAiServiceUnavailable() throws Exception {
        String upstreamSecretBody = "RAW_UPSTREAM_INTERNAL_BODY_XYZ";
        when(cropImageAnalysisService.analyzeImage(any(User.class), anyString(), any(Path.class), anyBoolean()))
                .thenThrow(new AiServiceUnavailableException(60, new RuntimeException(upstreamSecretBody)));

        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00};
        MockMultipartFile validPng = new MockMultipartFile("file", "leaf.png", "image/png", pngBytes);

        mockMvc.perform(multipart("/api/crop-image/analyze")
                        .file(validPng)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isServiceUnavailable())
                .andExpect(header().string("Retry-After", "60"))
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.retryAfterSeconds").value(60))
                .andExpect(jsonPath("$.message").value("The AI service is waking up, please try again in about a minute"))
                .andExpect(content().string(not(containsString(upstreamSecretBody))));

        mockMvc.perform(multipart("/api/crop-image/analyze?lang=hi")
                        .file(validPng)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isServiceUnavailable())
                .andExpect(header().string("Retry-After", "60"))
                .andExpect(jsonPath("$.message").value(containsString("AI सेवा")));

        mockMvc.perform(multipart("/api/crop-image/analyze")
                        .file(validPng)
                        .header("Accept-Language", "te-IN,te;q=0.9")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isServiceUnavailable())
                .andExpect(header().string("Retry-After", "60"))
                .andExpect(jsonPath("$.message").value(containsString("AI సేవ")));
    }
}
