import {
  Building2,
  CreditCard,
  FileSignature,
  FileText,
  Home,
  LayoutDashboard,
  Package,
  Receipt,
  ShieldCheck,
  Users,
  UserRound,
} from 'lucide-react';
import type { ComponentType } from 'react';
import type { RoleCode } from '@/types/domain';

export type NavGroupKey = 'overview' | 'operations' | 'finance' | 'system';

export interface NavItemConfig {
  to: string;
  label: string;
  icon: ComponentType<{ className?: string }>;
  allowedRoles: RoleCode[];
  group: NavGroupKey;
}

export const NAV_GROUP_LABELS: Record<NavGroupKey, string> = {
  overview: 'Tổng quan',
  operations: 'Vận hành & Cư dân',
  finance: 'Tài chính & Thanh toán',
  system: 'Hệ thống',
};

export const NAV_GROUP_ORDER: NavGroupKey[] = ['overview', 'operations', 'finance', 'system'];

export const SIDEBAR_NAV_ITEMS: NavItemConfig[] = [
  { to: '/parcels', label: 'Quản lý bưu phẩm', icon: Package, allowedRoles: ['ADMIN', 'MANAGER', 'ACCOUNTANT'], group: 'operations' },
  { to: '/my-parcels', label: 'Bưu phẩm căn hộ', icon: Package, allowedRoles: ['RESIDENT'], group: 'operations' },
  {
    to: '/dashboard',
    label: 'Tổng quan',
    icon: LayoutDashboard,
    allowedRoles: ['ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT'],
    group: 'overview',
  },
  {
    to: '/buildings',
    label: 'Quản lý tòa nhà',
    icon: Building2,
    allowedRoles: ['ADMIN', 'MANAGER', 'ACCOUNTANT'],
    group: 'operations',
  },
  {
    to: '/apartments',
    label: 'Quản lý căn hộ',
    icon: Home,
    allowedRoles: ['ADMIN', 'MANAGER', 'ACCOUNTANT'],
    group: 'operations',
  },
  {
    to: '/residents',
    label: 'Quản lý cư dân',
    icon: Users,
    allowedRoles: ['ADMIN', 'MANAGER', 'ACCOUNTANT'],
    group: 'operations',
  },
  {
    to: '/contracts',
    label: 'Quản lý hợp đồng',
    icon: FileSignature,
    allowedRoles: ['ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT'],
    group: 'operations',
  },
  {
    to: '/fee-types',
    label: 'Quản lý phí',
    icon: Receipt,
    allowedRoles: ['ADMIN', 'MANAGER', 'ACCOUNTANT'],
    group: 'finance',
  },
  {
    to: '/invoices',
    label: 'Quản lý hóa đơn',
    icon: FileText,
    allowedRoles: ['ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT'],
    group: 'finance',
  },
  {
    to: '/payments',
    label: 'Quản lý thanh toán',
    icon: CreditCard,
    allowedRoles: ['ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT'],
    group: 'finance',
  },
  { to: '/visitors', label: 'Khách đến thăm', icon: UserRound, allowedRoles: ['ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT'], group: 'operations' },
  {
    to: '/parking',
    label: 'Phương tiện & Gửi xe',
    icon: Building2,
    allowedRoles: ['ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT'],
    group: 'operations',
  },
  {
    to: '/feedback-surveys',
    label: 'Góp ý & Khảo sát',
    icon: FileText,
    allowedRoles: ['ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT'],
    group: 'operations',
  },
  {
    to: '/users',
    label: 'Tài khoản và phân quyền',
    icon: ShieldCheck,
    allowedRoles: ['ADMIN'],
    group: 'system',
  },
];

export const ROUTE_LABELS: Record<string, string> = {
  ...Object.fromEntries(SIDEBAR_NAV_ITEMS.map((item) => [item.to, item.label])),
  '/profile': 'Thông tin tài khoản',
  '/change-password': 'Đổi mật khẩu',
  '/forbidden': 'Không có quyền truy cập',
  '/payments/result': 'Kết quả thanh toán',
};
