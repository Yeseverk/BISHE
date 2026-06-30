import { api } from './api';
import type { ProjectItem } from './catalog';

export const STUDENT_TOKEN_KEY = 'hangkai_student_token';
export const STUDENT_PROFILE_KEY = 'hangkai_student_profile';

export interface LeadPayload {
  projectType: string;
  visualStyle: string;
  techStack: string;
  modules: string[];
  deliverables: string[];
  deadline?: string;
  budgetIntent?: string;
  schoolRequirement?: string;
  contact?: string;
}

export interface LeadResult {
  id: string;
  title: string;
  summary: string;
  status: string;
  deadline?: string;
  complexity?: string;
  qualityScore?: number;
  qualityLevel?: string;
  createdAt: string;
}

export interface StudentAccount {
  id: string;
  contact: string;
  displayName: string;
  token?: string;
  status: string;
  lastLoginAt?: string;
  createdAt?: string;
}

export interface ServiceOrder {
  id: string;
  leadId: string;
  quoteId: string;
  title: string;
  customerContact: string;
  totalAmount: number;
  paidAmount: number;
  unpaidAmount: number;
  status: string;
  currentStage: string;
  progressPercent: number;
  milestones: string[];
  deliveryDeadline?: string;
  createdAt?: string;
  updatedAt?: string;
  version?: number;
}

export interface Payment {
  id: string;
  orderId: string;
  paymentType: string;
  channel: string;
  clientRequestId?: string;
  amount: number;
  status: string;
  transactionNo?: string | null;
  createdAt?: string;
  paidAt?: string | null;
}

export interface DeliverableFile {
  id: string;
  orderId: string;
  fileName: string;
  fileType: string;
  fileUrl?: string;
  fileSize?: number;
  stage: string;
  uploadedBy: string;
  createdAt?: string;
}

export interface AfterSalesTicket {
  id: string;
  orderId: string;
  category: string;
  title: string;
  content: string;
  status: string;
  priority: string;
  handler?: string;
  resolution?: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface PublicHealth {
  status: string;
  service: string;
  dependencies?: Record<string, string>;
  checkedAt?: string;
}

export interface LeadOptions {
  projectTypes: string[];
  visualStyles: string[];
  techStacks: string[];
  modules: string[];
  deliverables: string[];
}

export interface ServicePackage {
  id: string;
  name: string;
  badge: string;
  targetUser: string;
  description: string;
  anchorPrice: number;
  depositRate: number;
  includedItems: string[];
  boundaries: string[];
  visualLevel: string;
  deliveryCycle: string;
  sortOrder: number;
  status: string;
  updatedAt?: string;
}

export interface SchoolRequirement {
  id: string;
  scenario: string;
  matchKeyword: string;
  recommendedStack: string;
  recommendedPackage: string;
  requiredMaterials: string[];
  riskWarnings: string[];
  replyScript: string;
  sortOrder: number;
  status: string;
  updatedAt?: string;
}

export interface PortalData {
  sessionToken?: string;
  account: StudentAccount;
  stats: {
    leads: number;
    orders: number;
    paidPayments: number;
    files: number;
    tickets: number;
  };
  leads: LeadResult[];
  orders: ServiceOrder[];
  payments: Payment[];
  files: DeliverableFile[];
  tickets: AfterSalesTicket[];
  notices: Array<{
    type: string;
    title: string;
    content: string;
    action: string;
    tone: string;
  }>;
}

export function makeIdempotencyKey(scope: string) {
  if (crypto.randomUUID) {
    return `${scope}-${crypto.randomUUID()}`;
  }
  return `${scope}-${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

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

export async function fetchOrder(number: string, token = getStudentToken()) {
  if (!token) {
    throw new Error('请先登录后查询订单');
  }
  return api.get<ServiceOrder>(`/public/orders/${encodeURIComponent(number)}`, {
    studentToken: token,
  });
}

export async function createPayment(input: {
  orderId: string;
  paymentType: 'deposit' | 'final_payment' | 'consulting' | 'extra';
  channel: 'WECHAT' | 'ALIPAY' | 'BANK';
  amount: number;
}) {
  const token = getStudentToken();
  if (!token) {
    throw new Error('请先登录后创建支付单');
  }
  return api.post<Payment>(
    '/public/payments',
    {
      orderId: input.orderId,
      paymentType: input.paymentType,
      channel: input.channel,
      clientRequestId: makeIdempotencyKey('pay'),
      amount: input.amount,
    },
    { studentToken: token },
  );
}

export async function fetchOrderFiles(orderId: string) {
  const token = getStudentToken();
  if (!token) {
    throw new Error('请先登录后查看交付资料');
  }
  return api.get<DeliverableFile[]>(`/public/orders/${encodeURIComponent(orderId)}/files`, {
    studentToken: token,
  });
}

export async function fetchOrderTickets(orderId: string) {
  const token = getStudentToken();
  if (!token) {
    throw new Error('请先登录后查看售后工单');
  }
  return api.get<AfterSalesTicket[]>(`/public/orders/${encodeURIComponent(orderId)}/tickets`, {
    studentToken: token,
  });
}

export async function createTicket(orderId: string, input: {
  category: string;
  title: string;
  content: string;
  priority: 'LOW' | 'NORMAL' | 'HIGH' | 'URGENT';
}) {
  const token = getStudentToken();
  if (!token) {
    throw new Error('请先登录后提交售后工单');
  }
  return api.post<AfterSalesTicket>(
    `/public/orders/${encodeURIComponent(orderId)}/tickets`,
    input,
    { studentToken: token },
  );
}
