import React, { useEffect, useState } from 'react'
import { useParams, Link } from 'react-router-dom'
import { importApi } from '../services/importApi'
import type { InputFileDetails } from '../types/import'
import StatusBadge from '../components/StatusBadge'
import DataTable from '../components/DataTable'

export default function FileDetailsPage() {
  const { fileId } = useParams<{ fileId: string }>()
  const [details, setDetails] = useState<InputFileDetails | null>(null)
  const [importing, setImporting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    if (!fileId) return
    importApi.getFileDetails(fileId)
      .then(setDetails)
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false))
  }, [fileId])

  const handleImport = () => {
    if (!fileId) return
    setImporting(true)
    setError(null)
    importApi.triggerImport(fileId)
      .then((result) => {
        setDetails((prev) =>
          prev ? { ...prev, importStatus: result.importStatus, payments: result.payments ?? prev.payments } : prev
        )
      })
      .catch((e) => setError(e.message))
      .finally(() => setImporting(false))
  }

  if (loading) return <div className="page loading">Loading…</div>
  if (error && !details) return <div className="page error-msg">Error: {error}</div>
  if (!details) return <div className="page">File not found.</div>

  return (
    <div className="page">
      <div style={{ marginBottom: '1rem' }}>
        <Link to="/files">← Back to Files</Link>
      </div>
      <h1>{details.fileName}</h1>
      <div className="card" style={{ marginBottom: '1.5rem' }}>
        <p><strong>Path:</strong> {details.directoryPath}</p>
        <p><strong>Profile:</strong> {details.formatType}</p>
        <p>
          <strong>Status:</strong>{' '}
          <StatusBadge status={details.importStatus} />
        </p>
        {details.importedAt && (
          <p><strong>Imported At:</strong> {new Date(details.importedAt).toLocaleString()}</p>
        )}
        {details.traceId && (
          <p><strong>Trace ID:</strong> <code>{details.traceId}</code></p>
        )}
        {error && <p style={{ color: '#e74c3c' }}>{error}</p>}
        <button
          className="btn-primary"
          onClick={handleImport}
          disabled={importing || details.importStatus === 'COMPLETED' || details.importStatus === 'COMPLETED_PARTIAL'}
          style={{ marginTop: '0.5rem' }}
        >
          {importing ? 'Importing…' : 'Trigger Import'}
        </button>
      </div>

      <h2>Records ({details.payments?.length ?? 0})</h2>
      <DataTable
        rows={details.payments ?? []}
        keyField="id"
        emptyMessage="No records imported yet."
        columns={[
          {
            key: 'sourcePaymentId',
            header: 'Source ID',
            render: (p) => <Link to={`/payments/${p.id}`}>{p.sourcePaymentId}</Link>,
          },
          { key: 'amount', header: 'Amount' },
          { key: 'currency', header: 'Currency' },
          {
            key: 'validationStatus',
            header: 'Validation',
            render: (p) => <StatusBadge status={p.validationStatus} />,
          },
          {
            key: 'lifecycleStatus',
            header: 'Lifecycle',
            render: (p) => <StatusBadge status={p.lifecycleStatus} />,
          },
        ]}
      />
    </div>
  )
}
