// node --test companions/web/core.test.cjs  (uses the synthetic fixture made by CompanionFixtureTest.kt)
const test = require('node:test');
const assert = require('node:assert');
const fs = require('node:fs');
const path = require('node:path');
require('./duit-core.js');
const { decrypt, summarise, rm, BackupError } = globalThis.DuitCore;
const fixture = fs.readFileSync(path.join(__dirname, '../fixtures/synthetic-sample.duitbackup'), 'utf8');

test('opens a phone-made backup and verifies its checksum', async () => {
  const { payload, integrity } = await decrypt(fixture, 'sample-pass');
  assert.equal(integrity, 'verified');
  const s = summarise(payload);
  assert.equal(s.totalSen, 523450 + 8020 + 1200000); // archived wallet left out
  assert.equal(s.transactions.length, 15);
  assert.equal(s.months.length, 3);
  for (const m of s.months) { assert.equal(m.incomeSen, 450000); assert.equal(m.expenseSen, 120000 + 1550 + 8990); }
  assert.ok(s.transactions.some((t) => t.title === 'Nasi lemak "special"'));
});

test('wrong password and tampering are refused', async () => {
  await assert.rejects(decrypt(fixture, 'wrong-pass'), BackupError);
  const j = JSON.parse(fixture); j.iterations = 150001; // AAD covers the header
  await assert.rejects(decrypt(JSON.stringify(j), 'sample-pass'), BackupError);
  await assert.rejects(decrypt('{"magic":"x"}', 'p'), /header/);
});

test('ringgit formatting uses integer sen', () => {
  assert.equal(rm(173147000), 'RM1,731,470.00');
  assert.equal(rm(-5), '-RM0.05');
});
