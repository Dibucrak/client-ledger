import type {
  AuthResponse,
  Client,
  ClientRequest,
  DashboardSummary,
  Invoice,
  InvoiceRequest,
  InvoiceStatus,
  PageResponse,
  ProblemDetail,
  Project,
  ProjectRequest,
  ProjectStatus,
  UserProfile,
} from '../types/api';

const API_BASE = import.meta.env.VITE_API_URL ?? '/api/v1';
const TOKEN_KEY = 'clientledger_jwt';

export class ApiError extends Error {
  status: number;
  fieldErrors?: Record<string, string>;

  constructor(message: string, status: number, fieldErrors?: Record<string, string>) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

export function getStoredToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export function setStoredToken(token: string | null): void {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_KEY);
  }
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = getStoredToken();
  const headers = new Headers(options.headers);
  if (!headers.has('Content-Type') && options.body) {
    headers.set('Content-Type', 'application/json');
  }
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }

  const response = await fetch(`${API_BASE}${path}`, { ...options, headers });

  if (!response.ok) {
    let message = `Request failed (${response.status})`;
    let fieldErrors: Record<string, string> | undefined;
    try {
      const problem = (await response.json()) as ProblemDetail;
      message = problem.detail || problem.title || message;
      fieldErrors = problem.errors;
    } catch {
      // Non-JSON error body
    }
    throw new ApiError(message, response.status, fieldErrors);
  }

  if (response.status === 204) {
    return undefined as T;
  }
  return (await response.json()) as T;
}

export const api = {
  auth: {
    register: (payload: { fullName: string; email: string; password: string }) =>
      request<AuthResponse>('/auth/register', { method: 'POST', body: JSON.stringify(payload) }),
    login: (payload: { email: string; password: string }) =>
      request<AuthResponse>('/auth/login', { method: 'POST', body: JSON.stringify(payload) }),
    me: () => request<UserProfile>('/auth/me'),
  },

  dashboard: {
    summary: () => request<DashboardSummary>('/dashboard/summary'),
  },

  clients: {
    list: (params: { search?: string; page?: number; size?: number } = {}) => {
      const qs = new URLSearchParams();
      if (params.search) qs.set('search', params.search);
      qs.set('page', String(params.page ?? 0));
      qs.set('size', String(params.size ?? 10));
      return request<PageResponse<Client>>(`/clients?${qs.toString()}`);
    },
    create: (payload: ClientRequest) =>
      request<Client>('/clients', { method: 'POST', body: JSON.stringify(payload) }),
    update: (id: string, payload: ClientRequest) =>
      request<Client>(`/clients/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
    remove: (id: string) => request<void>(`/clients/${id}`, { method: 'DELETE' }),
  },

  projects: {
    list: (params: { status?: ProjectStatus; clientId?: string; page?: number; size?: number } = {}) => {
      const qs = new URLSearchParams();
      if (params.status) qs.set('status', params.status);
      if (params.clientId) qs.set('clientId', params.clientId);
      qs.set('page', String(params.page ?? 0));
      qs.set('size', String(params.size ?? 10));
      return request<PageResponse<Project>>(`/projects?${qs.toString()}`);
    },
    create: (payload: ProjectRequest) =>
      request<Project>('/projects', { method: 'POST', body: JSON.stringify(payload) }),
    update: (id: string, payload: ProjectRequest) =>
      request<Project>(`/projects/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
    remove: (id: string) => request<void>(`/projects/${id}`, { method: 'DELETE' }),
  },

  invoices: {
    list: (params: { status?: InvoiceStatus; overdueOnly?: boolean; page?: number; size?: number } = {}) => {
      const qs = new URLSearchParams();
      if (params.status) qs.set('status', params.status);
      if (params.overdueOnly) qs.set('overdueOnly', 'true');
      qs.set('page', String(params.page ?? 0));
      qs.set('size', String(params.size ?? 10));
      return request<PageResponse<Invoice>>(`/invoices?${qs.toString()}`);
    },
    create: (payload: InvoiceRequest) =>
      request<Invoice>('/invoices', { method: 'POST', body: JSON.stringify(payload) }),
    update: (id: string, payload: InvoiceRequest) =>
      request<Invoice>(`/invoices/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
    transition: (id: string, status: InvoiceStatus) =>
      request<Invoice>(`/invoices/${id}/status`, {
        method: 'PATCH',
        body: JSON.stringify({ status }),
      }),
    remove: (id: string) => request<void>(`/invoices/${id}`, { method: 'DELETE' }),
  },
};
