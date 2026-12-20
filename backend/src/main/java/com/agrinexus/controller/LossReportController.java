package com.agrinexus.controller;

import com.agrinexus.config.PageableUtils;
import com.agrinexus.dto.PagedResponse;
import com.agrinexus.dto.PhaseHDtos.LossReportCreateRequest;
import com.agrinexus.dto.PhaseHDtos.LossReportDto;
import com.agrinexus.entity.LossReport;
import com.agrinexus.entity.User;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.LossPdfReportService;
import com.agrinexus.service.LossReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Set;

@RestController
@RequestMapping("/api/loss-reports")
@Tag(name = "Crop Loss Documentation", description = "Owner-only timestamped crop loss evidence reports and OpenPDF+QR export")
public class LossReportController {

    private static final Set<String> ALLOWED_SORTS = Set.of("id", "createdAt", "eventDate", "status");

    private final LossReportService lossReportService;
    private final LossPdfReportService pdfReportService;
    private final UserRepository userRepository;

    public LossReportController(LossReportService lossReportService,
                                LossPdfReportService pdfReportService,
                                UserRepository userRepository) {
        this.lossReportService = lossReportService;
        this.pdfReportService = pdfReportService;
        this.userRepository = userRepository;
    }

    @PostMapping
    @Operation(summary = "Create a new crop loss report draft with server IST timestamp")
    public ResponseEntity<LossReportDto> createDraft(
            Authentication authentication,
            @Valid @RequestBody LossReportCreateRequest req) {
        User user = getCurrentUser(authentication);
        return ResponseEntity.ok(lossReportService.createDraft(user, req));
    }

    @PostMapping("/{id}/photos")
    @Operation(summary = "Upload and SHA-256 verify a JPG/PNG evidence photo (max 5MB, 10 photos/report)")
    public ResponseEntity<LossReportDto> uploadPhoto(
            Authentication authentication,
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String clientSha256,
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude,
            @RequestParam(required = false) String capturedAtClientIso) throws IOException {
        User user = getCurrentUser(authentication);
        return ResponseEntity.ok(lossReportService.addPhoto(
                user,
                id,
                file.getOriginalFilename(),
                file.getContentType(),
                file.getBytes(),
                clientSha256,
                latitude,
                longitude,
                capturedAtClientIso
        ));
    }

    @PostMapping("/{id}/finalize")
    @Operation(summary = "Finalize a loss report and seal its canonical SHA-256 fingerprint")
    public ResponseEntity<LossReportDto> finalizeReport(
            Authentication authentication,
            @PathVariable Long id) {
        User user = getCurrentUser(authentication);
        return ResponseEntity.ok(lossReportService.finalizeReport(user, id));
    }

    @GetMapping
    @Operation(summary = "List authenticated farmer's crop loss reports")
    public ResponseEntity<PagedResponse<LossReportDto>> listReports(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort) {
        User user = getCurrentUser(authentication);
        Pageable pageable = PageableUtils.createPageable(page, size, sort, "createdAt", ALLOWED_SORTS);
        Page<LossReportDto> res = lossReportService.listReportsForUser(user, pageable);
        return ResponseEntity.ok(PagedResponse.from(res));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get owner-only crop loss report details including photo hashes")
    public ResponseEntity<LossReportDto> getReport(
            Authentication authentication,
            @PathVariable Long id) {
        User user = getCurrentUser(authentication);
        return ResponseEntity.ok(lossReportService.getReportDto(user, id));
    }

    @GetMapping("/{id}/photos/{photoId}")
    @Operation(summary = "Download owner-only EXIF-stripped evidence photo bytes")
    public ResponseEntity<byte[]> getPhoto(
            Authentication authentication,
            @PathVariable Long id,
            @PathVariable Long photoId) {
        User user = getCurrentUser(authentication);
        byte[] bytes = lossReportService.getOwnedPhotoBytes(user, id, photoId);
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).body(bytes);
    }

    @GetMapping("/{id}/pdf")
    @Operation(summary = "Download crop loss evidence PDF dossier with QR verification link")
    public ResponseEntity<byte[]> downloadPdf(
            Authentication authentication,
            @PathVariable Long id) {
        User user = getCurrentUser(authentication);
        LossReportDto reportDto = lossReportService.getReportDto(user, id);
        byte[] pdf = lossReportService.exportReportPdf(user, id, pdfReportService);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(
                ContentDisposition.attachment().filename(reportDto.getPublicReportId() + "-evidence.pdf").build()
        );
        return ResponseEntity.ok().headers(headers).body(pdf);
    }

    private User getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalArgumentException("Unauthorized");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }
}
