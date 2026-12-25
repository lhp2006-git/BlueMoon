import { apiClient } from '@/services/apiClient';
import type { ApiResponse, PageQueryParams, PageResponse } from '@/types/api';
import type { ApartmentDebt, Invoice, InvoiceStatus } from '@/types/domain';

export interface InvoiceQueryParams extends PageQueryParams {
  apartmentId?: number;
  billingPeriod?: string;
  status?: InvoiceStatus;
}

export interface CreateInvoiceDetailInput {
  feeTypeId: number;
  quantity: number;
  description?: string | null;
}

export interface CreateInvoiceInput {
  apartmentId: number;
  invoiceNumber: string;
  billingPeriod: string;
  issueDate: string;
  dueDate: string;
  notes?: string | null;
  details: CreateInvoiceDetailInput[];
}

export const invoiceService = {
  async list(params?: InvoiceQueryParams): Promise<PageResponse<Invoice>> {
    const response = await apiClient.get<ApiResponse<PageResponse<Invoice>>>('/api/invoices', {
      params,
    });
    return response.data.data;
  },

  async getById(invoiceId: number): Promise<Invoice> {
    const response = await apiClient.get<ApiResponse<Invoice>>(`/api/invoices/${invoiceId}`);
    return response.data.data;
  },

  async create(payload: CreateInvoiceInput): Promise<Invoice> {
    const response = await apiClient.post<ApiResponse<Invoice>>('/api/invoices', payload);
    return response.data.data;
  },

  async cancel(invoiceId: number): Promise<Invoice> {
    const response = await apiClient.patch<ApiResponse<Invoice>>(`/api/invoices/${invoiceId}/cancel`);
    return response.data.data;
  },

  async listByApartment(
    apartmentId: number,
    params?: Omit<InvoiceQueryParams, 'apartmentId'>
  ): Promise<PageResponse<Invoice>> {
    const response = await apiClient.get<ApiResponse<PageResponse<Invoice>>>(
      `/api/apartments/${apartmentId}/invoices`,
      { params }
    );
    return response.data.data;
  },

  async getApartmentDebt(apartmentId: number): Promise<ApartmentDebt> {
    const response = await apiClient.get<ApiResponse<ApartmentDebt>>(
      `/api/apartments/${apartmentId}/debt`
    );
    return response.data.data;
  },
};
