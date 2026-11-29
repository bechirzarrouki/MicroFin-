import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';

async function token(username) {
  const form = new URLSearchParams({ grant_type: 'password', client_id: 'microfin-test',
    username, password: process.env.MICROFIN_DEMO_PASSWORD ?? 'Demo123!' });
  const response = await fetch('http://localhost:8180/realms/microfin/protocol/openid-connect/token', {
    method: 'POST', body: form });
  assert.equal(response.status, 200);
  return (await response.json()).access_token;
}

function connect(auth, next) {
  const socket = new WebSocket('ws://localhost:4200/ws');
  const promise = new Promise((resolve, reject) => {
    const timer = setTimeout(() => reject(new Error('STOMP check timed out')), 10000);
    socket.addEventListener('open', () => socket.send(
      `CONNECT\naccept-version:1.2\nhost:localhost\nAuthorization:Bearer ${auth}\n\n\0`));
    socket.addEventListener('message', event => {
      const frame = String(event.data);
      if (frame.startsWith('CONNECTED')) next(socket, resolve, reject, timer);
      else if (frame.startsWith('ERROR')) { clearTimeout(timer); resolve({ rejected: true }); }
      else if (frame.startsWith('MESSAGE')) { clearTimeout(timer); resolve({ frame }); }
    });
    socket.addEventListener('close', () => { clearTimeout(timer); resolve({ rejected: true }); });
    socket.addEventListener('error', reject);
  });
  return { socket, promise };
}

const merchant = await token('demo-merchant');
const admin = await token('demo-admin');
const profileResponse = await fetch('http://localhost:8080/api/me/profile', {
  headers: { Authorization: `Bearer ${merchant}` } });
assert.equal(profileResponse.status, 200);
const profile = await profileResponse.json();

const own = connect(merchant, async (socket, resolve, reject, timer) => {
  socket.send(`SUBSCRIBE\nid:own\ndestination:/topic/notifications/${profile.id}\nAuthorization:Bearer ${merchant}\n\n\0`);
  await new Promise(done => setTimeout(done, 250));
  const response = await fetch('http://localhost:8080/api/notifications', {
    method: 'POST', headers: { Authorization: `Bearer ${admin}`, 'Content-Type': 'application/json' },
    body: JSON.stringify({ recipientId: profile.id, type: 'WALLET_UPDATE',
      title: 'Merchant live test', message: 'Own notification', sourceEventId: randomUUID() }) });
  if (response.status !== 201) { clearTimeout(timer); reject(new Error(`Create returned ${response.status}`)); }
});
try {
  const result = await own.promise;
  assert.equal(result.rejected, undefined, 'Own subscription was rejected');
  const item = JSON.parse(result.frame.slice(result.frame.indexOf('\n\n') + 2).replace(/\0$/, ''));
  assert.equal(item.recipientId, profile.id);
} finally { own.socket.close(); }

const foreign = connect(merchant, socket => {
  socket.send(`SUBSCRIBE\nid:foreign\ndestination:/topic/notifications/${profile.id + 1}\nAuthorization:Bearer ${merchant}\n\n\0`);
});
try { assert.equal((await foreign.promise).rejected, true); }
finally { foreign.socket.close(); }

const forged = connect(merchant, socket => {
  socket.send(`SEND\ndestination:/topic/notifications/${profile.id}\ncontent-type:text/plain\n\nforged\0`);
});
try { assert.equal((await forged.promise).rejected, true); }
finally { forged.socket.close(); }

console.log(`PASS: merchant ${profile.id} receives own notifications; foreign subscriptions and SEND rejected`);
