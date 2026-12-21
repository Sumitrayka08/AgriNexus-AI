package com.agrinexus.service;

import com.agrinexus.dto.PhaseHDtos.*;
import com.agrinexus.entity.*;
import com.agrinexus.repository.LossPhotoRepository;
import com.agrinexus.repository.LossReportRepository;
import com.agrinexus.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class LossReportService {

    private static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter IST_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'IST (Asia/Kolkata)'");

    private final LossReportRepository reportRepository;
    private final LossPhotoRepository photoRepository;
    private final LossPhotoStorage photoStorage;
    private final FarmService farmService;
    private final UserRepository userRepository;
    private final int maxPhotosPerReport;
    private final String publicBaseUrl;

    public LossReportService(
            LossReportRepository reportRepository,
            LossPhotoRepository photoRepository,
            LossPhotoStorage photoStorage,
            FarmService farmService,
            @Value("${agrinexus.loss.max-photos-per-report:10}") int maxPhotosPerReport,
            @Value("${agrinexus.public-base-url:https://agrinexus-ai-frontend.vercel.app}") String publicBaseUrl) {
        this(reportRepository, photoRepository, photoStorage, farmService, null, maxPhotosPerReport, publicBaseUrl);
    }

    @Autowired
    public LossReportService(
            LossReportRepository reportRepository,
            LossPhotoRepository photoRepository,
            LossPhotoStorage photoStorage,
            FarmService farmService,
            UserRepository userRepository,
            @Value("${agrinexus.loss.max-photos-per-report:10}") int maxPhotosPerReport,
            @Value("${agrinexus.public-base-url:https://agrinexus-ai-frontend.vercel.app}") String publicBaseUrl) {
        this.reportRepository = reportRepository;
        this.photoRepository = photoRepository;
        this.photoStorage = photoStorage;
        this.farmService = farmService;
        this.userRepository = userRepository;
        this.maxPhotosPerReport = maxPhotosPerReport;
        this.publicBaseUrl = publicBaseUrl.replaceAll("/+$", "");
    }

    @Transactional
    public LossReportDto createDraft(User user, LossReportCreateRequest req) {
        Farm farm = null;
        if (req.getFarmId() != null) {
            farm = farmService.getFarmByIdAndUser(req.getFarmId(), user);
        }

        LossReport report = new LossReport();
        report.setPublicReportId("LOSS-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase());
        report.setUser(user);
        report.setFarm(farm);
        report.setCrop(req.getCrop().trim());
        report.setEventType(req.getEventType().trim());
        report.setEventDate(req.getEventDate());
        report.setDescription(req.getDescription().trim());
        report.setLatitude(req.getLatitude());
        report.setLongitude(req.getLongitude());
        report.setAccuracyMeters(req.getAccuracyMeters());
        report.setCapturedAtClientIst(formatToIstOrKeep(req.getCapturedAtClientIso()));
        report.setServerReceivedIst(ZonedDateTime.now(IST_ZONE).format(IST_FMT));
        report.setStatus("DRAFT");
        report.setPhotoCount(0);

        LossReport saved = reportRepository.save(report);
        return toDto(saved, List.of());
    }

    @Transactional
    public LossReportDto addPhoto(User user,
                                  Long reportId,
                                  String originalFilename,
                                  String contentType,
                                  byte[] rawBytes,
                                  String clientSha256,
                                  Double latitude,
                                  Double longitude,
                                  String capturedAtClientIso) {
        if (userRepository != null) {
            userRepository.findByIdForUpdate(user.getId());
        }
        LossReport report = reportRepository.findByIdForUpdate(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Loss report not found: " + reportId));
        if (user.getRole() != Role.ADMIN && !report.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You do not have permission to access this loss report.");
        }
        if ("FINAL".equalsIgnoreCase(report.getStatus())) {
            throw new IllegalArgumentException("Finalized loss reports cannot accept additional photos.");
        }
        List<LossPhoto> existingPhotos = photoRepository.findByLossReportOrderByIdAsc(report);
        if (existingPhotos.size() >= maxPhotosPerReport) {
            throw new IllegalArgumentException("Maximum of " + maxPhotosPerReport + " photos allowed per loss report.");
        }

        photoStorage.saveVerifiedPhoto(
                report,
                originalFilename,
                contentType,
                rawBytes,
                clientSha256,
                latitude,
                longitude,
                formatToIstOrKeep(capturedAtClientIso)
        );

        List<LossPhoto> updated = photoRepository.findByLossReportOrderByIdAsc(report);
        report.setPhotoCount(updated.size());
        reportRepository.save(report);
        return toDto(report, updated);
    }

    @Transactional
    public LossReportDto finalizeReport(User user, Long reportId) {
        LossReport report = reportRepository.findByIdForUpdate(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Loss report not found: " + reportId));
        if (user.getRole() != Role.ADMIN && !report.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You do not have permission to access this loss report.");
        }
        List<LossPhoto> photos = photoRepository.findByLossReportOrderByIdAsc(report);
        if (photos.isEmpty()) {
            throw new IllegalArgumentException("Attach at least one evidence photo before finalizing the loss report.");
        }

        if (!"FINAL".equalsIgnoreCase(report.getStatus()) || report.getReportSha256() == null) {
            String finalizedIst = ZonedDateTime.now(IST_ZONE).format(IST_FMT);
            StringBuilder canonical = new StringBuilder();
            canonical.append(report.getPublicReportId()).append('|')
                    .append(report.getUser().getId()).append('|')
                    .append(report.getCrop()).append('|')
                    .append(report.getEventType()).append('|')
                    .append(report.getEventDate()).append('|')
                    .append(report.getDescription()).append('|')
                    .append(report.getLatitude()).append('|')
                    .append(report.getLongitude()).append('|')
                    .append(report.getServerReceivedIst()).append('|')
                    .append(finalizedIst);

            for (LossPhoto p : photos) {
                canonical.append('|').append(p.getClientSha256()).append(':').append(p.getServerSha256());
            }

            report.setFinalizedAtIst(finalizedIst);
            report.setReportSha256(DatabaseLossPhotoStorage.sha256Text(canonical.toString()));
            report.setStatus("FINAL");
            report.setPhotoCount(photos.size());
            report = reportRepository.save(report);
        }
        return toDto(report, photos);
    }

    @Transactional(readOnly = true)
    public Page<LossReportDto> listReportsForUser(User user, Pageable pageable) {
        return reportRepository.findByUserOrderByCreatedAtDesc(user, pageable)
                .map(r -> toDto(r, List.of()));
    }

    @Transactional(readOnly = true)
    public LossReportDto getReportDto(User user, Long reportId) {
        LossReport report = getOwnedEntity(user, reportId);
        List<LossPhoto> photos = photoRepository.findByLossReportOrderByIdAsc(report);
        return toDto(report, photos);
    }

    @Transactional(readOnly = true)
    public LossReport getOwnedEntity(User user, Long reportId) {
        LossReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Loss report not found: " + reportId));
        if (user.getRole() != Role.ADMIN && !report.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You do not have permission to access this loss report.");
        }
        return report;
    }

    @Transactional(readOnly = true)
    public byte[] exportReportPdf(User user, Long reportId, LossPdfReportService pdfService) {
        LossReport report = getOwnedEntity(user, reportId);
        // Touch lazy associations inside transaction
        if (report.getUser() != null) {
            report.getUser().getEmail();
        }
        if (report.getFarm() != null) {
            report.getFarm().getFarmName();
        }
        List<LossPhoto> photos = photoRepository.findByLossReportOrderByIdAsc(report);
        return pdfService.generateLossReportPdf(report, photos);
    }

    public List<LossPhoto> getReportPhotos(LossReport report) {
        return photoRepository.findByLossReportOrderByIdAsc(report);
    }

    @Transactional(readOnly = true)
    public byte[] getOwnedPhotoBytes(User user, Long reportId, Long photoId) {
        LossReport report = getOwnedEntity(user, reportId);
        return photoRepository.findById(photoId)
                .filter(p -> p.getLossReport().getId().equals(report.getId()))
                .map(LossPhoto::getImageBytes)
                .orElseThrow(() -> new IllegalArgumentException("Photo not found: " + photoId));
    }

    /**
     * Public integrity verification without exposing personal data, photos, or coordinates.
     */
    @Transactional(readOnly = true)
    public Optional<PublicVerificationDto> verifyPublicReport(String publicReportId) {
        if (publicReportId == null || !publicReportId.matches("^LOSS-[A-Za-z0-9-]{6,40}$")) {
            return Optional.empty();
        }
        Optional<LossReport> opt = reportRepository.findByPublicReportId(publicReportId.trim());
        if (opt.isEmpty()) {
            return Optional.empty();
        }
        LossReport r = opt.get();
        if (!"FINAL".equalsIgnoreCase(r.getStatus()) || r.getReportSha256() == null) {
            return Optional.empty();
        }
        List<LossPhoto> photos = photoRepository.findByLossReportOrderByIdAsc(r);
        PublicVerificationDto dto = new PublicVerificationDto();
        dto.setVerified(true);
        dto.setStatus("VERIFIED");
        dto.setReportId(r.getPublicReportId());
        dto.setFinalizedAtIst(r.getFinalizedAtIst());
        dto.setReportSha256(r.getReportSha256());
        dto.setPhotoCount(photos.size());
        dto.setPhotoSha256List(photos.stream().map(LossPhoto::getServerSha256).toList());
        dto.setNotice("Integrity check confirms this report hash and server IST timestamp match AgriNexus records. Personal details and photos are withheld for farmer privacy. Tamper-evident, not tamper-proof.");
        return Optional.of(dto);
    }

    private String formatToIstOrKeep(String rawIso) {
        if (rawIso == null || rawIso.isBlank()) {
            return ZonedDateTime.now(IST_ZONE).format(IST_FMT);
        }
        try {
            Instant instant = Instant.parse(rawIso.trim());
            return instant.atZone(IST_ZONE).format(IST_FMT);
        } catch (Exception ex) {
            return rawIso.trim();
        }
    }

    private LossReportDto toDto(LossReport r, List<LossPhoto> photos) {
        LossReportDto dto = new LossReportDto();
        dto.setId(r.getId());
        dto.setPublicReportId(r.getPublicReportId());
        dto.setFarmId(r.getFarm() != null ? r.getFarm().getId() : null);
        dto.setFarmName(r.getFarm() != null ? r.getFarm().getFarmName() : null);
        dto.setCrop(r.getCrop());
        dto.setEventType(r.getEventType());
        dto.setEventDate(r.getEventDate());
        dto.setDescription(r.getDescription());
        dto.setLatitude(r.getLatitude());
        dto.setLongitude(r.getLongitude());
        dto.setAccuracyMeters(r.getAccuracyMeters());
        dto.setCapturedAtClientIst(r.getCapturedAtClientIst());
        dto.setServerReceivedIst(r.getServerReceivedIst());
        dto.setFinalizedAtIst(r.getFinalizedAtIst());
        dto.setReportSha256(r.getReportSha256());
        dto.setStatus(r.getStatus());
        dto.setPhotoCount(r.getPhotoCount());
        dto.setVerifyUrl(publicBaseUrl + "/verify/" + r.getPublicReportId());
        dto.setPhotos(photos.stream().map(p -> {
            LossPhotoSummaryDto ps = new LossPhotoSummaryDto();
            ps.setId(p.getId());
            ps.setOriginalFilename(p.getOriginalFilename());
            ps.setContentType(p.getContentType());
            ps.setSizeBytes(p.getSizeBytes());
            ps.setClientSha256(p.getClientSha256());
            ps.setServerSha256(p.getServerSha256());
            ps.setLatitude(p.getLatitude());
            ps.setLongitude(p.getLongitude());
            ps.setCapturedAtIst(p.getCapturedAtIst());
            return ps;
        }).toList());
        return dto;
    }
}
