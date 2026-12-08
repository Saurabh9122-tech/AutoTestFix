import { createContext, useContext, useState } from 'react'
import type { ReactNode } from 'react'
import type { RepairSuggestions } from '../api/types'

interface RepairState {
  suggestions: RepairSuggestions | null
  setSuggestions: (s: RepairSuggestions | null) => void
}

const Ctx = createContext<RepairState | null>(null)

/** Keeps the latest repair proposal so the diagnosis and patch screens share it. */
export function RepairProvider({ children }: { children: ReactNode }) {
  const [suggestions, setSuggestions] = useState<RepairSuggestions | null>(null)
  return <Ctx.Provider value={{ suggestions, setSuggestions }}>{children}</Ctx.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useRepair(): RepairState {
  const ctx = useContext(Ctx)
  if (!ctx) throw new Error('useRepair must be used inside RepairProvider')
  return ctx
}