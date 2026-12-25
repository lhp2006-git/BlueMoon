package com.bluemoon.apartment.entity;

import com.bluemoon.common.entity.AuditableEntity;
import com.bluemoon.resident.entity.Resident;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "apartment_residents")
public class ApartmentResident extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "apartment_resident_id")
    private Long apartmentResidentId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "apartment_id", nullable = false)
    private Apartment apartment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resident_id", nullable = false)
    private Resident resident;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contract_id")
    private Contract contract;

    @Enumerated(EnumType.STRING)
    @Column(name = "relation_type", nullable = false, length = 20)
    private RelationType relationType;

    @Column(name = "move_in_date", nullable = false)
    private LocalDate moveInDate;

    @Column(name = "move_out_date")
    private LocalDate moveOutDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "resident_status", nullable = false, length = 20)
    private ResidencyStatus residentStatus = ResidencyStatus.ACTIVE;

    protected ApartmentResident() {
    }

    public static ApartmentResident create(
            Apartment apartment,
            Resident resident,
            Contract contract,
            RelationType relationType,
            LocalDate moveInDate,
            LocalDate moveOutDate,
            ResidencyStatus residentStatus
    ) {
        ApartmentResident entity = new ApartmentResident();
        entity.apartment = apartment;
        entity.resident = resident;
        entity.contract = contract;
        entity.relationType = relationType;
        entity.moveInDate = moveInDate;
        entity.moveOutDate = moveOutDate;
        entity.residentStatus = residentStatus;
        return entity;
    }

    public Long getApartmentResidentId() {
        return apartmentResidentId;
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

    public Contract getContract() {
        return contract;
    }

    public void setContract(Contract contract) {
        this.contract = contract;
    }

    public RelationType getRelationType() {
        return relationType;
    }

    public void setRelationType(RelationType relationType) {
        this.relationType = relationType;
    }

    public LocalDate getMoveInDate() {
        return moveInDate;
    }

    public void setMoveInDate(LocalDate moveInDate) {
        this.moveInDate = moveInDate;
    }

    public LocalDate getMoveOutDate() {
        return moveOutDate;
    }

    public void setMoveOutDate(LocalDate moveOutDate) {
        this.moveOutDate = moveOutDate;
    }

    public ResidencyStatus getResidentStatus() {
        return residentStatus;
    }

    public void setResidentStatus(ResidencyStatus residentStatus) {
        this.residentStatus = residentStatus;
    }
}
