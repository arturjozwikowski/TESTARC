import axios from 'axios'
import type {
  BillingAccount,
  BillingAccountCreateRequest,
  PaymentMatchResult,
  MatchingRunResult,
} from '../types/matching'

const client = axios.create({ baseURL: 'http://localhost:8002/api/v1' })

export const matchingApi = {
  listAccounts: (status?: string) =>
    client.get<BillingAccount[]>('/billing-accounts', { params: status ? { status } : {} }).then((r) => r.data),

  getAccount: (accountId: string) =>
    client.get<BillingAccount>(`/billing-accounts/${accountId}`).then((r) => r.data),

  createAccount: (data: BillingAccountCreateRequest) =>
    client.post<BillingAccount>('/billing-accounts', data).then((r) => r.data),

  updateAccount: (accountId: string, data: BillingAccountCreateRequest) =>
    client.put<BillingAccount>(`/billing-accounts/${accountId}`, data).then((r) => r.data),

  deleteAccount: (accountId: string) =>
    client.delete(`/billing-accounts/${accountId}`).then((r) => r.data),

  runMatching: () =>
    client.post<MatchingRunResult>('/matching/run').then((r) => r.data),

  getMatchResult: (paymentId: string) =>
    client.get<PaymentMatchResult>(`/matching/results/${paymentId}`).then((r) => r.data),
}
