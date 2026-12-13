package com.agrinexus;

import com.agrinexus.dto.CropImageAnalysisResponse;
import com.agrinexus.entity.CropImageAnalysis;
import com.agrinexus.entity.User;
import com.agrinexus.exception.GlobalExceptionHandler;
import com.agrinexus.service.LocalizationService;
import com.agrinexus.service.PdfReportService;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PhaseCLocalizationTests {

    private final LocalizationService localizationService = new LocalizationService();
    private final GlobalExceptionHandler exceptionHandler = new GlobalExceptionHandler(localizationService);
    private final PdfReportService pdfReportService = new PdfReportService();

    @Test
    void localizationServiceTranslatesErrorAndValidationMessagesAcrossEnHiTe() {
        assertEquals("Request validation failed", localizationService.localizeValidationFailed("en"));
        assertTrue(localizationService.localizeValidationFailed("hi-IN").contains("सत्यापन"));
        assertTrue(localizationService.localizeValidationFailed("te").contains("ధృవీకరణ"));

        assertTrue(localizationService.localizeMaxUploadExceeded("hi").contains("5 MB"));
        assertTrue(localizationService.localizeMaxUploadExceeded("te").contains("5 MB"));
    }

    @Test
    void globalExceptionHandlerLocalizesMalformedJsonUsingAcceptLanguage() {
        MockHttpServletRequest reqTe = new MockHttpServletRequest();
        reqTe.addHeader("Accept-Language", "te-IN,te;q=0.9");

        ResponseEntity<?> resTe = exceptionHandler.handleUnreadableMessage(null, reqTe);
        assertEquals(400, resTe.getStatusCode().value());
        @SuppressWarnings("unchecked")
        Map<String, Object> bodyTe = (Map<String, Object>) resTe.getBody();
        assertNotNull(bodyTe);
        assertTrue(bodyTe.get("message").toString().contains("ఫార్మాట్"));
    }

    @Test
    void pdfReportSafelyFallsBackForNonAsciiNamesAndIncludesEnglishCompatibilityNote() throws Exception {
        User user = new User();
        user.setName("రమేష్");
        user.setEmail("ramesh@agrinexus.com");

        CropImageAnalysis analysis = new CropImageAnalysis();
        analysis.setId(12L);
        analysis.setUser(user);
        analysis.setImageName("leaf.jpg");
        analysis.setDisease("Tomato___Early_blight");
        analysis.setConfidence(89.5);
        analysis.setLowConfidence(false);
        analysis.setSelectedCrop("Tomato");
        analysis.setRecommendation("Apply recommended fungicide.");
        analysis.setCreatedAt(LocalDateTime.of(2026, 12, 13, 18, 0));

        byte[] pdfBytes = pdfReportService.generateAnalysisReport(
                analysis,
                List.of(),
                user,
                List.of()
        );

        assertTrue(pdfBytes.length > 500);
        try (PdfReader reader = new PdfReader(pdfBytes)) {
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            String text = extractor.getTextFromPage(1);
            assertTrue(text.contains("Farmer"));
            assertTrue(text.contains("universal Helvetica compatibility"));
        }
    }
}
