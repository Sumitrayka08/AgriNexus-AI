package com.agrinexus.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public class PhaseHDtos {

    public static class SchemeMatchDto {
        private Long id;
        private String code;
        private String name;
        private String state;
        private String district;
        private String crop;
        private String season;
        private Double minLandAcres;
        private Double maxLandAcres;
        private String farmerCategory;
        private LocalDate deadlineDate;
        private Boolean isInsurance;
        private Integer lossIntimationWindowDays;
        private String officialUrl;
        private String sourceNote;
        private LocalDate lastVerifiedOn;
        private String status;
        private Boolean isSample;
        private String benefitSummary;

        // Matching outcome
        private boolean eligible;
        private String matchState; // ELIGIBLE | NEEDS_PROFILE | INELIGIBLE
        private String urgency;    // RED | YELLOW | GREEN
        private String urgencyLabel;
        private Long daysUntilDeadline;
        private List<String> missingFields;
        private List<String> reasons;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getState() { return state; }
        public void setState(String state) { this.state = state; }
        public String getDistrict() { return district; }
        public void setDistrict(String district) { this.district = district; }
        public String getCrop() { return crop; }
        public void setCrop(String crop) { this.crop = crop; }
        public String getSeason() { return season; }
        public void setSeason(String season) { this.season = season; }
        public Double getMinLandAcres() { return minLandAcres; }
        public void setMinLandAcres(Double minLandAcres) { this.minLandAcres = minLandAcres; }
        public Double getMaxLandAcres() { return maxLandAcres; }
        public void setMaxLandAcres(Double maxLandAcres) { this.maxLandAcres = maxLandAcres; }
        public String getFarmerCategory() { return farmerCategory; }
        public void setFarmerCategory(String farmerCategory) { this.farmerCategory = farmerCategory; }
        public LocalDate getDeadlineDate() { return deadlineDate; }
        public void setDeadlineDate(LocalDate deadlineDate) { this.deadlineDate = deadlineDate; }
        public Boolean getIsInsurance() { return isInsurance; }
        public void setIsInsurance(Boolean isInsurance) { this.isInsurance = isInsurance; }
        public Integer getLossIntimationWindowDays() { return lossIntimationWindowDays; }
        public void setLossIntimationWindowDays(Integer lossIntimationWindowDays) { this.lossIntimationWindowDays = lossIntimationWindowDays; }
        public String getOfficialUrl() { return officialUrl; }
        public void setOfficialUrl(String officialUrl) { this.officialUrl = officialUrl; }
        public String getSourceNote() { return sourceNote; }
        public void setSourceNote(String sourceNote) { this.sourceNote = sourceNote; }
        public LocalDate getLastVerifiedOn() { return lastVerifiedOn; }
        public void setLastVerifiedOn(LocalDate lastVerifiedOn) { this.lastVerifiedOn = lastVerifiedOn; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public Boolean getIsSample() { return isSample; }
        public void setIsSample(Boolean isSample) { this.isSample = isSample; }
        public String getBenefitSummary() { return benefitSummary; }
        public void setBenefitSummary(String benefitSummary) { this.benefitSummary = benefitSummary; }
        public boolean isEligible() { return eligible; }
        public void setEligible(boolean eligible) { this.eligible = eligible; }
        public String getMatchState() { return matchState; }
        public void setMatchState(String matchState) { this.matchState = matchState; }
        public String getUrgency() { return urgency; }
        public void setUrgency(String urgency) { this.urgency = urgency; }
        public String getUrgencyLabel() { return urgencyLabel; }
        public void setUrgencyLabel(String urgencyLabel) { this.urgencyLabel = urgencyLabel; }
        public Long getDaysUntilDeadline() { return daysUntilDeadline; }
        public void setDaysUntilDeadline(Long daysUntilDeadline) { this.daysUntilDeadline = daysUntilDeadline; }
        public List<String> getMissingFields() { return missingFields; }
        public void setMissingFields(List<String> missingFields) { this.missingFields = missingFields; }
        public List<String> getReasons() { return reasons; }
        public void setReasons(List<String> reasons) { this.reasons = reasons; }
    }

    public static class SchemeRequest {
        @NotBlank(message = "Scheme code is required")
        @Size(max = 80)
        private String code;

        @NotBlank(message = "Scheme name is required")
        @Size(max = 200)
        private String name;

        @Size(max = 100)
        private String state = "ALL";

        @Size(max = 100)
        private String district;

        @Size(max = 100)
        private String crop;

        @Size(max = 50)
        private String season;

        @DecimalMin("0.0")
        private Double minLandAcres;

        @DecimalMin("0.0")
        private Double maxLandAcres;

        @Size(max = 50)
        private String farmerCategory;

        private LocalDate deadlineDate;
        private Boolean isInsurance = false;
        private Integer lossIntimationWindowDays;

        @NotBlank(message = "Official URL is required")
        @Size(max = 500)
        private String officialUrl;

        @NotBlank(message = "Source note is required")
        @Size(max = 300)
        private String sourceNote;

        private LocalDate lastVerifiedOn;

        @Size(max = 30)
        private String status = "ACTIVE";

        private Boolean isSample = false;

        @NotBlank(message = "Benefit summary is required")
        @Size(max = 1000)
        private String benefitSummary;

        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getState() { return state; }
        public void setState(String state) { this.state = state; }
        public String getDistrict() { return district; }
        public void setDistrict(String district) { this.district = district; }
        public String getCrop() { return crop; }
        public void setCrop(String crop) { this.crop = crop; }
        public String getSeason() { return season; }
        public void setSeason(String season) { this.season = season; }
        public Double getMinLandAcres() { return minLandAcres; }
        public void setMinLandAcres(Double minLandAcres) { this.minLandAcres = minLandAcres; }
        public Double getMaxLandAcres() { return maxLandAcres; }
        public void setMaxLandAcres(Double maxLandAcres) { this.maxLandAcres = maxLandAcres; }
        public String getFarmerCategory() { return farmerCategory; }
        public void setFarmerCategory(String farmerCategory) { this.farmerCategory = farmerCategory; }
        public LocalDate getDeadlineDate() { return deadlineDate; }
        public void setDeadlineDate(LocalDate deadlineDate) { this.deadlineDate = deadlineDate; }
        public Boolean getIsInsurance() { return isInsurance; }
        public void setIsInsurance(Boolean isInsurance) { this.isInsurance = isInsurance; }
        public Integer getLossIntimationWindowDays() { return lossIntimationWindowDays; }
        public void setLossIntimationWindowDays(Integer lossIntimationWindowDays) { this.lossIntimationWindowDays = lossIntimationWindowDays; }
        public String getOfficialUrl() { return officialUrl; }
        public void setOfficialUrl(String officialUrl) { this.officialUrl = officialUrl; }
        public String getSourceNote() { return sourceNote; }
        public void setSourceNote(String sourceNote) { this.sourceNote = sourceNote; }
        public LocalDate getLastVerifiedOn() { return lastVerifiedOn; }
        public void setLastVerifiedOn(LocalDate lastVerifiedOn) { this.lastVerifiedOn = lastVerifiedOn; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public Boolean getIsSample() { return isSample; }
        public void setIsSample(Boolean isSample) { this.isSample = isSample; }
        public String getBenefitSummary() { return benefitSummary; }
        public void setBenefitSummary(String benefitSummary) { this.benefitSummary = benefitSummary; }
    }

    public static class MspPriceRequest {
        @NotBlank(message = "Crop name is required")
        @Size(max = 100)
        private String crop;

        @NotBlank(message = "Season is required")
        @Size(max = 50)
        private String season;

        @NotBlank(message = "Marketing year is required")
        @Size(max = 30)
        private String marketingYear;

        @NotNull(message = "MSP price per quintal is required")
        @DecimalMin(value = "1.0", message = "MSP price must be positive")
        private Double pricePerQuintalInr;

        @Size(max = 100)
        private String state = "ALL";

        @NotBlank(message = "Official URL is required")
        @Size(max = 500)
        private String officialUrl;

        @NotBlank(message = "Source note is required")
        @Size(max = 300)
        private String sourceNote;

        private LocalDate lastVerifiedOn;

        public String getCrop() { return crop; }
        public void setCrop(String crop) { this.crop = crop; }
        public String getSeason() { return season; }
        public void setSeason(String season) { this.season = season; }
        public String getMarketingYear() { return marketingYear; }
        public void setMarketingYear(String marketingYear) { this.marketingYear = marketingYear; }
        public Double getPricePerQuintalInr() { return pricePerQuintalInr; }
        public void setPricePerQuintalInr(Double pricePerQuintalInr) { this.pricePerQuintalInr = pricePerQuintalInr; }
        public String getState() { return state; }
        public void setState(String state) { this.state = state; }
        public String getOfficialUrl() { return officialUrl; }
        public void setOfficialUrl(String officialUrl) { this.officialUrl = officialUrl; }
        public String getSourceNote() { return sourceNote; }
        public void setSourceNote(String sourceNote) { this.sourceNote = sourceNote; }
        public LocalDate getLastVerifiedOn() { return lastVerifiedOn; }
        public void setLastVerifiedOn(LocalDate lastVerifiedOn) { this.lastVerifiedOn = lastVerifiedOn; }
    }

    public static class LossReportCreateRequest {
        private Long farmId;

        @NotBlank(message = "Crop is required")
        @Size(max = 100)
        private String crop;

        @NotBlank(message = "Event type is required")
        @Size(max = 80)
        private String eventType;

        @NotNull(message = "Event date is required")
        private LocalDate eventDate;

        @NotBlank(message = "Description is required")
        @Size(max = 1500)
        private String description;

        private Double latitude;
        private Double longitude;
        private Double accuracyMeters;

        @Size(max = 64)
        private String capturedAtClientIso;

        public Long getFarmId() { return farmId; }
        public void setFarmId(Long farmId) { this.farmId = farmId; }
        public String getCrop() { return crop; }
        public void setCrop(String crop) { this.crop = crop; }
        public String getEventType() { return eventType; }
        public void setEventType(String eventType) { this.eventType = eventType; }
        public LocalDate getEventDate() { return eventDate; }
        public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Double getLatitude() { return latitude; }
        public void setLatitude(Double latitude) { this.latitude = latitude; }
        public Double getLongitude() { return longitude; }
        public void setLongitude(Double longitude) { this.longitude = longitude; }
        public Double getAccuracyMeters() { return accuracyMeters; }
        public void setAccuracyMeters(Double accuracyMeters) { this.accuracyMeters = accuracyMeters; }
        public String getCapturedAtClientIso() { return capturedAtClientIso; }
        public void setCapturedAtClientIso(String capturedAtClientIso) { this.capturedAtClientIso = capturedAtClientIso; }
    }

    public static class LossPhotoSummaryDto {
        private Long id;
        private String originalFilename;
        private String contentType;
        private Long sizeBytes;
        private String clientSha256;
        private String serverSha256;
        private Double latitude;
        private Double longitude;
        private String capturedAtIst;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getOriginalFilename() { return originalFilename; }
        public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }
        public String getContentType() { return contentType; }
        public void setContentType(String contentType) { this.contentType = contentType; }
        public Long getSizeBytes() { return sizeBytes; }
        public void setSizeBytes(Long sizeBytes) { this.sizeBytes = sizeBytes; }
        public String getClientSha256() { return clientSha256; }
        public void setClientSha256(String clientSha256) { this.clientSha256 = clientSha256; }
        public String getServerSha256() { return serverSha256; }
        public void setServerSha256(String serverSha256) { this.serverSha256 = serverSha256; }
        public Double getLatitude() { return latitude; }
        public void setLatitude(Double latitude) { this.latitude = latitude; }
        public Double getLongitude() { return longitude; }
        public void setLongitude(Double longitude) { this.longitude = longitude; }
        public String getCapturedAtIst() { return capturedAtIst; }
        public void setCapturedAtIst(String capturedAtIst) { this.capturedAtIst = capturedAtIst; }
    }

    public static class LossReportDto {
        private Long id;
        private String publicReportId;
        private Long farmId;
        private String farmName;
        private String crop;
        private String eventType;
        private LocalDate eventDate;
        private String description;
        private Double latitude;
        private Double longitude;
        private Double accuracyMeters;
        private String capturedAtClientIst;
        private String serverReceivedIst;
        private String finalizedAtIst;
        private String reportSha256;
        private String status;
        private Integer photoCount;
        private List<LossPhotoSummaryDto> photos;
        private String verifyUrl;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getPublicReportId() { return publicReportId; }
        public void setPublicReportId(String publicReportId) { this.publicReportId = publicReportId; }
        public Long getFarmId() { return farmId; }
        public void setFarmId(Long farmId) { this.farmId = farmId; }
        public String getFarmName() { return farmName; }
        public void setFarmName(String farmName) { this.farmName = farmName; }
        public String getCrop() { return crop; }
        public void setCrop(String crop) { this.crop = crop; }
        public String getEventType() { return eventType; }
        public void setEventType(String eventType) { this.eventType = eventType; }
        public LocalDate getEventDate() { return eventDate; }
        public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public Double getLatitude() { return latitude; }
        public void setLatitude(Double latitude) { this.latitude = latitude; }
        public Double getLongitude() { return longitude; }
        public void setLongitude(Double longitude) { this.longitude = longitude; }
        public Double getAccuracyMeters() { return accuracyMeters; }
        public void setAccuracyMeters(Double accuracyMeters) { this.accuracyMeters = accuracyMeters; }
        public String getCapturedAtClientIst() { return capturedAtClientIst; }
        public void setCapturedAtClientIst(String capturedAtClientIst) { this.capturedAtClientIst = capturedAtClientIst; }
        public String getServerReceivedIst() { return serverReceivedIst; }
        public void setServerReceivedIst(String serverReceivedIst) { this.serverReceivedIst = serverReceivedIst; }
        public String getFinalizedAtIst() { return finalizedAtIst; }
        public void setFinalizedAtIst(String finalizedAtIst) { this.finalizedAtIst = finalizedAtIst; }
        public String getReportSha256() { return reportSha256; }
        public void setReportSha256(String reportSha256) { this.reportSha256 = reportSha256; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public Integer getPhotoCount() { return photoCount; }
        public void setPhotoCount(Integer photoCount) { this.photoCount = photoCount; }
        public List<LossPhotoSummaryDto> getPhotos() { return photos; }
        public void setPhotos(List<LossPhotoSummaryDto> photos) { this.photos = photos; }
        public String getVerifyUrl() { return verifyUrl; }
        public void setVerifyUrl(String verifyUrl) { this.verifyUrl = verifyUrl; }
    }

    public static class PublicVerificationDto {
        private boolean verified;
        private String status;
        private String reportId;
        private String finalizedAtIst;
        private String reportSha256;
        private Integer photoCount;
        private List<String> photoSha256List;
        private String notice;

        public boolean isVerified() { return verified; }
        public void setVerified(boolean verified) { this.verified = verified; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getReportId() { return reportId; }
        public void setReportId(String reportId) { this.reportId = reportId; }
        public String getFinalizedAtIst() { return finalizedAtIst; }
        public void setFinalizedAtIst(String finalizedAtIst) { this.finalizedAtIst = finalizedAtIst; }
        public String getReportSha256() { return reportSha256; }
        public void setReportSha256(String reportSha256) { this.reportSha256 = reportSha256; }
        public Integer getPhotoCount() { return photoCount; }
        public void setPhotoCount(Integer photoCount) { this.photoCount = photoCount; }
        public List<String> getPhotoSha256List() { return photoSha256List; }
        public void setPhotoSha256List(List<String> photoSha256List) { this.photoSha256List = photoSha256List; }
        public String getNotice() { return notice; }
        public void setNotice(String notice) { this.notice = notice; }
    }
}
