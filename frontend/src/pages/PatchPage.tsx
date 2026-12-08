import { useCallback } from 'react'
import { suggestRepairs } from '../api/client'
import { Badge } from '../components/Common'
import RunPanel from '../components/RunPanel'
import SideBySide from '../components/SideBySide'
import { useAsync } from '../hooks/useAsync'
import { useRepair } from '../state/RepairContext'
import { useRepoPath } from '../state/useRepoPath'

export default function PatchPage() {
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
      <h1>Patch preview</h1>
      <p className="subtitle">
        The proposed change, shown next to the original. Nothing is applied from this screen.
      </p>
      <RunPanel
        repoPath={repo}
        buttonLabel={suggestions ? 'Generate again' : 'Generate patch'}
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
                <p>No failing tests, so there is no patch to show.</p>
              </div>
            )}
            {suggestions.suggestions.map((s) => (
              <div className="card" key={`${s.testClass}.${s.testMethod}`}>
                <h2>
                  {s.testClass}.{s.testMethod}
                </h2>
                <p>
                  <Badge kind={s.patch.status === 'PROPOSED' ? 'ok' : 'warn'}>{s.patch.status}</Badge>{' '}
                  <Badge>source: {s.patch.source}</Badge> <Badge>confidence: {s.patch.confidence}</Badge>
                </p>
                <p>{s.patch.explanation}</p>
                {s.patch.patches.map((p) => (
                  <div key={`${p.filePath}.${p.startLine}`}>
                    <p className="note">
                      <code>{p.filePath}</code>, lines {p.startLine} to {p.endLine}
                    </p>
                    <SideBySide original={p.originalCode} suggested={p.suggestedCode} />
                  </div>
                ))}
                {s.patch.notes.map((n) => (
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