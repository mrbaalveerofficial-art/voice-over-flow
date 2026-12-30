// Voice Over Flow — Cloudflare Pages advanced-mode worker.
// Static site is served unchanged via env.ASSETS; only /api/oauth-token is handled here.
// Secrets come from Cloudflare environment variables (GOOGLE_CLIENT_ID,
// GOOGLE_CLIENT_SECRET) set in the dashboard — never hardcode them here.

const CORS = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Methods': 'GET, POST, OPTIONS',
  'Access-Control-Allow-Headers': 'Content-Type',
};

function json(obj, status) {
  return new Response(JSON.stringify(obj), {
    status: status || 200,
    headers: {
      'Content-Type': 'application/json',
      'Cache-Control': 'no-store',
      ...CORS,
    },
  });
}

// Durable storage helper: uses Cloudflare KV binding (env.VOF_KV) when configured
// so OAuth polling, support tickets, and rate limits work consistently across all PoPs.
// Falls back to caches.default when VOF_KV is not yet bound in Cloudflare dashboard.
async function kvPut(env, key, valueStr, ttlSeconds) {
  if (env && env.VOF_KV && typeof env.VOF_KV.put === 'function') {
    await env.VOF_KV.put(key, valueStr, { expirationTtl: Math.max(60, ttlSeconds || 600) });
    return 'kv';
  }
  const resp = new Response(valueStr, {
    headers: {
      'Content-Type': 'application/json',
      'Cache-Control': 'public, max-age=' + Math.max(60, ttlSeconds || 600),
    },
  });
  await caches.default.put(new Request('https://voiceoverflow.pages.dev/__store/' + encodeURIComponent(key)), resp);
  return 'cache';
}
async function kvGet(env, key) {
  if (env && env.VOF_KV && typeof env.VOF_KV.get === 'function') {
    return await env.VOF_KV.get(key);
  }
  const hit = await caches.default.match(new Request('https://voiceoverflow.pages.dev/__store/' + encodeURIComponent(key)));
  return hit ? await hit.text() : null;
}
async function kvDel(env, key) {
  if (env && env.VOF_KV && typeof env.VOF_KV.delete === 'function') {
    await env.VOF_KV.delete(key);
    return;
  }
  await caches.default.delete(new Request('https://voiceoverflow.pages.dev/__store/' + encodeURIComponent(key)));
}

function isNewerVersion(latest, current) {
  if (!latest || !current) return false;
  const a = String(latest).split('.').map(x => parseInt(x, 10));
  const b = String(current).split('.').map(x => parseInt(x, 10));
  if (a.some(Number.isNaN) || b.some(Number.isNaN)) return latest !== current;
  const len = Math.max(a.length, b.length);
  for (let i = 0; i < len; i++) {
    const av = a[i] || 0;
    const bv = b[i] || 0;
    if (av !== bv) return av > bv;
  }
  return false;
}

async function handleTokenExchange(request, env) {
  if (!env.GOOGLE_CLIENT_ID || !env.GOOGLE_CLIENT_SECRET) {
    return json({ error: 'server_not_configured', error_description: 'OAuth server setup is not complete yet.' }, 500);
  }
  let body;
  try {
    body = await request.json();
  } catch (e) {
    return json({ error: 'invalid_json' }, 400);
  }
  const code = body && body.code;
  const verifier = body && body.code_verifier;
  const redirectUri = body && body.redirect_uri;
  if (!code || !verifier || !redirectUri) {
    return json({ error: 'missing_parameters', error_description: 'code, code_verifier and redirect_uri are required.' }, 400);
  }
  if (redirectUri !== 'https://voiceoverflow.pages.dev/oauth-callback.html') {
    return json({ error: 'invalid_redirect_uri' }, 400);
  }
  const form = new URLSearchParams({
    code: code,
    client_id: env.GOOGLE_CLIENT_ID,
    client_secret: env.GOOGLE_CLIENT_SECRET,
    redirect_uri: redirectUri,
    grant_type: 'authorization_code',
    code_verifier: verifier,
  });
  let resp;
  try {
    resp = await fetch('https://oauth2.googleapis.com/token', {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      body: form.toString(),
    });
  } catch (e) {
    return json({ error: 'token_endpoint_unreachable' }, 502);
  }
  const text = await resp.text();
  let data;
  try { data = JSON.parse(text); } catch (e) { data = { error: 'bad_token_response' }; }
  return json(data, resp.status);
}

function validState(state) {
  return typeof state === 'string' && /^[A-Za-z0-9_-]{16,128}$/.test(state);
}

async function handleCallbackStore(request, env) {
  let body;
  try {
    body = await request.json();
  } catch (e) {
    return json({ error: 'invalid_json' }, 400);
  }
  const state = body && body.state;
  if (!validState(state)) {
    return json({ error: 'invalid_state' }, 400);
  }
  const code = body && typeof body.code === 'string' ? body.code.slice(0, 2048) : null;
  const err = body && typeof body.error === 'string' ? body.error.slice(0, 256) : null;
  const stored = {
    code: code || null,
    error: (!code && !err) ? 'no_code_returned' : (code ? null : err),
    state: state,
  };
  const backend = await kvPut(env, 'oauth:' + state, JSON.stringify(stored), 600);
  return json({ ok: true, store: backend });
}

async function handleOAuthResult(request, env) {
  const url = new URL(request.url);
  const state = url.searchParams.get('state') || '';
  if (!validState(state)) {
    return json({ error: 'invalid_state' }, 400);
  }
  const raw = await kvGet(env, 'oauth:' + state);
  if (!raw) {
    return json({ pending: true }, 404);
  }
  let data;
  try { data = JSON.parse(raw); } catch (e) { data = { error: 'corrupt_oauth_state' }; }
  await kvDel(env, 'oauth:' + state);
  return json(data);
}

async function handleLockCheck(request, env) {
  let body = {};
  try { body = await request.json(); } catch (e) { body = {}; }
  const rawAction = body && typeof body.action === 'string' ? body.action.trim() : 'lock';
  const action = /^[A-Za-z0-9_-]{1,32}$/.test(rawAction) ? rawAction : 'lock';
  const g = await guardBody(request, env, body, action, 'lock', 120);
  if (g.error) return g.error;
  return json({ ok: true, action, signed: g.signed,
    server_time: new Date().toISOString() });
}

function handleAppConfig(request, env) {
  const url = new URL(request.url);
  return json({
    ok: true,
    maintenance: env.APP_MAINTENANCE === '1',
    ads: env.APP_ADS !== '0',
    message: env.APP_MESSAGE || '',
    latest_version: env.APP_LATEST_VERSION || '1.0',
    premium_message: env.APP_PREMIUM_MESSAGE || '',
    ads_publisher: env.ADS_PUBLISHER || '',
    assistant_route: 'gemini-user-key-or-own-agent',
    your_version: url.searchParams.get('version') || '',
    server_time: new Date().toISOString(),
  });
}
function handleVersionCheck(request, env) {
  const url = new URL(request.url);
  const latest = env.APP_LATEST_VERSION || '1.0';
  const yours = (url.searchParams.get('version') || '').trim();
  return json({ ok: true, latest_version: latest, your_version: yours,
    update_available: isNewerVersion(latest, yours) });
}
async function handleSupportSubmit(request, env) {
  let body = {};
  try { body = await request.json(); } catch (e) { body = {}; }
  const g = await guardBody(request, env, body, 'support-submit', 'support', 10);
  if (g.error) return g.error;
  const email = body && typeof body.email === 'string' ? body.email.trim().slice(0, 120) : '';
  const text = body && typeof body.text === 'string' ? body.text.trim().slice(0, 2000) : '';
  const version = body && typeof body.version === 'string' ? body.version.trim().slice(0, 32) : '';
  if (!text) return json({ error: 'missing_text' }, 400);
  if (email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) return json({ error: 'invalid_email' }, 400);
  const ticket = 'VOF-' + Date.now().toString(36).toUpperCase() + '-' +
    Math.random().toString(36).slice(2, 6).toUpperCase();
  const stored = { ticket, email, text, version, at: new Date().toISOString() };
  const backend = await kvPut(env, 'support:' + ticket, JSON.stringify(stored), 2592000);
  return json({ ok: true, ticket, durable: backend === 'kv' });
}

// ---- v1.0 server system: signed-lite requests, rate limit, audit-safe log ----
async function sha256hex(text) {
  const buf = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(text));
  return [...new Uint8Array(buf)].map(b => b.toString(16).padStart(2, '0')).join('');
}
async function verifyLite(body, action) {
  const install = body && typeof body.install_id === 'string' ? body.install_id : '';
  const ts = body && typeof body.ts === 'number' ? body.ts : 0;
  const sig = body && typeof body.sig === 'string' ? body.sig : '';
  if (!install && !sig) return { ok: true, signed: false, install: '' }; // legacy app
  if (!/^[A-Za-z0-9_-]{8,64}$/.test(install)) return { ok: false, code: 'bad_install_id' };
  if (!ts || Math.abs(Date.now() - ts) > 600000) return { ok: false, code: 'stale_request' };
  const expect = await sha256hex(install + '|' + ts + '|' + action + '|vof1');
  if (sig !== expect) return { ok: false, code: 'bad_signature' };
  return { ok: true, signed: true, install };
}
async function rateLimit(env, install, bucket, limit) {
  if (!install) return true;
  const minute = Math.floor(Date.now() / 60000);
  const k = 'rl:' + bucket + ':' + install + ':' + minute;
  const raw = await kvGet(env, k);
  const count = raw ? parseInt(raw, 10) || 0 : 0;
  if (count >= limit) return false;
  await kvPut(env, k, String(count + 1), 120);
  return true;
}
function errJson(code, message, status) {
  return json({ ok: false, error: code, error_detail: { code, message } }, status || 400);
}
async function auditLog(path, action, install) {
  const ih = install ? (await sha256hex(install)).slice(0, 12) : '';
  console.log(JSON.stringify({ path, action, install: ih, at: new Date().toISOString() }));
}
async function guardBody(request, env, body, action, bucket, limit) {
  const v = await verifyLite(body, action);
  if (!v.ok) return { error: errJson(v.code, 'Request check failed.', 401) };
  if (!(await rateLimit(env, v.install, bucket, limit)))
    return { error: errJson('rate_limited', 'Too many requests. Wait a minute.', 429) };
  await auditLog(new URL(request.url).pathname, action, v.install);
  return { body, signed: v.signed };
}
async function guard(request, env, action, bucket, limit) {
  let body = {};
  try { body = await request.json(); } catch (e) { body = {}; }
  return guardBody(request, env, body, action, bucket, limit);
}
async function handlePremiumStatus(request, env) {
  const g = await guard(request, env, 'premium-status', 'premium', 60);
  if (g.error) return g.error;
  const email = g.body && typeof g.body.email === 'string'
    ? g.body.email.trim().toLowerCase().slice(0, 120) : '';
  const list = (env.PREMIUM_EMAILS || '').toLowerCase().split(',').map(x => x.trim()).filter(Boolean);
  return json({ ok: true, premium: !!email && list.includes(email),
    source: 'server', message: env.APP_PREMIUM_MESSAGE || '',
    server_time: new Date().toISOString() });
}
function handleAdsConfig(env) {
  return json({ ok: true, ads: env.APP_ADS !== '0',
    publisher: env.ADS_PUBLISHER || '', slot: env.ADS_SLOT || '',
    note: 'Live ad money needs AdMob/AdSense setup by founder.',
    server_time: new Date().toISOString() });
}
function handleAssistantRoute(env) {
  return json({ ok: true,
    route: 'gemini-user-key-or-own-agent',
    note: 'AI runs on Google GPU servers with the user free Gemini key; '
      + 'without a key the in-app Own Agent answers locally.',
    model_default: env.GEMINI_MODEL_DEFAULT || 'gemini-2.5-flash',
    server_time: new Date().toISOString() });
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (url.pathname === '/api/health') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'GET') return json({ error: 'method_not_allowed' }, 405);
      return json({ ok: true, service: 'voice-over-flow', time: new Date().toISOString() });
    }
    if (url.pathname === '/api/lock-check') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'POST') return json({ error: 'method_not_allowed' }, 405);
      return handleLockCheck(request, env);
    }
    if (url.pathname === '/api/oauth-token') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'POST') return json({ error: 'method_not_allowed' }, 405);
      return handleTokenExchange(request, env);
    }
    if (url.pathname === '/api/oauth-callback-store') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'POST') return json({ error: 'method_not_allowed' }, 405);
      return handleCallbackStore(request, env);
    }
    if (url.pathname === '/api/oauth-result') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'GET') return json({ error: 'method_not_allowed' }, 405);
      return handleOAuthResult(request, env);
    }
    if (url.pathname === '/api/app-config' || url.pathname === '/api/version-check') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'GET') return json({ error: 'method_not_allowed' }, 405);
      return url.pathname === '/api/app-config'
        ? handleAppConfig(request, env) : handleVersionCheck(request, env);
    }
    if (url.pathname === '/api/premium-status' || url.pathname === '/api/final-check') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'POST') return json({ error: 'method_not_allowed' }, 405);
      return url.pathname === '/api/premium-status'
        ? handlePremiumStatus(request, env) : handleLockCheck(request, env);
    }
    if (url.pathname === '/api/ads-config' || url.pathname === '/api/assistant-route') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'GET') return json({ error: 'method_not_allowed' }, 405);
      return url.pathname === '/api/ads-config'
        ? handleAdsConfig(env) : handleAssistantRoute(env);
    }
    if (url.pathname === '/api/support-submit') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'POST') return json({ error: 'method_not_allowed' }, 405);
      return handleSupportSubmit(request, env);
    }
    return env.ASSETS.fetch(request);
  },
};
