import React from 'react'

interface Column<T> {
  key: keyof T | string
  header: string
  render?: (row: T) => React.ReactNode
}

interface Props<T> {
  rows: T[]
  columns: Column<T>[]
  keyField: keyof T
  emptyMessage?: string
}

export default function DataTable<T>({ rows, columns, keyField, emptyMessage = 'No data.' }: Props<T>) {
  if (rows.length === 0) {
    return <p style={{ color: '#7f8c8d' }}>{emptyMessage}</p>
  }
  return (
    <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: '0.92rem' }}>
      <thead>
        <tr>
          {columns.map((col) => (
            <th
              key={String(col.key)}
              style={{ textAlign: 'left', padding: '8px', borderBottom: '2px solid #e67e22', whiteSpace: 'nowrap' }}
            >
              {col.header}
            </th>
          ))}
        </tr>
      </thead>
      <tbody>
        {rows.map((row) => (
          <tr key={String(row[keyField])} style={{ borderBottom: '1px solid #ecf0f1' }}>
            {columns.map((col) => (
              <td key={String(col.key)} style={{ padding: '8px' }}>
                {col.render ? col.render(row) : String((row as Record<string, unknown>)[String(col.key)] ?? '')}
              </td>
            ))}
          </tr>
        ))}
      </tbody>
    </table>
  )
}
