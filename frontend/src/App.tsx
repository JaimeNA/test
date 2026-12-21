import { Route, Routes } from 'react-router-dom'
import VerificationGate from './auth/VerificationGate'
import HomePage from './pages/HomePage'
import LoginPage from './pages/LoginPage'
import VerificationPendingPage from './pages/VerificationPendingPage'
import VerifyEmailPage from './pages/VerifyEmailPage'
import ChangePasswordPage from './pages/ChangePasswordPage'
import ForgotPasswordPage from './pages/ForgotPasswordPage'
import ResetPasswordPage from './pages/ResetPasswordPage'

export default function App() {
  return (
    <Routes>
      {/* reachable while unverified */}
      <Route path="/login" element={<LoginPage />} />
      <Route path="/verify-email" element={<VerifyEmailPage />} />
      <Route path="/verification-pending" element={<VerificationPendingPage />} />
      <Route path="/forgot-password" element={<ForgotPasswordPage />} />
      <Route path="/reset-password" element={<ResetPasswordPage />} />
      <Route path="/change-password" element={<ChangePasswordPage />} />
      
      {/* everything else needs a verified account; new screens go inside this route */}
      <Route element={<VerificationGate />}>
        <Route path="/" element={<HomePage />} />
        <Route path="*" element={<HomePage />} />
      </Route>
    </Routes>
  )
}