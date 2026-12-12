import React from 'react';

const VARIANT_STYLES = {
  error: 'border-rose-200 bg-rose-50 text-rose-800',
  success: 'border-emerald-200 bg-emerald-50 text-emerald-800',
  info: 'border-sky-200 bg-sky-50 text-sky-800',
};

export function Alert({ variant = 'info', children, className = '' }) {
  if (!children) return null;

  return (
    <div
      role={variant === 'error' ? 'alert' : 'status'}
      className={`rounded-lg border px-4 py-3 text-sm font-medium ${
        VARIANT_STYLES[variant] || VARIANT_STYLES.info
      } ${className}`}
    >
      {children}
    </div>
  );
}
