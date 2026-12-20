import type { ReactNode } from 'react'
import Footer from './Footer'
import Navbar from './Navbar'

export default function AuthLayout({ children }: { children: ReactNode }) {
  return (
    <>
      <Navbar />
      <div className="paw-container">
        <div className="paw-auth-wrap">
          <div className="paw-auth-card">{children}</div>
        </div>
      </div>
      <Footer />
    </>
  )
}