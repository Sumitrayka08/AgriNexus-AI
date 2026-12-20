package com.agrinexus.service;

import com.agrinexus.entity.LossPhoto;
import com.agrinexus.entity.LossReport;
import com.agrinexus.entity.Scheme;
import com.agrinexus.repository.SchemeRepository;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.*;
import com.lowagie.text.Image;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Generates evidence-grade crop loss PDF dossier with OpenPDF + zxing-core QR verification link.
 */
@Service
public class LossPdfReportService {

    private final SchemeRepository schemeRepository;
    private final String publicBaseUrl;

    public LossPdfReportService(
            SchemeRepository schemeRepository,
            @Value("${agrinexus.public-base-url:https://agrinexus-ai-frontend.vercel.app}") String publicBaseUrl) {
        this.schemeRepository = schemeRepository;
        this.publicBaseUrl = publicBaseUrl.replaceAll("/+$", "");
    }

    public byte[] generateLossReportPdf(LossReport report, List<LossPhoto> photos) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 36, 36, 40, 40);

        try {
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 17, new Color(16, 185, 129));
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 9.5f, Color.DARK_GRAY);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, new Color(15, 23, 42));
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, new Color(51, 65, 85));
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 9.5f, Color.DARK_GRAY);
            Font monoFont = FontFactory.getFont(FontFactory.COURIER, 8f, new Color(30, 41, 59));

            doc.add(new Paragraph("AgriNexus AI — Crop Loss Evidence Dossier", titleFont));
            doc.add(new Paragraph("Timestamped field damage record with SHA-256 photo digests & QR verification link", subtitleFont));
            doc.add(Chunk.NEWLINE);

            String verifyUrl = publicBaseUrl + "/verify/" + report.getPublicReportId();

            PdfPTable meta = new PdfPTable(2);
            meta.setWidthPercentage(100);
            meta.setSpacingAfter(10f);
            addRow(meta, "Public Report ID", report.getPublicReportId(), labelFont, bodyFont);
            addRow(meta, "Status", report.getStatus(), labelFont, bodyFont);
            addRow(meta, "Farmer", safeAscii(report.getUser().getName(), "Farmer") + " (" + report.getUser().getEmail() + ")", labelFont, bodyFont);
            addRow(meta, "Farm", report.getFarm() != null ? safeAscii(report.getFarm().getFarmName(), "Farm") : "Unspecified", labelFont, bodyFont);
            addRow(meta, "Crop & Damage Event", safeAscii(report.getCrop(), "-") + " | " + safeAscii(report.getEventType(), "-"), labelFont, bodyFont);
            addRow(meta, "Event Date", String.valueOf(report.getEventDate()), labelFont, bodyFont);
            addRow(meta, "Client Captured At", safeAscii(report.getCapturedAtClientIst(), "N/A"), labelFont, bodyFont);
            addRow(meta, "Server Received At", safeAscii(report.getServerReceivedIst(), "N/A"), labelFont, bodyFont);
            addRow(meta, "Finalized Timestamp", safeAscii(report.getFinalizedAtIst(), "Draft (Not Finalized)"), labelFont, bodyFont);
            addRow(meta, "Coordinates", formatCoords(report.getLatitude(), report.getLongitude(), report.getAccuracyMeters()), labelFont, bodyFont);
            addRow(meta, "Report SHA-256 Fingerprint", safeAscii(report.getReportSha256(), "Pending finalization"), labelFont, monoFont);
            addRow(meta, "Public Verification URL", verifyUrl, labelFont, bodyFont);
            doc.add(meta);

            doc.add(new Paragraph("Field Damage Description", sectionFont));
            doc.add(new Paragraph(safeAscii(report.getDescription(), "No description provided."), bodyFont));
            doc.add(Chunk.NEWLINE);

            // Optional insurance loss-intimation window countdown (admin-managed insurance schemes)
            List<Scheme> insuranceSchemes = schemeRepository.findAllByOrderByDeadlineDateAscIdAsc().stream()
                    .filter(s -> Boolean.TRUE.equals(s.getIsInsurance()) && s.getLossIntimationWindowDays() != null)
                    .toList();
            if (!insuranceSchemes.isEmpty()) {
                Scheme ins = insuranceSchemes.get(0);
                long daysSinceEvent = ChronoUnit.DAYS.between(report.getEventDate(), LocalDate.now());
                long remaining = ins.getLossIntimationWindowDays() - daysSinceEvent;
                String countdownMsg = remaining >= 0
                        ? ins.getName() + ": Intimation window ~" + ins.getLossIntimationWindowDays() + " days from event (" + remaining + " day(s) remaining). Official portal: " + ins.getOfficialUrl()
                        : ins.getName() + ": Configured " + ins.getLossIntimationWindowDays() + "-day intimation window may have elapsed. Check portal: " + ins.getOfficialUrl();
                doc.add(new Paragraph("Insurance Claim Intimation Guidance", sectionFont));
                doc.add(new Paragraph(safeAscii(countdownMsg, ""), bodyFont));
                doc.add(Chunk.NEWLINE);
            } else {
                doc.add(new Paragraph("Official Insurance Portal Reference", sectionFont));
                doc.add(new Paragraph("Submit official post-calamity loss intimation promptly via PMFBY (https://pmfby.gov.in/) or your state agriculture portal.", bodyFont));
                doc.add(Chunk.NEWLINE);
            }

            // QR Code block
            try {
                byte[] qrPng = generateQrPngBytes(verifyUrl, 130);
                Image qrImg = Image.getInstance(qrPng);
                qrImg.scaleToFit(110f, 110f);
                doc.add(new Paragraph("Scan QR to Verify Integrity Online", sectionFont));
                doc.add(qrImg);
                doc.add(Chunk.NEWLINE);
            } catch (Exception ignored) {
                // Continue gracefully if QR generation fails
            }

            // Evidence Photos & SHA-256 Digest Table
            doc.add(new Paragraph("Attached Evidence Photos (" + photos.size() + ")", sectionFont));
            for (int i = 0; i < photos.size(); i++) {
                LossPhoto p = photos.get(i);
                Paragraph cap = new Paragraph(
                        "Photo #" + (i + 1) + ": " + safeAscii(p.getOriginalFilename(), "photo.jpg")
                                + " | Server SHA-256: " + p.getServerSha256()
                                + " | Client SHA-256: " + p.getClientSha256(),
                        monoFont
                );
                cap.setSpacingBefore(6f);
                doc.add(cap);

                if (p.getImageBytes() != null && p.getImageBytes().length > 0) {
                    try {
                        Image thumb = Image.getInstance(p.getImageBytes());
                        thumb.scaleToFit(220f, 165f);
                        thumb.setSpacingAfter(6f);
                        doc.add(thumb);
                    } catch (Exception ignored) {
                        // Skip unreadable thumbnail safely
                    }
                }
            }

            doc.add(Chunk.NEWLINE);
            Paragraph disclaimer = new Paragraph(
                    "Integrity Disclaimer: This document is tamper-evident (SHA-256 photo digests + server Asia/Kolkata IST timestamp), NOT tamper-proof. Final crop-loss claim admissibility rests with the inspecting authority or official insurance portal.",
                    subtitleFont
            );
            doc.add(disclaimer);

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate loss report PDF: " + e.getMessage(), e);
        }
    }

    private byte[] generateQrPngBytes(String text, int sizePx) throws Exception {
        QRCodeWriter writer = new QRCodeWriter();
        BitMatrix matrix = writer.encode(text, BarcodeFormat.QR_CODE, sizePx, sizePx);
        BufferedImage img = new BufferedImage(sizePx, sizePx, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < sizePx; x++) {
            for (int y = 0; y < sizePx; y++) {
                img.setRGB(x, y, matrix.get(x, y) ? 0xFF000000 : 0xFFFFFFFF);
            }
        }
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return baos.toByteArray();
    }

    private String formatCoords(Double lat, Double lon, Double acc) {
        if (lat == null || lon == null) return "Not provided";
        String base = String.format("%.5f, %.5f", lat, lon);
        return acc != null ? base + " (+/- " + Math.round(acc) + " m)" : base;
    }

    private void addRow(PdfPTable table, String key, String value, Font labelFont, Font valueFont) {
        PdfPCell k = new PdfPCell(new Phrase(key, labelFont));
        k.setBackgroundColor(new Color(241, 245, 249));
        k.setPadding(5f);
        table.addCell(k);

        PdfPCell v = new PdfPCell(new Phrase(value != null ? value : "", valueFont));
        v.setPadding(5f);
        table.addCell(v);
    }

    private String safeAscii(String raw, String fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        String clean = raw.replaceAll("[^\\x20-\\x7E\\xA0-\\xFF]", " ").trim();
        return clean.isBlank() ? fallback : clean;
    }
}
