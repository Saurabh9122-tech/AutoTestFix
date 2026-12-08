import { Route, Routes } from 'react-router-dom'
import Layout from './components/Layout'
import AnalysisPage from './pages/AnalysisPage'
import Dashboard from './pages/Dashboard'
import DiagnosisPage from './pages/DiagnosisPage'
import DiscoveryPage from './pages/DiscoveryPage'
import ExecutionPage from './pages/ExecutionPage'
import FailuresPage from './pages/FailuresPage'
import PatchPage from './pages/PatchPage'
import RepositoryPage from './pages/RepositoryPage'
import VerificationPage from './pages/VerificationPage'
import { RepairProvider } from './state/RepairContext'

export default function App() {
  return (
    <RepairProvider>
      <Routes>
        <Route element={<Layout />}>
          <Route index element={<Dashboard />} />
          <Route path="repository" element={<RepositoryPage />} />
          <Route path="analysis" element={<AnalysisPage />} />
          <Route path="discovery" element={<DiscoveryPage />} />
          <Route path="execution" element={<ExecutionPage />} />
          <Route path="failures" element={<FailuresPage />} />
          <Route path="diagnosis" element={<DiagnosisPage />} />
          <Route path="patch" element={<PatchPage />} />
          <Route path="verification" element={<VerificationPage />} />
        </Route>
      </Routes>
    </RepairProvider>
  )
}