package com.agrinexus;

import com.agrinexus.dto.AiPredictionResponse;
import com.agrinexus.entity.CropImageAnalysis;
import com.agrinexus.entity.Farm;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.service.PdfReportService;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PdfReportServiceTests {

    private String extractAllText(byte[] pdfBytes) throws Exception {
        try (PdfReader reader = new PdfReader(pdfBytes)) {
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            StringBuilder sb = new StringBuilder();
            for (int page = 1; page <= reader.getNumberOfPages(); page++) {
                sb.append(extractor.getTextFromPage(page)).append('\n');
            }
            return sb.toString();
        }
    }

    @Test
    void generatesValidPdfReportWithIstZoneSelectedCropAndTop3() throws Exception {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream imgOut = new ByteArrayOutputStream();
        ImageIO.write(img, "png", imgOut);
        String base64Heatmap = Base64.getEncoder().encodeToString(imgOut.toByteArray());

        User farmer = new User("Asha Patel", "asha@farm.com", "pw", Role.FARMER);
        farmer.setId(5L);

        Farm farm = new Farm("Green Valley", "Pune", 4.5, "Loamy", "Drip", farmer);
        farm.setId(9L);

        CropImageAnalysis analysis = new CropImageAnalysis(
                farmer, "leaf-01.png", "Tomato___Early_blight", 87.6, "Remove infected lower foliage."
        );
        analysis.setId(101L);
        analysis.setCreatedAt(LocalDateTime.of(2026, 12, 12, 10, 30));
        analysis.setSelectedCrop("Tomato");
        analysis.setHeatmapBase64(base64Heatmap);
        analysis.setLowConfidence(false);

        List<AiPredictionResponse.TopPrediction> top3 = List.of(
                new AiPredictionResponse.TopPrediction("Tomato___Early_blight", 87.6, "Remove infected lower foliage."),
                new AiPredictionResponse.TopPrediction("Tomato___Late_blight", 8.1, "Avoid overhead watering."),
                new AiPredictionResponse.TopPrediction("Tomato___Target_Spot", 2.3, "Improve airflow.")
        );

        PdfReportService service = new PdfReportService();
        byte[] pdfBytes = service.generateAnalysisReport(analysis, top3, farmer, List.of(farm), ZoneId.of("UTC"));

        assertNotNull(pdfBytes);
        assertTrue(pdfBytes.length > 500);
        String header = new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII);
        assertEquals("%PDF-", header);

        String text = extractAllText(pdfBytes);
        assertTrue(text.contains("2026-12-12 16:00 IST (Asia/Kolkata)"), "Expected UTC->IST conversion with zone label: " + text);
        assertTrue(text.contains("Tomato"), "Expected selected crop");
        assertTrue(text.contains("Tomato   Early blight") || text.contains("Tomato Early blight") || text.contains("Early blight"));
        assertFalse(text.contains("Uncertain result"), "High-confidence report should not be marked uncertain");
        assertTrue(text.contains("87.60%"));
        assertTrue(text.contains("8.10%"));
        assertTrue(text.contains("2.30%"));
        assertTrue(text.contains("English") && text.contains("Hindi and Telugu"));
    }

    @Test
    void lowConfidenceReportShowsUncertainLabelAdvisoryAndNotSpecifiedCrop() throws Exception {
        User farmer = new User("Ravi Kumar", "ravi@farm.com", "pw", Role.FARMER);
        farmer.setId(8L);

        CropImageAnalysis analysis = new CropImageAnalysis(
                farmer, "blurry-leaf.jpg", "Apple___Apple_scab", 42.15, "Capture a clearer close-up photo in daylight."
        );
        analysis.setId(202L);
        analysis.setCreatedAt(LocalDateTime.of(2026, 12, 12, 15, 45));
        analysis.setSelectedCrop(null);
        analysis.setLowConfidence(true);

        List<AiPredictionResponse.TopPrediction> top3 = List.of(
                new AiPredictionResponse.TopPrediction("Apple___Apple_scab", 42.15, "Capture a clearer close-up photo."),
                new AiPredictionResponse.TopPrediction("Apple___Black_rot", 31.40, "Inspect nearby fruit."),
                new AiPredictionResponse.TopPrediction("Apple___healthy", 18.20, "Monitor weekly.")
        );

        PdfReportService service = new PdfReportService();
        byte[] pdfBytes = service.generateAnalysisReport(analysis, top3, farmer, List.of(), ZoneId.of("Asia/Kolkata"));

        String text = extractAllText(pdfBytes);
        assertTrue(text.contains("2026-12-12 15:45 IST (Asia/Kolkata)"), "Expected IST timestamp with zone label: " + text);
        assertTrue(text.contains("Not specified"), "Expected 'Not specified' fallback when crop is blank/null");
        assertTrue(text.contains("Uncertain result - Apple   Apple scab")
                || text.contains("Uncertain result - Apple Apple scab")
                || text.contains("Uncertain result - "), "Expected uncertain primary label: " + text);
        assertTrue(text.contains("Low Confidence (<60%)"), "Expected low confidence advisory text");
        assertTrue(text.contains("42.15%"));
        assertTrue(text.contains("31.40%"));
        assertTrue(text.contains("18.20%"));
    }
}
