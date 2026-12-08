import { Route, Routes } from 'react-router-dom'
import Layout from './components/Layout'
import Dashboard from './pages/Dashboard'
import Placeholder from './pages/Placeholder'
import RepositoryPage from './pages/RepositoryPage'

export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<Dashboard />} />
        <Route path="repository" element={<RepositoryPage />} />
        <Route path="analysis" element={<Placeholder title="Repository analysis" description="Project type, build tool and folders." />} />
        <Route path="discovery" element={<Placeholder title="Test discovery" description="Which test files and framework were found." />} />
        <Route path="execution" element={<Placeholder title="Test execution" description="Run Maven tests and see the output." />} />
        <Route path="failures" element={<Placeholder title="Failure analysis" description="Failed tests, exceptions and suspects." />} />
        <Route path="diagnosis" element={<Placeholder title="AI diagnosis" description="Root cause and suggested fix." />} />
        <Route path="patch" element={<Placeholder title="Patch preview" description="Original code next to suggested code." />} />
        <Route path="verification" element={<Placeholder title="Verification" description="Before and after results, VERIFIED or UNRESOLVED." />} />
      </Route>
    </Routes>
  )
}