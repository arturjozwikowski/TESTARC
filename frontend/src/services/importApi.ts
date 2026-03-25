import axios from 'axios'
import type {
  InputFileSummary,
  InputFileDetails,
  ImportResult,
  PaymentRecord,
  ApplicationLogEntry,
} from '../types/import'

const client = axios.create({ baseURL: 'http://localhost:8001/api/v1' })

export const importApi = {
  listFiles: () => client.get<InputFileSummary[]>('/files').then((r) => r.data),

  getFileDetails: (fileId: string) =>
    client.get<InputFileDetails>(`/files/${fileId}`).then((r) => r.data),

  triggerImport: (fileId: string) =>
    client.post<ImportResult>(`/files/${fileId}/import`).then((r) => r.data),

  getPayment: (paymentId: string) =>
    client.get<PaymentRecord>(`/payments/${paymentId}`).then((r) => r.data),

  getLogs: (params?: {
    serviceName?: string
    entityType?: string
    entityId?: string
    outcome?: string
    from?: string
    to?: string
  }) => client.get<ApplicationLogEntry[]>('/logs', { params }).then((r) => r.data),
}
