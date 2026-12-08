import { useCallback } from 'react'
import { discoverTests } from '../api/client'
import { Badge, List, Stat } from '../components/Common'
import RunPanel from '../components/RunPanel'
import { useAsync } from '../hooks/useAsync'
import { useRepoPath } from '../state/useRepoPath'

export default function DiscoveryPage() {
  const [repo] = useRepoPath()
  const fn = useCallback(() => discoverTests(repo), [repo])
  const { data, loading, error, run } = useAsync(fn)

  return (
    <>
      <h1>Test discovery</h1>
      <p className="subtitle">Finds test files and detects the testing framework.</p>
      <RunPanel
        repoPath={repo}
        buttonLabel="Discover tests"
        loading={loading}
        error={error}
        hasResult={!!data}
        onRun={run}
      >
        {data && (
          <div className="card">
            <div className="stats">
              <Stat label="Test files" value={data.totalTestFiles} />
              <Stat label="Framework" value={data.testingFramework} />
              <Stat label="Build tool" value={data.buildTool} />
              <Stat
                label="Status"
                value={<Badge kind={data.status === 'SUCCESS' ? 'ok' : 'bad'}>{data.status}</Badge>}
              />
            </div>
            <h2>Test files</h2>
            <List items={data.testFiles} />
          </div>
        )}
      </RunPanel>
    </>
  )
}