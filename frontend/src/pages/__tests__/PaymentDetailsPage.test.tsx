import React from 'react'
import { render, screen, fireEvent, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import PaymentDetailsPage from '../PaymentDetailsPage'
import { importApi } from '../../services/importApi'
import { matchingApi } from '../../services/matchingApi'
import { handoffApi } from '../../services/handoffApi'

jest.mock('../../services/importApi')
jest.mock('../../services/matchingApi')
jest.mock('../../services/handoffApi')

const mockPayment = {
  id: 'pay-1',
  inputFileId: 'file-1',
  sourceProfile: 'BANKPL',
  sourcePaymentId: 'BP_001',
  payerAccountId: 'ACC_001',
  payerIban: null,
  payerTaxId: null,
  payerName: 'Acme Corp',
  amount: '100.00',
  currency: 'PLN',
  paymentDate: '2024-01-15',
  rawData: null,
  validationStatus: 'VALID',
  validationMessage: null,
  lifecycleStatus: 'MATCHED',
  createdAt: '2024-01-15T10:00:00Z',
  updatedAt: '2024-01-15T10:00:00Z',
}

const mockMatchResult = {
  id: 'match-1',
  paymentId: 'pay-1',
  billingAccountId: 'acc-1',
  billingAccountIdentifier: 'BA-001',
  matchStatus: 'MATCHED',
  matchReason: 'Matched on account identifier: ACC_001',
  matchedAt: '2024-01-15T11:00:00Z',
  createdAt: '2024-01-15T11:00:00Z',
  updatedAt: '2024-01-15T11:00:00Z',
}

const mockEligibility = {
  paymentId: 'pay-1',
  eligible: true,
  failedRules: [],
  reasons: [],
}

const mockHandoffs = [
  {
    handoffRequestId: 'h-1',
    paymentId: 'pay-1',
    requestedAt: '2024-01-16T09:00:00Z',
    eligibilityResult: 'ELIGIBLE',
    executionStatus: 'SUCCESS',
    outputFileId: 'out-1',
  },
]

function renderPage(paymentId = 'pay-1') {
  return render(
    <MemoryRouter initialEntries={[`/payments/${paymentId}`]}>
      <Routes>
        <Route path="/payments/:paymentId" element={<PaymentDetailsPage />} />
      </Routes>
    </MemoryRouter>
  )
}

describe('PaymentDetailsPage', () => {
  beforeEach(() => {
    jest.clearAllMocks()
    ;(importApi.getPayment as jest.Mock).mockResolvedValue(mockPayment)
    ;(matchingApi.getMatchResult as jest.Mock).mockResolvedValue(mockMatchResult)
    ;(handoffApi.checkEligibility as jest.Mock).mockResolvedValue(mockEligibility)
    ;(handoffApi.listHandoffs as jest.Mock).mockResolvedValue(mockHandoffs)
  })

  it('shows payment details', async () => {
    renderPage()
    await waitFor(() => {
      expect(screen.getByText('BP_001')).toBeInTheDocument()
      expect(screen.getByText('100.00')).toBeInTheDocument()
    })
  })

  it('shows validation status badge', async () => {
    renderPage()
    await waitFor(() => {
      expect(screen.getByText('VALID')).toBeInTheDocument()
    })
  })

  it('shows match result with reason', async () => {
    renderPage()
    await waitFor(() => {
      expect(screen.getByText('BA-001')).toBeInTheDocument()
      expect(screen.getByText(/matched on account identifier/i)).toBeInTheDocument()
    })
  })

  it('shows handoff history table', async () => {
    renderPage()
    await waitFor(() => {
      expect(screen.getByText('SUCCESS')).toBeInTheDocument()
    })
  })

  it('shows handoff button when eligible', async () => {
    renderPage()
    await waitFor(() => {
      const btn = screen.getByRole('button', { name: /request handoff/i })
      expect(btn).not.toBeDisabled()
    })
  })

  it('calls requestHandoff on button click', async () => {
    ;(handoffApi.requestHandoff as jest.Mock).mockResolvedValue({
      handoffRequestId: 'h-2',
      paymentId: 'pay-1',
      requestedAt: new Date().toISOString(),
      eligibilityResult: 'ELIGIBLE',
      executionStatus: 'SUCCESS',
      outputFile: { id: 'out-2', fileName: 'test.json', filePath: '/output/test.json' },
    })
    ;(handoffApi.listHandoffs as jest.Mock).mockResolvedValue(mockHandoffs)
    renderPage()
    await waitFor(() => screen.getByRole('button', { name: /request handoff/i }))
    fireEvent.click(screen.getByRole('button', { name: /request handoff/i }))
    await waitFor(() => {
      expect(handoffApi.requestHandoff).toHaveBeenCalledWith('pay-1')
    })
  })
})
