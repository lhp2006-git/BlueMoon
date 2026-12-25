import { apiClient } from '@/services/apiClient';
import type { ApiResponse } from '@/types/api';

export type FeedbackCategory = 'SERVICE_QUALITY' | 'SECURITY' | 'CLEANLINESS' | 'FACILITY' | 'OTHER';
export type FeedbackStatus = 'OPEN' | 'IN_REVIEW' | 'RESOLVED' | 'CLOSED';
export type SurveyStatus = 'DRAFT' | 'OPEN' | 'CLOSED';

export interface FeedbackReplyDto {
  responseId: number;
  respondedByUserId: number;
  respondedByName: string;
  responseContent: string;
  createdAt: string;
}

export interface FeedbackResponseDto {
  feedbackId: number;
  submittedByUserId: number;
  submittedByName: string;
  apartmentId: number | null;
  category: FeedbackCategory;
  subject: string;
  content: string;
  status: FeedbackStatus;
  createdAt: string;
  responses: FeedbackReplyDto[];
}

export interface CreateFeedbackRequest {
  apartmentId?: number;
  category: FeedbackCategory;
  subject: string;
  content: string;
}

export interface CreateSurveyRequest {
  buildingId?: number;
  title: string;
  description?: string;
  startAt: string;
  endAt: string;
  status?: SurveyStatus;
}

export interface SurveyDto {
  surveyId: number;
  buildingId: number | null;
  title: string;
  description: string | null;
  startAt: string;
  endAt: string;
  status: SurveyStatus;
  createdByUserId: number;
  createdAt: string;
}

export interface SurveyResponseDto {
  surveyResponseId: number;
  surveyId: number;
  submittedByUserId: number;
  answerPayload: string;
  submittedAt: string;
}

export const feedbackService = {
  async submitFeedback(payload: CreateFeedbackRequest): Promise<FeedbackResponseDto> {
    const res = await apiClient.post<ApiResponse<FeedbackResponseDto>>('/api/feedback', payload);
    return res.data.data;
  },

  async listMyFeedback(): Promise<FeedbackResponseDto[]> {
    const res = await apiClient.get<ApiResponse<FeedbackResponseDto[]>>('/api/feedback/my');
    return res.data.data;
  },

  async listAllFeedback(status?: FeedbackStatus): Promise<FeedbackResponseDto[]> {
    const res = await apiClient.get<ApiResponse<FeedbackResponseDto[]>>('/api/feedback', {
      params: status ? { status } : undefined,
    });
    return res.data.data;
  },

  async addReply(feedbackId: number, responseContent: string): Promise<FeedbackReplyDto> {
    const res = await apiClient.post<ApiResponse<FeedbackReplyDto>>(
      `/api/feedback/${feedbackId}/responses`,
      { responseContent }
    );
    return res.data.data;
  },

  async updateFeedbackStatus(feedbackId: number, status: FeedbackStatus): Promise<FeedbackResponseDto> {
    const res = await apiClient.patch<ApiResponse<FeedbackResponseDto>>(
      `/api/feedback/${feedbackId}/status`,
      null,
      { params: { status } }
    );
    return res.data.data;
  },

  async getSurveyResults(surveyId: number): Promise<SurveyResponseDto[]> {
    const res = await apiClient.get<ApiResponse<SurveyResponseDto[]>>(`/api/surveys/${surveyId}/results`);
    return res.data.data;
  },

  async listAvailableSurveys(): Promise<SurveyDto[]> {
    const res = await apiClient.get<ApiResponse<SurveyDto[]>>('/api/surveys/available');
    return res.data.data;
  },

  async createSurvey(payload: CreateSurveyRequest): Promise<SurveyDto> {
    const res = await apiClient.post<ApiResponse<SurveyDto>>('/api/surveys', payload);
    return res.data.data;
  },

  async submitSurveyResponse(surveyId: number, answerPayload: string): Promise<SurveyResponseDto> {
    const res = await apiClient.post<ApiResponse<SurveyResponseDto>>(
      `/api/surveys/${surveyId}/responses`,
      { answerPayload }
    );
    return res.data.data;
  },
};
