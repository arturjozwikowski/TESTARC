import React from 'react'
import { render, screen, fireEvent, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import FilesListPage from '../FilesListPage'
import { importApi } from '../../services/importApi'

jest.mock('../../services/importApi')

const mockFiles = [
  {
    id: 'file-1',
    fileName: 'payments_2024.csv',
    directoryPath: '/data/bankpl',
    formatType: 'BANKPL',
    importStatus: 'PENDING',
    recordCount: null,
    validCount: null,
    invalidCount: null,
    importedAt: null,
  },
  {
    id: 'file-2',
    fileName: 'paypal_export.csv',
    directoryPath: '/data/paypal',
    formatType: 'PAYPAL',
    importStatus: 'COMPLETED',
    recordCount: 10,
    validCount: 8,
    invalidCount: 2,
    importedAt: '2024-01-15T10:00:00Z',
  },
]

describe('FilesListPage', () => {
  beforeEach(() => {
    jest.clearAllMocks()
  })

  it('shows loading state initially', () => {
    ;(importApi.listFiles as jest.Mock).mockReturnValue(new Promise(() => {}))
    render(
      <MemoryRouter>
        <FilesListPage />
      </MemoryRouter>
    )
    expect(screen.getByText(/loading files/i)).toBeInTheDocument()
  })

  it('renders file list from API', async () => {
    ;(importApi.listFiles as jest.Mock).mockResolvedValue(mockFiles)
    render(
      <MemoryRouter>
        <FilesListPage />
      </MemoryRouter>
    )
    await waitFor(() => {
      expect(screen.getByText('payments_2024.csv')).toBeInTheDocument()
      expect(screen.getByText('paypal_export.csv')).toBeInTheDocument()
    })
  })

  it('shows profile for each file', async () => {
    ;(importApi.listFiles as jest.Mock).mockResolvedValue(mockFiles)
    render(
      <MemoryRouter>
        <FilesListPage />
      </MemoryRouter>
    )
    await waitFor(() => {
      expect(screen.getByText('BANKPL')).toBeInTheDocument()
      expect(screen.getByText('PAYPAL')).toBeInTheDocument()
    })
  })

  it('shows record counts for imported files', async () => {
    ;(importApi.listFiles as jest.Mock).mockResolvedValue(mockFiles)
    render(
      <MemoryRouter>
        <FilesListPage />
      </MemoryRouter>
    )
    await waitFor(() => {
      expect(screen.getByText('8 valid / 2 invalid')).toBeInTheDocument()
    })
  })

  it('shows em-dash for pending file record counts', async () => {
    ;(importApi.listFiles as jest.Mock).mockResolvedValue(mockFiles)
    render(
      <MemoryRouter>
        <FilesListPage />
      </MemoryRouter>
    )
    await waitFor(() => {
      const dashes = screen.getAllByText('—')
      expect(dashes.length).toBeGreaterThan(0)
    })
  })

  it('shows empty message when no files', async () => {
    ;(importApi.listFiles as jest.Mock).mockResolvedValue([])
    render(
      <MemoryRouter>
        <FilesListPage />
      </MemoryRouter>
    )
    await waitFor(() => {
      expect(screen.getByText(/no input files found/i)).toBeInTheDocument()
    })
  })

  it('shows error message on API failure', async () => {
    ;(importApi.listFiles as jest.Mock).mockRejectedValue(new Error('Network error'))
    render(
      <MemoryRouter>
        <FilesListPage />
      </MemoryRouter>
    )
    await waitFor(() => {
      expect(screen.getByText(/network error/i)).toBeInTheDocument()
    })
  })

  it('renders file names as links to file detail pages', async () => {
    ;(importApi.listFiles as jest.Mock).mockResolvedValue(mockFiles)
    render(
      <MemoryRouter>
        <FilesListPage />
      </MemoryRouter>
    )
    await waitFor(() => {
      const link = screen.getByRole('link', { name: 'payments_2024.csv' })
      expect(link).toHaveAttribute('href', '/files/file-1')
    })
  })
})
