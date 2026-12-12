package com.agrinexus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public class FarmRequest {

    @NotBlank(message = "Farm name is required")
    @Size(max = 150, message = "Farm name must be at most 150 characters")
    private String farmName;

    @Size(max = 255, message = "Location must be at most 255 characters")
    private String location;

    @Positive(message = "Farm area must be greater than 0")
    private Double area;

    @Size(max = 100, message = "Soil type must be at most 100 characters")
    private String soilType;

    @Size(max = 100, message = "Irrigation method must be at most 100 characters")
    private String irrigationMethod;

    public String getFarmName() { return farmName; }
    public void setFarmName(String farmName) { this.farmName = farmName; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public Double getArea() { return area; }
    public void setArea(Double area) { this.area = area; }

    public String getSoilType() { return soilType; }
    public void setSoilType(String soilType) { this.soilType = soilType; }

    public String getIrrigationMethod() { return irrigationMethod; }
    public void setIrrigationMethod(String irrigationMethod) { this.irrigationMethod = irrigationMethod; }

    public void setIrrigationType(String irrigationType) {
        if (this.irrigationMethod == null) {
            this.irrigationMethod = irrigationType;
        }
    }
}
