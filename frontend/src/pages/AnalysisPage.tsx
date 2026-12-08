import { useCallback } from 'react'
import { analyzeRepository } from '../api/client'
import { List } from '../components/Common'
import RunPanel from '../components/RunPanel'
import { useAsync } from '../hooks/useAsync'
import { useRepoPath } from '../state/useRepoPath'

export default function AnalysisPage() {
  const [repo] = useRepoPath()
  const fn = useCallback(() => analyzeRepository(repo), [repo])
  const { data, loading, error, run } = useAsync(fn)

  return (
    <>
      <h1>Repository analysis</h1>
      <p className="subtitle">Detects project type, build tool, build files and folders.</p>
      <RunPanel
        repoPath={repo}
        buttonLabel="Analyze repository"
        loading={loading}
        error={error}
        hasResult={!!data}
        onRun={run}
      >
        {data && (
          <div className="card">
            <div className="grid">
              <div>
                <h2>Project type</h2>
                <p>{data.projectType}</p>
              </div>
              <div>
                <h2>Build tool</h2>
                <p>{data.buildTool}</p>
              </div>
            </div>
            <h2>Build files</h2>
            <List items={data.buildFiles} />
            <h2>Source directories</h2>
            <List items={data.sourceDirectories} />
            <h2>Test directories</h2>
            <List items={data.testDirectories} />
          </div>
        )}
      </RunPanel>
    </>
  )
}