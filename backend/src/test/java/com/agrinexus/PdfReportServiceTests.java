package com.agrinexus;

import com.agrinexus.dto.AiPredictionResponse;
import com.agrinexus.entity.CropImageAnalysis;
import com.agrinexus.entity.Farm;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.service.PdfReportService;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PdfReportServiceTests {

    @Test
    void generatesValidPdfReportWithMetadataAndHeatmap() throws Exception {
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
        analysis.setHeatmapBase64(base64Heatmap);
        analysis.setLowConfidence(false);

        List<AiPredictionResponse.TopPrediction> top3 = List.of(
                new AiPredictionResponse.TopPrediction("Tomato___Early_blight", 87.6, "Remove infected lower foliage."),
                new AiPredictionResponse.TopPrediction("Tomato___Late_blight", 8.1, "Avoid overhead watering.")
        );

        PdfReportService service = new PdfReportService();
        byte[] pdfBytes = service.generateAnalysisReport(analysis, top3, farmer, List.of(farm));

        assertNotNull(pdfBytes);
        assertTrue(pdfBytes.length > 500);
        String header = new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII);
        assertEquals("%PDF-", header);
    }
}
