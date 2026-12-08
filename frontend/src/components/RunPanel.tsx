import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'

interface Props {
  repoPath: string
  buttonLabel: string
  loading: boolean
  error: string
  hasResult: boolean
  onRun: () => void
  slowHint?: string
  children?: ReactNode
}

/** Shared frame: shows the repository, a Run button, loading, error and the result. */
export default function RunPanel(p: Props) {
  return (
    <>
      <div className="card">
        <p className="note">
          Repository: <code>{p.repoPath}</code> (change it on the{' '}
          <Link to="/repository">Repository input</Link> screen)
        </p>
        <div className="row">
          <button onClick={p.onRun} disabled={p.loading || !p.repoPath.trim()}>
            {p.loading ? 'Running...' : p.buttonLabel}
          </button>
        </div>
        {p.loading && p.slowHint && <p className="note">{p.slowHint}</p>}
        {p.error && <p className="error-text">{p.error}</p>}
      </div>
      {p.hasResult && !p.loading && p.children}
    </>
  )
}