/**
 * Local App Lock helper for the MyLife OS web preview.
 * Stores only a random salt + SHA-256 digest (never the plaintext PIN).
 * On Android, real BiometricPrompt + hardware-backed Keystore encryption are used instead.
 */

const LOCK_META_KEY = 'mylife_os_lock_meta_v8';

interface LockMeta {
  saltHex: string;
  hashHex: string;
  updatedAt: string;
}

function bytesToHex(bytes: Uint8Array): string {
  return Array.from(bytes)
    .map((b) => b.toString(16).padStart(2, '0'))
    .join('');
}

function randomSaltHex(): string {
  const arr = new Uint8Array(16);
  crypto.getRandomValues(arr);
  return bytesToHex(arr);
}

async function hashPin(pin: string, saltHex: string): Promise<string> {
  const encoder = new TextEncoder();
  const data = encoder.encode(`${saltHex}:${pin}`);
  const digest = await crypto.subtle.digest('SHA-256', data);
  return bytesToHex(new Uint8Array(digest));
}

export function hasConfiguredPin(): boolean {
  try {
    const raw = localStorage.getItem(LOCK_META_KEY);
    if (!raw) return false;
    const parsed = JSON.parse(raw) as Partial<LockMeta>;
    return Boolean(parsed.saltHex && parsed.hashHex);
  } catch {
    return false;
  }
}

export function isValidPinFormat(pin: string): boolean {
  return /^\d{4,8}$/.test(pin.trim());
}

export async function saveLocalPin(pin: string): Promise<void> {
  const normalized = pin.trim();
  if (!isValidPinFormat(normalized)) {
    throw new Error('PIN must be 4 to 8 digits.');
  }
  const saltHex = randomSaltHex();
  const hashHex = await hashPin(normalized, saltHex);
  const meta: LockMeta = {
    saltHex,
    hashHex,
    updatedAt: new Date().toISOString(),
  };
  localStorage.setItem(LOCK_META_KEY, JSON.stringify(meta));
}

export async function verifyLocalPin(pin: string): Promise<boolean> {
  try {
    const raw = localStorage.getItem(LOCK_META_KEY);
    if (!raw) return false;
    const parsed = JSON.parse(raw) as Partial<LockMeta>;
    if (!parsed.saltHex || !parsed.hashHex) return false;
    const candidate = await hashPin(pin.trim(), parsed.saltHex);
    // Constant-time comparison for fixed-length hex digests
    if (candidate.length !== parsed.hashHex.length) return false;
    let diff = 0;
    for (let i = 0; i < candidate.length; i++) {
      diff |= candidate.charCodeAt(i) ^ parsed.hashHex.charCodeAt(i);
    }
    return diff === 0;
  } catch {
    return false;
  }
}

export function clearLocalPin(): void {
  try {
    localStorage.removeItem(LOCK_META_KEY);
  } catch {
    // Ignore storage removal errors
  }
}
