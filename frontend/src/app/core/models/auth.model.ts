export interface LoginRequest {
  email: string;
  password: string;
  adminCode?: string;
}

export interface LoginResponse {
  token: string;
  role: string;
}

export interface RegisterRequest {
  firstName: string;
  lastName: string;
  email: string;
  password: string;
  confirmPassword: string;
}

export type Role = 'USER' | 'COACH' | 'ADMIN';

export interface User {
  id: number;
  firstName: string | null;
  lastName: string | null;
  email: string;
  role: Role;
  status: 'active' | 'suspended';
  lastActive: string;
  coachId: number | null;
  coachName: string | null;
}

export interface ResetPasswordRequest {
  email: string;
  code: string;
  newPassword: string;
  confirmPassword: string;
}

export interface AuditEntry {
  id: number;
  createdAt: string;
  action: string;
  actorEmail: string;
  userEmail: string;
  detail: string;
}

// Same names as AuditAction in the backend
export const AUDIT_ACTIONS = ['REGISTER', 'LOGIN', 'LOGIN_FAILED', 'LOGIN_BLOCKED', 'PASSWORD_RESET_REQUESTED',
  'PASSWORD_RESET', 'PASSWORD_RESET_FAILED', 'ACCOUNT_SUSPENDED', 'ACCOUNT_REACTIVATED', 'ROLE_CHANGED',
  'COACH_ASSIGNED', 'COACH_REMOVED', 'PROFILE_UPDATED'];

export function roleLabel(role: string): string {
  return role === 'USER' ? 'Member' : role === 'COACH' ? 'Coach' : 'Admin';
}
 