package com.bluemoon.parcel.dto;

import com.bluemoon.parcel.entity.ParcelReason;
import com.bluemoon.parcel.entity.ParcelStatus;
import jakarta.validation.constraints.NotNull;

public record ChangeParcelStatusRequest(@NotNull ParcelStatus status, ParcelReason reason) {}
