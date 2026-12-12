package com.agrinexus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class QueryStatusRequest {

    @NotBlank(message = "Status is required")
    @Pattern(
            regexp = "PENDING|IN_PROGRESS|ANSWERED|CLOSED",
            flags = Pattern.Flag.CASE_INSENSITIVE,
            message = "Status must be one of PENDING, IN_PROGRESS, ANSWERED, CLOSED"
    )
    private String status;

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
