package com.agrinexus.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ExpertQueryResponseRequest {

    @NotBlank(message = "Response text is required")
    @Size(min = 2, max = 4000, message = "Response must be between 2 and 4000 characters")
    private String response;

    public String getResponse() { return response; }
    public void setResponse(String response) { this.response = response; }
}
