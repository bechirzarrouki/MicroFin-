// Run against the local Compose stack: node tests/websocket_smoke.mjs
import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';

const form = new URLSearchParams({ grant_type: 'password', client_id: 'microfin-test',
  username: 'demo-admin', password: process.env.MICROFIN_DEMO_PASSWORD ?? 'Demo123!' });
const authResponse = await fetch('http://localhost:8180/realms/microfin/protocol/openid-connect/token', {
  method: 'POST', body: form });
assert.equal(authResponse.status, 200);
const { access_token: token } = await authResponse.json();
const recipientId = 1;
const sourceEventId = randomUUID();
const socket = new WebSocket('ws://localhost:4200/ws');
const result = new Promise((resolve, reject) => {
  const timer = setTimeout(() => reject(new Error('Timed out waiting for STOMP notification')), 15000);
  socket.addEventListener('open', () => socket.send(`CONNECT\naccept-version:1.2\nhost:localhost\nAuthorization:Bearer ${token}\n\n\0`));
  socket.addEventListener('error', reject);
  socket.addEventListener('message', async event => {
    const frame = String(event.data);
    if (frame.startsWith('ERROR')) { clearTimeout(timer); reject(new Error(frame)); return; }
    if (frame.startsWith('CONNECTED')) {
      socket.send(`SUBSCRIBE\nid:test\ndestination:/topic/notifications/${recipientId}\nAuthorization:Bearer ${token}\n\n\0`);
      // Give the broker a moment to register the subscription.
      await new Promise(done => setTimeout(done, 250));
      const response = await fetch('http://localhost:8080/api/notifications', {
        method: 'POST', headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' },
        body: JSON.stringify({ recipientId, type: 'WALLET_UPDATE', title: 'Live test',
          message: 'WebSocket delivery', sourceEventId }) });
      if (response.status !== 201) { clearTimeout(timer); reject(new Error(`Create returned ${response.status}`)); }
    }
    if (frame.startsWith('MESSAGE')) {
      const item = JSON.parse(frame.slice(frame.indexOf('\n\n') + 2).replace(/\0$/, ''));
      if (item.sourceEventId === sourceEventId) { clearTimeout(timer); resolve(item); }
    }
  });
});
try {
  const item = await result;
  assert.equal(item.recipientId, recipientId);
  console.log(`PASS: authenticated STOMP notification ${item.id}`);
} finally { socket.close(); }

const anonymous = new WebSocket('ws://localhost:4200/ws');
await new Promise((resolve, reject) => {
  const timer = setTimeout(() => reject(new Error('Anonymous STOMP connection was not rejected')), 5000);
  const done = () => { clearTimeout(timer); resolve(); };
  anonymous.addEventListener('open', () => anonymous.send('CONNECT\naccept-version:1.2\nhost:localhost\n\n\0'));
  anonymous.addEventListener('message', event => {
    if (String(event.data).startsWith('CONNECTED')) reject(new Error('Anonymous STOMP was accepted'));
    else done();
  });
  anonymous.addEventListener('close', done);
  anonymous.addEventListener('error', done);
});
anonymous.close();
console.log('PASS: anonymous STOMP rejected');
