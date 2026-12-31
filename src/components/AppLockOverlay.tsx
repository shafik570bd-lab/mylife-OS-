import React, { useState } from 'react';
import { Lock, ShieldCheck } from 'lucide-react';
import { verifyLocalPin } from '../utils/appLock';

interface AppLockOverlayProps {
  onUnlock: () => void;
}

export const AppLockOverlay: React.FC<AppLockOverlayProps> = ({ onUnlock }) => {
  const [pin, setPin] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [checking, setChecking] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!pin.trim() || checking) return;
    setChecking(true);
    setError(null);
    const ok = await verifyLocalPin(pin);
    setChecking(false);
    if (ok) {
      setPin('');
      onUnlock();
    } else {
      setError('Incorrect PIN. Please try again.');
      setPin('');
    }
  };

  return (
    <div
      className="fixed inset-0 z-[80] flex items-center justify-center bg-[var(--bg-canvas)] p-6"
      role="dialog"
      aria-modal="true"
      aria-label="MyLife OS Locked"
    >
      <div className="w-full max-w-sm rounded-3xl bg-[var(--bg-surface)] border border-[var(--border-hairline)] p-7 space-y-5 shadow-lg text-center">
        <div className="w-12 h-12 rounded-2xl bg-[var(--bg-accent-soft)] text-[var(--accent-primary)] flex items-center justify-center mx-auto">
          <Lock className="w-6 h-6" />
        </div>
        <div className="space-y-1">
          <h1 className="text-xl font-semibold text-[var(--text-primary)]">MyLife OS is locked</h1>
          <p className="text-xs text-[var(--text-secondary)] leading-relaxed">
            Enter your local PIN to continue. On Android, this maps to BiometricPrompt &amp;
            hardware-backed Keystore protection.
          </p>
        </div>

        <form onSubmit={(e) => void handleSubmit(e)} className="space-y-3">
          <input
            type="password"
            inputMode="numeric"
            autoComplete="off"
            maxLength={8}
            value={pin}
            onChange={(e) => setPin(e.target.value.replace(/\D/g, ''))}
            placeholder="4–8 digit PIN"
            className="w-full min-h-[48px] px-4 rounded-xl border border-[var(--border-hairline)] bg-[var(--bg-canvas)] text-center text-lg tracking-[0.35em] font-mono text-[var(--text-primary)] focus:outline-none focus:ring-2 focus:ring-[var(--accent-primary)]"
          />
          {error && <p className="text-xs text-red-600 dark:text-red-400">{error}</p>}
          <button
            type="submit"
            disabled={pin.length < 4 || checking}
            className="w-full min-h-[46px] rounded-xl bg-[var(--accent-primary)] text-[var(--accent-on-primary)] text-sm font-medium hover:opacity-92 transition-opacity disabled:opacity-50"
          >
            {checking ? 'Verifying…' : 'Unlock'}
          </button>
        </form>

        <p className="text-[11px] text-[var(--text-muted)] inline-flex items-center justify-center gap-1.5">
          <ShieldCheck className="w-3.5 h-3.5" />
          <span>Salted SHA-256 verification · Local only</span>
        </p>
      </div>
    </div>
  );
};
