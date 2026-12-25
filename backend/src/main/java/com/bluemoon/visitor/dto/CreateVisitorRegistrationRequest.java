package com.bluemoon.visitor.dto;
import jakarta.validation.constraints.*; import java.time.OffsetDateTime;
public record CreateVisitorRegistrationRequest(@NotBlank @Size(max=150) String visitorName,@NotNull @Positive Long apartmentId,@NotNull @Future OffsetDateTime expectedArrival,OffsetDateTime expectedDeparture) {}
