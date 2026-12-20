package com.agrinexus.service;

import com.agrinexus.entity.LossPhoto;
import com.agrinexus.entity.LossReport;
import com.agrinexus.repository.LossPhotoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Stores EXIF-stripped, dimension-capped crop-loss images in database storage behind LossPhotoStorage,
 * verifying magic bytes, browser SHA-256 digest before re-encoding, and per-user storage quotas.
 */
@Service
public class DatabaseLossPhotoStorage implements LossPhotoStorage {

    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/jpg", "image/png");

    private final LossPhotoRepository photoRepository;
    private final long maxPhotoBytes;
    private final int maxEdgePx;
    private final long maxUserQuotaBytes;

    public DatabaseLossPhotoStorage(
            LossPhotoRepository photoRepository,
            @Value("${agrinexus.loss.max-photo-bytes:5242880}") long maxPhotoBytes,
            @Value("${agrinexus.loss.max-edge-px:1600}") int maxEdgePx,
            @Value("${agrinexus.loss.max-user-quota-bytes:52428800}") long maxUserQuotaBytes) {
        this.photoRepository = photoRepository;
        this.maxPhotoBytes = maxPhotoBytes;
        this.maxEdgePx = maxEdgePx;
        this.maxUserQuotaBytes = maxUserQuotaBytes;
    }

    @Override
    @Transactional
    public LossPhoto saveVerifiedPhoto(LossReport report,
                                       String originalFilename,
                                       String declaredContentType,
                                       byte[] rawBytes,
                                       String clientSha256,
                                       Double latitude,
                                       Double longitude,
                                       String capturedAtIst) {
        if (rawBytes == null || rawBytes.length == 0) {
            throw new IllegalArgumentException("Uploaded photo cannot be empty.");
        }
        if (rawBytes.length > maxPhotoBytes) {
            throw new IllegalArgumentException("Photo exceeds maximum size of " + (maxPhotoBytes / (1024 * 1024)) + " MB.");
        }

        String detectedFormat = detectImageFormatByMagicBytes(rawBytes);
        if (detectedFormat == null) {
            throw new IllegalArgumentException("Invalid image file: only JPG and PNG files are allowed.");
        }
        if (declaredContentType != null && !declaredContentType.isBlank()
                && !ALLOWED_TYPES.contains(declaredContentType.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Unsupported image content type: " + declaredContentType);
        }

        // Verify raw uploaded bytes against browser WebCrypto SHA-256 BEFORE EXIF stripping/resizing
        String uploadSha256 = sha256Hex(rawBytes);
        String cleanClientHash = clientSha256 != null ? clientSha256.trim().toLowerCase(Locale.ROOT) : "";
        if (!cleanClientHash.isEmpty() && !cleanClientHash.equals(uploadSha256)) {
            throw new IllegalArgumentException("Photo integrity mismatch: client SHA-256 does not match uploaded bytes.");
        }
        if (cleanClientHash.isEmpty()) {
            cleanClientHash = uploadSha256;
        }

        // Strip EXIF & cap dimension at 1600px by redrawing clean BufferedImage via ImageIO
        byte[] cleanedBytes = stripExifAndResize(rawBytes, detectedFormat);
        String storedSha256 = sha256Hex(cleanedBytes);

        long currentUsed = photoRepository.sumBytesByUserId(report.getUser().getId());
        if (currentUsed + cleanedBytes.length > maxUserQuotaBytes) {
            throw new IllegalArgumentException("Per-user evidence photo storage quota exceeded (" + (maxUserQuotaBytes / (1024 * 1024)) + " MB limit).");
        }

        String safeName = sanitizeFilename(originalFilename, detectedFormat);
        String canonicalMime = "png".equals(detectedFormat) ? "image/png" : "image/jpeg";

        LossPhoto photo = new LossPhoto();
        photo.setLossReport(report);
        photo.setOriginalFilename(safeName);
        photo.setContentType(canonicalMime);
        photo.setSizeBytes((long) cleanedBytes.length);
        photo.setClientSha256(cleanClientHash);
        photo.setServerSha256(storedSha256);
        photo.setLatitude(latitude);
        photo.setLongitude(longitude);
        photo.setCapturedAtIst(capturedAtIst);
        photo.setImageBytes(cleanedBytes);
        return photoRepository.save(photo);
    }

    @Override
    public Optional<byte[]> loadPhotoBytes(Long photoId, Long ownerUserId) {
        return photoRepository.findById(photoId)
                .filter(p -> p.getLossReport().getUser().getId().equals(ownerUserId))
                .map(LossPhoto::getImageBytes);
    }

    public static String sha256Hex(byte[] bytes) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(bytes));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    public static String sha256Text(String text) {
        return sha256Hex(text.getBytes(StandardCharsets.UTF_8));
    }

    private byte[] stripExifAndResize(byte[] rawBytes, String format) {
        try (ByteArrayInputStream bais = new ByteArrayInputStream(rawBytes);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            BufferedImage src = ImageIO.read(bais);
            if (src == null) {
                throw new IllegalArgumentException("Unable to decode uploaded image.");
            }
            int w = src.getWidth();
            int h = src.getHeight();
            int targetW = w;
            int targetH = h;
            if (Math.max(w, h) > maxEdgePx) {
                double scale = (double) maxEdgePx / Math.max(w, h);
                targetW = Math.max(1, (int) Math.round(w * scale));
                targetH = Math.max(1, (int) Math.round(h * scale));
            }
            int imageType = "png".equals(format) ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB;
            BufferedImage clean = new BufferedImage(targetW, targetH, imageType);
            Graphics2D g2d = clean.createGraphics();
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            if (imageType == BufferedImage.TYPE_INT_RGB) {
                g2d.setColor(Color.WHITE);
                g2d.fillRect(0, 0, targetW, targetH);
            }
            g2d.drawImage(src, 0, 0, targetW, targetH, null);
            g2d.dispose();

            ImageIO.write(clean, format, baos);
            return baos.toByteArray();
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalArgumentException("Failed to sanitize and resize image: " + ex.getMessage());
        }
    }

    private String detectImageFormatByMagicBytes(byte[] bytes) {
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A) {
            return "png";
        }
        return null;
    }

    private String sanitizeFilename(String originalFilename, String detectedFormat) {
        String base = "loss-photo";
        if (originalFilename != null && !originalFilename.isBlank()) {
            base = originalFilename.replaceAll("[^a-zA-Z0-9._-]", "_");
            if (base.length() > 100) base = base.substring(0, 100);
        }
        return base + "." + detectedFormat;
    }
}
