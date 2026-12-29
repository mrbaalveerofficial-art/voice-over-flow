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
    headers: { 'Content-Type': 'application/json', ...CORS },
  });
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
  // Only our own callback may be exchanged through this endpoint.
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
  // Never echo secrets; Google's token/error JSON contains none.
  return json(data, resp.status);
}

// Sign-in return without deep links: the callback page stores the Google
// result under the random state, the app polls for it. One-time read.
function oauthStoreKey(state) {
  return new Request('https://voiceoverflow.pages.dev/oauth-store/' + encodeURIComponent(state));
}
function validState(state) {
  return typeof state === 'string' && /^[A-Za-z0-9_-]{16,128}$/.test(state);
}

async function handleCallbackStore(request) {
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
  const stored = {
    code: (body && body.code) || null,
    error: (body && body.error) || null,
    state: state,
  };
  if (!stored.code && !stored.error) stored.error = 'no_code_returned';
  const resp = new Response(JSON.stringify(stored), {
    headers: {
      'Content-Type': 'application/json',
      'Cache-Control': 'public, max-age=600',
    },
  });
  await caches.default.put(oauthStoreKey(state), resp);
  return json({ ok: true });
}

async function handleOAuthResult(request) {
  const url = new URL(request.url);
  const state = url.searchParams.get('state') || '';
  if (!validState(state)) {
    return json({ error: 'invalid_state' }, 400);
  }
  const key = oauthStoreKey(state);
  const hit = await caches.default.match(key);
  if (!hit) {
    return json({ pending: true }, 404);
  }
  const data = await hit.json();
  await caches.default.delete(key);
  return json(data);
}

// Internet-required gate (Bilal rule 2026-12-26): the app may open offline,
// but locking a script / final enhance needs server approval so ads can run.
// No secrets, no user data stored — just proof of connectivity.
async function handleLockCheck(request) {
  let peek = {};
  try { peek = await request.clone().json(); } catch (e) { peek = {}; }
  const action = peek && typeof peek.action === 'string' ? peek.action.slice(0, 32) : 'lock';
  const g = await guard(request, action, 'lock', 120);
  if (g.error) return g.error;
  return json({ ok: true, action, signed: g.signed,
    server_time: new Date().toISOString() });
}

// v7.0 server systems the app actually calls. Founder-controlled values come
// from Cloudflare env vars (APP_MAINTENANCE, APP_ADS, APP_MESSAGE,
// APP_LATEST_VERSION) set in the dashboard — defaults are safe/live.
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
  const yours = url.searchParams.get('version') || '';
  return json({ ok: true, latest_version: latest, your_version: yours,
    update_available: !!yours && yours !== latest });
}
async function handleSupportSubmit(request) {
  const g = await guard(request, 'support-submit', 'support', 10);
  if (g.error) return g.error;
  const body = g.body;
  const email = body && typeof body.email === 'string' ? body.email.slice(0, 120) : '';
  const text = body && typeof body.text === 'string' ? body.text.slice(0, 2000) : '';
  if (!text) return json({ error: 'missing_text' }, 400);
  const ticket = 'VOF-' + Date.now().toString(36).toUpperCase() + '-' +
    Math.random().toString(36).slice(2, 6).toUpperCase();
  const stored = { ticket, email, text, version: (body && body.version) || '',
    at: new Date().toISOString() };
  const resp = new Response(JSON.stringify(stored), {
    headers: { 'Content-Type': 'application/json',
      'Cache-Control': 'public, max-age=2592000' },
  });
  await caches.default.put(
    new Request('https://voiceoverflow.pages.dev/support/' + ticket), resp);
  return json({ ok: true, ticket });
}


// ---- v1.0 server system: signed-lite requests, rate limit, audit-safe log ----
// No secret in APK: sig = sha256(install_id|ts|action|vof1). This proves the
// request came from app-shaped code and stops casual replay (10-min window);
// real protection stays server-side (founder control, OAuth secret in env).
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
async function rateLimit(install, bucket, limit) {
  if (!install) return true;
  const minute = Math.floor(Date.now() / 60000);
  const key = new Request('https://voiceoverflow.pages.dev/rl/' + bucket + '/'
    + encodeURIComponent(install) + '/' + minute);
  const hit = await caches.default.match(key);
  const count = hit ? parseInt(await hit.text(), 10) || 0 : 0;
  if (count >= limit) return false;
  await caches.default.put(key, new Response(String(count + 1),
    { headers: { 'Cache-Control': 'public, max-age=120' } }));
  return true;
}
function errJson(code, message, status) {
  return json({ ok: false, error: code, error_detail: { code, message } }, status || 400);
}
async function auditLog(path, action, install) {
  // audit-safe: no email, no text, install id hashed
  const ih = install ? (await sha256hex(install)).slice(0, 12) : '';
  console.log(JSON.stringify({ path, action, install: ih, at: new Date().toISOString() }));
}
async function guard(request, action, bucket, limit) {
  let body = {};
  try { body = await request.json(); } catch (e) { body = {}; }
  const v = await verifyLite(body, action);
  if (!v.ok) return { error: errJson(v.code, 'Request check failed.', 401) };
  if (!(await rateLimit(v.install, bucket, limit)))
    return { error: errJson('rate_limited', 'Too many requests. Wait a minute.', 429) };
  await auditLog(new URL(request.url).pathname, action, v.install);
  return { body, signed: v.signed };
}
async function handlePremiumStatus(request, env) {
  const g = await guard(request, 'premium-status', 'premium', 60);
  if (g.error) return g.error;
  // Founder grants premium in-app today; server list can be added via env
  // PREMIUM_EMAILS (comma separated) without app update.
  const email = g.body && typeof g.body.email === 'string'
    ? g.body.email.trim().toLowerCase().slice(0, 120) : '';
  const list = (env.PREMIUM_EMAILS || '').toLowerCase().split(',').map(x => x.trim());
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
      return handleLockCheck(request);
    }
    if (url.pathname === '/api/oauth-token') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'POST') return json({ error: 'method_not_allowed' }, 405);
      return handleTokenExchange(request, env);
    }
    if (url.pathname === '/api/oauth-callback-store') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'POST') return json({ error: 'method_not_allowed' }, 405);
      return handleCallbackStore(request);
    }
    if (url.pathname === '/api/oauth-result') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'GET') return json({ error: 'method_not_allowed' }, 405);
      return handleOAuthResult(request);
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
        ? handlePremiumStatus(request, env) : handleLockCheck(request);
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
      return handleSupportSubmit(request);
    }
    return env.ASSETS.fetch(request);
  },
};
