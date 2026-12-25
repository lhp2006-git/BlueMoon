package com.bluemoon.parcel.entity;

import java.util.Set;

public enum ParcelStatus {
    RECEIVED, READY_FOR_PICKUP, HANDED_OVER, RETURNED, EXCEPTION;

    public boolean canTransitionTo(ParcelStatus next) {
        return switch (this) {
            case RECEIVED -> Set.of(READY_FOR_PICKUP, RETURNED, EXCEPTION).contains(next);
            case READY_FOR_PICKUP -> Set.of(HANDED_OVER, RETURNED, EXCEPTION).contains(next);
            case EXCEPTION -> Set.of(READY_FOR_PICKUP, RETURNED).contains(next);
            case HANDED_OVER, RETURNED -> false;
        };
    }
}
