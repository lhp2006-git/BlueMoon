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

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "contracts")
public class Contract extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "contract_id")
    private Long contractId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "apartment_id", nullable = false)
    private Apartment apartment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lessor_resident_id", nullable = false)
    private Resident lessorResident;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_resident_id", nullable = false)
    private Resident tenantResident;

    @Column(name = "contract_number", nullable = false, unique = true, length = 50)
    private String contractNumber;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "monthly_rent", nullable = false, precision = 15, scale = 2)
    private BigDecimal monthlyRent;

    @Column(name = "deposit_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal depositAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "contract_status", nullable = false, length = 20)
    private ContractStatus contractStatus = ContractStatus.DRAFT;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    protected Contract() {
    }

    public static Contract create(
            Apartment apartment,
            Resident lessorResident,
            Resident tenantResident,
            String contractNumber,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal monthlyRent,
            BigDecimal depositAmount,
            ContractStatus contractStatus,
            String notes
    ) {
        Contract contract = new Contract();
        contract.apartment = apartment;
        contract.lessorResident = lessorResident;
        contract.tenantResident = tenantResident;
        contract.contractNumber = contractNumber;
        contract.startDate = startDate;
        contract.endDate = endDate;
        contract.monthlyRent = monthlyRent;
        contract.depositAmount = depositAmount != null ? depositAmount : BigDecimal.ZERO;
        contract.contractStatus = contractStatus != null ? contractStatus : ContractStatus.DRAFT;
        contract.notes = notes;
        return contract;
    }

    public Long getContractId() {
        return contractId;
    }

    public Apartment getApartment() {
        return apartment;
    }

    public void setApartment(Apartment apartment) {
        this.apartment = apartment;
    }

    public Resident getLessorResident() {
        return lessorResident;
    }

    public void setLessorResident(Resident lessorResident) {
        this.lessorResident = lessorResident;
    }

    public Resident getTenantResident() {
        return tenantResident;
    }

    public void setTenantResident(Resident tenantResident) {
        this.tenantResident = tenantResident;
    }

    public String getContractNumber() {
        return contractNumber;
    }

    public void setContractNumber(String contractNumber) {
        this.contractNumber = contractNumber;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public BigDecimal getMonthlyRent() {
        return monthlyRent;
    }

    public void setMonthlyRent(BigDecimal monthlyRent) {
        this.monthlyRent = monthlyRent;
    }

    public BigDecimal getDepositAmount() {
        return depositAmount;
    }

    public void setDepositAmount(BigDecimal depositAmount) {
        this.depositAmount = depositAmount;
    }

    public ContractStatus getContractStatus() {
        return contractStatus;
    }

    public void setContractStatus(ContractStatus contractStatus) {
        this.contractStatus = contractStatus;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
