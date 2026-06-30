import { api } from '../api';
import type { ProjectItem } from '../catalog';
import { makeIdempotencyKey } from './idempotency';
import type { LeadPayload, LeadResult } from './types';

export function productToLeadPayload(
  project: ProjectItem,
  input: {
    contact: string;
    deadline?: string;
    budgetIntent?: string;
    note?: string;
  },
): LeadPayload {
  return {
    projectType: project.title,
    visualStyle: '深色商业化项目商城风',
    techStack: project.stack.join(' + '),
    modules: project.modules.slice(0, Math.max(3, project.modules.length)),
    deliverables: project.deliverables.slice(0, Math.max(2, project.deliverables.length)),
    deadline: input.deadline || project.duration,
    budgetIntent: input.budgetIntent || `${project.price}-${project.originalPrice}`,
    schoolRequirement: input.note || project.longDescription,
    contact: input.contact,
  };
}

export async function submitLead(payload: LeadPayload) {
  return api.post<LeadResult>('/public/leads', payload, {
    idempotencyKey: makeIdempotencyKey('lead'),
  });
}
