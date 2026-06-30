import { api } from '../api';
import type { LeadOptions, PublicHealth, SchoolRequirement, ServicePackage } from './types';

export async function fetchPublicHealth() {
  return api.get<PublicHealth>('/public/health', { timeoutMs: 5000 });
}

export async function fetchLeadOptions() {
  return api.get<LeadOptions>('/public/options', { timeoutMs: 6000 });
}

export async function fetchServicePackages() {
  return api.get<ServicePackage[]>('/public/packages', { timeoutMs: 6000 });
}

export async function fetchSchoolRequirements() {
  return api.get<SchoolRequirement[]>('/public/school-requirements', { timeoutMs: 6000 });
}
