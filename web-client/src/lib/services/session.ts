import type { PortalData } from './types';

export const STUDENT_TOKEN_KEY = 'hangkai_student_token';
export const STUDENT_PROFILE_KEY = 'hangkai_student_profile';

export function saveStudentSession(portal: PortalData) {
  const token = portal.sessionToken || portal.account.token;
  if (token) {
    localStorage.setItem(STUDENT_TOKEN_KEY, token);
  }
  localStorage.setItem(STUDENT_PROFILE_KEY, JSON.stringify(portal.account));
}

export function getStudentToken() {
  return localStorage.getItem(STUDENT_TOKEN_KEY);
}

export function clearStudentSession() {
  localStorage.removeItem(STUDENT_TOKEN_KEY);
  localStorage.removeItem(STUDENT_PROFILE_KEY);
}
