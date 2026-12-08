import { useState } from 'react'

const KEY = 'autotestfix.repoPath'

export const DEFAULT_REPO =
  'C:\\Users\\Saurabh Singh\\OneDrive\\Desktop\\AutoTestFix\\sample-repos\\calculator-work'

/** The repository path, remembered in the browser between visits. */
export function useRepoPath(): [string, (value: string) => void] {
  const [value, setValue] = useState<string>(() => {
    try {
      return localStorage.getItem(KEY) ?? DEFAULT_REPO
    } catch {
      return DEFAULT_REPO
    }
  })

  const update = (next: string) => {
    setValue(next)
    try {
      localStorage.setItem(KEY, next)
    } catch {
      // storage unavailable: the value just is not remembered
    }
  }

  return [value, update]
}