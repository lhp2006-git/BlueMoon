import { apiClient } from '@/services/apiClient';
import type { ApiResponse, PageQueryParams, PageResponse } from '@/types/api';
import type { PaymentDetail, PaymentInitiationResult, PaymentMethod } from '@/types/domain';

export interface CreatePaymentInput {
  invoiceId: number;
  requestedAmount?: number;
  paymentMethod: PaymentMethod;
  idempotencyKey: string;
}

const LAST_PAYMENT_ORDER_KEY = 'bluemoon_last_payment_order_id';

export function saveLastPaymentOrderId(paymentOrderId: number): void {
  sessionStorage.setItem(LAST_PAYMENT_ORDER_KEY, String(paymentOrderId));
}

export function getLastPaymentOrderId(): number | null {
  const raw = sessionStorage.getItem(LAST_PAYMENT_ORDER_KEY);
  if (!raw) {
    return null;
  }
  const parsed = Number(raw);
  return Number.isFinite(parsed) && parsed > 0 ? parsed : null;
}

export const paymentService = {
  async initiatePayment(
    payload: CreatePaymentInput,
    returnUrl?: string
  ): Promise<PaymentInitiationResult> {
    const response = await apiClient.post<ApiResponse<PaymentInitiationResult>>(
      '/api/payments',
      payload,
      { params: returnUrl ? { returnUrl } : undefined }
    );
    const result = response.data.data;
    saveLastPaymentOrderId(result.order.paymentOrderId);
    return result;
  },

  async getById(paymentOrderId: number): Promise<PaymentDetail> {
    const response = await apiClient.get<ApiResponse<PaymentDetail>>(
      `/api/payments/${paymentOrderId}`
    );
    return response.data.data;
  },

  async listByInvoice(
    invoiceId: number,
    params?: PageQueryParams
  ): Promise<PageResponse<PaymentDetail>> {
    const response = await apiClient.get<ApiResponse<PageResponse<PaymentDetail>>>(
      `/api/invoices/${invoiceId}/payments`,
      { params }
    );
    return response.data.data;
  },
};
