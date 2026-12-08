export interface StackFrame {
    className: string
    methodName: string
    fileName: string
    line: number
}

export interface FailedTest {
    className: string
    methodName: string
    kind: string
    exceptionType: string
    exceptionMessage: string
    projectFrames: StackFrame[]
    stackTrace: string[]
}

export interface TestAnalysisResult {
    category: string
    summaryFound: boolean
    testsRun: number
    passed: number
    failures: number
    errors: number
    skipped: number
    failedTests: FailedTest[]
    compilationErrors: string[]
}

export interface AnalysisReport {
    repositoryPath: string
    executionStatus: string
    exitCode: number
    timedOut: boolean
    durationMillis: number
    message: string
    analysis: TestAnalysisResult
}

export interface TestExecutionResult {
    repositoryPath: string
    buildTool: string | null
    command: string | null
    status: string
    exitCode: number
    timedOut: boolean
    durationMillis: number
    outputTruncated: boolean
    message: string
    output: string
}

export interface RepositoryAnalysis {
    repositoryPath: string
    projectType: string
    buildTool: string
    buildFiles: string[]
    sourceDirectories: string[]
    testDirectories: string[]
}

export interface TestDiscoveryResult {
    repositoryPath: string
    buildTool: string
    testingFramework: string
    totalTestFiles: number
    testFiles: string[]
    status: string
}

export interface SuspiciousLocation {
    filePath: string
    className: string
    methodName: string | null
    startLine: number
    endLine: number
    score: number
    confidence: string
    reasons: string[]
    sourceSnippet: string
}

export interface TestLocalization {
    testClass: string
    testMethod: string
    testFile: string | null
    failingLine: number
    exceptionType: string
    exceptionMessage: string
    suspects: SuspiciousLocation[]
}

export interface FaultLocalizationResult {
    repositoryPath: string
    analysisCategory: string
    method: string
    note: string
    localizations: TestLocalization[]
}

export interface DiagnosisResponse {
    source: string
    category: string
    rootCause: string
    explanation: string
    suggestedFix: string
    confidence: string
    suspectFile: string | null
    suspectMethod: string | null
    notes: string[]
}

export interface FilePatch {
    filePath: string
    className: string
    methodName: string | null
    startLine: number
    endLine: number
    originalCode: string
    suggestedCode: string
    explanation: string
}

export interface PatchResponse {
    source: string
    status: string
    confidence: string
    explanation: string
    patches: FilePatch[]
    filesAffected: string[]
    notes: string[]
}

export interface Suggestion {
    testClass: string
    testMethod: string
    diagnosis: DiagnosisResponse
    patch: PatchResponse
}

export interface RepairSuggestions {
    repositoryPath: string
    analysisCategory: string
    note: string
    suggestions: Suggestion[]
}

export interface PatchApplyResult {
    status: string
    message: string
    repositoryPath: string
    filePath: string
    startLine: number
    endLine: number
    backupId: string
    backupLocation: string
}

export interface RunSummary {
    executionStatus: string
    category: string
    testsRun: number
    passed: number
    failures: number
    errors: number
    durationMillis: number
    failedTests: string[]
}

export interface IterationRecord {
    iteration: number
    outcome: string
    note: string
    testClass: string | null
    testMethod: string | null
    diagnosisCategory: string | null
    patchSource: string | null
    filePath: string | null
    startLine: number
    endLine: number
    originalCode: string | null
    suggestedCode: string | null
    before: RunSummary
    after: RunSummary
}

export interface VerificationResult {
    status: string
    message: string
    originalRepositoryPath: string
    sandboxUsed: boolean
    appliedToOriginal: boolean
    originalBackupIds: string[]
    before: RunSummary
    after: RunSummary
    iterations: IterationRecord[]
    verifiedPatches: FilePatch[]
    regressionFailures: string[]
    totalMillis: number
    note: string
}

export interface HealthResponse {
    status: string
    service: string
    llmConfigured?: boolean
    mode?: string
}