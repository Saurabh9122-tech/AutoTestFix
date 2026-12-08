import { useCallback } from 'react'
import { analyzeFailures, localizeFaults } from '../api/client'
import { Badge, Stat } from '../components/Common'
import RunPanel from '../components/RunPanel'
import { useAsync } from '../hooks/useAsync'
import { useRepoPath } from '../state/useRepoPath'

function categoryKind(category: string): 'ok' | 'bad' | 'warn' {
  if (category === 'ALL_PASSED') return 'ok'
  if (category === 'TEST_FAILURES') return 'bad'
  return 'warn'
}

export default function FailuresPage() {
  const [repo] = useRepoPath()
  const fn = useCallback(async () => {
    const report = await analyzeFailures(repo)
    const localization = await localizeFaults(repo)
    return { report, localization }
  }, [repo])
  const { data, loading, error, run } = useAsync(fn)

  const a = data?.report.analysis

  return (
    <>
      <h1>Failure analysis</h1>
      <p className="subtitle">
        Runs the tests, reads the failures, then ranks the production code most likely responsible.
      </p>
      <RunPanel
        repoPath={repo}
        buttonLabel="Analyze failures"
        loading={loading}
        error={error}
        hasResult={!!data}
        onRun={run}
        slowHint="Maven runs twice here (analysis, then localization). This can take up to a minute."
      >
        {data && a && (
          <>
            <div className="card">
              <div className="stats">
                <Stat label="Category" value={<Badge kind={categoryKind(a.category)}>{a.category}</Badge>} />
                <Stat label="Tests run" value={a.testsRun} />
                <Stat label="Passed" value={a.passed} />
                <Stat label="Failures" value={a.failures} />
                <Stat label="Errors" value={a.errors} />
              </div>
              {a.compilationErrors.length > 0 && (
                <>
                  <h2>Compilation errors</h2>
                  <pre className="code-block">{a.compilationErrors.join('\n')}</pre>
                </>
              )}
            </div>

            {a.failedTests.map((t) => (
              <div className="card" key={`${t.className}.${t.methodName}`}>
                <h2>
                  {t.className}.{t.methodName} <Badge kind="bad">{t.kind}</Badge>
                </h2>
                <p>
                  <code>{t.exceptionType}</code>
                </p>
                <p>{t.exceptionMessage}</p>
                {t.projectFrames.length > 0 && (
                  <>
                    <p className="note">Stack frames from your project:</p>
                    <ul className="plain-list">
                      {t.projectFrames.map((f) => (
                        <li key={`${f.className}.${f.methodName}.${f.line}`}>
                          <code>
                            {f.className}.{f.methodName} ({f.fileName}:{f.line})
                          </code>
                        </li>
                      ))}
                    </ul>
                  </>
                )}
                <details>
                  <summary>Full stack trace</summary>
                  <pre className="code-block">{t.stackTrace.join('\n')}</pre>
                </details>
              </div>
            ))}

            <div className="card">
              <h2>Fault localization</h2>
              <p className="note">{data.localization.note}</p>
              {data.localization.localizations.length === 0 && <p>Nothing to localize.</p>}
              {data.localization.localizations.map((loc) => (
                <div key={`${loc.testClass}.${loc.testMethod}`} className="suspect-group">
                  <p>
                    <strong>
                      {loc.testClass}.{loc.testMethod}
                    </strong>
                  </p>
                  {loc.suspects.length === 0 && <p className="note">No suspects found.</p>}
                  {loc.suspects.map((s) => (
                    <div className="suspect" key={`${s.filePath}.${s.startLine}`}>
                      <p>
                        <code>
                          {s.className}
                          {s.methodName ? `.${s.methodName}()` : ''}
                        </code>{' '}
                        <Badge kind={s.confidence === 'HIGH' ? 'ok' : s.confidence === 'MEDIUM' ? 'warn' : undefined}>
                          {s.confidence} ({s.score})
                        </Badge>
                      </p>
                      <p className="note">
                        {s.filePath}, lines {s.startLine} to {s.endLine}
                      </p>
                      <ul className="plain-list">
                        {s.reasons.map((r) => (
                          <li key={r}>{r}</li>
                        ))}
                      </ul>
                      <pre className="code-block">{s.sourceSnippet}</pre>
                    </div>
                  ))}
                </div>
              ))}
            </div>
          </>
        )}
      </RunPanel>
    </>
  )
}