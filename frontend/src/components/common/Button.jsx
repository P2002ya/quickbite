
function Button({
  children,
  type = 'button',
  variant = 'primary',
  fullWidth = false,
  loading = false,
  disabled = false,
  className = '',
  ...props
}) {
  const variantClass =
    variant === 'outline'
      ? 'qb-btn-outline'
      : 'qb-btn-primary'

  const buttonClass = [
    'qb-btn',
    variantClass,
    fullWidth ? 'qb-btn-full' : '',
    className,
  ].filter(Boolean).join(' ')

  return (
    <button
      {...props}
      type={type}
      className={buttonClass}
      disabled={disabled || loading}
      aria-busy={loading}
    >
      {loading && (
        <span
          className="spinner-border spinner-border-sm"
          aria-hidden="true"
        />
      )}

      {children}
    </button>
  )
}

export default Button
