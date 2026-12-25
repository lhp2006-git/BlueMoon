package com.bluemoon.apartment.entity;

import com.bluemoon.common.entity.AuditableEntity;
import com.bluemoon.resident.entity.Resident;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "apartment_ownerships")
public class ApartmentOwnership extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ownership_id")
    private Long ownershipId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "apartment_id", nullable = false)
    private Apartment apartment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resident_id", nullable = false)
    private Resident resident;

    @Column(name = "ownership_share", nullable = false, precision = 5, scale = 2)
    private BigDecimal ownershipShare;

    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;

    @Column(name = "valid_to")
    private LocalDate validTo;

    protected ApartmentOwnership() {
    }

    public static ApartmentOwnership create(
            Apartment apartment,
            Resident resident,
            BigDecimal ownershipShare,
            LocalDate validFrom,
            LocalDate validTo
    ) {
        ApartmentOwnership ownership = new ApartmentOwnership();
        ownership.apartment = apartment;
        ownership.resident = resident;
        ownership.ownershipShare = ownershipShare;
        ownership.validFrom = validFrom;
        ownership.validTo = validTo;
        return ownership;
    }

    public Long getOwnershipId() {
        return ownershipId;
    }

    public Apartment getApartment() {
        return apartment;
    }

    public void setApartment(Apartment apartment) {
        this.apartment = apartment;
    }

    public Resident getResident() {
        return resident;
    }

    public void setResident(Resident resident) {
        this.resident = resident;
    }

    public BigDecimal getOwnershipShare() {
        return ownershipShare;
    }

    public void setOwnershipShare(BigDecimal ownershipShare) {
        this.ownershipShare = ownershipShare;
    }

    public LocalDate getValidFrom() {
        return validFrom;
    }

    public void setValidFrom(LocalDate validFrom) {
        this.validFrom = validFrom;
    }

    public LocalDate getValidTo() {
        return validTo;
    }

    public void setValidTo(LocalDate validTo) {
        this.validTo = validTo;
    }
}
