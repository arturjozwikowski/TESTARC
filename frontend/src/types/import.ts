export type ImportStatus =
  | 'PENDING'
  | 'IN_PROGRESS'
  | 'COMPLETED'
  | 'COMPLETED_PARTIAL'
  | 'COMPLETED_EMPTY'
  | 'FAILED'

export type FormatType = 'BANKPL' | 'PAYPAL' | 'CUSTCAN' | 'PROFILE_UNKNOWN'

export type ValidationStatus = 'PENDING' | 'VALID' | 'INVALID'

export type LifecycleStatus =
  | 'IMPORTED'
  | 'MATCHED'
  | 'UNMATCHED'
  | 'AMBIGUOUS'
  | 'HANDED_OFF'

export interface InputFileSummary {
  id: string
  fileName: string
  directoryPath: string
  formatType: FormatType
  importStatus: ImportStatus
  recordCount: number | null
  validCount: number | null
  invalidCount: number | null
  importedAt: string | null
  createdAt: string
}

export interface PaymentRecord {
  id: string
  inputFileId: string
  sourceProfile: FormatType
  sourcePaymentId: string | null
  payerAccountId: string | null
  payerIban: string | null
  payerTaxId: string | null
  payerName: string | null
  amount: string | null
  currency: string | null
  paymentDate: string | null
  rawData: Record<string, unknown> | null
  validationStatus: ValidationStatus
  validationMessage: string | null
  lifecycleStatus: LifecycleStatus
  createdAt: string
  updatedAt: string
}

export interface InputFileDetails extends InputFileSummary {
  errorMessage: string | null
  traceId: string | null
  payments: PaymentRecord[]
}

export interface ImportResult {
  fileId: string
  importStatus: ImportStatus
  recordCount: number
  validCount: number
  invalidCount: number
  importedAt: string
  payments?: PaymentRecord[]
}

export interface ApplicationLogEntry {
  id: string
  eventType: string
  eventTimestamp: string
  serviceName: string
  entityType: string | null
  entityId: string | null
  outcome: string
  message: string | null
  traceId: string | null
}
