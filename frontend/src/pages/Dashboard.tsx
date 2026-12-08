import { useEffect, useState } from 'react'
import { getAiHealth, getBackendHealth } from '../api/client'
import type { HealthResponse } from '../api/types'

type Status = 'checking' | 'up' | 'down'

function useService(check: () => Promise<HealthResponse>) {
  const [status, setStatus] = useState<Status>('checking')
  const [info, setInfo] = useState<HealthResponse | null>(null)
  const [tick, setTick] = useState(0)

  useEffect(() => {
    let cancelled = false
    check()
      .then((data) => {
        if (!cancelled) {
          setInfo(data)
          setStatus(data.status === 'UP' ? 'up' : 'down')
        }
      })
      .catch(() => {
        if (!cancelled) {
          setInfo(null)
          setStatus('down')
        }
      })
    return () => {
      cancelled = true
    }
  }, [check, tick])

  const refresh = () => {
    setStatus('checking')
    setTick((t) => t + 1)
  }
  return { status, info, refresh }
}

function StatusBadge({ status }: { status: Status }) {
  if (status === 'up') return <span className="badge ok">UP</span>
  if (status === 'down') return <span className="badge bad">NOT REACHABLE</span>
  return <span className="badge">CHECKING...</span>
}

export default function Dashboard() {
  const backend = useService(getBackendHealth)
  const ai = useService(getAiHealth)

  const refreshAll = () => {
    backend.refresh()
    ai.refresh()
  }

  return (
    <>
      <h1>Dashboard</h1>
      <p className="subtitle">
        An AI-assisted system that runs tests, finds the likely fault, proposes a fix and
        verifies it by re-running the tests.
      </p>

      <div className="grid">
        <div className="card">
          <h2>Spring Boot backend</h2>
          <StatusBadge status={backend.status} />
          <p className="note">Port 8080. {backend.info?.service ?? ''}</p>
        </div>
        <div className="card">
          <h2>Python AI service</h2>
          <StatusBadge status={ai.status} />
          <p className="note">
            Port 8000.{' '}
            {ai.info ? `Mode: ${ai.info.mode}. LLM configured: ${String(ai.info.llmConfigured)}.` : ''}
          </p>
        </div>
      </div>

      <div className="card">
        <h2>Pipeline</h2>
        <ol className="steps">
          <li>Repository input and analysis</li>
          <li>Test discovery and execution (Maven)</li>
          <li>Failure analysis (counts, exceptions, stack frames)</li>
          <li>Fault localization (heuristic ranking of suspects)</li>
          <li>AI diagnosis and patch proposal</li>
          <li>Sandbox verification: a patch counts only if build and tests pass</li>
        </ol>
        <div className="row">
          <button className="secondary" onClick={refreshAll}>
            Re-check services
          </button>
        </div>
        <p className="note">
          Honest note: in rules mode the "AI" is a small pattern matcher, not a language model.
          The sandbox is a temporary folder copy, not Docker.
        </p>
      </div>
    </>
  )
}