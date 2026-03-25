import React from 'react'
import { render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import LogsPage from '../LogsPage'
import { importApi } from '../../services/importApi'

jest.mock('../../services/importApi')

const mockLogs = [
  {
    id: 'log-1',
    eventType: 'FILE_IMPORTED',
    eventTimestamp: '2024-01-15T10:00:00Z',
    serviceName: 'import-service',
    entityType: 'InputFile',
    entityId: 'file-1',
    outcome: 'SUCCESS',
    message: 'File imported successfully',
    traceId: 'trace-001',
  },
  {
    id: 'log-2',
    eventType: 'IMPORT_FAILED',
    eventTimestamp: '2024-01-15T11:00:00Z',
    serviceName: 'import-service',
    entityType: 'InputFile',
    entityId: 'file-2',
    outcome: 'FAILURE',
    message: 'Invalid CSV format',
    traceId: 'trace-002',
  },
]

describe('LogsPage', () => {
  beforeEach(() => jest.clearAllMocks())

  it('shows loading state initially', () => {
    ;(importApi.getLogs as jest.Mock).mockReturnValue(new Promise(() => {}))
    render(<MemoryRouter><LogsPage /></MemoryRouter>)
    expect(screen.getByText(/loading/i)).toBeInTheDocument()
  })

  it('renders logs from API', async () => {
    ;(importApi.getLogs as jest.Mock).mockResolvedValue(mockLogs)
    render(<MemoryRouter><LogsPage /></MemoryRouter>)
    await waitFor(() => {
      expect(screen.getByText('FILE_IMPORTED')).toBeInTheDocument()
      expect(screen.getByText('IMPORT_FAILED')).toBeInTheDocument()
    })
  })

  it('shows outcome and service name', async () => {
    ;(importApi.getLogs as jest.Mock).mockResolvedValue(mockLogs)
    render(<MemoryRouter><LogsPage /></MemoryRouter>)
    await waitFor(() => {
      expect(screen.getAllByText('import-service').length).toBeGreaterThan(0)
      expect(screen.getByText('File imported successfully')).toBeInTheDocument()
    })
  })

  it('shows empty state when no logs', async () => {
    ;(importApi.getLogs as jest.Mock).mockResolvedValue([])
    render(<MemoryRouter><LogsPage /></MemoryRouter>)
    await waitFor(() => {
      expect(screen.getByText(/no logs found/i)).toBeInTheDocument()
    })
  })

  it('shows error on API failure', async () => {
    ;(importApi.getLogs as jest.Mock).mockRejectedValue(new Error('Server error'))
    render(<MemoryRouter><LogsPage /></MemoryRouter>)
    await waitFor(() => {
      expect(screen.getByText(/server error/i)).toBeInTheDocument()
    })
  })
})
