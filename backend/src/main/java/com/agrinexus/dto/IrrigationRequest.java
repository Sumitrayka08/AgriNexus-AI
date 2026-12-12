package com.agrinexus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public class IrrigationRequest {

    private Long farmId;
    private CropRequest.FarmRef farm;

    @NotBlank(message = "Irrigation type is required")
    @Size(max = 100, message = "Irrigation type must be at most 100 characters")
    private String irrigationType;

    @Size(max = 100, message = "Frequency must be at most 100 characters")
    private String frequency;

    @Size(max = 100, message = "Water source must be at most 100 characters")
    private String waterSource;

    private LocalDate lastIrrigationDate;
    private LocalDate nextIrrigationDate;

    @Size(max = 1000, message = "Notes must be at most 1000 characters")
    private String notes;

    public Long resolveFarmId(Long paramFarmId) {
        if (paramFarmId != null) return paramFarmId;
        if (farmId != null) return farmId;
        return farm != null ? farm.getId() : null;
    }

    public Long getFarmId() { return farmId; }
    public void setFarmId(Long farmId) { this.farmId = farmId; }

    public CropRequest.FarmRef getFarm() { return farm; }
    public void setFarm(CropRequest.FarmRef farm) { this.farm = farm; }

    public String getIrrigationType() { return irrigationType; }
    public void setIrrigationType(String irrigationType) { this.irrigationType = irrigationType; }

    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }

    public String getWaterSource() { return waterSource; }
    public void setWaterSource(String waterSource) { this.waterSource = waterSource; }

    public LocalDate getLastIrrigationDate() { return lastIrrigationDate; }
    public void setLastIrrigationDate(LocalDate lastIrrigationDate) { this.lastIrrigationDate = lastIrrigationDate; }

    public LocalDate getNextIrrigationDate() { return nextIrrigationDate; }
    public void setNextIrrigationDate(LocalDate nextIrrigationDate) { this.nextIrrigationDate = nextIrrigationDate; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
