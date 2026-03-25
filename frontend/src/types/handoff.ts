export type ExecutionStatus = 'PENDING' | 'SUCCESS' | 'FAILED' | 'SKIPPED'
export type EligibilityResult = 'ELIGIBLE' | 'INELIGIBLE'

export interface OutputFileMeta {
  id: string
  paymentId: string
  fileName: string
  filePath: string
  generationResult: string
  generationMessage: string | null
  createdAt: string
}

export interface HandoffRequest {
  handoffRequestId: string
  paymentId: string
  requestedAt: string
  eligibilityResult: EligibilityResult
  eligibilityReason: string | null
  executionStatus: ExecutionStatus
  outputFile: OutputFileMeta | null
  createdAt: string
  updatedAt: string
}

export interface HandoffResult {
  handoffRequestId: string
  paymentId: string
  requestedAt: string
  eligibilityResult: EligibilityResult
  executionStatus: ExecutionStatus
  outputFile: OutputFileMeta | null
}

export interface EligibilityCheck {
  paymentId: string
  eligible: boolean
  failedRules: string[]
  reasons: string[]
}
