import { Navigate, Outlet } from 'react-router-dom'
import { useAuth } from './AuthContext'

/** Wraps every screen that needs a verified account: unverified users go to "check your email". */
export default function VerificationGate() {
  const { isAuthenticated, profileLoading, isVerified } = useAuth()

  if (isAuthenticated && profileLoading) return null
  if (isAuthenticated && isVerified === false) return <Navigate to="/verification-pending" replace />
  return <Outlet />
}