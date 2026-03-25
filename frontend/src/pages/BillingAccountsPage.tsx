import React, { useEffect, useState } from 'react'
import { matchingApi } from '../services/matchingApi'
import type { BillingAccount, BillingAccountCreateRequest } from '../types/matching'
import StatusBadge from '../components/StatusBadge'
import DataTable from '../components/DataTable'

const emptyForm: BillingAccountCreateRequest = {
  accountIdentifier: '',
  customerName: '',
  iban: '',
  taxIdentifier: '',
  status: 'ACTIVE',
}

export default function BillingAccountsPage() {
  const [accounts, setAccounts] = useState<BillingAccount[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [showForm, setShowForm] = useState(false)
  const [form, setForm] = useState<BillingAccountCreateRequest>(emptyForm)
  const [formError, setFormError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const [runResult, setRunResult] = useState<string | null>(null)
  const [running, setRunning] = useState(false)

  const load = () => {
    setLoading(true)
    matchingApi.listAccounts()
      .then(setAccounts)
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false))
  }

  useEffect(() => { load() }, [])

  const handleCreate = (e: React.FormEvent) => {
    e.preventDefault()
    setFormError(null)
    setSubmitting(true)
    matchingApi.createAccount(form)
      .then(() => {
        setShowForm(false)
        setForm(emptyForm)
        load()
      })
      .catch((e) => setFormError(e.response?.data?.message ?? e.message))
      .finally(() => setSubmitting(false))
  }

  const handleDelete = (id: string) => {
    matchingApi.deleteAccount(id)
      .then(load)
      .catch((e) => setError(e.response?.data?.message ?? e.message))
  }

  const handleRunMatching = () => {
    setRunning(true)
    setRunResult(null)
    matchingApi.runMatching()
      .then((r) => setRunResult(
        `Matched: ${r.matched}, Unmatched: ${r.unmatched}, Ambiguous: ${r.ambiguous} (of ${r.totalPaymentsEvaluated} evaluated)`
      ))
      .catch((e) => setError(e.message))
      .finally(() => setRunning(false))
  }

  if (loading) return <div className="page loading">Loading…</div>
  if (error && accounts.length === 0) return <div className="page error-msg">Error: {error}</div>

  return (
    <div className="page">
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1rem' }}>
        <h1>Billing Accounts</h1>
        <div style={{ display: 'flex', gap: '0.5rem' }}>
          <button className="btn-primary" onClick={handleRunMatching} disabled={running}>
            {running ? 'Running…' : 'Run Matching'}
          </button>
          <button className="btn-secondary" onClick={() => setShowForm(!showForm)}>
            {showForm ? 'Cancel' : '+ Add Account'}
          </button>
        </div>
      </div>

      {runResult && (
        <div className="card" style={{ marginBottom: '1rem', color: '#27ae60' }}>
          Matching complete: {runResult}
        </div>
      )}
      {error && <div style={{ color: '#e74c3c', marginBottom: '0.5rem' }}>{error}</div>}

      {showForm && (
        <div className="card" style={{ marginBottom: '1.5rem' }}>
          <h2>New Billing Account</h2>
          <form onSubmit={handleCreate}>
            {['accountIdentifier', 'customerName', 'iban', 'taxIdentifier'].map((field) => (
              <div key={field} style={{ marginBottom: '0.5rem' }}>
                <label style={{ display: 'block', marginBottom: '0.25rem' }}>{field}</label>
                <input
                  value={(form as Record<string, string>)[field]}
                  onChange={(e) => setForm({ ...form, [field]: e.target.value })}
                  style={{ width: '100%', padding: '0.5rem' }}
                />
              </div>
            ))}
            {formError && <p style={{ color: '#e74c3c' }}>{formError}</p>}
            <button className="btn-primary" type="submit" disabled={submitting}>
              {submitting ? 'Saving…' : 'Save'}
            </button>
          </form>
        </div>
      )}

      <DataTable
        rows={accounts}
        keyField="id"
        emptyMessage="No billing accounts registered yet."
        columns={[
          { key: 'accountIdentifier', header: 'Identifier' },
          { key: 'customerName', header: 'Customer' },
          { key: 'iban', header: 'IBAN' },
          { key: 'taxIdentifier', header: 'Tax ID' },
          {
            key: 'status',
            header: 'Status',
            render: (a) => <StatusBadge status={a.status} />,
          },
          {
            key: 'id',
            header: 'Actions',
            render: (a) => (
              <button
                className="btn-danger"
                style={{ padding: '0.2rem 0.6rem', fontSize: '0.85rem' }}
                onClick={() => handleDelete(a.id)}
              >
                Delete
              </button>
            ),
          },
        ]}
      />
    </div>
  )
}
