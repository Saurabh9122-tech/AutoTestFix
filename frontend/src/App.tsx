import { Route, Routes } from 'react-router-dom'
import Layout from './components/Layout'
import AnalysisPage from './pages/AnalysisPage'
import Dashboard from './pages/Dashboard'
import DiscoveryPage from './pages/DiscoveryPage'
import ExecutionPage from './pages/ExecutionPage'
import FailuresPage from './pages/FailuresPage'
import Placeholder from './pages/Placeholder'
import RepositoryPage from './pages/RepositoryPage'

export default function App() {
  return (
      <Routes>
        <Route element={<Layout />}>
          <Route index element={<Dashboard />} />
          <Route path="repository" element={<RepositoryPage />} />
          <Route path="analysis" element={<AnalysisPage />} />
          <Route path="discovery" element={<DiscoveryPage />} />
          <Route path="execution" element={<ExecutionPage />} />
          <Route path="failures" element={<FailuresPage />} />
          <Route path="diagnosis" element={<Placeholder title="AI diagnosis" description="Root cause and suggested fix." />} />
          <Route path="patch" element={<Placeholder title="Patch preview" description="Original code next to suggested code." />} />
          <Route path="verification" element={<Placeholder title="Verification" description="Before and after results, VERIFIED or UNRESOLVED." />} />
        </Route>
      </Routes>
  )
}