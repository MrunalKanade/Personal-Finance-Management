/**
 * Pure Web Crypto RFC 6238 TOTP manager (HMAC-SHA1, 6 digits, 30s period, ±1 step window).
 * Compatible with Google Authenticator, Microsoft Authenticator, Authy, and 1Password.
 */

export const TIME_STEP_SECONDS = 30;
export const DIGITS = 6;
export const DEFAULT_WINDOW_STEPS = 1;
export const MAX_FAILED_ATTEMPTS = 5;
export const BASE_LOCKOUT_MS = 60_000;
const BASE32_ALPHABET = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ234567';
const RECOVERY_CHARSET = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';

export function encodeBase32(bytes: Uint8Array): string {
  let out = '';
  let buffer = 0;
  let bitsLeft = 0;
  for (const b of bytes) {
    buffer = (buffer << 8) | (b & 0xff);
    bitsLeft += 8;
    while (bitsLeft >= 5) {
      out += BASE32_ALPHABET[(buffer >>> (bitsLeft - 5)) & 0x1f];
      bitsLeft -= 5;
    }
  }
  if (bitsLeft > 0) {
    out += BASE32_ALPHABET[(buffer << (5 - bitsLeft)) & 0x1f];
  }
  return out;
}

export function decodeBase32(input: string): Uint8Array {
  const cleaned = input.toUpperCase().replace(/[=\s]/g, '');
  if (!cleaned) throw new Error('Empty Base32 secret');
  const out = new Uint8Array(Math.floor((cleaned.length * 5) / 8));
  let buffer = 0;
  let bitsLeft = 0;
  let idx = 0;
  for (const ch of cleaned) {
    const val = BASE32_ALPHABET.indexOf(ch);
    if (val < 0) throw new Error('Invalid Base32 character');
    buffer = (buffer << 5) | val;
    bitsLeft += 5;
    if (bitsLeft >= 8 && idx < out.length) {
      out[idx++] = (buffer >>> (bitsLeft - 8)) & 0xff;
      bitsLeft -= 8;
    }
  }
  return out.slice(0, idx);
}

export function generateSecretBase32(byteLength = 20): string {
  const bytes = new Uint8Array(byteLength);
  crypto.getRandomValues(bytes);
  return encodeBase32(bytes);
}

export function formatSecretForDisplay(secret: string): string {
  return secret
    .toUpperCase()
    .replace(/\s/g, '')
    .match(/.{1,4}/g)
    ?.join(' ') || secret;
}

export function buildOtpAuthUri(accountLabel: string, secretBase32: string, issuer = 'WealthVault'): string {
  const cleanIssuer = encodeURIComponent(issuer);
  const cleanAccount = encodeURIComponent(accountLabel || 'owner');
  const cleanSecret = secretBase32.toUpperCase().replace(/[=\s]/g, '');
  return `otpauth://totp/${cleanIssuer}:${cleanAccount}?secret=${cleanSecret}&issuer=${cleanIssuer}&algorithm=SHA1&digits=${DIGITS}&period=${TIME_STEP_SECONDS}`;
}

export function currentTimeStep(nowMs = Date.now()): number {
  return Math.floor(nowMs / 1000 / TIME_STEP_SECONDS);
}

export function secondsRemainingInStep(nowMs = Date.now()): number {
  return TIME_STEP_SECONDS - (Math.floor(nowMs / 1000) % TIME_STEP_SECONDS);
}

export async function generateCodeForStep(secretBase32: string, step: number): Promise<string> {
  const keyBytes = decodeBase32(secretBase32);
  const counter = new ArrayBuffer(8);
  const view = new DataView(counter);
  view.setUint32(0, Math.floor(step / 0x100000000), false);
  view.setUint32(4, step >>> 0, false);

  const key = await crypto.subtle.importKey('raw', keyBytes.buffer as ArrayBuffer, { name: 'HMAC', hash: 'SHA-1' }, false, ['sign']);
  const sig = new Uint8Array(await crypto.subtle.sign('HMAC', key, counter));
  const offset = sig[sig.length - 1] & 0x0f;
  const binary =
    ((sig[offset] & 0x7f) << 24) |
    ((sig[offset + 1] & 0xff) << 16) |
    ((sig[offset + 2] & 0xff) << 8) |
    (sig[offset + 3] & 0xff);
  return String(binary % 1_000_000).padStart(DIGITS, '0');
}

function constantTimeEquals(a: string, b: string): boolean {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return diff === 0;
}

export async function verifyTotpCode(
  secretBase32: string,
  candidate: string,
  lastUsedStep = 0,
  nowMs = Date.now()
): Promise<{ valid: boolean; matchedStep?: number; replayed?: boolean }> {
  const cleaned = candidate.replace(/\s/g, '');
  if (!/^\d{6}$/.test(cleaned) || !secretBase32) return { valid: false };
  const stepNow = currentTimeStep(nowMs);
  for (let delta = -DEFAULT_WINDOW_STEPS; delta <= DEFAULT_WINDOW_STEPS; delta++) {
    const step = stepNow + delta;
    if (step < 0) continue;
    const expected = await generateCodeForStep(secretBase32, step);
    if (constantTimeEquals(expected, cleaned)) {
      if (lastUsedStep > 0 && step <= lastUsedStep) {
        return { valid: false, matchedStep: step, replayed: true };
      }
      return { valid: true, matchedStep: step, replayed: false };
    }
  }
  return { valid: false };
}

export function generateRecoveryCodes(count = 8): string[] {
  const codes: string[] = [];
  for (let i = 0; i < count; i++) {
    const buf = new Uint8Array(8);
    crypto.getRandomValues(buf);
    const chars = Array.from(buf, (b) => RECOVERY_CHARSET[b % RECOVERY_CHARSET.length]).join('');
    codes.push(`${chars.slice(0, 4)}-${chars.slice(4, 8)}`);
  }
  return codes;
}

export async function hashRecoveryCode(code: string): Promise<string> {
  const normalized = code.toUpperCase().replace(/[-\s]/g, '').trim();
  const digest = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(normalized));
  return Array.from(new Uint8Array(digest), (b) => b.toString(16).padStart(2, '0')).join('');
}

export async function findMatchingRecoveryHash(candidate: string, hashes: string[]): Promise<string | null> {
  const normalized = candidate.toUpperCase().replace(/[-\s]/g, '').trim();
  if (normalized.length < 6) return null;
  const candidateHash = await hashRecoveryCode(normalized);
  for (const h of hashes) {
    if (constantTimeEquals(h.toLowerCase(), candidateHash)) return h;
  }
  return null;
}

export function computeLockoutUntilMs(failedAttempts: number, nowMs = Date.now()): number {
  if (failedAttempts < MAX_FAILED_ATTEMPTS) return 0;
  const tier = Math.min(4, Math.max(0, failedAttempts - MAX_FAILED_ATTEMPTS));
  return nowMs + BASE_LOCKOUT_MS * (1 << tier);
}

// Browser-local storage for TOTP secret (never uploaded to Firestore or included in JSON exports).
const secretKey = (uid: string) => `wv_totp_secret_${uid}`;
export function getLocalTotpSecret(uid: string): string | null {
  try {
    return localStorage.getItem(secretKey(uid));
  } catch {
    return null;
  }
}
export function saveLocalTotpSecret(uid: string, secret: string): void {
  localStorage.setItem(secretKey(uid), secret);
}
export function clearLocalTotpSecret(uid: string): void {
  localStorage.removeItem(secretKey(uid));
}
