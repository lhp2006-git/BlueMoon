package com.bluemoon.invoice.service;

import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.apartment.entity.ResidencyStatus;
import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.apartment.repository.ApartmentResidentRepository;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.common.exception.ConflictException;
import com.bluemoon.common.exception.ResourceNotFoundException;
import com.bluemoon.fee.entity.FeeType;
import com.bluemoon.fee.repository.FeeTypeRepository;
import com.bluemoon.fee.service.FeeCalculationEngine;
import com.bluemoon.invoice.dto.AddInvoiceDetailRequest;
import com.bluemoon.invoice.dto.ApartmentDebtResponse;
import com.bluemoon.invoice.dto.CreateInvoiceRequest;
import com.bluemoon.invoice.dto.InvoiceDetailRequest;
import com.bluemoon.invoice.dto.InvoiceResponse;
import com.bluemoon.invoice.entity.Invoice;
import com.bluemoon.invoice.entity.InvoiceDetail;
import com.bluemoon.invoice.entity.InvoiceStatus;
import com.bluemoon.invoice.mapper.InvoiceMapper;
import com.bluemoon.invoice.repository.InvoiceDetailRepository;
import com.bluemoon.invoice.repository.InvoiceRepository;
import com.bluemoon.payment.entity.PaymentOrder;
import com.bluemoon.payment.entity.PaymentOrderStatus;
import com.bluemoon.payment.repository.PaymentOrderRepository;
import com.bluemoon.security.AccessControlService;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final InvoiceDetailRepository invoiceDetailRepository;
    private final ApartmentRepository apartmentRepository;
    private final ApartmentResidentRepository apartmentResidentRepository;
    private final FeeTypeRepository feeTypeRepository;
    private final PaymentOrderRepository paymentOrderRepository;
    private final UserRepository userRepository;
    private final AccessControlService accessControlService;
    private final FeeCalculationEngine calculationEngine;
    private final InvoiceMapper invoiceMapper;

    public InvoiceService(
            InvoiceRepository invoiceRepository,
            InvoiceDetailRepository invoiceDetailRepository,
            ApartmentRepository apartmentRepository,
            ApartmentResidentRepository apartmentResidentRepository,
            FeeTypeRepository feeTypeRepository,
            PaymentOrderRepository paymentOrderRepository,
            UserRepository userRepository,
            AccessControlService accessControlService,
            FeeCalculationEngine calculationEngine,
            InvoiceMapper invoiceMapper
    ) {
        this.invoiceRepository = invoiceRepository;
        this.invoiceDetailRepository = invoiceDetailRepository;
        this.apartmentRepository = apartmentRepository;
        this.apartmentResidentRepository = apartmentResidentRepository;
        this.feeTypeRepository = feeTypeRepository;
        this.paymentOrderRepository = paymentOrderRepository;
        this.userRepository = userRepository;
        this.accessControlService = accessControlService;
        this.calculationEngine = calculationEngine;
        this.invoiceMapper = invoiceMapper;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public PageResponse<InvoiceResponse> listInvoices(
            Long apartmentId,
            LocalDate billingPeriod,
            InvoiceStatus status,
            String actorEmail,
            Pageable pageable
    ) {
        User actor = findActor(actorEmail);
        if (apartmentId != null) {
            accessControlService.requireApartmentAccess(actor.getUserId(), apartmentId);
        }

        Page<Invoice> page;
        if (accessControlService.isAdmin(actor.getUserId())) {
            page = invoiceRepository.searchInvoices(apartmentId, billingPeriod, status, pageable);
        } else if (accessControlService.isStaff(actor.getUserId())) {
            List<Long> buildingIds = accessControlService.getAccessibleBuildingIds(actor.getUserId());
            if (buildingIds.isEmpty()) {
                return PageResponse.from(Page.empty(pageable));
            }
            page = invoiceRepository.searchInvoicesByBuildings(buildingIds, apartmentId, billingPeriod, status, pageable);
        } else if (apartmentId != null) {
            page = invoiceRepository.searchInvoices(apartmentId, billingPeriod, status, pageable);
        } else {
            List<Long> apartmentIds = accessControlService.getAccessibleApartmentIdsForResident(actor.getUserId());
            if (apartmentIds.isEmpty()) {
                return PageResponse.from(Page.empty(pageable));
            }
            page = invoiceRepository.searchInvoicesForApartments(apartmentIds, billingPeriod, status, pageable);
        }

        return mapInvoicePage(page);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public PageResponse<InvoiceResponse> listApartmentInvoices(
            Long apartmentId,
            LocalDate billingPeriod,
            InvoiceStatus status,
            String actorEmail,
            Pageable pageable
    ) {
        User actor = findActor(actorEmail);
        accessControlService.requireApartmentAccess(actor.getUserId(), apartmentId);
        if (!apartmentRepository.existsById(apartmentId)) {
            throw new ResourceNotFoundException("Apartment not found");
        }

        Page<Invoice> page = invoiceRepository.searchInvoices(apartmentId, billingPeriod, status, pageable);
        return mapInvoicePage(page);
    }

    private PageResponse<InvoiceResponse> mapInvoicePage(Page<Invoice> page) {
        List<Long> invoiceIds = page.getContent().stream()
                .map(Invoice::getInvoiceId)
                .toList();
        Map<Long, List<InvoiceDetail>> detailsByInvoice = new HashMap<>();
        if (!invoiceIds.isEmpty()) {
            for (InvoiceDetail detail : invoiceDetailRepository.findByInvoiceInvoiceIdIn(invoiceIds)) {
                detailsByInvoice
                        .computeIfAbsent(detail.getInvoice().getInvoiceId(), k -> new ArrayList<>())
                        .add(detail);
            }
        }
        return PageResponse.from(page.map(inv ->
                invoiceMapper.toResponse(inv, detailsByInvoice.getOrDefault(inv.getInvoiceId(), List.of()))
        ));
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public InvoiceResponse getInvoice(Long invoiceId, String actorEmail) {
        User actor = findActor(actorEmail);
        Invoice invoice = findInvoice(invoiceId);
        accessControlService.requireApartmentAccess(
                actor.getUserId(),
                invoice.getApartment().getApartmentId()
        );
        List<InvoiceDetail> details = invoiceDetailRepository.findByInvoiceInvoiceId(invoiceId);
        return invoiceMapper.toResponse(invoice, details);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public InvoiceResponse createInvoice(CreateInvoiceRequest request, String actorEmail) {
        User actor = findActor(actorEmail);
        Apartment apartment = apartmentRepository.findByIdForUpdate(request.apartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Apartment not found"));
        accessControlService.requireBuildingAccess(
                actor.getUserId(),
                apartment.getBuilding().getBuildingId()
        );

        validateInvoiceDates(request.billingPeriod(), request.issueDate(), request.dueDate());

        String invoiceNumber = request.invoiceNumber().trim();
        if (invoiceNumber.isEmpty()) {
            throw new BadRequestException("Invoice number must not be blank");
        }
        if (invoiceRepository.existsByInvoiceNumber(invoiceNumber)) {
            throw new ConflictException("Invoice number already exists: " + invoiceNumber);
        }
        if (invoiceRepository.existsByApartmentApartmentIdAndBillingPeriodAndInvoiceStatusNot(
                apartment.getApartmentId(), request.billingPeriod(), InvoiceStatus.CANCELLED
        )) {
            throw new ConflictException(
                    "An active invoice already exists for apartment " + apartment.getApartmentId()
                            + " in billing period " + request.billingPeriod()
            );
        }
        if (request.details() == null || request.details().isEmpty()) {
            throw new BadRequestException("Invoice must contain at least one fee item");
        }

        long activeResidentCount = apartmentResidentRepository
                .countByApartmentApartmentIdAndResidentStatus(apartment.getApartmentId(), ResidencyStatus.ACTIVE);

        Invoice invoice = Invoice.create(
                apartment,
                invoiceNumber,
                request.billingPeriod(),
                request.issueDate(),
                request.dueDate(),
                normalizeOptional(request.notes())
        );

        List<InvoiceDetail> pendingDetails = new ArrayList<>();
        List<BigDecimal> lineAmounts = new ArrayList<>();
        for (InvoiceDetailRequest item : request.details()) {
            InvoiceDetail detail = buildDetailSnapshot(
                    invoice,
                    apartment,
                    activeResidentCount,
                    item.feeTypeId(),
                    item.quantity(),
                    null,
                    null,
                    item.description()
            );
            pendingDetails.add(detail);
            lineAmounts.add(detail.getAmount());
        }

        invoice.setTotalAmount(calculationEngine.sumAmounts(lineAmounts));
        Invoice savedInvoice = invoiceRepository.save(invoice);

        List<InvoiceDetail> savedDetails = new ArrayList<>(pendingDetails.size());
        for (InvoiceDetail detail : pendingDetails) {
            savedDetails.add(invoiceDetailRepository.save(detail));
        }
        return invoiceMapper.toResponse(savedInvoice, savedDetails);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public InvoiceResponse addInvoiceDetail(
            Long invoiceId,
            AddInvoiceDetailRequest request,
            String actorEmail
    ) {
        User actor = findActor(actorEmail);
        Invoice invoice = invoiceRepository.findByIdForUpdate(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
        Apartment apartment = invoice.getApartment();
        accessControlService.requireBuildingAccess(
                actor.getUserId(),
                apartment.getBuilding().getBuildingId()
        );

        if (invoice.getInvoiceStatus() != InvoiceStatus.ISSUED
                || invoice.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
            throw new ConflictException("Cannot add line items to an invoice that is paid, partially paid, or cancelled");
        }

        long activeResidentCount = apartmentResidentRepository
                .countByApartmentApartmentIdAndResidentStatus(apartment.getApartmentId(), ResidencyStatus.ACTIVE);

        InvoiceDetail detail = buildDetailSnapshot(
                invoice,
                apartment,
                activeResidentCount,
                request.feeTypeId(),
                request.quantity(),
                request.previousReading(),
                request.currentReading(),
                request.description()
        );
        invoiceDetailRepository.save(detail);

        List<InvoiceDetail> allDetails = new ArrayList<>(invoiceDetailRepository.findByInvoiceInvoiceId(invoiceId));
        if (allDetails.stream().noneMatch(d -> d == detail)) {
            allDetails.add(detail);
        }
        BigDecimal newTotal = calculationEngine.sumAmounts(
                allDetails.stream().map(InvoiceDetail::getAmount).toList()
        );
        invoice.setTotalAmount(newTotal);
        Invoice updated = invoiceRepository.save(invoice);
        return invoiceMapper.toResponse(updated, allDetails);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public InvoiceResponse cancelInvoice(Long invoiceId, String actorEmail) {
        User actor = findActor(actorEmail);
        Invoice invoice = invoiceRepository.findByIdForUpdate(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
        accessControlService.requireBuildingAccess(
                actor.getUserId(),
                invoice.getApartment().getBuilding().getBuildingId()
        );

        if (invoice.getInvoiceStatus() == InvoiceStatus.CANCELLED) {
            throw new ConflictException("Invoice is already cancelled");
        }
        if (invoice.getInvoiceStatus() == InvoiceStatus.PAID
                || invoice.getInvoiceStatus() == InvoiceStatus.PARTIAL
                || invoice.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
            throw new ConflictException("Cannot cancel an invoice that already has confirmed payments");
        }

        invoice.setInvoiceStatus(InvoiceStatus.CANCELLED);
        Invoice saved = invoiceRepository.save(invoice);
        List<InvoiceDetail> details = invoiceDetailRepository.findByInvoiceInvoiceId(invoiceId);
        return invoiceMapper.toResponse(saved, details);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public ApartmentDebtResponse getApartmentDebt(Long apartmentId, String actorEmail) {
        User actor = findActor(actorEmail);
        accessControlService.requireApartmentAccess(actor.getUserId(), apartmentId);
        if (!apartmentRepository.existsById(apartmentId)) {
            throw new ResourceNotFoundException("Apartment not found");
        }

        List<Invoice> activeInvoices = invoiceRepository
                .findByApartmentApartmentIdAndInvoiceStatusNot(apartmentId, InvoiceStatus.CANCELLED);

        Map<Long, BigDecimal> confirmedPaidByInvoice = new HashMap<>();
        List<PaymentOrder> succeededOrders = paymentOrderRepository
                .findByInvoiceApartmentApartmentIdAndPaymentStatus(apartmentId, PaymentOrderStatus.SUCCEEDED);
        for (PaymentOrder order : succeededOrders) {
            Long invId = order.getInvoice().getInvoiceId();
            confirmedPaidByInvoice.merge(invId, order.getAmount(), BigDecimal::add);
        }

        LocalDate today = LocalDate.now();
        BigDecimal totalInvoiced = BigDecimal.ZERO;
        BigDecimal totalConfirmedPaid = BigDecimal.ZERO;
        BigDecimal totalRemaining = BigDecimal.ZERO;
        BigDecimal overdueDebt = BigDecimal.ZERO;
        int unpaidCount = 0;
        int overdueCount = 0;
        List<ApartmentDebtResponse.InvoiceDebtItem> unpaidItems = new ArrayList<>();

        for (Invoice inv : activeInvoices) {
            BigDecimal invTotal = calculationEngine.scale(inv.getTotalAmount());
            BigDecimal fromOrders = confirmedPaidByInvoice.getOrDefault(inv.getInvoiceId(), BigDecimal.ZERO);
            BigDecimal invPaid = calculationEngine.scale(inv.getPaidAmount().max(fromOrders).min(invTotal));
            BigDecimal remaining = calculationEngine.scale(invTotal.subtract(invPaid).max(BigDecimal.ZERO));

            totalInvoiced = totalInvoiced.add(invTotal);
            totalConfirmedPaid = totalConfirmedPaid.add(invPaid);
            totalRemaining = totalRemaining.add(remaining);

            if (remaining.compareTo(BigDecimal.ZERO) > 0) {
                unpaidCount++;
                boolean isOverdue = inv.getDueDate().isBefore(today);
                if (isOverdue) {
                    overdueCount++;
                    overdueDebt = overdueDebt.add(remaining);
                }
                unpaidItems.add(new ApartmentDebtResponse.InvoiceDebtItem(
                        inv.getInvoiceId(),
                        inv.getInvoiceNumber(),
                        inv.getBillingPeriod(),
                        inv.getDueDate(),
                        invTotal,
                        invPaid,
                        remaining,
                        inv.getInvoiceStatus(),
                        isOverdue
                ));
            }
        }

        return new ApartmentDebtResponse(
                apartmentId,
                calculationEngine.scale(totalInvoiced),
                calculationEngine.scale(totalConfirmedPaid),
                calculationEngine.scale(totalRemaining),
                calculationEngine.scale(overdueDebt),
                unpaidCount,
                overdueCount,
                unpaidItems
        );
    }

    private InvoiceDetail buildDetailSnapshot(
            Invoice invoice,
            Apartment apartment,
            long activeResidentCount,
            Long feeTypeId,
            BigDecimal meteredUsage,
            BigDecimal previousReading,
            BigDecimal currentReading,
            String description
    ) {
        FeeType feeType = feeTypeRepository.findById(feeTypeId)
                .orElseThrow(() -> new ResourceNotFoundException("Fee type not found: " + feeTypeId));

        if (!Boolean.TRUE.equals(feeType.getIsActive())) {
            throw new BadRequestException("Fee type is inactive: " + feeType.getFeeName());
        }
        if (feeType.getBuilding() != null
                && !feeType.getBuilding().getBuildingId().equals(apartment.getBuilding().getBuildingId())) {
            throw new BadRequestException("Fee type does not apply to this apartment's building");
        }
        LocalDate period = invoice.getBillingPeriod();
        if (period.isBefore(feeType.getEffectiveFrom())
                || (feeType.getEffectiveTo() != null && period.isAfter(feeType.getEffectiveTo()))) {
            throw new BadRequestException(
                    "Fee type '" + feeType.getFeeName() + "' is not effective for billing period " + period
            );
        }

        FeeCalculationEngine.CalculatedLine line = calculationEngine.calculate(
                feeType.getCalculationMethod(),
                feeType.getUnitPrice(),
                apartment.getAreaM2(),
                activeResidentCount,
                meteredUsage,
                previousReading,
                currentReading
        );

        return InvoiceDetail.create(
                invoice,
                feeType,
                feeType.getFeeName(),
                feeType.getCalculationMethod(),
                line.quantity(),
                line.unitPrice(),
                line.amount(),
                normalizeOptional(description)
        );
    }

    private void validateInvoiceDates(LocalDate billingPeriod, LocalDate issueDate, LocalDate dueDate) {
        if (billingPeriod == null || issueDate == null || dueDate == null) {
            throw new BadRequestException("Billing period, issue date, and due date are required");
        }
        if (billingPeriod.getDayOfMonth() != 1) {
            throw new BadRequestException("Billing period must be the first day of the month (YYYY-MM-01)");
        }
        if (dueDate.isBefore(issueDate)) {
            throw new BadRequestException("Due date must not be earlier than issue date");
        }
    }

    private Invoice findInvoice(Long invoiceId) {
        return invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
    }

    private User findActor(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
