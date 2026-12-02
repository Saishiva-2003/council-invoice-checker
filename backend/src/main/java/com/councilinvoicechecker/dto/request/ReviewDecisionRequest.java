package com.councilinvoicechecker.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewDecisionRequest(

        @NotNull(message = "Version is required")
        Integer version,

        @NotBlank(message = "Your name is required")
        @Size(max = 100)
        String actor,

        @Size(max = 1000, message = "Note must be at most 1000 characters")
        String note        // required for reject (checked in the service)
) {
}