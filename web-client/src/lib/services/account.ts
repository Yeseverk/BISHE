import { api } from '../api';
import { saveStudentSession, getStudentToken } from './session';
import type { PortalData } from './types';

export async function sendVerificationCode(contact: string) {
  return api.post<void>('/public/accounts/send-code', { contact });
}

export async function loginStudent(input: {
  contact: string;
  displayName: string;
  verificationCode: string;
}) {
  const portal = await api.post<PortalData>('/public/accounts/login', input);
  saveStudentSession(portal);
  return portal;
}

export async function fetchPortal(token = getStudentToken()) {
  if (!token) {
    throw new Error('请先登录学生账户');
  }
  return api.get<PortalData>('/public/accounts/me', { studentToken: token });
}
