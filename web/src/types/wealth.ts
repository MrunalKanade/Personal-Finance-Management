import type { Timestamp } from 'firebase/firestore';

export interface UserProfile {
  userId: string;
  displayName: string;
  email?: string;
  phoneNumber?: string;
  dateOfBirth?: string;
  address?: string;
  country?: string;
  photoLocalUri?: string;
  baseCurrency: 'INR' | 'USD' | 'EUR';
  numberFormat?: 'INDIAN' | 'INTL';
  dateFormat?: 'DD/MM/YYYY' | 'MM/DD/YYYY' | 'YYYY-MM-DD';
  financialYearStart?: 'APRIL' | 'JANUARY';
  defaultDashboardPeriod?: DashboardPeriod;
  themeMode?: 'SYSTEM' | 'LIGHT' | 'DARK';
  sidebarCompact?: boolean;
  dashShowCharts?: boolean;
  dashShowQuickActions?: boolean;
  dashShowRecentActivity?: boolean;
  notifSip?: boolean;
  notifFd?: boolean;
  notifEmi?: boolean;
  notifBills?: boolean;
  notifTax?: boolean;
  notifInvestments?: boolean;
  notifSecurity?: boolean;
  totpEnabled?: boolean;
  totpRecoveryHashes?: string[];
  totpLastUsedStep?: number;
  totpFailedAttempts?: number;
  totpLockoutUntilMs?: number;
  totpEnrolledAt?: string;
  savingsBalance: number;
  hideBalances: boolean;
  aiConsentAccepted: boolean;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface LoginSessionRecord {
  id: string;
  userId: string;
  deviceId: string;
  deviceName: string;
  platform: string;
  appVersion?: string;
  lastActiveIso: string;
  status: 'ACTIVE' | 'REVOKED';
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface PropertyRecord {
  id: string;
  userId: string;
  name: string;
  propertyType: 'HOUSE' | 'APARTMENT' | 'LAND' | 'COMMERCIAL' | 'OTHER';
  address?: string;
  city: string;
  purchaseDate: string;
  purchasePrice: number;
  currentValue: number;
  ownershipType: 'SOLE' | 'JOINT' | 'FAMILY';
  ownershipPct: number;
  area: number;
  areaUnit: 'SQFT' | 'SQM' | 'ACRE' | 'GUNTHA';
  registrationRef?: string;
  loanRef?: string;
  registrationCharges?: number;
  additionalCosts?: number;
  outstandingLoanAmount?: number;
  monthlyRentalIncome?: number;
  annualMaintenance?: number;
  notes?: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface ValuationHistory {
  id: string;
  userId: string;
  propertyId: string;
  estimatedValue: number;
  valuationDate: string;
  note?: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface FixedDeposit {
  id: string;
  userId: string;
  bankName: string;
  referenceNo: string;
  principal: number;
  interestRate: number;
  startDate: string;
  maturityDate: string;
  durationMonths: number;
  fdType: 'CUMULATIVE' | 'NON_CUMULATIVE';
  compoundingFreq: 'MONTHLY' | 'QUARTERLY' | 'HALF_YEARLY' | 'YEARLY';
  payoutFreq: 'ON_MATURITY' | 'MONTHLY' | 'QUARTERLY' | 'HALF_YEARLY' | 'YEARLY';
  confirmedMaturity?: number | null;
  nominee?: string;
  status: 'ACTIVE' | 'MATURED' | 'CLOSED';
  closureType?: 'NONE' | 'MATURED' | 'PREMATURE';
  closureDate?: string;
  actualMaturityAmount?: number | null;
  notes?: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface InvestmentRecord {
  id: string;
  userId: string;
  name: string;
  category: 'MUTUAL_FUND' | 'STOCK' | 'SIP' | 'PPF' | 'EPF' | 'BOND' | 'GOLD' | 'SILVER' | 'OTHER';
  provider: string;
  investmentDate: string;
  investedAmount: number;
  units: number;
  currentValue: number;
  valuationDate?: string;
  maturityDate?: string;
  status: 'ACTIVE' | 'REDEEMED' | 'MATURED';
  schemeType?: string;
  folioNumber?: string;
  investmentMode?: '' | 'LUMP_SUM' | 'SIP';
  purchaseNav?: number;
  currentNav?: number;
  tickerSymbol?: string;
  exchange?: string;
  purchasePrice?: number;
  currentPrice?: number;
  brokerageCharges?: number;
  accountNumber?: string;
  openingDate?: string;
  interestRate?: number;
  withdrawalEligibilityDate?: string;
  nominee?: string;
  customCategory?: string;
  notes?: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface SipPlan {
  id: string;
  userId: string;
  name: string;
  fundName?: string;
  provider?: string;
  monthlyAmount: number;
  startMonth: string;
  startDate: string;
  installmentDay: number;
  frequency: 'WEEKLY' | 'MONTHLY' | 'QUARTERLY';
  endDate?: string;
  currentValue: number;
  valuationDate?: string;
  status: SipPlanStatus | string;
  schemeCategory?: string;
  folioNumber?: string;
  totalInstallments?: number;
  nominee?: string;
  cancelDate?: string;
  cancelReason?: string;
  notes?: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export type SipPlanStatus = 'ACTIVE' | 'UPCOMING' | 'PAUSED' | 'COMPLETED' | 'CANCELLED';
export type SipInstallmentStatus = 'SCHEDULED' | 'UPCOMING' | 'DUE' | 'PAID' | 'MISSED' | 'SKIPPED' | 'CANCELLED';

export interface SipInstallment {
  id: string;
  userId: string;
  sipId: string;
  sipName?: string;
  monthKey: string;
  dueDate: string;
  amount: number;
  status: SipInstallmentStatus;
  paidDate?: string;
  installmentNumber?: number;
  actualAmountPaid?: number | null;
  txnRef?: string;
  note?: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface SipAmountChange {
  id: string;
  userId: string;
  sipId: string;
  previousAmount: number;
  newAmount: number;
  effectiveMonth: string;
  note?: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface SipStatusChange {
  id: string;
  userId: string;
  sipId: string;
  previousStatus: string;
  newStatus: string;
  effectiveDate: string;
  reason?: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface RecycleBinItem {
  id: string;
  userId: string;
  entityType: string;
  originalCollection: string;
  originalId: string;
  title: string;
  summary?: string;
  payloadJson: string;
  deletedAt: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface OtherAssetRecord {
  id: string;
  userId: string;
  name: string;
  category: string;
  purchaseDate?: string;
  purchaseValue: number;
  currentValue: number;
  notes?: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface CashTransaction {
  id: string;
  userId: string;
  txnType: 'INCOME' | 'EXPENSE' | 'TRANSFER';
  category: string;
  amount: number;
  txnDate: string;
  paymentMethod: string;
  description?: string;
  recurring: boolean;
  recurringFreq?: string;
  status?: 'ACTUAL' | 'EXPECTED';
  linkedType?: string;
  linkedId?: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface LiabilityRecord {
  id: string;
  userId: string;
  name: string;
  category: 'HOME_LOAN' | 'PERSONAL_LOAN' | 'VEHICLE_LOAN' | 'EDUCATION_LOAN' | 'OTHER';
  lender: string;
  originalAmount: number;
  outstandingAmount: number;
  interestRate: number;
  startDate: string;
  endDate?: string;
  emiAmount: number;
  paymentFreq: 'MONTHLY' | 'QUARTERLY' | 'YEARLY';
  nextEmiDate?: string;
  status: 'ACTIVE' | 'CLOSED';
  notes?: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface DocumentRecord {
  id: string;
  userId: string;
  title: string;
  category: string;
  linkedType: string;
  linkedId?: string;
  linkedName?: string;
  fileName: string;
  mimeType: string;
  fileSizeBytes: number;
  localUri?: string;
  uploadDate: string;
  description?: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface ReminderRecord {
  id: string;
  userId: string;
  title: string;
  category: string;
  dueDate: string;
  advanceDays: number;
  recurringFreq: string;
  amount?: number | null;
  completed: boolean;
  sourceKey?: string;
  notes?: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface NetWorthSnapshot {
  id: string;
  userId: string;
  monthKey: string;
  totalAssets: number;
  totalLiabilities: number;
  netWorth: number;
  propertyTotal: number;
  fdTotal: number;
  investmentTotal: number;
  savingsTotal: number;
  otherAssetsTotal?: number;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface AuditLog {
  id: string;
  userId: string;
  action: string;
  entityType: string;
  entitySummary: string;
  createdAt?: Timestamp | null;
}

export interface FamilyMember {
  id: string;
  userId: string;
  name: string;
  relationship: string;
  email: string;
  canViewAssets: boolean;
  canViewLiabilities: boolean;
  canViewDocuments: boolean;
  status: 'PENDING' | 'ACTIVE' | 'REVOKED';
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export type DashboardPeriod =
  | 'THIS_MONTH'
  | 'LAST_MONTH'
  | 'LAST_3_MONTHS'
  | 'THIS_FY'
  | 'LAST_FY'
  | 'CUSTOM';

export type NavTab = 'dashboard' | 'portfolio' | 'cashflow' | 'vault' | 'settings';
export type PortfolioSubTab =
  | 'income'
  | 'expenses'
  | 'properties'
  | 'fds'
  | 'investments'
  | 'sips'
  | 'savings'
  | 'loans'
  | 'other';

export interface WealthData {
  profile: UserProfile | null;
  properties: PropertyRecord[];
  valuationHistory: ValuationHistory[];
  fixedDeposits: FixedDeposit[];
  investments: InvestmentRecord[];
  sipPlans: SipPlan[];
  sipInstallments: SipInstallment[];
  sipAmountChanges: SipAmountChange[];
  sipStatusHistory: SipStatusChange[];
  recycleBin: RecycleBinItem[];
  otherAssets: OtherAssetRecord[];
  transactions: CashTransaction[];
  liabilities: LiabilityRecord[];
  documents: DocumentRecord[];
  reminders: ReminderRecord[];
  snapshots: NetWorthSnapshot[];
  auditLogs: AuditLog[];
  familyMembers: FamilyMember[];
  loginSessions: LoginSessionRecord[];
}

export const EMPTY_WEALTH_DATA: WealthData = {
  profile: null,
  properties: [],
  valuationHistory: [],
  fixedDeposits: [],
  investments: [],
  sipPlans: [],
  sipInstallments: [],
  sipAmountChanges: [],
  sipStatusHistory: [],
  recycleBin: [],
  otherAssets: [],
  transactions: [],
  liabilities: [],
  documents: [],
  reminders: [],
  snapshots: [],
  auditLogs: [],
  familyMembers: [],
  loginSessions: [],
};

export const WealthConstants = {
  propertyTypes: ['HOUSE', 'APARTMENT', 'LAND', 'COMMERCIAL', 'OTHER'] as const,
  ownershipTypes: ['SOLE', 'JOINT', 'FAMILY'] as const,
  areaUnits: ['SQFT', 'SQM', 'ACRE', 'GUNTHA'] as const,
  fdTypes: ['CUMULATIVE', 'NON_CUMULATIVE'] as const,
  compoundingFreqs: ['MONTHLY', 'QUARTERLY', 'HALF_YEARLY', 'YEARLY'] as const,
  payoutFreqs: ['ON_MATURITY', 'MONTHLY', 'QUARTERLY', 'HALF_YEARLY', 'YEARLY'] as const,
  fdStatuses: ['ACTIVE', 'MATURED', 'CLOSED'] as const,
  investmentCategories: ['MUTUAL_FUND', 'STOCK', 'PPF', 'EPF', 'BOND', 'GOLD', 'SILVER', 'OTHER'] as const,
  investmentStatuses: ['ACTIVE', 'REDEEMED', 'MATURED'] as const,
  sipFrequencies: ['WEEKLY', 'MONTHLY', 'QUARTERLY'] as const,
  sipPlanStatuses: ['ACTIVE', 'UPCOMING', 'PAUSED', 'COMPLETED', 'CANCELLED'] as const,
  sipInstallmentEditStatuses: ['SCHEDULED', 'DUE', 'PAID', 'MISSED', 'SKIPPED'] as const,
  otherAssetCategories: ['VEHICLE', 'JEWELRY', 'ART_COLLECTIBLE', 'RECEIVABLE', 'BUSINESS_EQUITY', 'CASH_RESERVE', 'OTHER'] as const,
  incomeCategories: [
    'Salary',
    'Business Income',
    'Rental Income',
    'Interest',
    'Dividends',
    'Freelance Income',
    'FD Interest',
    'Investment Income',
    'Other Income',
  ],
  expenseCategories: [
    'Household',
    'Groceries',
    'Education',
    'Healthcare',
    'Transportation',
    'Shopping',
    'Bills',
    'Insurance',
    'Taxes',
    'EMI',
    'Travel',
    'Electricity & Water',
    'Property Maintenance',
    'Other Expenses',
  ],
  transferCategories: ['Bank Transfer', 'Savings Deposit', 'FD Funding', 'Wallet Top-up'],
  paymentMethods: ['Bank Transfer', 'UPI', 'Debit Card', 'Credit Card', 'Cheque', 'Cash'],
  loanCategories: ['HOME_LOAN', 'PERSONAL_LOAN', 'VEHICLE_LOAN', 'EDUCATION_LOAN', 'OTHER'] as const,
  paymentFreqs: ['MONTHLY', 'QUARTERLY', 'YEARLY'] as const,
  docCategories: ['SALE_DEED', 'REGISTRATION', 'FD_RECEIPT', 'BANK_STATEMENT', 'INVESTMENT_STATEMENT', 'TAX_RECEIPT', 'INSURANCE', 'LOAN_DOC', 'OTHER'],
  docLinkedTypes: ['NONE', 'PROPERTY', 'FD', 'INVESTMENT', 'SIP', 'LIABILITY', 'OTHER_ASSET'],
  reminderCategories: ['FD_MATURITY', 'PROPERTY_TAX', 'INSURANCE', 'EMI', 'CREDIT_CARD', 'UTILITY', 'ELECTRICITY', 'WATER', 'PPF', 'SIP', 'INCOME_TAX', 'ADVANCE_TAX', 'CUSTOM'],
  recurringFreqs: ['NONE', 'MONTHLY', 'QUARTERLY', 'HALF_YEARLY', 'YEARLY'],
  currencies: ['INR', 'USD', 'EUR'] as const,
  numberFormats: ['INDIAN', 'INTL'] as const,
  dateFormats: ['DD/MM/YYYY', 'MM/DD/YYYY', 'YYYY-MM-DD'] as const,
  financialYears: ['APRIL', 'JANUARY'] as const,
  themeModes: ['SYSTEM', 'LIGHT', 'DARK'] as const,
  dashboardPeriods: ['THIS_MONTH', 'LAST_MONTH', 'LAST_3_MONTHS', 'THIS_FY', 'LAST_FY', 'CUSTOM'] as const,
};

export const RECOVERABLE_COLLECTIONS = new Set([
  'properties',
  'valuationHistory',
  'fixedDeposits',
  'investments',
  'sipPlans',
  'sipInstallments',
  'otherAssets',
  'transactions',
  'liabilities',
  'documents',
  'reminders',
  'familyMembers',
]);
