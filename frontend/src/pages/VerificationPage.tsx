import { useCallback, useState } from 'react'
import { errorMessage, rollbackPatch, verifyRepair } from '../api/client'
import { Badge, List, Stat } from '../components/Common'
import RunPanel from '../components/RunPanel'
import SideBySide from '../components/SideBySide'
import { useAsync } from '../hooks/useAsync'
import { useRepoPath } from '../state/useRepoPath'
import type { RunSummary } from '../api/types'

function RunCard({ title, run }: { title: string; run: RunSummary }) {
  return (
    <div className="card">
      <h2>{title}</h2>
      <div className="stats">
        <Stat label="Category" value={run.category} />
        <Stat label="Tests run" value={run.testsRun} />
        <Stat label="Passed" value={run.passed} />
        <Stat label="Failures" value={run.failures} />
        <Stat label="Errors" value={run.errors} />
        <Stat label="Duration" value={`${(run.durationMillis / 1000).toFixed(1)} s`} />
      </div>
      <p className="note">Failed tests:</p>
      <List items={run.failedTests} />
    </div>
  )
}

function statusKind(status: string): 'ok' | 'bad' | 'warn' {
  if (status === 'VERIFIED' || status === 'NO_FAILURES') return 'ok'
  if (status === 'UNRESOLVED') return 'bad'
  return 'warn'
}

export default function VerificationPage() {
  const [repo] = useRepoPath()
  const [applyToOriginal, setApplyToOriginal] = useState(false)
  const [rollbackMessage, setRollbackMessage] = useState('')
  const [rollbackBusy, setRollbackBusy] = useState(false)

  const fn = useCallback(() => {
    setRollbackMessage('')
    return verifyRepair(repo, { applyToOriginal })
  }, [repo, applyToOriginal])
  const { data, loading, error, run } = useAsync(fn)

  const rollback = async () => {
    if (!data || data.originalBackupIds.length === 0) return
    setRollbackBusy(true)
    setRollbackMessage('')
    try {
      // Newest backup first, so several patches are undone in the right order.
      for (const id of [...data.originalBackupIds].reverse()) {
        await rollbackPatch(repo, id)
      }
      setRollbackMessage('Rolled back. Your original file was restored.')
    } catch (e) {
      setRollbackMessage(`Rollback failed: ${errorMessage(e)}`)
    } finally {
      setRollbackBusy(false)
    }
  }

  return (
    <>
      <h1>Verification</h1>
      <p className="subtitle">
        Repairs a temporary copy of the repository and re-runs the tests. A repair counts only if
        the build and all tests pass.
      </p>

      <div className="card">
        <label>
          <input
            type="checkbox"
            checked={applyToOriginal}
            onChange={(e) => setApplyToOriginal(e.target.checked)}
          />{' '}
          Also apply the verified fix to my real repository (a backup is made)
        </label>
        <p className="note">Off by default: your files stay untouched.</p>
      </div>

      <RunPanel
        repoPath={repo}
        buttonLabel="Verify repair"
        loading={loading}
        error={error}
        hasResult={!!data}
        onRun={run}
        slowHint="Maven runs several times in a sandbox copy. This can take up to a minute."
      >
        {data && (
          <>
            <div className="card">
              <h2>
                Result <Badge kind={statusKind(data.status)}>{data.status}</Badge>
              </h2>
              <p>{data.message}</p>
              <div className="stats">
                <Stat label="Total time" value={`${(data.totalMillis / 1000).toFixed(1)} s`} />
                <Stat label="Iterations" value={data.iterations.length} />
                <Stat label="Sandbox used" value={data.sandboxUsed ? 'Yes' : 'No'} />
                <Stat label="Applied to real repo" value={data.appliedToOriginal ? 'Yes' : 'No'} />
              </div>
              <p className="note">{data.note}</p>
              {data.originalBackupIds.length > 0 && (
                <div className="row">
                  <button className="secondary" onClick={rollback} disabled={rollbackBusy}>
                    {rollbackBusy ? 'Rolling back...' : 'Rollback applied fix'}
                  </button>
                </div>
              )}
              {rollbackMessage && <p className="note">{rollbackMessage}</p>}
            </div>

            <div className="grid">
              <RunCard title="Before repair" run={data.before} />
              <RunCard title="After repair" run={data.after} />
            </div>

            <div className="card">
              <h2>Regression failures</h2>
              <p className="note">Tests that fail after the repair but were not failing before.</p>
              <List items={data.regressionFailures} />
            </div>

            {data.iterations.map((it) => (
              <div className="card" key={it.iteration}>
                <h2>
                  Iteration {it.iteration}{' '}
                  <Badge kind={it.outcome === 'KEPT' ? 'ok' : 'warn'}>{it.outcome}</Badge>
                </h2>
                <p>{it.note}</p>
                {it.diagnosisCategory && (
                  <p className="note">
                    Diagnosis: {it.diagnosisCategory}. Patch source: {it.patchSource}. Test:{' '}
                    {it.testClass}.{it.testMethod}
                  </p>
                )}
                {it.originalCode && it.suggestedCode && (
                  <SideBySide original={it.originalCode} suggested={it.suggestedCode} />
                )}
              </div>
            ))}
          </>
        )}
      </RunPanel>
    </>
  )
}