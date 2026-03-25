import React from 'react'
import { render, screen, fireEvent, waitFor } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import FileDetailsPage from '../FileDetailsPage'
import { importApi } from '../../services/importApi'

jest.mock('../../services/importApi')

const mockDetails = {
  id: 'file-1',
  fileName: 'payments_2024.csv',
  directoryPath: '/data/bankpl',
  formatType: 'BANKPL',
  importStatus: 'PENDING',
  importedAt: null,
  traceId: null,
  payments: [],
}

const mockDetailsWithPayments = {
  ...mockDetails,
  importStatus: 'COMPLETED',
  importedAt: '2024-01-15T10:00:00Z',
  traceId: 'trace-abc-123',
  payments: [
    {
      id: 'pay-1',
      sourcePaymentId: 'BP_001',
      amount: '100.00',
      currency: 'PLN',
      payerAccountId: 'ACC_001',
      payerIban: null,
      payerTaxId: null,
      validationStatus: 'VALID',
      lifecycleStatus: 'PENDING_MATCH',
      sourceProfile: 'BANKPL',
    },
    {
      id: 'pay-2',
      sourcePaymentId: 'BP_002',
      amount: '50.00',
      currency: 'PLN',
      payerAccountId: null,
      payerIban: null,
      payerTaxId: null,
      validationStatus: 'INVALID',
      lifecycleStatus: 'SKIPPED',
      sourceProfile: 'BANKPL',
    },
  ],
}

function renderWithRoute(fileId = 'file-1') {
  return render(
    <MemoryRouter initialEntries={[`/files/${fileId}`]}>
      <Routes>
        <Route path="/files/:fileId" element={<FileDetailsPage />} />
      </Routes>
    </MemoryRouter>
  )
}

describe('FileDetailsPage', () => {
  beforeEach(() => {
    jest.clearAllMocks()
  })

  it('shows loading state initially', () => {
    ;(importApi.getFileDetails as jest.Mock).mockReturnValue(new Promise(() => {}))
    renderWithRoute()
    expect(screen.getByText(/loading/i)).toBeInTheDocument()
  })

  it('renders file metadata', async () => {
    ;(importApi.getFileDetails as jest.Mock).mockResolvedValue(mockDetails)
    renderWithRoute()
    await waitFor(() => {
      expect(screen.getByText('payments_2024.csv')).toBeInTheDocument()
      expect(screen.getByText('/data/bankpl')).toBeInTheDocument()
      expect(screen.getByText('BANKPL')).toBeInTheDocument()
    })
  })

  it('renders payment rows with validation status', async () => {
    ;(importApi.getFileDetails as jest.Mock).mockResolvedValue(mockDetailsWithPayments)
    renderWithRoute()
    await waitFor(() => {
      expect(screen.getByText('BP_001')).toBeInTheDocument()
      expect(screen.getByText('BP_002')).toBeInTheDocument()
    })
  })

  it('shows VALID and INVALID status badges', async () => {
    ;(importApi.getFileDetails as jest.Mock).mockResolvedValue(mockDetailsWithPayments)
    renderWithRoute()
    await waitFor(() => {
      expect(screen.getByText('VALID')).toBeInTheDocument()
      expect(screen.getByText('INVALID')).toBeInTheDocument()
    })
  })

  it('shows trace ID when present', async () => {
    ;(importApi.getFileDetails as jest.Mock).mockResolvedValue(mockDetailsWithPayments)
    renderWithRoute()
    await waitFor(() => {
      expect(screen.getByText('trace-abc-123')).toBeInTheDocument()
    })
  })

  it('shows trigger import button for PENDING file', async () => {
    ;(importApi.getFileDetails as jest.Mock).mockResolvedValue(mockDetails)
    renderWithRoute()
    await waitFor(() => {
      const btn = screen.getByRole('button', { name: /trigger import/i })
      expect(btn).not.toBeDisabled()
    })
  })

  it('disables trigger import button for COMPLETED file', async () => {
    ;(importApi.getFileDetails as jest.Mock).mockResolvedValue(mockDetailsWithPayments)
    renderWithRoute()
    await waitFor(() => {
      const btn = screen.getByRole('button', { name: /trigger import/i })
      expect(btn).toBeDisabled()
    })
  })

  it('calls triggerImport when button clicked', async () => {
    ;(importApi.getFileDetails as jest.Mock).mockResolvedValue(mockDetails)
    ;(importApi.triggerImport as jest.Mock).mockResolvedValue({
      importStatus: 'COMPLETED',
      payments: [],
    })
    renderWithRoute()
    await waitFor(() => screen.getByRole('button', { name: /trigger import/i }))
    fireEvent.click(screen.getByRole('button', { name: /trigger import/i }))
    await waitFor(() => {
      expect(importApi.triggerImport).toHaveBeenCalledWith('file-1')
    })
  })

  it('shows error on API failure', async () => {
    ;(importApi.getFileDetails as jest.Mock).mockRejectedValue(new Error('Not found'))
    renderWithRoute()
    await waitFor(() => {
      expect(screen.getByText(/not found/i)).toBeInTheDocument()
    })
  })

  it('shows back link to files list', async () => {
    ;(importApi.getFileDetails as jest.Mock).mockResolvedValue(mockDetails)
    renderWithRoute()
    await waitFor(() => {
      const backLink = screen.getByRole('link', { name: /back to files/i })
      expect(backLink).toHaveAttribute('href', '/files')
    })
  })

  it('renders payment source IDs as links to payment detail pages', async () => {
    ;(importApi.getFileDetails as jest.Mock).mockResolvedValue(mockDetailsWithPayments)
    renderWithRoute()
    await waitFor(() => {
      const link = screen.getByRole('link', { name: 'BP_001' })
      expect(link).toHaveAttribute('href', '/payments/pay-1')
    })
  })
})
