import { useState } from 'react'

interface Props {
  id: string
  value: string
  onChange: (value: string) => void
  placeholder?: string
  autoComplete?: string
  showLabel: string
  hideLabel: string
  invalid?: boolean
  describedBy?: string
}

/** Password input with the eye toggle (port of auth.js, now React state instead of DOM poking). */
export default function PasswordField({
  id,
  value,
  onChange,
  placeholder,
  autoComplete,
  showLabel,
  hideLabel,
  invalid,
  describedBy,
}: Props) {
  const [visible, setVisible] = useState(false)

  return (
    <div className="paw-password-wrap">
      <input
        id={id}
        name="password"
        type={visible ? 'text' : 'password'}
        className={`paw-input${invalid ? ' paw-input-error' : ''}`}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        placeholder={placeholder}
        autoComplete={autoComplete}
        aria-invalid={invalid || undefined}
        aria-describedby={describedBy}
      />
      <button
        type="button"
        className="paw-password-toggle"
        onClick={() => setVisible((v) => !v)}
        aria-label={visible ? hideLabel : showLabel}
        aria-pressed={visible}
      >
        <span className={`paw-icon ${visible ? 'paw-icon-eye-off' : 'paw-icon-eye'}`} aria-hidden="true" />
      </button>
    </div>
  )
}
