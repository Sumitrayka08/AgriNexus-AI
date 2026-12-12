package com.agrinexus.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CropRecommendationRequest {

    @Size(max = 100, message = "Soil type must be at most 100 characters")
    private String soilType;

    @NotNull(message = "pH is required")
    @DecimalMin(value = "0.0", message = "pH must be at least 0.0")
    @DecimalMax(value = "14.0", message = "pH must be at most 14.0")
    private Double ph;

    @NotNull(message = "Nitrogen is required")
    @DecimalMin(value = "0.0", message = "Nitrogen must be non-negative")
    private Double nitrogen;

    @NotNull(message = "Phosphorus is required")
    @DecimalMin(value = "0.0", message = "Phosphorus must be non-negative")
    private Double phosphorus;

    @NotNull(message = "Potassium is required")
    @DecimalMin(value = "0.0", message = "Potassium must be non-negative")
    private Double potassium;

    @NotNull(message = "Temperature is required")
    @DecimalMin(value = "-50.0", message = "Temperature must be at least -50 C")
    @DecimalMax(value = "70.0", message = "Temperature must be at most 70 C")
    private Double temperature;

    @NotNull(message = "Humidity is required")
    @DecimalMin(value = "0.0", message = "Humidity must be at least 0%")
    @DecimalMax(value = "100.0", message = "Humidity must be at most 100%")
    private Double humidity;

    @NotNull(message = "Rainfall is required")
    @DecimalMin(value = "0.0", message = "Rainfall must be non-negative")
    private Double rainfall;

    @Size(max = 255, message = "Location must be at most 255 characters")
    private String location;

    @Size(max = 100, message = "Season must be at most 100 characters")
    private String season;

    private Long farmId;

    private Boolean useLiveWeather = false;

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

    public Double getTemperature() { return temperature; }
    public void setTemperature(Double temperature) { this.temperature = temperature; }

    public Double getHumidity() { return humidity; }
    public void setHumidity(Double humidity) { this.humidity = humidity; }

    public Double getRainfall() { return rainfall; }
    public void setRainfall(Double rainfall) { this.rainfall = rainfall; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getSeason() { return season; }
    public void setSeason(String season) { this.season = season; }

    public Long getFarmId() { return farmId; }
    public void setFarmId(Long farmId) { this.farmId = farmId; }

    public Boolean getUseLiveWeather() { return useLiveWeather; }
    public void setUseLiveWeather(Boolean useLiveWeather) { this.useLiveWeather = useLiveWeather; }
}

