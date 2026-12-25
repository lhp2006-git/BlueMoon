export type RoleCode = 'ADMIN' | 'MANAGER' | 'ACCOUNTANT' | 'RESIDENT';

export interface BuildingRoleDto {
  buildingId: number;
  buildingCode: string;
  roleCode: RoleCode;
}

export interface CurrentUser {
  userId: number;
  email: string;
  fullName: string;
  phone: string | null;
  status: 'ACTIVE' | 'INACTIVE' | 'LOCKED' | 'PENDING';
  roles: RoleCode[];
  buildingRoles: BuildingRoleDto[];
}

export interface LoginPayload {
  email: string;
  password: string;
}

export interface LoginResult {
  accessToken: string;
  tokenType: string;
  expiresInMs: number;
  user: CurrentUser;
}

export interface ChangePasswordPayload {
  currentPassword: string;
  newPassword: string;
}

export type BuildingStatus = 'ACTIVE' | 'INACTIVE' | 'MAINTENANCE';

export interface Building {
  buildingId: number;
  buildingCode: string;
  buildingName: string;
  address: string;
  status: BuildingStatus;
  numberOfFloors: number;
  totalApartments: number;
  occupiedApartments: number;
  vacantApartments: number;
  occupancyRate: number;
  createdAt: string;
  updatedAt: string;
}

export interface BuildingStatistics {
  buildingId: number;
  numberOfFloors: number;
  totalApartments: number;
  occupiedApartments: number;
  vacantApartments: number;
  maintenanceApartments: number;
  occupancyRate: number;
}

export interface BuildingStaff {
  buildingId: number;
  userId: number;
  email: string;
  fullName: string;
  roleCode: string;
  assignedAt: string;
}

export type ApartmentStatus = 'VACANT' | 'OCCUPIED' | 'MAINTENANCE' | 'INACTIVE';

export interface Apartment {
  apartmentId: number;
  buildingId: number;
  buildingCode: string;
  buildingName: string;
  apartmentCode: string;
  floorNumber: number;
  areaM2: number;
  bedroomCount: number;
  status: ApartmentStatus;
  currentResidentCount: number;
  createdAt: string;
  updatedAt: string;
}

export type ResidentStatus = 'ACTIVE' | 'INACTIVE';

export interface Resident {
  residentId: number;
  userId: number | null;
  fullName: string;
  phone: string | null;
  email: string | null;
  dateOfBirth: string | null;
  status: ResidentStatus;
  createdAt: string;
  updatedAt: string;
}

export interface ApartmentOwnership {
  ownershipId: number;
  apartmentId: number;
  residentId: number;
  ownershipShare: number;
  validFrom: string;
  validTo: string | null;
}

export type RelationType = 'OWNER' | 'TENANT' | 'FAMILY_MEMBER';
export type ResidencyStatus = 'ACTIVE' | 'MOVED_OUT';

export interface ApartmentResident {
  apartmentResidentId: number;
  apartmentId: number;
  residentId: number;
  residentFullName: string;
  contractId: number | null;
  relationType: RelationType;
  moveInDate: string;
  moveOutDate: string | null;
  residentStatus: ResidencyStatus;
  createdAt: string;
  updatedAt: string;
}

export type InvoiceStatus = 'ISSUED' | 'PARTIAL' | 'PAID' | 'CANCELLED';
export type FeeCalculationMethod = 'FIXED' | 'PER_AREA' | 'PER_PERSON' | 'METERED';

export interface InvoiceDetail {
  invoiceDetailId: number;
  feeTypeId: number;
  feeNameSnapshot: string;
  calculationMethodSnapshot: FeeCalculationMethod;
  quantity: number;
  unitPrice: number;
  amount: number;
  description: string | null;
}

export interface Invoice {
  invoiceId: number;
  apartmentId: number;
  invoiceNumber: string;
  billingPeriod: string;
  issueDate: string;
  dueDate: string;
  totalAmount: number;
  paidAmount: number;
  remainingAmount: number;
  invoiceStatus: InvoiceStatus;
  notes: string | null;
  details: InvoiceDetail[];
  createdAt: string;
  updatedAt: string;
}

export interface InvoiceDebtItem {
  invoiceId: number;
  invoiceNumber: string;
  billingPeriod: string;
  dueDate: string;
  totalAmount: number;
  confirmedPaidAmount: number;
  remainingAmount: number;
  status: InvoiceStatus;
  overdue: boolean;
}

export interface ApartmentDebt {
  apartmentId: number;
  totalInvoicedAmount: number;
  totalConfirmedPaidAmount: number;
  totalRemainingDebt: number;
  overdueDebtAmount: number;
  unpaidInvoiceCount: number;
  overdueInvoiceCount: number;
  unpaidInvoices: InvoiceDebtItem[];
}

export type PaymentMethod = 'VNPAY' | 'MOMO' | 'VIETQR' | 'BANK_TRANSFER' | 'CASH';
export type PaymentOrderStatus =
  | 'PENDING'
  | 'PROCESSING'
  | 'SUCCEEDED'
  | 'FAILED'
  | 'EXPIRED'
  | 'CANCELLED';

export interface PaymentOrder {
  paymentOrderId: number;
  invoiceId: number;
  userId: number;
  orderCode: string;
  amount: number;
  paymentMethod: PaymentMethod;
  paymentStatus: PaymentOrderStatus;
  idempotencyKey: string;
  createdAt: string;
  updatedAt: string;
}

export interface PaymentTransaction {
  transactionId: number;
  paymentOrderId: number;
  providerTransactionId: string | null;
  provider: string;
  amount: number;
  transactionStatus: 'PENDING' | 'SUCCEEDED' | 'FAILED' | 'CANCELLED' | 'REVERSED';
  transactionTime: string;
  responseCode: string | null;
  responseMessage: string | null;
}

export interface PaymentDetail {
  order: PaymentOrder;
  transactions: PaymentTransaction[];
}

export interface PaymentInitiationResult {
  order: PaymentOrder;
  provider: string;
  paymentUrl: string;
  expiresAt: string;
  sandboxMode: boolean;
}

export type ContractStatus = 'DRAFT' | 'ACTIVE' | 'EXPIRED' | 'TERMINATED';

export interface Contract {
  contractId: number;
  apartmentId: number;
  lessorResidentId: number;
  tenantResidentId: number;
  contractNumber: string;
  startDate: string;
  endDate: string;
  monthlyRent: number;
  depositAmount: number;
  contractStatus: ContractStatus;
  notes: string | null;
}

export interface FeeType {
  feeTypeId: number;
  buildingId: number | null;
  feeName: string;
  description: string | null;
  calculationMethod: FeeCalculationMethod;
  unitPrice: number;
  effectiveFrom: string;
  effectiveTo: string | null;
  isActive: boolean;
}

export interface AdminUser {
  userId: number;
  email: string;
  fullName: string;
  phone: string | null;
  status: 'ACTIVE' | 'INACTIVE' | 'LOCKED' | 'PENDING';
  createdAt: string;
  updatedAt: string;
}
