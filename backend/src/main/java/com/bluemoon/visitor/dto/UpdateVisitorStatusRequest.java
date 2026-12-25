package com.bluemoon.visitor.dto;
import jakarta.validation.constraints.*;
public record UpdateVisitorStatusRequest(@NotBlank @Pattern(regexp="APPROVED|CANCELLED") String status) {}
