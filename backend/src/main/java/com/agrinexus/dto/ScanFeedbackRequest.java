package com.agrinexus.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ScanFeedbackRequest {

    @NotNull(message = "isCorrect is required")
    private Boolean isCorrect;

    @Size(max = 255, message = "Actual disease must be at most 255 characters")
    private String actualDisease;

    public Boolean getIsCorrect() {
        return isCorrect;
    }

    public void setIsCorrect(Boolean isCorrect) {
        this.isCorrect = isCorrect;
    }

    public String getActualDisease() {
        return actualDisease;
    }

    public void setActualDisease(String actualDisease) {
        this.actualDisease = actualDisease;
    }
}
