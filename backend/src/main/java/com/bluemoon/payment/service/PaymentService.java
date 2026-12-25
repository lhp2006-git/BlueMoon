package com.bluemoon.payment.service;

import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.common.exception.ConflictException;
import com.bluemoon.common.exception.ResourceNotFoundException;
import com.bluemoon.fee.service.FeeCalculationEngine;
import com.bluemoon.invoice.entity.Invoice;
import com.bluemoon.invoice.entity.InvoiceStatus;
import com.bluemoon.invoice.repository.InvoiceRepository;
import com.bluemoon.payment.dto.CreatePaymentOrderRequest;
import com.bluemoon.payment.dto.PaymentDetailResponse;
import com.bluemoon.payment.dto.PaymentInitiationResponse;
import com.bluemoon.payment.dto.PaymentOrderResponse;
import com.bluemoon.payment.dto.PaymentReturnStatusResponse;
import com.bluemoon.payment.dto.PaymentTransactionResponse;
import com.bluemoon.payment.dto.WebhookAckResponse;
import com.bluemoon.payment.entity.PaymentMethod;
import com.bluemoon.payment.entity.PaymentOrder;
import com.bluemoon.payment.entity.PaymentOrderStatus;
import com.bluemoon.payment.entity.PaymentProvider;
import com.bluemoon.payment.entity.PaymentTransaction;
import com.bluemoon.payment.entity.PaymentWebhookEvent;
import com.bluemoon.payment.entity.TransactionStatus;
import com.bluemoon.payment.entity.WebhookProcessingStatus;
import com.bluemoon.payment.mapper.PaymentMapper;
import com.bluemoon.payment.provider.PaymentProviderAdapter;
import com.bluemoon.payment.provider.PaymentProviderRegistry;
import com.bluemoon.payment.provider.PaymentUrlResult;
import com.bluemoon.payment.provider.VerifiedWebhookPayload;
import com.bluemoon.payment.repository.PaymentOrderRepository;
import com.bluemoon.payment.repository.PaymentTransactionRepository;
import com.bluemoon.payment.repository.PaymentWebhookEventRepository;
import com.bluemoon.security.AccessControlService;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private static final DateTimeFormatter ORDER_TS_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss").withZone(ZoneOffset.UTC);

    private final PaymentOrderRepository paymentOrderRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final PaymentWebhookEventRepository webhookEventRepository;
    private final InvoiceRepository invoiceRepository;
    private final UserRepository userRepository;
    private final AccessControlService accessControlService;
    private final PaymentProviderRegistry providerRegistry;
    private final FeeCalculationEngine calculationEngine;
    private final PaymentMapper paymentMapper;

    public PaymentService(
            PaymentOrderRepository paymentOrderRepository,
            PaymentTransactionRepository paymentTransactionRepository,
            PaymentWebhookEventRepository webhookEventRepository,
            InvoiceRepository invoiceRepository,
            UserRepository userRepository,
            AccessControlService accessControlService,
            PaymentProviderRegistry providerRegistry,
            FeeCalculationEngine calculationEngine,
            PaymentMapper paymentMapper
    ) {
        this.paymentOrderRepository = paymentOrderRepository;
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.webhookEventRepository = webhookEventRepository;
        this.invoiceRepository = invoiceRepository;
        this.userRepository = userRepository;
        this.accessControlService = accessControlService;
        this.providerRegistry = providerRegistry;
        this.calculationEngine = calculationEngine;
        this.paymentMapper = paymentMapper;
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public PaymentInitiationResponse createPaymentOrder(
            CreatePaymentOrderRequest request,
            String actorEmail,
            String clientIp,
            String returnUrl
    ) {
        User actor = findActor(actorEmail);
        String idempotencyKey = request.idempotencyKey().trim();

        Optional<PaymentOrder> existingOpt = paymentOrderRepository.findByIdempotencyKey(idempotencyKey);
        if (existingOpt.isPresent()) {
            PaymentOrder existing = existingOpt.get();
            if (!existing.getInvoice().getInvoiceId().equals(request.invoiceId())
                    || !existing.getUser().getUserId().equals(actor.getUserId())) {
                throw new ConflictException("Idempotency key already used for a different payment request");
            }
            PaymentProvider provider = resolveProvider(existing.getPaymentMethod());
            PaymentProviderAdapter adapter = providerRegistry.getAdapter(provider);
            PaymentUrlResult urlResult = adapter.createPaymentUrl(existing, clientIp, returnUrl);
            return new PaymentInitiationResponse(
                    paymentMapper.toOrderResponse(existing),
                    provider,
                    urlResult.paymentUrl(),
                    urlResult.expiresAt(),
                    true
            );
        }

        Invoice invoice = invoiceRepository.findByIdForUpdate(request.invoiceId())
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
        accessControlService.requireApartmentAccess(
                actor.getUserId(),
                invoice.getApartment().getApartmentId()
        );

        if (invoice.getInvoiceStatus() == InvoiceStatus.PAID) {
            throw new ConflictException("Invoice is already fully paid");
        }
        if (invoice.getInvoiceStatus() == InvoiceStatus.CANCELLED) {
            throw new ConflictException("Cannot create payment for a cancelled invoice");
        }

        BigDecimal remaining = calculationEngine.scale(invoice.getTotalAmount().subtract(invoice.getPaidAmount()));
        if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ConflictException("Invoice has no remaining balance to pay");
        }

        BigDecimal payAmount = request.requestedAmount() != null
                ? calculationEngine.scale(request.requestedAmount())
                : remaining;

        if (payAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Payment amount must be greater than 0");
        }
        if (payAmount.compareTo(remaining) > 0) {
            throw new BadRequestException(
                    "Payment amount (" + payAmount.toPlainString()
                            + ") exceeds remaining invoice balance (" + remaining.toPlainString() + ")"
            );
        }

        PaymentProvider provider = resolveProvider(request.paymentMethod());
        PaymentProviderAdapter adapter = providerRegistry.getAdapter(provider);

        String orderCode = generateOrderCode();
        PaymentOrder order = PaymentOrder.create(
                invoice,
                actor,
                orderCode,
                payAmount,
                request.paymentMethod(),
                idempotencyKey
        );
        PaymentOrder savedOrder = paymentOrderRepository.save(order);

        PaymentTransaction pendingTx = PaymentTransaction.createPending(savedOrder, provider, payAmount);
        paymentTransactionRepository.save(pendingTx);

        PaymentUrlResult urlResult = adapter.createPaymentUrl(savedOrder, clientIp, returnUrl);
        log.info("Created sandbox payment order orderCode={} invoiceId={} provider={} amount={}",
                savedOrder.getOrderCode(), invoice.getInvoiceId(), provider, payAmount);

        return new PaymentInitiationResponse(
                paymentMapper.toOrderResponse(savedOrder),
                provider,
                urlResult.paymentUrl(),
                urlResult.expiresAt(),
                true
        );
    }

    /**
     * Processes a verified provider webhook/IPN atomically in a single DB transaction.
     * - Verifies cryptographic provider signature before mutating any state.
     * - Enforces idempotency via (provider, provider_event_id).
     * - Validates amount, orderCode, and remaining invoice balance.
     * - Atomically updates payment_webhook_events, payment_transactions, payment_orders, and invoices.
     */
    @Transactional
    public WebhookAckResponse handleWebhook(String providerParam, Map<String, String> payload) {
        PaymentProvider provider = parseProvider(providerParam);
        PaymentProviderAdapter adapter = providerRegistry.getAdapter(provider);

        // 1. Cryptographic signature verification (throws BadRequestException on invalid signature)
        VerifiedWebhookPayload verified = adapter.verifyAndParseWebhook(payload);

        // 2. Webhook idempotency check
        Optional<PaymentWebhookEvent> existingEvent = webhookEventRepository
                .findByProviderAndProviderEventId(provider, verified.providerEventId());
        if (existingEvent.isPresent()) {
            log.info("Duplicate webhook ignored provider={} eventId={}", provider, verified.providerEventId());
            return new WebhookAckResponse(
                    provider,
                    verified.providerEventId(),
                    verified.orderCode(),
                    WebhookProcessingStatus.DUPLICATE,
                    true,
                    "Webhook event already processed"
            );
        }

        PaymentWebhookEvent webhookEvent = PaymentWebhookEvent.receive(
                provider,
                verified.providerEventId(),
                verified.eventType(),
                verified.sanitizedPayloadJson()
        );
        webhookEvent = webhookEventRepository.save(webhookEvent);

        // 3. Lock payment order & verify amount + provider transaction uniqueness
        PaymentOrder order = paymentOrderRepository.findByOrderCodeForUpdate(verified.orderCode())
                .orElseThrow(() -> new ResourceNotFoundException("Payment order not found: " + verified.orderCode()));
        if (resolveProvider(order.getPaymentMethod()) != provider) {
            throw new BadRequestException("Webhook provider does not match payment order method");
        }
        webhookEvent.setPaymentOrder(order);

        if (verified.amount().compareTo(order.getAmount()) != 0) {
            throw new BadRequestException(
                    "Webhook amount (" + verified.amount().toPlainString()
                            + ") does not match payment order amount (" + order.getAmount().toPlainString() + ")"
            );
        }

        if (order.getPaymentStatus() == PaymentOrderStatus.SUCCEEDED) {
            webhookEvent.setProcessingStatus(WebhookProcessingStatus.DUPLICATE);
            webhookEvent.setProcessedAt(Instant.now());
            webhookEventRepository.save(webhookEvent);
            log.info("Order already succeeded; webhook marked duplicate orderCode={} eventId={}",
                    order.getOrderCode(), verified.providerEventId());
            return new WebhookAckResponse(
                    provider,
                    verified.providerEventId(),
                    order.getOrderCode(),
                    WebhookProcessingStatus.DUPLICATE,
                    true,
                    "Payment order already confirmed"
            );
        }

        Optional<PaymentTransaction> existingByProviderTx = paymentTransactionRepository
                .findByProviderAndProviderTransactionId(provider, verified.providerTransactionId());
        if (existingByProviderTx.isPresent()
                && !existingByProviderTx.get().getPaymentOrder().getPaymentOrderId().equals(order.getPaymentOrderId())) {
            throw new ConflictException("Provider transaction ID already belongs to another payment order");
        }

        // 4. Lock invoice & update payment_transactions, payment_orders, invoices atomically
        Invoice invoice = invoiceRepository.findByIdForUpdate(order.getInvoice().getInvoiceId())
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));

        PaymentTransaction transaction = findOrCreateTransactionForOrder(order, provider);
        transaction.setProviderTransactionId(verified.providerTransactionId());
        transaction.setAmount(verified.amount());
        transaction.setResponseCode(verified.responseCode());
        transaction.setResponseMessage(verified.responseMessage());
        transaction.setRawResponse(verified.sanitizedPayloadJson());
        transaction.setTransactionTime(Instant.now());

        if (verified.succeeded()) {
            if (invoice.getInvoiceStatus() == InvoiceStatus.CANCELLED) {
                throw new ConflictException("Cannot confirm payment for a cancelled invoice");
            }
            BigDecimal newPaidAmount = calculationEngine.scale(invoice.getPaidAmount().add(verified.amount()));
            if (newPaidAmount.compareTo(invoice.getTotalAmount()) > 0) {
                throw new ConflictException("Confirmed payment would exceed invoice total amount");
            }

            transaction.setTransactionStatus(TransactionStatus.SUCCEEDED);
            order.setPaymentStatus(PaymentOrderStatus.SUCCEEDED);
            invoice.setPaidAmount(newPaidAmount);
            invoice.setInvoiceStatus(
                    newPaidAmount.compareTo(invoice.getTotalAmount()) == 0
                            ? InvoiceStatus.PAID
                            : InvoiceStatus.PARTIAL
            );
            invoiceRepository.save(invoice);
        } else {
            transaction.setTransactionStatus(TransactionStatus.FAILED);
            order.setPaymentStatus(PaymentOrderStatus.FAILED);
        }

        paymentTransactionRepository.save(transaction);
        paymentOrderRepository.save(order);

        webhookEvent.setProcessingStatus(WebhookProcessingStatus.PROCESSED);
        webhookEvent.setProcessedAt(Instant.now());
        webhookEventRepository.save(webhookEvent);

        log.info("Processed payment webhook provider={} eventId={} orderCode={} succeeded={}",
                provider, verified.providerEventId(), order.getOrderCode(), verified.succeeded());

        return new WebhookAckResponse(
                provider,
                verified.providerEventId(),
                order.getOrderCode(),
                WebhookProcessingStatus.PROCESSED,
                false,
                verified.succeeded() ? "Payment confirmed" : "Payment failure recorded"
        );
    }

    /**
     * Read-only browser redirect return handler.
     * NEVER confirms or mutates payment/invoice status based on frontend redirect parameters.
     */
    @Transactional(readOnly = true)
    public PaymentReturnStatusResponse inspectReturnStatus(String orderCode) {
        if (orderCode == null || orderCode.isBlank()) {
            throw new BadRequestException("Order code is required");
        }
        PaymentOrder order = paymentOrderRepository.findByOrderCode(orderCode.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Payment order not found"));
        boolean confirmed = order.getPaymentStatus() == PaymentOrderStatus.SUCCEEDED;
        String message = confirmed
                ? "Payment confirmed by provider IPN/webhook"
                : "Payment is awaiting official provider webhook/IPN confirmation";
        return new PaymentReturnStatusResponse(order.getOrderCode(), order.getPaymentStatus(), confirmed, message);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public PaymentDetailResponse getPaymentOrder(Long paymentOrderId, String actorEmail) {
        User actor = findActor(actorEmail);
        PaymentOrder order = paymentOrderRepository.findById(paymentOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment order not found"));
        accessControlService.requireApartmentAccess(
                actor.getUserId(),
                order.getInvoice().getApartment().getApartmentId()
        );
        List<PaymentTransactionResponse> transactions = paymentTransactionRepository
                .findByPaymentOrderPaymentOrderId(paymentOrderId)
                .stream()
                .map(paymentMapper::toTransactionResponse)
                .toList();
        return new PaymentDetailResponse(paymentMapper.toOrderResponse(order), transactions);
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public PageResponse<PaymentDetailResponse> listInvoicePayments(
            Long invoiceId,
            String actorEmail,
            Pageable pageable
    ) {
        User actor = findActor(actorEmail);
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found"));
        accessControlService.requireApartmentAccess(
                actor.getUserId(),
                invoice.getApartment().getApartmentId()
        );

        Page<PaymentOrder> page = paymentOrderRepository.findByInvoiceInvoiceId(invoiceId, pageable);
        List<Long> orderIds = page.getContent().stream()
                .map(PaymentOrder::getPaymentOrderId)
                .toList();
        Map<Long, List<PaymentTransaction>> txByOrder = new java.util.HashMap<>();
        if (!orderIds.isEmpty()) {
            for (PaymentTransaction tx : paymentTransactionRepository.findByPaymentOrderPaymentOrderIdIn(orderIds)) {
                txByOrder
                        .computeIfAbsent(tx.getPaymentOrder().getPaymentOrderId(), k -> new java.util.ArrayList<>())
                        .add(tx);
            }
        }
        Page<PaymentDetailResponse> mapped = page.map(order -> {
            List<PaymentTransactionResponse> txs = txByOrder
                    .getOrDefault(order.getPaymentOrderId(), List.of())
                    .stream()
                    .map(paymentMapper::toTransactionResponse)
                    .toList();
            return new PaymentDetailResponse(paymentMapper.toOrderResponse(order), txs);
        });
        return PageResponse.from(mapped);
    }

    private PaymentTransaction findOrCreateTransactionForOrder(PaymentOrder order, PaymentProvider provider) {
        List<PaymentTransaction> existing = paymentTransactionRepository
                .findByPaymentOrderPaymentOrderId(order.getPaymentOrderId());
        return existing.stream()
                .filter(tx -> tx.getTransactionStatus() == TransactionStatus.PENDING)
                .findFirst()
                .orElseGet(() -> PaymentTransaction.createPending(order, provider, order.getAmount()));
    }

    private PaymentProvider resolveProvider(PaymentMethod method) {
        return switch (method) {
            case VNPAY -> PaymentProvider.VNPAY;
            case MOMO -> PaymentProvider.MOMO;
            case VIETQR -> PaymentProvider.VIETQR;
            case BANK_TRANSFER -> PaymentProvider.BANK_TRANSFER;
            case CASH -> throw new BadRequestException("CASH is not an online payment provider");
        };
    }

    private PaymentProvider parseProvider(String providerParam) {
        if (providerParam == null || providerParam.isBlank()) {
            throw new BadRequestException("Payment provider is required");
        }
        try {
            return PaymentProvider.valueOf(providerParam.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Unknown payment provider: " + providerParam);
        }
    }

    private String generateOrderCode() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
        return "BM-" + ORDER_TS_FORMAT.format(Instant.now()) + "-" + suffix;
    }

    private User findActor(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }
}
