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
