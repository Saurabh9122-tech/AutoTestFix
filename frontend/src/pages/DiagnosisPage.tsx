import { useCallback } from 'react'
import { suggestRepairs } from '../api/client'
import { Badge } from '../components/Common'
import RunPanel from '../components/RunPanel'
import { useAsync } from '../hooks/useAsync'
import { useRepair } from '../state/RepairContext'
import { useRepoPath } from '../state/useRepoPath'

export default function DiagnosisPage() {
  const [repo] = useRepoPath()
  const { suggestions, setSuggestions } = useRepair()
  const fn = useCallback(async () => {
    const result = await suggestRepairs(repo)
    setSuggestions(result)
    return result
  }, [repo, setSuggestions])
  const { loading, error, run } = useAsync(fn)

  return (
    <>
      <h1>AI diagnosis</h1>
      <p className="subtitle">Root cause and suggested fix for each failing test.</p>
      <RunPanel
        repoPath={repo}
        buttonLabel="Diagnose failures"
        loading={loading}
        error={error}
        hasResult={!!suggestions}
        onRun={run}
        slowHint="Maven is running and the AI service is being asked. This can take up to 30 seconds."
      >
        {suggestions && (
          <>
            <p className="note">{suggestions.note}</p>
            {suggestions.suggestions.length === 0 && (
              <div className="card">
                <p>
                  No failing tests, so there is nothing to diagnose (category:{' '}
                  <code>{suggestions.analysisCategory}</code>).
                </p>
              </div>
            )}
            {suggestions.suggestions.map((s) => (
              <div className="card" key={`${s.testClass}.${s.testMethod}`}>
                <h2>
                  {s.testClass}.{s.testMethod}
                </h2>
                <p>
                  <Badge kind={s.diagnosis.source === 'llm' ? 'ok' : 'warn'}>
                    source: {s.diagnosis.source}
                  </Badge>{' '}
                  <Badge>{s.diagnosis.category}</Badge>{' '}
                  <Badge>confidence: {s.diagnosis.confidence}</Badge>
                </p>
                <h2>Root cause</h2>
                <p>{s.diagnosis.rootCause}</p>
                <h2>Explanation</h2>
                <p>{s.diagnosis.explanation}</p>
                <h2>Suggested fix</h2>
                <p>{s.diagnosis.suggestedFix}</p>
                {s.diagnosis.suspectFile && (
                  <p className="note">
                    Suspect: <code>{s.diagnosis.suspectFile}</code>
                    {s.diagnosis.suspectMethod ? ` (${s.diagnosis.suspectMethod})` : ''}
                  </p>
                )}
                {s.diagnosis.notes.map((n) => (
                  <p className="note" key={n}>
                    {n}
                  </p>
                ))}
              </div>
            ))}
          </>
        )}
      </RunPanel>
    </>
  )
}