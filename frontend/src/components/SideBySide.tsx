interface Props {
  original: string
  suggested: string
}

/** Two code columns. Lines that differ are highlighted. */
export default function SideBySide({ original, suggested }: Props) {
  const a = original.replace(/\n$/, '').split('\n')
  const b = suggested.replace(/\n$/, '').split('\n')
  const rows = Math.max(a.length, b.length)
  const items = Array.from({ length: rows }, (_, i) => ({
    left: a[i] ?? '',
    right: b[i] ?? '',
    changed: (a[i] ?? '') !== (b[i] ?? ''),
  }))

  return (
    <div className="diff">
      <div className="diff-col">
        <div className="diff-title">Original code</div>
        {items.map((r, i) => (
          <pre key={i} className={r.changed ? 'diff-line removed' : 'diff-line'}>
            {r.left || ' '}
          </pre>
        ))}
      </div>
      <div className="diff-col">
        <div className="diff-title">Suggested code</div>
        {items.map((r, i) => (
          <pre key={i} className={r.changed ? 'diff-line added' : 'diff-line'}>
            {r.right || ' '}
          </pre>
        ))}
      </div>
    </div>
  )
}