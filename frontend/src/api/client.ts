import axios from 'axios'
import type {
  AnalysisReport,
  FaultLocalizationResult,
  HealthResponse,
  PatchApplyResult,
  RepairSuggestions,
  RepositoryAnalysis,
  TestDiscoveryResult,
  TestExecutionResult,
  VerificationResult,
} from './types'

// baseURL is empty on purpose: the Vite proxy forwards /api to Spring Boot.
const http = axios.create({
  baseURL: '',
  timeout: 600_000,
  headers: { 'Content-Type': 'application/json' },
})

/** Turns any error into a short message a person can read. */
export function errorMessage(e: unknown): string {
  if (axios.isAxiosError(e)) {
    const data = e.response?.data as { error?: string } | undefined
    if (data?.error) return data.error
    if (e.code === 'ECONNABORTED') return 'The request took too long.'
    if (!e.response || e.response.status >= 500) {
      return 'The backend did not answer correctly. Check that Spring Boot (port 8080) and the AI service (port 8000) are running.'
    }
    return `Request failed (HTTP ${e.response.status}).`
  }
  return e instanceof Error ? e.message : 'Unknown error.'
}

async function post<T>(url: string, body: unknown): Promise<T> {
  const response = await http.post<T>(url, body)
  return response.data
}

export async function getBackendHealth(): Promise<HealthResponse> {
  return (await http.get<HealthResponse>('/api/health')).data
}

export async function getAiHealth(): Promise<HealthResponse> {
  return (await http.get<HealthResponse>('/ai/health')).data
}

export const analyzeRepository = (repositoryPath: string) =>
  post<RepositoryAnalysis>('/api/repository/analyze', { repositoryPath })

export const discoverTests = (repositoryPath: string) =>
  post<TestDiscoveryResult>('/api/discovery/tests', { repositoryPath })

export const runTests = (repositoryPath: string) =>
  post<TestExecutionResult>('/api/execution/run-tests', { repositoryPath })

export const analyzeFailures = (repositoryPath: string) =>
  post<AnalysisReport>('/api/analysis/failures', { repositoryPath })

export const localizeFaults = (repositoryPath: string) =>
  post<FaultLocalizationResult>('/api/localization/faults', { repositoryPath })

export const suggestRepairs = (repositoryPath: string) =>
  post<RepairSuggestions>('/api/repair/suggest', { repositoryPath })

export const verifyRepair = (
  repositoryPath: string,
  options: { maxIterations?: number; applyToOriginal?: boolean } = {},
) => post<VerificationResult>('/api/verification/repair', { repositoryPath, ...options })

export const applyPatch = (body: {
  repositoryPath: string
  filePath: string
  startLine: number
  endLine: number
  originalCode: string
  suggestedCode: string
}) => post<PatchApplyResult>('/api/patch/apply', body)

export const rollbackPatch = (repositoryPath: string, backupId: string) =>
  post<PatchApplyResult>('/api/patch/rollback', { repositoryPath, backupId })