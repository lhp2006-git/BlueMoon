export interface FieldValidationError {
  field: string;
  message: string;
}

export interface ApiResponse<T> {
  success: boolean;
  code?: string;
  message: string;
  data: T;
  errors?: FieldValidationError[];
  timestamp: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface PageQueryParams {
  page?: number;
  size?: number;
  sortBy?: string;
  direction?: 'ASC' | 'DESC';
}
