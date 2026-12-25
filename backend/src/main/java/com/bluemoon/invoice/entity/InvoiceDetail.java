package com.bluemoon.invoice.entity;

import com.bluemoon.fee.entity.FeeCalculationMethod;
import com.bluemoon.fee.entity.FeeType;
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

@Entity
@Table(name = "invoice_details")
public class InvoiceDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "invoice_detail_id")
    private Long invoiceDetailId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fee_type_id", nullable = false)
    private FeeType feeType;

    @Column(name = "fee_name_snapshot", nullable = false, length = 150)
    private String feeNameSnapshot;

    @Enumerated(EnumType.STRING)
    @Column(name = "calculation_method_snapshot", nullable = false, length = 20)
    private FeeCalculationMethod calculationMethodSnapshot;

    @Column(name = "quantity", nullable = false, precision = 12, scale = 2)
    private BigDecimal quantity;

    @Column(name = "unit_price", nullable = false, precision = 15, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "description", length = 500)
    private String description;

    protected InvoiceDetail() {
    }

    public static InvoiceDetail create(
            Invoice invoice,
            FeeType feeType,
            String feeNameSnapshot,
            FeeCalculationMethod calculationMethodSnapshot,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal amount,
            String description
    ) {
        InvoiceDetail detail = new InvoiceDetail();
        detail.invoice = invoice;
        detail.feeType = feeType;
        detail.feeNameSnapshot = feeNameSnapshot;
        detail.calculationMethodSnapshot = calculationMethodSnapshot;
        detail.quantity = quantity;
        detail.unitPrice = unitPrice;
        detail.amount = amount;
        detail.description = description;
        return detail;
    }

    public Long getInvoiceDetailId() {
        return invoiceDetailId;
    }

    public Invoice getInvoice() {
        return invoice;
    }

    public void setInvoice(Invoice invoice) {
        this.invoice = invoice;
    }

    public FeeType getFeeType() {
        return feeType;
    }

    public void setFeeType(FeeType feeType) {
        this.feeType = feeType;
    }

    public String getFeeNameSnapshot() {
        return feeNameSnapshot;
    }

    public void setFeeNameSnapshot(String feeNameSnapshot) {
        this.feeNameSnapshot = feeNameSnapshot;
    }

    public FeeCalculationMethod getCalculationMethodSnapshot() {
        return calculationMethodSnapshot;
    }

    public void setCalculationMethodSnapshot(FeeCalculationMethod calculationMethodSnapshot) {
        this.calculationMethodSnapshot = calculationMethodSnapshot;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
