import React, { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { importApi } from '../services/importApi'
import type { InputFileSummary } from '../types/import'
import StatusBadge from '../components/StatusBadge'
import DataTable from '../components/DataTable'

export default function FilesListPage() {
  const [files, setFiles] = useState<InputFileSummary[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    importApi.listFiles()
      .then(setFiles)
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false))
  }, [])

  if (loading) return <div className="page loading">Loading files…</div>
  if (error) return <div className="page error-msg">Error: {error}</div>

  return (
    <div className="page">
      <h1>Payment Files</h1>
      <p style={{ color: '#7f8c8d', marginBottom: '1rem' }}>
        Files discovered in configured input directories.
      </p>
      <DataTable
        rows={files}
        keyField="id"
        emptyMessage="No input files found in configured directories."
        columns={[
          {
            key: 'fileName',
            header: 'File',
            render: (f) => <Link to={`/files/${f.id}`}>{f.fileName}</Link>,
          },
          { key: 'formatType', header: 'Profile' },
          {
            key: 'importStatus',
            header: 'Status',
            render: (f) => <StatusBadge status={f.importStatus} />,
          },
          {
            key: 'recordCount',
            header: 'Records',
            render: (f) =>
              f.recordCount != null
                ? `${f.validCount} valid / ${f.invalidCount} invalid`
                : '—',
          },
          {
            key: 'importedAt',
            header: 'Imported At',
            render: (f) => f.importedAt ? new Date(f.importedAt).toLocaleString() : '—',
          },
        ]}
      />
    </div>
  )
}
