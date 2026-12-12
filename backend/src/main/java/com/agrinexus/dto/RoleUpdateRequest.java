package com.agrinexus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class RoleUpdateRequest {

    @NotBlank(message = "Role is required")
    @Pattern(
            regexp = "FARMER|EXPERT|ADMIN",
            flags = Pattern.Flag.CASE_INSENSITIVE,
            message = "Role must be FARMER, EXPERT, or ADMIN"
    )
    private String role;

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
}
