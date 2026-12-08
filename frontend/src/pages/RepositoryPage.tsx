import { useState } from 'react'
import { DEFAULT_REPO, useRepoPath } from '../state/useRepoPath'

export default function RepositoryPage() {
  const [saved, setSaved] = useRepoPath()
  const [draft, setDraft] = useState(saved)
  const [message, setMessage] = useState('')

  const save = () => {
    setSaved(draft.trim())
    setMessage('Saved. The other screens will use this path.')
  }

  const useSample = () => {
    setDraft(DEFAULT_REPO)
    setSaved(DEFAULT_REPO)
    setMessage('Sample repository selected.')
  }

  return (
    <>
      <h1>Repository input</h1>
      <p className="subtitle">Choose the Maven project folder to analyze and repair.</p>
      <div className="card">
        <label htmlFor="repo">Repository path (on this computer)</label>
        <div className="row">
          <input id="repo" type="text" value={draft} onChange={(e) => setDraft(e.target.value)} />
        </div>
        <div className="row">
          <button onClick={save} disabled={!draft.trim()}>
            Save path
          </button>
          <button className="secondary" onClick={useSample}>
            Use sample repo (calculator-work)
          </button>
        </div>
        {message && <p className="note">{message}</p>}
        <p className="note">
          Current: <code>{saved}</code>
        </p>
      </div>
    </>
  )
}