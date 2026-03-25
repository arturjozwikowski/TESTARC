import React, { useEffect, useState } from 'react'
import { importApi } from '../services/importApi'
import type { ApplicationLogEntry } from '../types/import'
import StatusBadge from '../components/StatusBadge'
import DataTable from '../components/DataTable'

export default function LogsPage() {
  const [logs, setLogs] = useState<ApplicationLogEntry[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [serviceName, setServiceName] = useState('')
  const [outcome, setOutcome] = useState('')

  const load = () => {
    setLoading(true)
    importApi.getLogs({
      serviceName: serviceName || undefined,
      outcome: outcome || undefined,
    })
      .then(setLogs)
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false))
  }

  useEffect(load, [])

  if (loading) return <div className="page loading">Loading…</div>
  if (error) return <div className="page error-msg">Error: {error}</div>

  return (
    <div className="page">
      <h1>Application Logs</h1>

      {/* Filters */}
      <div className="card" style={{ display: 'flex', gap: '1rem', marginBottom: '1.5rem', alignItems: 'flex-end' }}>
        <div>
          <label style={{ display: 'block', marginBottom: '0.25rem' }}>Service</label>
          <select value={serviceName} onChange={(e) => setServiceName(e.target.value)}
                  style={{ padding: '0.4rem' }}>
            <option value="">All</option>
            <option value="import-service">import-service</option>
            <option value="matching-service">matching-service</option>
            <option value="handoff-service">handoff-service</option>
          </select>
        </div>
        <div>
          <label style={{ display: 'block', marginBottom: '0.25rem' }}>Outcome</label>
          <select value={outcome} onChange={(e) => setOutcome(e.target.value)}
                  style={{ padding: '0.4rem' }}>
            <option value="">All</option>
            <option value="SUCCESS">SUCCESS</option>
            <option value="FAILURE">FAILURE</option>
            <option value="PARTIAL">PARTIAL</option>
            <option value="SKIPPED">SKIPPED</option>
          </select>
        </div>
        <button className="btn-secondary" onClick={load} style={{ padding: '0.4rem 1rem' }}>
          Apply
        </button>
      </div>

      <DataTable
        rows={logs}
        keyField="id"
        emptyMessage="No logs found."
        columns={[
          {
            key: 'eventTimestamp',
            header: 'Timestamp',
            render: (l) => new Date(l.eventTimestamp).toLocaleString(),
          },
          { key: 'serviceName', header: 'Service' },
          { key: 'eventType', header: 'Event' },
          { key: 'entityType', header: 'Entity Type' },
          {
            key: 'outcome',
            header: 'Outcome',
            render: (l) => <StatusBadge status={l.outcome} />,
          },
          {
            key: 'message',
            header: 'Message',
            render: (l) => <span style={{ fontSize: '0.85rem' }}>{l.message ?? '—'}</span>,
          },
          {
            key: 'traceId',
            header: 'Trace ID',
            render: (l) => l.traceId ? (
              <code style={{ fontSize: '0.75rem' }}>{l.traceId}</code>
            ) : '—',
          },
        ]}
      />
    </div>
  )
}
