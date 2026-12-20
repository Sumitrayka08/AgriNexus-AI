package com.agrinexus.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class PhaseIDtos {

    public static class EquipmentRequest {
        @NotBlank(message = "Title is required")
        @Size(max = 150)
        private String title;

        @NotBlank(message = "Equipment type is required")
        @Size(max = 40)
        private String equipmentType;

        @NotNull(message = "Hourly rate in INR is required")
        @DecimalMin("1.0")
        private Double hourlyRateInr;

        @DecimalMin("1.0")
        private Double cropAcreRateInr;

        private Boolean operatorIncluded = true;

        @Size(max = 100)
        private String state;

        @NotBlank(message = "District is required")
        @Size(max = 100)
        private String district;

        @NotBlank(message = "Village is required")
        @Size(max = 120)
        private String village;

        private Double latitude;
        private Double longitude;
        private LocalDate availableFrom;
        private LocalDate availableTo;

        @Size(max = 800)
        private String notes;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getEquipmentType() { return equipmentType; }
        public void setEquipmentType(String equipmentType) { this.equipmentType = equipmentType; }
        public Double getHourlyRateInr() { return hourlyRateInr; }
        public void setHourlyRateInr(Double hourlyRateInr) { this.hourlyRateInr = hourlyRateInr; }
        public Double getCropAcreRateInr() { return cropAcreRateInr; }
        public void setCropAcreRateInr(Double cropAcreRateInr) { this.cropAcreRateInr = cropAcreRateInr; }
        public Boolean getOperatorIncluded() { return operatorIncluded; }
        public void setOperatorIncluded(Boolean operatorIncluded) { this.operatorIncluded = operatorIncluded; }
        public String getState() { return state; }
        public void setState(String state) { this.state = state; }
        public String getDistrict() { return district; }
        public void setDistrict(String district) { this.district = district; }
        public String getVillage() { return village; }
        public void setVillage(String village) { this.village = village; }
        public Double getLatitude() { return latitude; }
        public void setLatitude(Double latitude) { this.latitude = latitude; }
        public Double getLongitude() { return longitude; }
        public void setLongitude(Double longitude) { this.longitude = longitude; }
        public LocalDate getAvailableFrom() { return availableFrom; }
        public void setAvailableFrom(LocalDate availableFrom) { this.availableFrom = availableFrom; }
        public LocalDate getAvailableTo() { return availableTo; }
        public void setAvailableTo(LocalDate availableTo) { this.availableTo = availableTo; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public static class EquipmentListingDto {
        private Long id;
        private Long ownerId;
        private String ownerName;
        private String title;
        private String equipmentType;
        private Double hourlyRateInr;
        private Double cropAcreRateInr;
        private Boolean operatorIncluded;
        private String state;
        private String district;
        private String village;
        private Double latitude;
        private Double longitude;
        private Double distanceKm;
        private LocalDate availableFrom;
        private LocalDate availableTo;
        private String notes;
        private String moderationStatus;
        private Double averageRating;
        private Integer ratingCount;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getOwnerId() { return ownerId; }
        public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
        public String getOwnerName() { return ownerName; }
        public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getEquipmentType() { return equipmentType; }
        public void setEquipmentType(String equipmentType) { this.equipmentType = equipmentType; }
        public Double getHourlyRateInr() { return hourlyRateInr; }
        public void setHourlyRateInr(Double hourlyRateInr) { this.hourlyRateInr = hourlyRateInr; }
        public Double getCropAcreRateInr() { return cropAcreRateInr; }
        public void setCropAcreRateInr(Double cropAcreRateInr) { this.cropAcreRateInr = cropAcreRateInr; }
        public Boolean getOperatorIncluded() { return operatorIncluded; }
        public void setOperatorIncluded(Boolean operatorIncluded) { this.operatorIncluded = operatorIncluded; }
        public String getState() { return state; }
        public void setState(String state) { this.state = state; }
        public String getDistrict() { return district; }
        public void setDistrict(String district) { this.district = district; }
        public String getVillage() { return village; }
        public void setVillage(String village) { this.village = village; }
        public Double getLatitude() { return latitude; }
        public void setLatitude(Double latitude) { this.latitude = latitude; }
        public Double getLongitude() { return longitude; }
        public void setLongitude(Double longitude) { this.longitude = longitude; }
        public Double getDistanceKm() { return distanceKm; }
        public void setDistanceKm(Double distanceKm) { this.distanceKm = distanceKm; }
        public LocalDate getAvailableFrom() { return availableFrom; }
        public void setAvailableFrom(LocalDate availableFrom) { this.availableFrom = availableFrom; }
        public LocalDate getAvailableTo() { return availableTo; }
        public void setAvailableTo(LocalDate availableTo) { this.availableTo = availableTo; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        public String getModerationStatus() { return moderationStatus; }
        public void setModerationStatus(String moderationStatus) { this.moderationStatus = moderationStatus; }
        public Double getAverageRating() { return averageRating; }
        public void setAverageRating(Double averageRating) { this.averageRating = averageRating; }
        public Integer getRatingCount() { return ratingCount; }
        public void setRatingCount(Integer ratingCount) { this.ratingCount = ratingCount; }
    }

    public static class BookingCreateRequest {
        @NotNull(message = "startTime is required")
        private LocalDateTime startTime;

        @NotNull(message = "endTime is required")
        private LocalDateTime endTime;

        @Size(max = 20)
        private String pricingMode = "HOURLY"; // HOURLY | PER_ACRE

        @DecimalMin("0.1")
        private Double acresRequested;

        public LocalDateTime getStartTime() { return startTime; }
        public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
        public LocalDateTime getEndTime() { return endTime; }
        public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
        public String getPricingMode() { return pricingMode; }
        public void setPricingMode(String pricingMode) { this.pricingMode = pricingMode; }
        public Double getAcresRequested() { return acresRequested; }
        public void setAcresRequested(Double acresRequested) { this.acresRequested = acresRequested; }
    }

    public static class BookingDto {
        private Long id;
        private Long equipmentId;
        private String equipmentTitle;
        private String equipmentType;
        private Long ownerId;
        private String ownerName;
        private String ownerPhone;  // null unless status in ACCEPTED/COMPLETED
        private Long renterId;
        private String renterName;
        private String renterPhone; // null unless status in ACCEPTED/COMPLETED
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private String pricingMode;
        private Double hoursRequested;
        private Double acresRequested;
        private Double estimatedCostInr;
        private String status;
        private Integer rating;
        private String ratingNote;
        private String estimateDisclaimer;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getEquipmentId() { return equipmentId; }
        public void setEquipmentId(Long equipmentId) { this.equipmentId = equipmentId; }
        public String getEquipmentTitle() { return equipmentTitle; }
        public void setEquipmentTitle(String equipmentTitle) { this.equipmentTitle = equipmentTitle; }
        public String getEquipmentType() { return equipmentType; }
        public void setEquipmentType(String equipmentType) { this.equipmentType = equipmentType; }
        public Long getOwnerId() { return ownerId; }
        public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
        public String getOwnerName() { return ownerName; }
        public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
        public String getOwnerPhone() { return ownerPhone; }
        public void setOwnerPhone(String ownerPhone) { this.ownerPhone = ownerPhone; }
        public Long getRenterId() { return renterId; }
        public void setRenterId(Long renterId) { this.renterId = renterId; }
        public String getRenterName() { return renterName; }
        public void setRenterName(String renterName) { this.renterName = renterName; }
        public String getRenterPhone() { return renterPhone; }
        public void setRenterPhone(String renterPhone) { this.renterPhone = renterPhone; }
        public LocalDateTime getStartTime() { return startTime; }
        public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
        public LocalDateTime getEndTime() { return endTime; }
        public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
        public String getPricingMode() { return pricingMode; }
        public void setPricingMode(String pricingMode) { this.pricingMode = pricingMode; }
        public Double getHoursRequested() { return hoursRequested; }
        public void setHoursRequested(Double hoursRequested) { this.hoursRequested = hoursRequested; }
        public Double getAcresRequested() { return acresRequested; }
        public void setAcresRequested(Double acresRequested) { this.acresRequested = acresRequested; }
        public Double getEstimatedCostInr() { return estimatedCostInr; }
        public void setEstimatedCostInr(Double estimatedCostInr) { this.estimatedCostInr = estimatedCostInr; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public Integer getRating() { return rating; }
        public void setRating(Integer rating) { this.rating = rating; }
        public String getRatingNote() { return ratingNote; }
        public void setRatingNote(String ratingNote) { this.ratingNote = ratingNote; }
        public String getEstimateDisclaimer() { return estimateDisclaimer; }
        public void setEstimateDisclaimer(String estimateDisclaimer) { this.estimateDisclaimer = estimateDisclaimer; }
    }

    public static class BookingRespondRequest {
        @NotBlank(message = "action is required")
        private String action; // ACCEPT | DECLINE | COMPLETE | CANCEL

        public String getAction() { return action; }
        public void setAction(String action) { this.action = action; }
    }

    public static class BookingRatingRequest {
        @NotNull
        @Min(1)
        @Max(5)
        private Integer rating;

        @Size(max = 300)
        private String note;

        public Integer getRating() { return rating; }
        public void setRating(Integer rating) { this.rating = rating; }
        public String getNote() { return note; }
        public void setNote(String note) { this.note = note; }
    }

    public static class ReportListingRequest {
        @NotBlank(message = "reason is required")
        @Size(max = 600)
        private String reason;

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    public static class HarvestPoolCreateRequest {
        @NotBlank(message = "Crop is required")
        @Size(max = 100)
        private String crop;

        @NotBlank(message = "Target market is required")
        @Size(max = 150)
        private String marketName;

        @NotBlank(message = "District is required")
        @Size(max = 100)
        private String district;

        @NotBlank(message = "Village is required")
        @Size(max = 120)
        private String village;

        @NotNull(message = "Dispatch date is required")
        private LocalDate dispatchDate;

        @NotBlank(message = "Vehicle type is required")
        @Size(max = 80)
        private String vehicleType;

        @NotNull
        @DecimalMin("50.0")
        private Double truckCapacityKg;

        @NotNull
        @DecimalMin("100.0")
        private Double totalTransportCostInr;

        @NotNull
        @DecimalMin("10.0")
        private Double initialWeightKg;

        @Size(max = 600)
        private String notes;

        public String getCrop() { return crop; }
        public void setCrop(String crop) { this.crop = crop; }
        public String getMarketName() { return marketName; }
        public void setMarketName(String marketName) { this.marketName = marketName; }
        public String getDistrict() { return district; }
        public void setDistrict(String district) { this.district = district; }
        public String getVillage() { return village; }
        public void setVillage(String village) { this.village = village; }
        public LocalDate getDispatchDate() { return dispatchDate; }
        public void setDispatchDate(LocalDate dispatchDate) { this.dispatchDate = dispatchDate; }
        public String getVehicleType() { return vehicleType; }
        public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }
        public Double getTruckCapacityKg() { return truckCapacityKg; }
        public void setTruckCapacityKg(Double truckCapacityKg) { this.truckCapacityKg = truckCapacityKg; }
        public Double getTotalTransportCostInr() { return totalTransportCostInr; }
        public void setTotalTransportCostInr(Double totalTransportCostInr) { this.totalTransportCostInr = totalTransportCostInr; }
        public Double getInitialWeightKg() { return initialWeightKg; }
        public void setInitialWeightKg(Double initialWeightKg) { this.initialWeightKg = initialWeightKg; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public static class PoolJoinRequest {
        @NotNull
        @DecimalMin("10.0")
        private Double weightKg;

        public Double getWeightKg() { return weightKg; }
        public void setWeightKg(Double weightKg) { this.weightKg = weightKg; }
    }

    public static class PoolMemberDto {
        private Long userId;
        private String farmerName;
        private Double weightKg;
        private Double estimatedShareInr;

        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getFarmerName() { return farmerName; }
        public void setFarmerName(String farmerName) { this.farmerName = farmerName; }
        public Double getWeightKg() { return weightKg; }
        public void setWeightKg(Double weightKg) { this.weightKg = weightKg; }
        public Double getEstimatedShareInr() { return estimatedShareInr; }
        public void setEstimatedShareInr(Double estimatedShareInr) { this.estimatedShareInr = estimatedShareInr; }
    }

    public static class HarvestPoolDto {
        private Long id;
        private Long creatorId;
        private String creatorName;
        private String crop;
        private String marketName;
        private String district;
        private String village;
        private LocalDate dispatchDate;
        private String vehicleType;
        private Double truckCapacityKg;
        private Double totalTransportCostInr;
        private Double committedWeightKg;
        private Double remainingCapacityKg;
        private String status;
        private String notes;
        private List<PoolMemberDto> members;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getCreatorId() { return creatorId; }
        public void setCreatorId(Long creatorId) { this.creatorId = creatorId; }
        public String getCreatorName() { return creatorName; }
        public void setCreatorName(String creatorName) { this.creatorName = creatorName; }
        public String getCrop() { return crop; }
        public void setCrop(String crop) { this.crop = crop; }
        public String getMarketName() { return marketName; }
        public void setMarketName(String marketName) { this.marketName = marketName; }
        public String getDistrict() { return district; }
        public void setDistrict(String district) { this.district = district; }
        public String getVillage() { return village; }
        public void setVillage(String village) { this.village = village; }
        public LocalDate getDispatchDate() { return dispatchDate; }
        public void setDispatchDate(LocalDate dispatchDate) { this.dispatchDate = dispatchDate; }
        public String getVehicleType() { return vehicleType; }
        public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }
        public Double getTruckCapacityKg() { return truckCapacityKg; }
        public void setTruckCapacityKg(Double truckCapacityKg) { this.truckCapacityKg = truckCapacityKg; }
        public Double getTotalTransportCostInr() { return totalTransportCostInr; }
        public void setTotalTransportCostInr(Double totalTransportCostInr) { this.totalTransportCostInr = totalTransportCostInr; }
        public Double getCommittedWeightKg() { return committedWeightKg; }
        public void setCommittedWeightKg(Double committedWeightKg) { this.committedWeightKg = committedWeightKg; }
        public Double getRemainingCapacityKg() { return remainingCapacityKg; }
        public void setRemainingCapacityKg(Double remainingCapacityKg) { this.remainingCapacityKg = remainingCapacityKg; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        public List<PoolMemberDto> getMembers() { return members; }
        public void setMembers(List<PoolMemberDto> members) { this.members = members; }
    }
}
