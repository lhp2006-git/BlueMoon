package com.bluemoon.visitor.dto;

import jakarta.validation.constraints.Size;

public record VisitorCheckinRequest(
        @Size(max = 500, message = "note must not exceed 500 characters")
        String note
) {
}
