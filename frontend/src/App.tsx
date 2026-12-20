import { Route, Routes } from 'react-router-dom'
import HomePage from './pages/HomePage'
import LoginPage from './pages/LoginPage'

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<HomePage />} />
      <Route path="/login" element={<LoginPage />} />
      {/* register, forgot-password, classes, ... get their routes as they are migrated */}
      <Route path="*" element={<HomePage />} />
    </Routes>
  )
}
