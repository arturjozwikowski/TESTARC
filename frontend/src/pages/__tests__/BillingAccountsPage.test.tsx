import React from 'react'
import { render, screen, fireEvent, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import BillingAccountsPage from '../BillingAccountsPage'
import { matchingApi } from '../../services/matchingApi'

jest.mock('../../services/matchingApi')

const mockAccounts = [
  {
    id: 'acc-1',
    accountIdentifier: 'BA-001',
    customerName: 'Acme Corp',
    iban: 'PL10105000997603123456789123',
    taxIdentifier: '1234567890',
    status: 'ACTIVE',
    createdAt: '2024-01-01T00:00:00Z',
    updatedAt: '2024-01-01T00:00:00Z',
  },
]

describe('BillingAccountsPage', () => {
  beforeEach(() => {
    jest.clearAllMocks()
  })

  it('renders list of billing accounts', async () => {
    ;(matchingApi.listAccounts as jest.Mock).mockResolvedValue(mockAccounts)
    render(
      <MemoryRouter>
        <BillingAccountsPage />
      </MemoryRouter>
    )
    await waitFor(() => {
      expect(screen.getByText('BA-001')).toBeInTheDocument()
      expect(screen.getByText('Acme Corp')).toBeInTheDocument()
    })
  })

  it('shows ACTIVE status badge', async () => {
    ;(matchingApi.listAccounts as jest.Mock).mockResolvedValue(mockAccounts)
    render(
      <MemoryRouter>
        <BillingAccountsPage />
      </MemoryRouter>
    )
    await waitFor(() => {
      expect(screen.getByText('ACTIVE')).toBeInTheDocument()
    })
  })

  it('shows empty state when no accounts', async () => {
    ;(matchingApi.listAccounts as jest.Mock).mockResolvedValue([])
    render(
      <MemoryRouter>
        <BillingAccountsPage />
      </MemoryRouter>
    )
    await waitFor(() => {
      expect(screen.getByText(/no billing accounts/i)).toBeInTheDocument()
    })
  })

  it('shows error on API failure', async () => {
    ;(matchingApi.listAccounts as jest.Mock).mockRejectedValue(new Error('Network error'))
    render(
      <MemoryRouter>
        <BillingAccountsPage />
      </MemoryRouter>
    )
    await waitFor(() => {
      expect(screen.getByText(/network error/i)).toBeInTheDocument()
    })
  })

  it('clicking delete button calls deleteAccount', async () => {
    ;(matchingApi.listAccounts as jest.Mock).mockResolvedValue(mockAccounts)
    ;(matchingApi.deleteAccount as jest.Mock).mockResolvedValue(undefined)
    ;(matchingApi.listAccounts as jest.Mock)
      .mockResolvedValueOnce(mockAccounts)
      .mockResolvedValueOnce([])
    render(
      <MemoryRouter>
        <BillingAccountsPage />
      </MemoryRouter>
    )
    await waitFor(() => screen.getByText('BA-001'))
    fireEvent.click(screen.getByRole('button', { name: /delete/i }))
    await waitFor(() => {
      expect(matchingApi.deleteAccount).toHaveBeenCalledWith('acc-1')
    })
  })
})
