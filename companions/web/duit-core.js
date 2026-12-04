// duit. companion core: opens an encrypted .duitbackup in the browser and summarises it.
// Same format as BackupCryptoEngine.kt: PBKDF2-HMAC-SHA256 -> AES-256-GCM, AAD = header fields.
// Nothing leaves the page: no network calls, no storage.
// Classic script (not a module) so index.html also works when opened straight from disk.
(function (root) {
'use strict';

const MAGIC = 'DUIT_ENCRYPTED_BACKUP';
const MAX_BYTES = 32 * 1024 * 1024;
const MAX_SCHEMA = 21;

class BackupError extends Error {}

const b64 = (s) => Uint8Array.from(atob(s), (c) => c.charCodeAt(0));
const hex = (buf) => [...new Uint8Array(buf)].map((b) => b.toString(16).padStart(2, '0')).join('');

/** Validates the envelope exactly like inspectEnvelope() on the phone. */
function inspect(text) {
  if (text.length > MAX_BYTES) throw new BackupError('This file is larger than 32 MB, so it is not a duit. backup.');
  let j;
  try { j = JSON.parse(text); } catch { throw new BackupError('File is not a valid duit. backup.'); }
  if (j.magic !== MAGIC) throw new BackupError('Unrecognized backup file header.');
  if (j.formatVersion !== 1) throw new BackupError(`Unsupported backup format version: ${j.formatVersion}.`);
  if (!(j.dbSchemaVersion >= 1 && j.dbSchemaVersion <= MAX_SCHEMA)) throw new BackupError(`This backup is from a newer duit. (schema ${j.dbSchemaVersion}). Update the companion.`);
  if (j.kdf !== 'PBKDF2WithHmacSHA256' || j.cipher !== 'AES/GCM/NoPadding') throw new BackupError('Unsupported backup cipher.');
  if (!(j.iterations >= 10000 && j.iterations <= 1000000)) throw new BackupError('Invalid backup key derivation parameters.');
  const salt = b64(j.saltB64), iv = b64(j.ivB64), ct = b64(j.ciphertextB64);
  if (salt.length !== 16 || iv.length !== 12 || ct.length <= 16) throw new BackupError('Backup is missing parts or truncated.');
  return { ...j, salt, iv, ct };
}

/** Returns { payload, integrity } where integrity is 'verified' or 'gcm-only'. Throws BackupError on a wrong password. */
async function decrypt(text, password, subtle = globalThis.crypto.subtle) {
  if (!password) throw new BackupError('Please enter the backup password.');
  const h = inspect(text);
  const enc = new TextEncoder();
  const base = await subtle.importKey('raw', enc.encode(password), 'PBKDF2', false, ['deriveKey']);
  const key = await subtle.deriveKey({ name: 'PBKDF2', hash: 'SHA-256', salt: h.salt, iterations: h.iterations }, base, { name: 'AES-GCM', length: 256 }, false, ['decrypt']);
  const aad = enc.encode(`${MAGIC}|${h.formatVersion}|${h.dbSchemaVersion}|${h.kdf}|${h.iterations}`);
  let plain;
  try {
    plain = await subtle.decrypt({ name: 'AES-GCM', iv: h.iv, additionalData: aad, tagLength: 128 }, key, h.ct);
  } catch {
    throw new BackupError('Incorrect backup password or corrupted backup file.');
  }
  const wrapper = new TextDecoder().decode(plain);
  // The phone hashes the payload text exactly as written; check it on that same text, not a re-serialisation.
  const m = /^\{"sha256":"([0-9a-f]{64})","payload":/.exec(wrapper);
  let integrity = 'gcm-only';
  if (m && wrapper.endsWith('}')) {
    const raw = wrapper.slice(m[0].length, -1);
    if (hex(await subtle.digest('SHA-256', enc.encode(raw))) !== m[1]) throw new BackupError('Backup integrity checksum mismatch.');
    integrity = 'verified';
  }
  const w = JSON.parse(wrapper);
  if (!w.payload || typeof w.payload !== 'object') throw new BackupError('Backup payload content is missing.');
  return { payload: w.payload, integrity, createdAtEpochMs: h.createdAtEpochMs };
}

const sen = (v) => (Number.isSafeInteger(v) ? v : 0);

/** Read-only summary. Money stays in integer sen. */
function summarise(payload, now = Date.now()) {
  const L = payload.ledger || {};
  const wallets = (L.wallets || []).map((w) => ({ id: w.id, name: String(w.name ?? ''), type: String(w.type ?? ''), balanceSen: sen(w.balanceSen), archived: !!w.isArchived, inTotal: w.isIncludedInTotalBalance !== false }));
  const byId = new Map(wallets.map((w) => [w.id, w]));
  const transactions = (L.transactions || []).map((t) => ({
    id: t.id, type: String(t.type ?? ''), amountSen: sen(t.amountSen), category: String(t.category ?? ''), title: String(t.title ?? ''),
    at: Number(t.occurredAtEpochMs) || 0, wallet: byId.get(t.walletId)?.name ?? '?', target: t.targetWalletId != null ? byId.get(t.targetWalletId)?.name ?? '?' : null,
  })).sort((a, b) => b.at - a.at);
  const totalSen = wallets.filter((w) => !w.archived && w.inTotal).reduce((s, w) => s + w.balanceSen, 0);
  const months = new Map();
  for (const t of transactions) {
    if (t.type !== 'INCOME' && t.type !== 'EXPENSE') continue; // transfers are not income or spending
    const d = new Date(t.at);
    const k = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
    const m = months.get(k) || { month: k, incomeSen: 0, expenseSen: 0, categories: {} };
    if (t.type === 'INCOME') m.incomeSen += t.amountSen;
    else { m.expenseSen += t.amountSen; m.categories[t.category] = (m.categories[t.category] || 0) + t.amountSen; }
    months.set(k, m);
  }
  return { wallets, transactions, totalSen, months: [...months.values()].sort((a, b) => b.month.localeCompare(a.month)), now };
}

/** RM formatting from sen without floating point. */
function rm(s) {
  const neg = s < 0, a = Math.abs(s);
  const whole = Math.floor(a / 100).toString().replace(/\B(?=(\d{3})+(?!\d))/g, ',');
  return `${neg ? '-' : ''}RM${whole}.${String(a % 100).padStart(2, '0')}`;
}

root.DuitCore = { MAGIC, BackupError, inspect, decrypt, summarise, rm };
})(typeof window !== 'undefined' ? window : globalThis);
