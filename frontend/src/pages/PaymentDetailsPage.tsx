import React, { useEffect, useState } from 'react'
import { useParams, Link } from 'react-router-dom'
import { importApi } from '../services/importApi'
import { matchingApi } from '../services/matchingApi'
import { handoffApi } from '../services/handoffApi'
import type { PaymentRecord } from '../types/import'
import type { PaymentMatchResult } from '../types/matching'
import type { HandoffRequest } from '../types/handoff'
import StatusBadge from '../components/StatusBadge'
import DataTable from '../components/DataTable'

export default function PaymentDetailsPage() {
  const { paymentId } = useParams<{ paymentId: string }>()
  const [payment, setPayment] = useState<PaymentRecord | null>(null)
  const [matchResult, setMatchResult] = useState<PaymentMatchResult | null>(null)
  const [handoffs, setHandoffs] = useState<HandoffRequest[]>([])
  const [eligible, setEligible] = useState(false)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [handing, setHanding] = useState(false)
  const [handoffMsg, setHandoffMsg] = useState<string | null>(null)

  const loadAll = () => {
    if (!paymentId) return
    setLoading(true)
    Promise.all([
      importApi.getPayment(paymentId),
      matchingApi.getMatchResult(paymentId).catch(() => null),
      handoffApi.checkEligibility(paymentId).catch(() => ({ eligible: false })),
      handoffApi.listHandoffs(paymentId).catch(() => []),
    ])
      .then(([pay, match, elig, hofs]) => {
        setPayment(pay)
        setMatchResult(match)
        setEligible(elig?.eligible ?? false)
        setHandoffs(hofs ?? [])
      })
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false))
  }

  useEffect(loadAll, [paymentId])

  const handleHandoff = () => {
    if (!paymentId) return
    setHanding(true)
    setHandoffMsg(null)
    handoffApi.requestHandoff(paymentId)
      .then((res) => {
        const status = (res as Record<string, unknown>).executionStatus as string
        setHandoffMsg(`Handoff ${status}`)
        loadAll()
      })
      .catch((e) => {
        const msg: string = e.response?.data?.reasons?.[0] ?? e.message
        setHandoffMsg(`Handoff failed: ${msg}`)
      })
      .finally(() => setHanding(false))
  }

  if (loading) return <div className="page loading">Loading…</div>
  if (error && !payment) return <div className="page error-msg">Error: {error}</div>
  if (!payment) return <div className="page">Payment not found.</div>

  return (
    <div className="page">
      <div style={{ marginBottom: '1rem' }}>
        <Link to={`/files/${payment.inputFileId}`}>← Back to File</Link>
      </div>
      <h1>Payment {payment.sourcePaymentId}</h1>

      {/* Core fields */}
      <div className="card" style={{ marginBottom: '1.5rem' }}>
        <p><strong>Profile:</strong> {payment.sourceProfile}</p>
        <p><strong>Amount:</strong> {payment.amount} {payment.currency}</p>
        {payment.paymentDate && <p><strong>Date:</strong> {payment.paymentDate}</p>}
        {payment.payerAccountId && <p><strong>Payer Account ID:</strong> {payment.payerAccountId}</p>}
        {payment.payerIban && <p><strong>Payer IBAN:</strong> {payment.payerIban}</p>}
        {payment.payerTaxId && <p><strong>Payer Tax ID:</strong> {payment.payerTaxId}</p>}
        {payment.payerName && <p><strong>Payer Name:</strong> {payment.payerName}</p>}
        <p>
          <strong>Validation:</strong>{' '}
          <StatusBadge status={payment.validationStatus} />
          {payment.validationMessage && <span style={{ marginLeft: '0.5rem', color: '#e74c3c' }}>{payment.validationMessage}</span>}
        </p>
        <p>
          <strong>Lifecycle:</strong>{' '}
          <StatusBadge status={payment.lifecycleStatus} />
        </p>
      </div>

      {/* Match result */}
      <h2>Match Result</h2>
      <div className="card" style={{ marginBottom: '1.5rem' }}>
        {matchResult ? (
          <>
            <p>
              <strong>Status:</strong>{' '}
              <StatusBadge status={matchResult.matchStatus} />
            </p>
            {matchResult.billingAccountIdentifier && (
              <p><strong>Billing Account:</strong> {matchResult.billingAccountIdentifier}</p>
            )}
            {matchResult.matchReason && (
              <p><strong>Reason:</strong> {matchResult.matchReason}</p>
            )}
            {matchResult.matchedAt && (
              <p><strong>Matched At:</strong> {new Date(matchResult.matchedAt).toLocaleString()}</p>
            )}
          </>
        ) : (
          <p style={{ color: '#7f8c8d' }}>No match result yet.</p>
        )}
      </div>

      {/* Handoff section */}
      <h2>Handoff</h2>
      <div className="card" style={{ marginBottom: '1.5rem' }}>
        {handoffMsg && (
          <p style={{ marginBottom: '0.5rem', color: handoffMsg.includes('failed') ? '#e74c3c' : '#27ae60' }}>
            {handoffMsg}
          </p>
        )}
        <button
          className="btn-primary"
          onClick={handleHandoff}
          disabled={handing || !eligible}
        >
          {handing ? 'Processing…' : 'Request Handoff'}
        </button>
        {!eligible && (
          <p style={{ color: '#7f8c8d', fontSize: '0.85rem', marginTop: '0.5rem' }}>
            Payment is not eligible for handoff.
          </p>
        )}
      </div>

      {/* Handoff history */}
      <h2>Handoff History</h2>
      <DataTable
        rows={handoffs}
        keyField="handoffRequestId"
        emptyMessage="No handoff requests yet."
        columns={[
          {
            key: 'requestedAt',
            header: 'Requested At',
            render: (h) => new Date(h.requestedAt).toLocaleString(),
          },
          {
            key: 'eligibilityResult',
            header: 'Eligibility',
            render: (h) => <StatusBadge status={h.eligibilityResult} />,
          },
          {
            key: 'executionStatus',
            header: 'Status',
            render: (h) => <StatusBadge status={h.executionStatus} />,
          },
        ]}
      />
    </div>
  )
}
