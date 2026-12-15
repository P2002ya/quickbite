
import { useId } from 'react'

function InputField({
  label,
  name,
  type = 'text',
  value,
  onChange,
  placeholder = '',
  error = '',
  required = false,
  disabled = false,
  className = '',
  id,
  ...props
}) {
  const generatedId = useId()

  const inputId = id || generatedId

  const errorId = `${inputId}-error`

  // Preserve existing descriptions and validation errors
  const describedBy = [
    props['aria-describedby'],
    error ? errorId : '',
  ]
    .filter(Boolean)
    .join(' ') || undefined

  return (
    <div className={`mb-3 ${className}`}>

      {/* Accessible input label */}
      <label
        htmlFor={inputId}
        className="qb-label"
      >
        {label}

        {required && (
          <span
            className="text-danger ms-1"
            aria-hidden="true"
          >
            *
          </span>
        )}
      </label>

      {/* Reusable form input */}
      <input
        {...props}
        id={inputId}
        name={name}
        type={type}
        value={value}
        onChange={onChange}
        placeholder={placeholder}
        required={required}
        disabled={disabled}
        className={`qb-input ${
          error ? 'qb-input-error' : ''
        }`}
        aria-invalid={Boolean(error)}
        aria-describedby={describedBy}
      />

      {/* Accessible validation error */}
      {error && (
        <span
          id={errorId}
          className="qb-error-text"
        >
          {error}
        </span>
      )}

    </div>
  )
}

export default InputField
