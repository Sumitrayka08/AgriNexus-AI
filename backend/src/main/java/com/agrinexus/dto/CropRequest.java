package com.agrinexus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public class CropRequest {

    private Long farmId;
    private FarmRef farm;

    @NotBlank(message = "Crop name is required")
    @Size(max = 150, message = "Crop name must be at most 150 characters")
    private String cropName;

    @Size(max = 150, message = "Variety must be at most 150 characters")
    private String variety;

    @Size(max = 100, message = "Season must be at most 100 characters")
    private String season;

    private LocalDate sowingDate;
    private LocalDate expectedHarvestDate;

    @Size(max = 100, message = "Status must be at most 100 characters")
    private String status;

    @Size(max = 1000, message = "Notes must be at most 1000 characters")
    private String notes;

    public Long resolveFarmId(Long paramFarmId) {
        if (paramFarmId != null) return paramFarmId;
        if (farmId != null) return farmId;
        return farm != null ? farm.getId() : null;
    }

    public Long getFarmId() { return farmId; }
    public void setFarmId(Long farmId) { this.farmId = farmId; }

    public FarmRef getFarm() { return farm; }
    public void setFarm(FarmRef farm) { this.farm = farm; }

    public String getCropName() { return cropName; }
    public void setCropName(String cropName) { this.cropName = cropName; }

    public String getVariety() { return variety; }
    public void setVariety(String variety) { this.variety = variety; }

    public String getSeason() { return season; }
    public void setSeason(String season) { this.season = season; }

    public LocalDate getSowingDate() { return sowingDate; }
    public void setSowingDate(LocalDate sowingDate) { this.sowingDate = sowingDate; }

    public LocalDate getExpectedHarvestDate() { return expectedHarvestDate; }
    public void setExpectedHarvestDate(LocalDate expectedHarvestDate) { this.expectedHarvestDate = expectedHarvestDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public static class FarmRef {
        private Long id;
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
    }
}
