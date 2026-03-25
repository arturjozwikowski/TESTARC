import React, { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { importApi } from '../services/importApi'
import { matchingApi } from '../services/matchingApi'

interface Summary {
  totalFiles: number
  pendingFiles: number
  completedFiles: number
  totalAccounts: number
  activeAccounts: number
}

export default function HomePage() {
  const [summary, setSummary] = useState<Summary | null>(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    Promise.all([
      importApi.listFiles().catch(() => []),
      matchingApi.listAccounts().catch(() => []),
    ]).then(([files, accounts]) => {
      setSummary({
        totalFiles: files.length,
        pendingFiles: files.filter((f) => f.importStatus === 'PENDING').length,
        completedFiles: files.filter(
          (f) => f.importStatus === 'COMPLETED' || f.importStatus === 'COMPLETED_PARTIAL'
        ).length,
        totalAccounts: accounts.length,
        activeAccounts: accounts.filter((a) => a.status === 'ACTIVE').length,
      })
    }).finally(() => setLoading(false))
  }, [])

  return (
    <div className="page">
      <h1>Payment Billing Prototype</h1>
      <p style={{ color: '#7f8c8d', marginBottom: '2rem' }}>
        Dashboard — import, match, and hand off payment records.
      </p>

      {!loading && summary && (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(200px, 1fr))', gap: '1rem', marginBottom: '2rem' }}>
          <div className="card">
            <h3 style={{ margin: '0 0 0.5rem', color: 'var(--orange)' }}>Input Files</h3>
            <p style={{ fontSize: '2rem', margin: 0 }}>{summary.totalFiles}</p>
            <p style={{ color: '#7f8c8d', fontSize: '0.85rem' }}>
              {summary.completedFiles} imported, {summary.pendingFiles} pending
            </p>
          </div>
          <div className="card">
            <h3 style={{ margin: '0 0 0.5rem', color: 'var(--orange)' }}>Billing Accounts</h3>
            <p style={{ fontSize: '2rem', margin: 0 }}>{summary.totalAccounts}</p>
            <p style={{ color: '#7f8c8d', fontSize: '0.85rem' }}>
              {summary.activeAccounts} active
            </p>
          </div>
        </div>
      )}

      <div style={{ display: 'flex', flexDirection: 'column', gap: '0.75rem', maxWidth: '400px' }}>
        <Link to="/files" className="btn-primary" style={{ textAlign: 'center', textDecoration: 'none' }}>
          Browse Payment Files
        </Link>
        <Link to="/billing-accounts" className="btn-secondary" style={{ textAlign: 'center', textDecoration: 'none' }}>
          Manage Billing Accounts
        </Link>
        <Link to="/logs" className="btn-secondary" style={{ textAlign: 'center', textDecoration: 'none' }}>
          View Application Logs
        </Link>
      </div>
    </div>
  )
}
