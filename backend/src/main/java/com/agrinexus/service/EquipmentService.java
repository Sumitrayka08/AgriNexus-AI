package com.agrinexus.service;

import com.agrinexus.dto.PhaseIDtos.*;
import com.agrinexus.entity.*;
import com.agrinexus.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.util.*;

@Service
public class EquipmentService {

    public static final String ESTIMATE_DISCLAIMER =
            "Indicative estimate only. Agreements and payments occur directly between farmers; AgriNexus AI assumes no transaction liability.";

    private final EquipmentListingRepository listingRepository;
    private final EquipmentBookingRepository bookingRepository;
    private final EquipmentReportRepository reportRepository;
    private final MarketplaceBanRepository banRepository;
    private final FarmerProfileRepository profileRepository;
    private final UserRepository userRepository;

    public EquipmentService(EquipmentListingRepository listingRepository,
                            EquipmentBookingRepository bookingRepository,
                            EquipmentReportRepository reportRepository,
                            MarketplaceBanRepository banRepository,
                            FarmerProfileRepository profileRepository,
                            UserRepository userRepository) {
        this.listingRepository = listingRepository;
        this.bookingRepository = bookingRepository;
        this.reportRepository = reportRepository;
        this.banRepository = banRepository;
        this.profileRepository = profileRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public EquipmentListingDto createListing(User owner, EquipmentRequest req) {
        ensureNotBanned(owner);
        EquipmentListing listing = new EquipmentListing();
        listing.setOwner(owner);
        listing.setTitle(req.getTitle().trim());
        listing.setEquipmentType(req.getEquipmentType().trim().toUpperCase(Locale.ROOT));
        listing.setHourlyRateInr(req.getHourlyRateInr());
        listing.setCropAcreRateInr(req.getCropAcreRateInr());
        listing.setOperatorIncluded(req.getOperatorIncluded() == null || req.getOperatorIncluded());
        listing.setState(trimToNull(req.getState()));
        listing.setDistrict(req.getDistrict().trim());
        listing.setVillage(req.getVillage().trim());
        listing.setLatitude(req.getLatitude());
        listing.setLongitude(req.getLongitude());
        listing.setAvailableFrom(req.getAvailableFrom());
        listing.setAvailableTo(req.getAvailableTo());
        listing.setNotes(trimToNull(req.getNotes()));
        listing.setModerationStatus("ACTIVE");
        EquipmentListing saved = listingRepository.save(listing);
        return toListingDto(saved, null, null);
    }

    @Transactional(readOnly = true)
    public List<EquipmentListingDto> searchListings(String district,
                                                    String equipmentType,
                                                    LocalDate date,
                                                    Double userLat,
                                                    Double userLng) {
        return listingRepository.findByModerationStatusOrderByCreatedAtDesc("ACTIVE").stream()
                .filter(e -> district == null || district.isBlank()
                        || (e.getDistrict() != null && e.getDistrict().equalsIgnoreCase(district.trim())))
                .filter(e -> equipmentType == null || equipmentType.isBlank()
                        || equipmentType.equalsIgnoreCase("ALL")
                        || equipmentType.equalsIgnoreCase(e.getEquipmentType()))
                .filter(e -> date == null
                        || ((e.getAvailableFrom() == null || !date.isBefore(e.getAvailableFrom()))
                        && (e.getAvailableTo() == null || !date.isAfter(e.getAvailableTo()))))
                .map(e -> toListingDto(e, userLat, userLng))
                .sorted(Comparator.comparing(
                        (EquipmentListingDto d) -> d.getDistanceKm() != null ? d.getDistanceKm() : Double.MAX_VALUE))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EquipmentListingDto> listMyListings(User owner) {
        return listingRepository.findByOwnerIdOrderByCreatedAtDesc(owner.getId()).stream()
                .map(e -> toListingDto(e, null, null))
                .toList();
    }

    @Transactional
    public BookingDto requestBooking(User renter, Long equipmentId, BookingCreateRequest req) {
        ensureNotBanned(renter);
        EquipmentListing listing = listingRepository.findById(equipmentId)
                .orElseThrow(() -> new IllegalArgumentException("Equipment listing not found: " + equipmentId));

        if (!"ACTIVE".equalsIgnoreCase(listing.getModerationStatus())) {
            throw new IllegalArgumentException("This equipment listing is currently unavailable.");
        }
        if (listing.getOwner().getId().equals(renter.getId())) {
            throw new IllegalArgumentException("You cannot book your own equipment listing.");
        }
        if (!req.getEndTime().isAfter(req.getStartTime())) {
            throw new IllegalArgumentException("End time must be after start time.");
        }

        double hours = Math.max(0.5, Duration.between(req.getStartTime(), req.getEndTime()).toMinutes() / 60.0);
        double roundedHours = Math.round(hours * 100.0) / 100.0;
        String mode = "PER_ACRE".equalsIgnoreCase(req.getPricingMode()) && listing.getCropAcreRateInr() != null
                ? "PER_ACRE"
                : "HOURLY";

        double estimate;
        if ("PER_ACRE".equals(mode)) {
            if (req.getAcresRequested() == null || req.getAcresRequested() <= 0) {
                throw new IllegalArgumentException("Acres requested is required for per-acre pricing.");
            }
            estimate = Math.round(req.getAcresRequested() * listing.getCropAcreRateInr() * 100.0) / 100.0;
        } else {
            estimate = Math.round(roundedHours * listing.getHourlyRateInr() * 100.0) / 100.0;
        }

        EquipmentBooking booking = new EquipmentBooking();
        booking.setEquipment(listing);
        booking.setOwner(listing.getOwner());
        booking.setRenter(renter);
        booking.setStartTime(req.getStartTime());
        booking.setEndTime(req.getEndTime());
        booking.setPricingMode(mode);
        booking.setHoursRequested(roundedHours);
        booking.setAcresRequested(req.getAcresRequested());
        booking.setEstimatedCostInr(estimate);
        booking.setStatus("REQUESTED");
        booking.setStatusAudit("REQUESTED by user#" + renter.getId());

        EquipmentBooking saved = bookingRepository.save(booking);
        return toBookingDto(saved, renter);
    }

    /**
     * Enforces pessimistic write lock on the equipment row before transitioning to ACCEPTED
     * so simultaneous overlapping booking approvals cannot double-book.
     */
    @Transactional
    public BookingDto respondToBooking(User actor, Long bookingId, String rawAction) {
        EquipmentBooking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found: " + bookingId));

        String action = rawAction != null ? rawAction.trim().toUpperCase(Locale.ROOT) : "";
        boolean isOwner = booking.getOwner().getId().equals(actor.getId());
        boolean isRenter = booking.getRenter().getId().equals(actor.getId());
        if (!isOwner && !isRenter && actor.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Not authorized to update this booking.");
        }

        String current = booking.getStatus();
        switch (action) {
            case "ACCEPT" -> {
                if (!isOwner) throw new AccessDeniedException("Only equipment owner can accept bookings.");
                if (!"REQUESTED".equals(current)) {
                    throw new IllegalStateException("Only REQUESTED bookings can be accepted.");
                }
                // Acquire database row lock on equipment listing to serialize concurrent accepts
                listingRepository.findByIdForUpdate(booking.getEquipment().getId())
                        .orElseThrow(() -> new IllegalArgumentException("Equipment listing not found."));
                List<EquipmentBooking> conflicts = bookingRepository.findOverlappingAccepted(
                        booking.getEquipment().getId(),
                        booking.getId(),
                        booking.getStartTime(),
                        booking.getEndTime()
                );
                if (!conflicts.isEmpty()) {
                    throw new IllegalStateException("Equipment is already booked during this time slot.");
                }
                booking.setStatus("ACCEPTED");
            }
            case "DECLINE" -> {
                if (!isOwner) throw new AccessDeniedException("Only equipment owner can decline bookings.");
                if (!"REQUESTED".equals(current)) {
                    throw new IllegalStateException("Only REQUESTED bookings can be declined.");
                }
                booking.setStatus("DECLINED");
            }
            case "CANCEL" -> {
                if (!isRenter && !isOwner) throw new AccessDeniedException("Only participants can cancel.");
                if (!"REQUESTED".equals(current) && !"ACCEPTED".equals(current)) {
                    throw new IllegalStateException("Completed or closed bookings cannot be cancelled.");
                }
                booking.setStatus("CANCELLED");
            }
            case "COMPLETE" -> {
                if (!isOwner && !isRenter) throw new AccessDeniedException("Only participants can complete.");
                if (!"ACCEPTED".equals(current)) {
                    throw new IllegalStateException("Only ACCEPTED bookings can be marked COMPLETED.");
                }
                booking.setStatus("COMPLETED");
            }
            default -> throw new IllegalArgumentException("Unsupported booking action: " + action);
        }

        String prevAudit = booking.getStatusAudit() != null ? booking.getStatusAudit() + "; " : "";
        booking.setStatusAudit(prevAudit + booking.getStatus() + " by user#" + actor.getId());
        EquipmentBooking saved = bookingRepository.save(booking);
        return toBookingDto(saved, actor);
    }

    @Transactional
    public BookingDto rateBooking(User renter, Long bookingId, BookingRatingRequest req) {
        EquipmentBooking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found: " + bookingId));
        if (!booking.getRenter().getId().equals(renter.getId())) {
            throw new AccessDeniedException("Only the renter can rate this booking.");
        }
        if (!"COMPLETED".equals(booking.getStatus())) {
            throw new IllegalStateException("Booking must be COMPLETED before rating.");
        }
        if (booking.getRating() != null) {
            throw new IllegalStateException("Booking has already been rated.");
        }

        booking.setRating(req.getRating());
        booking.setRatingNote(trimToNull(req.getNote()));
        EquipmentListing eq = booking.getEquipment();
        eq.setRatingSum((eq.getRatingSum() != null ? eq.getRatingSum() : 0) + req.getRating());
        eq.setRatingCount((eq.getRatingCount() != null ? eq.getRatingCount() : 0) + 1);
        listingRepository.save(eq);
        EquipmentBooking saved = bookingRepository.save(booking);
        return toBookingDto(saved, renter);
    }

    @Transactional(readOnly = true)
    public List<BookingDto> getMyBookings(User user) {
        return bookingRepository.findByRenterIdOrOwnerIdOrderByCreatedAtDesc(user.getId(), user.getId()).stream()
                .map(b -> toBookingDto(b, user))
                .toList();
    }

    @Transactional
    public EquipmentReport reportListing(User reporter, Long equipmentId, String reason) {
        EquipmentListing listing = listingRepository.findById(equipmentId)
                .orElseThrow(() -> new IllegalArgumentException("Equipment listing not found: " + equipmentId));
        EquipmentReport report = new EquipmentReport();
        report.setEquipment(listing);
        report.setReporter(reporter);
        report.setReason(reason.trim());
        report.setStatus("OPEN");
        return reportRepository.save(report);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listModerationReports() {
        return reportRepository.findAllByOrderByCreatedAtDesc().stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("equipmentId", r.getEquipment().getId());
            m.put("equipmentTitle", r.getEquipment().getTitle());
            m.put("ownerId", r.getEquipment().getOwner().getId());
            m.put("ownerName", r.getEquipment().getOwner().getName());
            m.put("moderationStatus", r.getEquipment().getModerationStatus());
            m.put("reporterName", r.getReporter().getName());
            m.put("reason", r.getReason());
            m.put("status", r.getStatus());
            m.put("adminNote", r.getAdminNote());
            m.put("createdAt", r.getCreatedAt().toString());
            return m;
        }).toList();
    }

    @Transactional
    public Map<String, Object> moderateListing(User admin, Long equipmentId, String status, String adminNote) {
        EquipmentListing listing = listingRepository.findById(equipmentId)
                .orElseThrow(() -> new IllegalArgumentException("Equipment not found: " + equipmentId));
        String normalized = status != null ? status.trim().toUpperCase(Locale.ROOT) : "HIDDEN";
        if (!Set.of("ACTIVE", "HIDDEN", "REMOVED").contains(normalized)) {
            throw new IllegalArgumentException("Invalid moderation status: " + normalized);
        }
        listing.setModerationStatus(normalized);
        listingRepository.save(listing);

        for (EquipmentReport r : reportRepository.findAllByOrderByCreatedAtDesc()) {
            if (r.getEquipment().getId().equals(equipmentId) && "OPEN".equals(r.getStatus())) {
                r.setStatus("ACTIONED");
                r.setAdminNote(trimToNull(adminNote));
                r.setActionedBy(admin);
                reportRepository.save(r);
            }
        }
        return Map.of("equipmentId", equipmentId, "moderationStatus", normalized);
    }

    @Transactional
    public Map<String, Object> banUser(User admin, Long targetUserId, String reason) {
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + targetUserId));
        if (target.getRole() == Role.ADMIN) {
            throw new IllegalArgumentException("Cannot marketplace-ban an administrator.");
        }
        MarketplaceBan ban = banRepository.findByUserId(targetUserId).orElseGet(MarketplaceBan::new);
        ban.setUser(target);
        ban.setReason(reason != null && !reason.isBlank() ? reason.trim() : "Marketplace policy violation");
        ban.setBannedBy(admin);
        banRepository.save(ban);
        return Map.of("banned", true, "userId", targetUserId);
    }

    @Transactional
    public Map<String, Object> unbanUser(Long targetUserId) {
        banRepository.findByUserId(targetUserId).ifPresent(banRepository::delete);
        return Map.of("banned", false, "userId", targetUserId);
    }

    public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return Math.round(R * c * 10.0) / 10.0;
    }

    private void ensureNotBanned(User user) {
        if (banRepository.existsByUserId(user.getId())) {
            throw new AccessDeniedException("Your account is restricted from marketplace actions.");
        }
    }

    private String resolveUserPhone(User user) {
        if (user.getPhone() != null && !user.getPhone().isBlank()) {
            return user.getPhone();
        }
        return profileRepository.findByUser(user)
                .map(FarmerProfile::getPhone)
                .filter(p -> p != null && !p.isBlank())
                .orElse("Not set on profile");
    }

    private EquipmentListingDto toListingDto(EquipmentListing e, Double userLat, Double userLng) {
        EquipmentListingDto dto = new EquipmentListingDto();
        dto.setId(e.getId());
        dto.setOwnerId(e.getOwner().getId());
        dto.setOwnerName(e.getOwner().getName());
        dto.setTitle(e.getTitle());
        dto.setEquipmentType(e.getEquipmentType());
        dto.setHourlyRateInr(e.getHourlyRateInr());
        dto.setCropAcreRateInr(e.getCropAcreRateInr());
        dto.setOperatorIncluded(e.getOperatorIncluded());
        dto.setState(e.getState());
        dto.setDistrict(e.getDistrict());
        dto.setVillage(e.getVillage());
        dto.setLatitude(e.getLatitude());
        dto.setLongitude(e.getLongitude());
        if (userLat != null && userLng != null && e.getLatitude() != null && e.getLongitude() != null) {
            dto.setDistanceKm(haversineKm(userLat, userLng, e.getLatitude(), e.getLongitude()));
        }
        dto.setAvailableFrom(e.getAvailableFrom());
        dto.setAvailableTo(e.getAvailableTo());
        dto.setNotes(e.getNotes());
        dto.setModerationStatus(e.getModerationStatus());
        int count = e.getRatingCount() != null ? e.getRatingCount() : 0;
        dto.setRatingCount(count);
        dto.setAverageRating(count > 0 ? Math.round(((double) e.getRatingSum() / count) * 10.0) / 10.0 : null);
        return dto;
    }

    private BookingDto toBookingDto(EquipmentBooking b, User viewer) {
        BookingDto dto = new BookingDto();
        dto.setId(b.getId());
        dto.setEquipmentId(b.getEquipment().getId());
        dto.setEquipmentTitle(b.getEquipment().getTitle());
        dto.setEquipmentType(b.getEquipment().getEquipmentType());
        dto.setOwnerId(b.getOwner().getId());
        dto.setOwnerName(b.getOwner().getName());
        dto.setRenterId(b.getRenter().getId());
        dto.setRenterName(b.getRenter().getName());
        dto.setStartTime(b.getStartTime());
        dto.setEndTime(b.getEndTime());
        dto.setPricingMode(b.getPricingMode());
        dto.setHoursRequested(b.getHoursRequested());
        dto.setAcresRequested(b.getAcresRequested());
        dto.setEstimatedCostInr(b.getEstimatedCostInr());
        dto.setStatus(b.getStatus());
        dto.setRating(b.getRating());
        dto.setRatingNote(b.getRatingNote());
        dto.setEstimateDisclaimer(ESTIMATE_DISCLAIMER);

        boolean revealPhone = ("ACCEPTED".equals(b.getStatus()) || "COMPLETED".equals(b.getStatus()))
                && (b.getOwner().getId().equals(viewer.getId()) || b.getRenter().getId().equals(viewer.getId()));
        if (revealPhone) {
            dto.setOwnerPhone(resolveUserPhone(b.getOwner()));
            dto.setRenterPhone(resolveUserPhone(b.getRenter()));
        }
        return dto;
    }

    private String trimToNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }
}
