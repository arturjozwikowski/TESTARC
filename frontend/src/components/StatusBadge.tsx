import React from 'react'

type Variant = 'success' | 'error' | 'warning' | 'info' | 'neutral'

const variantStyles: Record<Variant, React.CSSProperties> = {
  success: { background: '#27ae60', color: '#fff' },
  error: { background: '#c0392b', color: '#fff' },
  warning: { background: '#e67e22', color: '#fff' },
  info: { background: '#2980b9', color: '#fff' },
  neutral: { background: '#7f8c8d', color: '#fff' },
}

function resolveVariant(status: string): Variant {
  const s = status.toUpperCase()
  if (['COMPLETED', 'VALID', 'MATCHED', 'SUCCESS', 'ELIGIBLE', 'ACTIVE'].includes(s)) return 'success'
  if (['FAILED', 'INVALID', 'FAILURE', 'INELIGIBLE'].includes(s)) return 'error'
  if (['AMBIGUOUS', 'COMPLETED_PARTIAL', 'PARTIAL'].includes(s)) return 'warning'
  if (['PENDING', 'IN_PROGRESS', 'SKIPPED'].includes(s)) return 'info'
  return 'neutral'
}

interface Props {
  status: string
  label?: string
}

export default function StatusBadge({ status, label }: Props) {
  const variant = resolveVariant(status)
  return (
    <span
      style={{
        ...variantStyles[variant],
        padding: '2px 8px',
        borderRadius: '4px',
        fontSize: '0.78rem',
        fontWeight: 600,
        letterSpacing: '0.03em',
        display: 'inline-block',
      }}
    >
      {label ?? status}
    </span>
  )
}
