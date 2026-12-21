import { lazy, Suspense } from 'react'
import { Route, Routes } from 'react-router-dom'
import VerificationGate from './auth/VerificationGate'

const HomePage = lazy(() => import('./pages/HomePage'))
const LoginPage = lazy(() => import('./pages/LoginPage'))
const VerificationPendingPage = lazy(() => import('./pages/VerificationPendingPage'))
const VerifyEmailPage = lazy(() => import('./pages/VerifyEmailPage'))
const ChangePasswordPage = lazy(() => import('./pages/ChangePasswordPage'))
const ForgotPasswordPage = lazy(() => import('./pages/ForgotPasswordPage'))
const ResetPasswordPage = lazy(() => import('./pages/ResetPasswordPage'))

export default function App() {
  return (
    <Suspense fallback={<p role="status">Loading…</p>}>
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
    </Suspense>
  )
}