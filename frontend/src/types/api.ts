export type BillingType = 'HOURLY' | 'FIXED';
export type ProjectStatus = 'ACTIVE' | 'PAUSED' | 'COMPLETED';
export type InvoiceStatus = 'DRAFT' | 'SENT' | 'PAID';

export interface UserProfile {
  id: string;
  fullName: string;
  email: string;
  createdAt: string;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  user: UserProfile;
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

export interface Client {
  id: string;
  name: string;
  company: string | null;
  email: string;
  notes: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface ClientRequest {
  name: string;
  company?: string;
  email: string;
  notes?: string;
}

export interface Project {
  id: string;
  clientId: string;
  clientName: string;
  clientCompany: string | null;
  name: string;
  description: string | null;
  billingType: BillingType;
  rate: number;
  status: ProjectStatus;
  createdAt: string;
  updatedAt: string;
}

export interface ProjectRequest {
  clientId: string;
  name: string;
  description?: string;
  billingType: BillingType;
  rate: number;
  status: ProjectStatus;
}

export interface InvoiceItem {
  id?: string;
  description: string;
  quantity: number;
  unitPrice: number;
  lineTotal?: number;
}

export interface Invoice {
  id: string;
  invoiceNumber: string;
  projectId: string;
  projectName: string;
  clientId: string;
  clientName: string;
  issueDate: string;
  dueDate: string;
  status: InvoiceStatus;
  overdue: boolean;
  totalAmount: number;
  notes: string | null;
  paidAt: string | null;
  items: InvoiceItem[];
  createdAt: string;
  updatedAt: string;
}

export interface InvoiceRequest {
  projectId: string;
  issueDate: string;
  dueDate: string;
  notes?: string;
  items: Array<{
    description: string;
    quantity: number;
    unitPrice: number;
  }>;
}

export interface DashboardSummary {
  collectedRevenue: number;
  pendingAmount: number;
  overdueAmount: number;
  overdueInvoicesCount: number;
  activeProjectsCount: number;
  totalClientsCount: number;
  totalInvoicesCount: number;
  recentInvoices: Invoice[];
}

export interface ProblemDetail {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  instance?: string;
  errors?: Record<string, string>;
}
