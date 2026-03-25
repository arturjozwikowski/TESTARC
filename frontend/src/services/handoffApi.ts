import axios from 'axios'
import type {
  HandoffResult,
  HandoffRequest,
  EligibilityCheck,
  OutputFileMeta,
} from '../types/handoff'

const client = axios.create({ baseURL: 'http://localhost:8003/api/v1' })

export const handoffApi = {
  requestHandoff: (paymentId: string) =>
    client.post<HandoffResult>('/handoffs', { paymentId }).then((r) => r.data),

  getHandoff: (handoffRequestId: string) =>
    client.get<HandoffRequest>(`/handoffs/${handoffRequestId}`).then((r) => r.data),

  listHandoffs: (params?: { paymentId?: string; executionStatus?: string }) =>
    client.get<HandoffRequest[]>('/handoffs', { params }).then((r) => r.data),

  checkEligibility: (paymentId: string) =>
    client.get<EligibilityCheck>(`/handoffs/eligibility/${paymentId}`).then((r) => r.data),

  listOutputFiles: (paymentId?: string) =>
    client
      .get<OutputFileMeta[]>('/output-files', { params: paymentId ? { paymentId } : {} })
      .then((r) => r.data),

  getOutputFile: (outputFileId: string) =>
    client.get<OutputFileMeta>(`/output-files/${outputFileId}`).then((r) => r.data),
}
