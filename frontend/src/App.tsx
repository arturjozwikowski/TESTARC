import React from 'react'
import { BrowserRouter, Routes, Route } from 'react-router-dom'
import NavBar from './components/NavBar'
import ErrorBoundary from './components/ErrorBoundary'
import HomePage from './pages/HomePage'
import FilesListPage from './pages/FilesListPage'
import FileDetailsPage from './pages/FileDetailsPage'
import PaymentDetailsPage from './pages/PaymentDetailsPage'
import BillingAccountsPage from './pages/BillingAccountsPage'
import LogsPage from './pages/LogsPage'

export default function App() {
  return (
    <BrowserRouter>
      <NavBar />
      <ErrorBoundary>
        <Routes>
          <Route path="/" element={<HomePage />} />
          <Route path="/files" element={<FilesListPage />} />
          <Route path="/files/:fileId" element={<FileDetailsPage />} />
          <Route path="/payments/:paymentId" element={<PaymentDetailsPage />} />
          <Route path="/billing-accounts" element={<BillingAccountsPage />} />
          <Route path="/logs" element={<LogsPage />} />
        </Routes>
      </ErrorBoundary>
    </BrowserRouter>
  )
}
