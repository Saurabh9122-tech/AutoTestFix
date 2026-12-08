import { useCallback } from 'react'
import { runTests } from '../api/client'
import { Badge, Stat } from '../components/Common'
import RunPanel from '../components/RunPanel'
import { useAsync } from '../hooks/useAsync'
import { useRepoPath } from '../state/useRepoPath'

function statusKind(status: string): 'ok' | 'bad' | 'warn' {
  if (status === 'SUCCESS') return 'ok'
  if (status === 'FAILED') return 'bad'
  return 'warn'
}

export default function ExecutionPage() {
  const [repo] = useRepoPath()
  const fn = useCallback(() => runTests(repo), [repo])
  const { data, loading, error, run } = useAsync(fn)

  return (
    <>
      <h1>Test execution</h1>
      <p className="subtitle">Runs the Maven tests and captures the console output.</p>
      <RunPanel
        repoPath={repo}
        buttonLabel="Run tests"
        loading={loading}
        error={error}
        hasResult={!!data}
        onRun={run}
        slowHint="Maven is running. This can take 5 to 30 seconds."
      >
        {data && (
          <div className="card">
            <div className="stats">
              <Stat label="Status" value={<Badge kind={statusKind(data.status)}>{data.status}</Badge>} />
              <Stat label="Exit code" value={data.exitCode} />
              <Stat label="Duration" value={`${(data.durationMillis / 1000).toFixed(1)} s`} />
              <Stat label="Timed out" value={data.timedOut ? 'Yes' : 'No'} />
            </div>
            <p>{data.message}</p>
            <p className="note">
              Command: <code>{data.command}</code>
            </p>
            {data.outputTruncated && <p className="note">Output was truncated.</p>}
            <details>
              <summary>Console output</summary>
              <pre className="code-block">{data.output}</pre>
            </details>
          </div>
        )}
      </RunPanel>
    </>
  )
}