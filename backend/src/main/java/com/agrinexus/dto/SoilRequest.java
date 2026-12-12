package com.agrinexus.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

public class SoilRequest {

    private Long farmId;
    private CropRequest.FarmRef farm;

    @Size(max = 100, message = "Soil type must be at most 100 characters")
    private String soilType;

    @DecimalMin(value = "0.0", message = "pH must be at least 0.0")
    @DecimalMax(value = "14.0", message = "pH must be at most 14.0")
    private Double ph;

    @DecimalMin(value = "0.0", message = "Nitrogen must be non-negative")
    private Double nitrogen;

    @DecimalMin(value = "0.0", message = "Phosphorus must be non-negative")
    private Double phosphorus;

    @DecimalMin(value = "0.0", message = "Potassium must be non-negative")
    private Double potassium;

    @DecimalMin(value = "0.0", message = "Organic matter must be at least 0%")
    @DecimalMax(value = "100.0", message = "Organic matter must be at most 100%")
    private Double organicMatter;

    @DecimalMin(value = "0.0", message = "Moisture must be at least 0%")
    @DecimalMax(value = "100.0", message = "Moisture must be at most 100%")
    private Double moisture;

    public Long resolveFarmId(Long paramFarmId) {
        if (paramFarmId != null) return paramFarmId;
        if (farmId != null) return farmId;
        return farm != null ? farm.getId() : null;
    }

    public Long getFarmId() { return farmId; }
    public void setFarmId(Long farmId) { this.farmId = farmId; }

    public CropRequest.FarmRef getFarm() { return farm; }
    public void setFarm(CropRequest.FarmRef farm) { this.farm = farm; }

    public String getSoilType() { return soilType; }
    public void setSoilType(String soilType) { this.soilType = soilType; }

    public Double getPh() { return ph; }
    public void setPh(Double ph) { this.ph = ph; }

    public Double getNitrogen() { return nitrogen; }
    public void setNitrogen(Double nitrogen) { this.nitrogen = nitrogen; }

    public Double getPhosphorus() { return phosphorus; }
    public void setPhosphorus(Double phosphorus) { this.phosphorus = phosphorus; }

    public Double getPotassium() { return potassium; }
    public void setPotassium(Double potassium) { this.potassium = potassium; }

    public Double getOrganicMatter() { return organicMatter; }
    public void setOrganicMatter(Double organicMatter) { this.organicMatter = organicMatter; }

    public Double getMoisture() { return moisture; }
    public void setMoisture(Double moisture) { this.moisture = moisture; }
}
