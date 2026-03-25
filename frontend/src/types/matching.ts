export type MatchStatus = 'MATCHED' | 'UNMATCHED' | 'AMBIGUOUS'

export type AccountStatus = 'ACTIVE' | 'INACTIVE'

export interface BillingAccount {
  id: string
  accountIdentifier: string
  customerName: string | null
  iban: string
  taxIdentifier: string
  status: AccountStatus
  createdAt: string
  updatedAt: string
}

export interface BillingAccountCreateRequest {
  accountIdentifier: string
  customerName?: string
  iban: string
  taxIdentifier: string
  status?: AccountStatus
}

export interface PaymentMatchResult {
  id: string
  paymentId: string
  billingAccountId: string | null
  billingAccountIdentifier: string | null
  matchStatus: MatchStatus
  matchReason: string | null
  matchedAt: string | null
  createdAt: string
  updatedAt: string
}

export interface MatchingRunResult {
  executedAt: string
  totalPaymentsEvaluated: number
  matched: number
  unmatched: number
  ambiguous: number
}
