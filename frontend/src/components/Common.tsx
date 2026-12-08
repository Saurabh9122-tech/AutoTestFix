import type { ReactNode } from 'react'

export function Badge({ kind, children }: { kind?: 'ok' | 'bad' | 'warn'; children: ReactNode }) {
  return <span className={kind ? `badge ${kind}` : 'badge'}>{children}</span>
}

export function Stat({ label, value }: { label: string; value: ReactNode }) {
  return (
    <div className="stat">
      <div className="stat-value">{value}</div>
      <div className="stat-label">{label}</div>
    </div>
  )
}

export function List({ items }: { items: string[] }) {
  if (items.length === 0) return <p className="note">None.</p>
  return (
    <ul className="plain-list">
      {items.map((x) => (
        <li key={x}>
          <code>{x}</code>
        </li>
      ))}
    </ul>
  )
}