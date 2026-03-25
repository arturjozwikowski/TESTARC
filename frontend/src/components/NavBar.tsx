import React from 'react'
import { Link, useLocation } from 'react-router-dom'
import './NavBar.css'

const links = [
  { to: '/', label: 'Home' },
  { to: '/files', label: 'Files' },
  { to: '/billing-accounts', label: 'Billing Accounts' },
  { to: '/logs', label: 'Logs' },
]

export default function NavBar() {
  const { pathname } = useLocation()
  return (
    <nav className="navbar">
      <span className="navbar-brand">Payment Billing</span>
      <ul className="navbar-links">
        {links.map(({ to, label }) => (
          <li key={to}>
            <Link to={to} className={pathname === to ? 'active' : ''}>
              {label}
            </Link>
          </li>
        ))}
      </ul>
    </nav>
  )
}
