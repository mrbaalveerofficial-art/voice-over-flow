// Voice Over Flow — Cloudflare Pages advanced-mode worker.
// Static site is served unchanged via env.ASSETS; only /api/oauth-token is handled here.
// Secrets come from Cloudflare environment variables (GOOGLE_CLIENT_ID,
// GOOGLE_CLIENT_SECRET) set in the dashboard — never hardcode them here.

const CORS = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Methods': 'GET, POST, OPTIONS',
  'Access-Control-Allow-Headers': 'Content-Type, Authorization',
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

async function handleAppConfig(request, env) {
  const url = new URL(request.url);
  let live = {};
  try {
    const raw = await kvGet(env, 'live_config');
    if (raw) live = JSON.parse(raw) || {};
  } catch (e) { live = {}; }
  const extraAliases = (live.extra_aliases && typeof live.extra_aliases === 'object')
    ? live.extra_aliases : {};
  const disabledFeatures = Array.isArray(live.disabled_features)
    ? live.disabled_features.filter(x => typeof x === 'string') : [];
  return json({
    ok: true,
    maintenance: live.maintenance !== undefined ? !!live.maintenance : (env.APP_MAINTENANCE === '1'),
    ads: live.ads !== undefined ? !!live.ads : (env.APP_ADS !== '0'),
    message: typeof live.message === 'string' ? live.message : (env.APP_MESSAGE || ''),
    latest_version: typeof live.latest_version === 'string' ? live.latest_version : (env.APP_LATEST_VERSION || '1.0'),
    min_version: typeof live.min_version === 'string' ? live.min_version : (env.APP_MIN_VERSION || '1.0'),
    premium_message: typeof live.premium_message === 'string' ? live.premium_message : (env.APP_PREMIUM_MESSAGE || ''),
    ads_publisher: typeof live.ads_publisher === 'string' ? live.ads_publisher : (env.ADS_PUBLISHER || ''),
    assistant_route: 'gemini-user-key-or-own-agent',
    // Live hot-fix rules (applied safely without APK update; strictly bounded on device)
    whisper_hindi_mode: (live.whisper_hindi_mode === 'hi' || live.whisper_hindi_mode === 'ur' || live.whisper_hindi_mode === 'auto')
      ? live.whisper_hindi_mode : (env.WHISPER_HINDI_MODE || 'ur'),
    pass_threshold: typeof live.pass_threshold === 'number' ? live.pass_threshold : 0.50,
    no_end_pass_threshold: typeof live.no_end_pass_threshold === 'number' ? live.no_end_pass_threshold : 0.68,
    filler_penalty: typeof live.filler_penalty === 'number' ? live.filler_penalty : 0.35,
    silence_stop_ms: typeof live.silence_stop_ms === 'number' ? live.silence_stop_ms : 1900,
    noise_mult: typeof live.noise_mult === 'number' ? live.noise_mult : 1.0,
    extra_aliases: extraAliases,
    disabled_features: disabledFeatures,
    config_revision: typeof live.config_revision === 'number' ? live.config_revision : 1,
    otp_enabled: otpEnabled(env),
    otp_sender: otpSenderEmail(env),
    your_version: url.searchParams.get('version') || '',
    server_time: new Date().toISOString(),
  });
}
async function handleAdminConfigUpdate(request, env) {
  if (!env.OWNER_ADMIN_TOKEN || env.OWNER_ADMIN_TOKEN.length < 16) {
    return json({ error: 'admin_not_configured' }, 503);
  }
  const auth = request.headers.get('Authorization') || '';
  if (auth !== 'Bearer ' + env.OWNER_ADMIN_TOKEN) {
    return json({ error: 'unauthorized' }, 401);
  }
  let body = {};
  try { body = await request.json(); } catch (e) { return json({ error: 'invalid_json' }, 400); }
  let cur = {};
  try { const raw = await kvGet(env, 'live_config'); if (raw) cur = JSON.parse(raw) || {}; } catch (e) {}
  const next = { ...cur };
  if (typeof body.maintenance === 'boolean') next.maintenance = body.maintenance;
  if (typeof body.ads === 'boolean') next.ads = body.ads;
  if (typeof body.message === 'string') next.message = body.message.slice(0, 300);
  if (typeof body.latest_version === 'string') next.latest_version = body.latest_version.slice(0, 16);
  if (typeof body.min_version === 'string') next.min_version = body.min_version.slice(0, 16);
  if (body.whisper_hindi_mode === 'ur' || body.whisper_hindi_mode === 'hi' || body.whisper_hindi_mode === 'auto')
    next.whisper_hindi_mode = body.whisper_hindi_mode;
  if (typeof body.pass_threshold === 'number')
    next.pass_threshold = Math.max(0.35, Math.min(0.75, body.pass_threshold));
  if (typeof body.no_end_pass_threshold === 'number')
    next.no_end_pass_threshold = Math.max(0.50, Math.min(0.90, body.no_end_pass_threshold));
  if (typeof body.filler_penalty === 'number')
    next.filler_penalty = Math.max(0.0, Math.min(1.0, body.filler_penalty));
  if (typeof body.silence_stop_ms === 'number')
    next.silence_stop_ms = Math.max(1000, Math.min(5000, Math.round(body.silence_stop_ms)));
  if (typeof body.noise_mult === 'number')
    next.noise_mult = Math.max(0.6, Math.min(1.8, body.noise_mult));
  if (body.extra_aliases && typeof body.extra_aliases === 'object' && !Array.isArray(body.extra_aliases))
    next.extra_aliases = body.extra_aliases;
  if (Array.isArray(body.disabled_features))
    next.disabled_features = body.disabled_features.filter(x => typeof x === 'string').slice(0, 32);
  next.config_revision = (typeof cur.config_revision === 'number' ? cur.config_revision : 1) + 1;
  next.updated_at = new Date().toISOString();
  const backend = await kvPut(env, 'live_config', JSON.stringify(next), 31536000);
  return json({ ok: true, durable: backend === 'kv', config: next });
}
function isSafeHttpsUrl(u) {
  if (typeof u !== 'string') return false;
  const s = u.trim();
  if (!s) return false;
  try {
    const parsed = new URL(s);
    return parsed.protocol === 'https:' && parsed.hostname.includes('.');
  } catch (e) { return false; }
}
function isSafePlayUrl(u) {
  if (typeof u !== 'string') return false;
  const s = u.trim();
  if (!s) return false;
  if (s.startsWith('market://')) return s.length > 12;
  try {
    const parsed = new URL(s);
    return parsed.protocol === 'https:'
      && (parsed.hostname === 'play.google.com' || parsed.hostname.endsWith('.play.google.com'));
  } catch (e) { return false; }
}
async function getVersionConfig(env) {
  let saved = {};
  try {
    const raw = await kvGet(env, 'version_config');
    if (raw) saved = JSON.parse(raw) || {};
  } catch (e) { saved = {}; }
  const envLatest = parseInt((env && env.APP_LATEST_VERSION_CODE) || '41', 10) || 41;
  const envMin = parseInt((env && env.APP_MIN_VERSION_CODE) || '1', 10) || 1;
  const latestVersionCode = typeof saved.latestVersionCode === 'number' && saved.latestVersionCode >= 1
    ? Math.round(saved.latestVersionCode) : envLatest;
  const rawMin = typeof saved.minSupportedVersionCode === 'number' && saved.minSupportedVersionCode >= 1
    ? Math.round(saved.minSupportedVersionCode) : envMin;
  const minSupportedVersionCode = Math.min(latestVersionCode, rawMin);
  const updateUrl = typeof saved.updateUrl === 'string' && isSafeHttpsUrl(saved.updateUrl)
    ? saved.updateUrl.trim()
    : (isSafeHttpsUrl(env && env.APP_UPDATE_URL) ? env.APP_UPDATE_URL.trim() : '');
  const playStoreUrl = typeof saved.playStoreUrl === 'string' && isSafePlayUrl(saved.playStoreUrl)
    ? saved.playStoreUrl.trim()
    : (isSafePlayUrl(env && env.APP_PLAY_STORE_URL) ? env.APP_PLAY_STORE_URL.trim() : '');
  const updateMessageHi = typeof saved.updateMessageHi === 'string' && saved.updateMessageHi.trim()
    ? saved.updateMessageHi.trim().slice(0, 500)
    : ((env && env.APP_UPDATE_MESSAGE_HI) || 'नए सुधार और बेहतर आवाज़ क्वालिटी के लिए ऐप अपडेट करें।');
  const updateMessageEn = typeof saved.updateMessageEn === 'string' && saved.updateMessageEn.trim()
    ? saved.updateMessageEn.trim().slice(0, 500)
    : ((env && env.APP_UPDATE_MESSAGE_EN) || 'Update the app for new fixes and improved voice quality.');
  const forceUpdate = saved.forceUpdate !== undefined ? !!saved.forceUpdate : ((env && env.APP_FORCE_UPDATE) === '1');
  return {
    latestVersionCode,
    minSupportedVersionCode,
    updateUrl,
    playStoreUrl,
    updateMessageHi,
    updateMessageEn,
    forceUpdate,
    latest_version: (env && env.APP_LATEST_VERSION) || '1.0',
    updatedAt: saved.updatedAt || '',
  };
}
async function handleVersionCheck(request, env) {
  const url = new URL(request.url);
  const cfg = await getVersionConfig(env);
  const yours = (url.searchParams.get('version') || '').trim();
  const vcRaw = url.searchParams.get('versionCode') || url.searchParams.get('vc') || '0';
  const yourVersionCode = parseInt(vcRaw, 10) || 0;
  const lang = (url.searchParams.get('lang') || 'en').trim().toLowerCase();
  const updateAvailable = yourVersionCode > 0
    ? yourVersionCode < cfg.latestVersionCode
    : isNewerVersion(cfg.latest_version, yours);
  const mustUpdate = updateAvailable && (cfg.forceUpdate
    || (yourVersionCode > 0 && yourVersionCode < cfg.minSupportedVersionCode));
  const updateMessage = lang.startsWith('hi') ? cfg.updateMessageHi : cfg.updateMessageEn;
  return json({
    ok: true,
    latest_version: cfg.latest_version,
    your_version: yours,
    yourVersionCode,
    latestVersionCode: cfg.latestVersionCode,
    minSupportedVersionCode: cfg.minSupportedVersionCode,
    updateUrl: cfg.updateUrl,
    playStoreUrl: cfg.playStoreUrl,
    updateMessage,
    updateMessageHi: cfg.updateMessageHi,
    updateMessageEn: cfg.updateMessageEn,
    forceUpdate: cfg.forceUpdate,
    mustUpdate,
    update_available: updateAvailable,
    updatedAt: cfg.updatedAt,
    server_time: new Date().toISOString(),
  });
}
async function handleAdminVersionConfig(request, env) {
  const actor = await verifyRole(request, env, false);
  if (!actor) return json({ ok: false, error: 'unauthorized_owner_only' }, 401);
  if (request.method === 'GET') {
    const cfg = await getVersionConfig(env);
    return json({ ok: true, config: cfg, server_time: new Date().toISOString() });
  }
  let body = {};
  try { body = await request.json(); } catch (e) { return json({ ok: false, error: 'invalid_json' }, 400); }
  const cur = await getVersionConfig(env);
  const latestVersionCode = body.latestVersionCode !== undefined
    ? Math.max(1, Math.min(1000000, Math.round(Number(body.latestVersionCode) || cur.latestVersionCode)))
    : cur.latestVersionCode;
  const rawMin = body.minSupportedVersionCode !== undefined
    ? Math.max(1, Math.round(Number(body.minSupportedVersionCode) || cur.minSupportedVersionCode))
    : cur.minSupportedVersionCode;
  const minSupportedVersionCode = Math.min(latestVersionCode, rawMin);
  let updateUrl = cur.updateUrl;
  if (typeof body.updateUrl === 'string') {
    const u = body.updateUrl.trim();
    if (u && !isSafeHttpsUrl(u)) return json({ ok: false, error: 'invalid_update_url_https_required' }, 400);
    updateUrl = u;
  }
  let playStoreUrl = cur.playStoreUrl;
  if (typeof body.playStoreUrl === 'string') {
    const p = body.playStoreUrl.trim();
    if (p && !isSafePlayUrl(p)) return json({ ok: false, error: 'invalid_play_store_url' }, 400);
    playStoreUrl = p;
  }
  const updateMessageHi = typeof body.updateMessageHi === 'string'
    ? body.updateMessageHi.trim().slice(0, 500) : cur.updateMessageHi;
  const updateMessageEn = typeof body.updateMessageEn === 'string'
    ? body.updateMessageEn.trim().slice(0, 500) : cur.updateMessageEn;
  const forceUpdate = typeof body.forceUpdate === 'boolean' ? body.forceUpdate : cur.forceUpdate;
  const next = {
    latestVersionCode,
    minSupportedVersionCode,
    updateUrl,
    playStoreUrl,
    updateMessageHi,
    updateMessageEn,
    forceUpdate,
    updatedAt: new Date().toISOString(),
    updatedBy: actor.email,
  };
  const backend = await kvPut(env, 'version_config', JSON.stringify(next), 31536000);
  return json({ ok: true, durable: backend === 'kv', config: next });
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
  try {
    const rawIdx = await kvGet(env, 'support_index');
    const idx = rawIdx ? JSON.parse(rawIdx) : [];
    const list = Array.isArray(idx) ? idx : [];
    list.unshift(stored);
    await kvPut(env, 'support_index', JSON.stringify(list.slice(0, 100)), 31536000);
  } catch (e) {}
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
function ownerEmail(env) {
  return ((env && env.OWNER_EMAIL) || 'mrbaalveerofficial@gmail.com').trim().toLowerCase();
}
function isValidEmailStr(e) {
  return typeof e === 'string' && /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(e.trim()) && e.trim().length <= 120;
}
function bearerToken(request) {
  const auth = request.headers.get('Authorization') || '';
  if (!auth.startsWith('Bearer ')) return '';
  return auth.slice(7).trim();
}
async function verifyGoogleUser(token) {
  if (!token || token.length < 16) return null;
  try {
    const r = await fetch('https://openidconnect.googleapis.com/v1/userinfo', {
      headers: { Authorization: 'Bearer ' + token },
    });
    if (!r || !r.ok) return null;
    const info = await r.json();
    if (!info || info.email_verified !== true || !isValidEmailStr(info.email)) return null;
    return info.email.trim().toLowerCase();
  } catch (e) {
    return null;
  }
}
async function getManagersList(env) {
  try {
    const raw = await kvGet(env, 'managers_list');
    const parsed = raw ? JSON.parse(raw) : [];
    if (!Array.isArray(parsed)) return [];
    const owner = ownerEmail(env);
    const seen = new Set();
    const out = [];
    for (const x of parsed) {
      if (typeof x !== 'string') continue;
      const norm = x.trim().toLowerCase();
      if (!isValidEmailStr(norm) || norm === owner || seen.has(norm)) continue;
      seen.add(norm);
      out.push(norm);
    }
    return out;
  } catch (e) {
    return [];
  }
}
async function getServerPremiumMap(env) {
  try {
    const raw = await kvGet(env, 'server_premium_map');
    const parsed = raw ? JSON.parse(raw) : {};
    return parsed && typeof parsed === 'object' && !Array.isArray(parsed) ? parsed : {};
  } catch (e) {
    return {};
  }
}
async function verifyRole(request, env, allowManager) {
  const tok = bearerToken(request);
  if (!tok) return null;
  if (env && env.OWNER_ADMIN_TOKEN && env.OWNER_ADMIN_TOKEN.length >= 16 && tok === env.OWNER_ADMIN_TOKEN) {
    return { role: 'owner', email: ownerEmail(env), via: 'token' };
  }
  const email = await verifyGoogleUser(tok);
  if (!email) return null;
  if (email === ownerEmail(env)) {
    return { role: 'owner', email, via: 'google' };
  }
  if (allowManager) {
    const mgrs = await getManagersList(env);
    if (mgrs.includes(email)) {
      return { role: 'manager', email, via: 'google' };
    }
  }
  return null;
}
async function handleManagerStatus(request, env) {
  const g = await guard(request, env, 'manager-status', 'manager', 60);
  if (g.error) return g.error;
  const tok = bearerToken(request);
  const email = await verifyGoogleUser(tok);
  if (!email) {
    // Never reveal manager emails or trust unverified local email claims
    return json({ ok: true, is_manager: false, is_owner: false, verified: false,
      server_time: new Date().toISOString() });
  }
  const owner = ownerEmail(env);
  if (email === owner) {
    return json({ ok: true, is_manager: false, is_owner: true, verified: true,
      email, server_time: new Date().toISOString() });
  }
  const mgrs = await getManagersList(env);
  return json({ ok: true, is_manager: mgrs.includes(email), is_owner: false, verified: true,
    email, server_time: new Date().toISOString() });
}
async function handleAdminManagers(request, env) {
  const actor = await verifyRole(request, env, false);
  if (!actor) return json({ ok: false, error: 'unauthorized_owner_only' }, 401);
  if (request.method === 'GET') {
    const managers = await getManagersList(env);
    return json({ ok: true, managers, owner: ownerEmail(env),
      server_time: new Date().toISOString() });
  }
  let body = {};
  try { body = await request.json(); } catch (e) { return json({ ok: false, error: 'invalid_json' }, 400); }
  const action = body && typeof body.action === 'string' ? body.action.trim().toLowerCase() : '';
  const target = body && typeof body.email === 'string' ? body.email.trim().toLowerCase() : '';
  if (!isValidEmailStr(target)) return json({ ok: false, error: 'invalid_email' }, 400);
  if (target === ownerEmail(env)) return json({ ok: false, error: 'cannot_modify_owner' }, 400);
  const cur = await getManagersList(env);
  let next = cur;
  if (action === 'add') {
    if (!cur.includes(target)) {
      if (cur.length >= 50) return json({ ok: false, error: 'manager_limit_reached' }, 400);
      next = [...cur, target];
    }
  } else if (action === 'remove') {
    next = cur.filter(x => x !== target);
  } else {
    return json({ ok: false, error: 'invalid_action' }, 400);
  }
  const backend = await kvPut(env, 'managers_list', JSON.stringify(next), 31536000);
  return json({ ok: true, managers: next, durable: backend === 'kv',
    server_time: new Date().toISOString() });
}
async function handleAdminPremium(request, env) {
  const actor = await verifyRole(request, env, true);
  if (!actor) return json({ ok: false, error: 'unauthorized' }, 401);
  let body = {};
  try { body = await request.json(); } catch (e) { return json({ ok: false, error: 'invalid_json' }, 400); }
  const target = body && typeof body.email === 'string' ? body.email.trim().toLowerCase() : '';
  if (!isValidEmailStr(target)) return json({ ok: false, error: 'invalid_email' }, 400);
  const revoke = body.revoke === true;
  const lifetime = body.lifetime === true;
  if (actor.role === 'manager' && (revoke || lifetime)) {
    return json({ ok: false, error: 'owner_only_action' }, 403);
  }
  const map = await getServerPremiumMap(env);
  const now = Date.now();
  if (revoke) {
    delete map[target];
  } else if (lifetime) {
    map[target] = { until: -1, by: actor.email, at: new Date(now).toISOString() };
  } else {
    const months = Math.max(1, Math.min(12, Math.round(Number(body.months) || 1)));
    const existing = map[target] && typeof map[target].until === 'number' ? map[target].until : 0;
    const base = existing === -1 ? -1 : Math.max(now, existing);
    const until = base === -1 ? -1 : base + months * 30 * 24 * 3600 * 1000;
    map[target] = { until, by: actor.email, at: new Date(now).toISOString() };
  }
  const backend = await kvPut(env, 'server_premium_map', JSON.stringify(map), 31536000);
  return json({ ok: true, email: target, entry: map[target] || null,
    revoked: revoke, durable: backend === 'kv',
    server_time: new Date().toISOString() });
}
async function getRepliesFor(env, email) {
  try {
    const raw = await kvGet(env, 'support_replies:' + email);
    const parsed = raw ? JSON.parse(raw) : [];
    return Array.isArray(parsed) ? parsed : [];
  } catch (e) {
    return [];
  }
}
async function handleAdminSupport(request, env) {
  const actor = await verifyRole(request, env, true);
  if (!actor) return json({ ok: false, error: 'unauthorized' }, 401);
  let tickets = [];
  try {
    const raw = await kvGet(env, 'support_index');
    const parsed = raw ? JSON.parse(raw) : [];
    tickets = Array.isArray(parsed) ? parsed : [];
  } catch (e) {}
  const byEmail = {};
  for (const t of tickets.slice(0, 60)) {
    if (!t || !t.email || !isValidEmailStr(t.email)) continue;
    const em = t.email.trim().toLowerCase();
    if (!byEmail[em]) byEmail[em] = [];
    byEmail[em].push({ id: t.ticket || '', from: em, text: String(t.text || ''), team: false, at: t.at || '' });
  }
  const emails = Object.keys(byEmail).slice(0, 30);
  const threads = [];
  for (const em of emails) {
    const replies = await getRepliesFor(env, em);
    const msgs = [...byEmail[em].reverse(), ...replies].slice(-60);
    threads.push({ email: em, messages: msgs });
  }
  return json({ ok: true, role: actor.role, threads, server_time: new Date().toISOString() });
}
async function handleAdminSupportReply(request, env) {
  const actor = await verifyRole(request, env, true);
  if (!actor) return json({ ok: false, error: 'unauthorized' }, 401);
  let body = {};
  try { body = await request.json(); } catch (e) { return json({ ok: false, error: 'invalid_json' }, 400); }
  const target = body && typeof body.email === 'string' ? body.email.trim().toLowerCase() : '';
  const text = body && typeof body.text === 'string' ? body.text.trim().slice(0, 2000) : '';
  if (!isValidEmailStr(target)) return json({ ok: false, error: 'invalid_email' }, 400);
  if (!text) return json({ ok: false, error: 'missing_text' }, 400);
  const replies = await getRepliesFor(env, target);
  const msg = {
    id: 'R-' + Date.now().toString(36).toUpperCase() + '-' + Math.random().toString(36).slice(2, 5).toUpperCase(),
    from: actor.role,
    text,
    team: true,
    at: new Date().toISOString(),
  };
  replies.push(msg);
  const backend = await kvPut(env, 'support_replies:' + target, JSON.stringify(replies.slice(-50)), 2592000);
  return json({ ok: true, message: msg, durable: backend === 'kv' });
}
async function handleMySupport(request, env) {
  const g = await guard(request, env, 'my-support', 'support', 30);
  if (g.error) return g.error;
  const email = await verifyGoogleUser(bearerToken(request));
  if (!email) return json({ ok: false, error: 'google_signin_required' }, 401);
  const replies = await getRepliesFor(env, email);
  return json({ ok: true, email, replies, server_time: new Date().toISOString() });
}
async function handlePremiumStatus(request, env) {
  const g = await guard(request, env, 'premium-status', 'premium', 60);
  if (g.error) return g.error;
  const email = g.body && typeof g.body.email === 'string'
    ? g.body.email.trim().toLowerCase().slice(0, 120) : '';
  const list = (env.PREMIUM_EMAILS || '').toLowerCase().split(',').map(x => x.trim()).filter(Boolean);
  let active = !!email && list.includes(email);
  let until = active ? -1 : 0;
  if (email && !active) {
    const map = await getServerPremiumMap(env);
    const entry = map[email];
    if (entry && typeof entry.until === 'number') {
      if (entry.until === -1 || entry.until > Date.now()) {
        active = true;
        until = entry.until;
      }
    }
  }
  return json({ ok: true, premium: active, until,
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
    if (url.pathname === '/api/admin/config') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'POST') return json({ error: 'method_not_allowed' }, 405);
      return handleAdminConfigUpdate(request, env);
    }
    if (url.pathname === '/api/admin/version-config') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'GET' && request.method !== 'POST')
        return json({ error: 'method_not_allowed' }, 405);
      return handleAdminVersionConfig(request, env);
    }
    if (url.pathname === '/api/manager-status') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'POST') return json({ error: 'method_not_allowed' }, 405);
      return handleManagerStatus(request, env);
    }
    if (url.pathname === '/api/admin/managers') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'GET' && request.method !== 'POST')
        return json({ error: 'method_not_allowed' }, 405);
      return handleAdminManagers(request, env);
    }
    if (url.pathname === '/api/admin/premium') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'POST') return json({ error: 'method_not_allowed' }, 405);
      return handleAdminPremium(request, env);
    }
    if (url.pathname === '/api/admin/support') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'GET') return json({ error: 'method_not_allowed' }, 405);
      return handleAdminSupport(request, env);
    }
    if (url.pathname === '/api/admin/support-reply') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'POST') return json({ error: 'method_not_allowed' }, 405);
      return handleAdminSupportReply(request, env);
    }
    if (url.pathname === '/api/my-support') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'POST') return json({ error: 'method_not_allowed' }, 405);
      return handleMySupport(request, env);
    }
    if (url.pathname === '/api/otp/send') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'POST') return json({ error: 'method_not_allowed' }, 405);
      return handleOtpSend(request, env);
    }
    if (url.pathname === '/api/otp/verify') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'POST') return json({ error: 'method_not_allowed' }, 405);
      return handleOtpVerify(request, env);
    }
    if (url.pathname === '/api/otp/verify-token') {
      if (request.method === 'OPTIONS') return new Response(null, { status: 204, headers: CORS });
      if (request.method !== 'POST') return json({ error: 'method_not_allowed' }, 405);
      return handleOtpVerifyToken(request, env);
    }
    return env.ASSETS.fetch(request);
  },
};

// ---- PHASE 2: Brevo Email OTP (secret stays strictly in Cloudflare Worker env) ----
function otpEnabled(env) {
  return !!(env && typeof env.BREVO_API_KEY === 'string' && env.BREVO_API_KEY.trim().length >= 16);
}
function otpSenderEmail(env) {
  const s = env && typeof env.OTP_SENDER_EMAIL === 'string' ? env.OTP_SENDER_EMAIL.trim() : '';
  return isValidEmailStr(s) ? s : 'support@voiceoverflow.wwxx.uk';
}
function randomHex(bytesLen) {
  const b = new Uint8Array(bytesLen);
  crypto.getRandomValues(b);
  return [...b].map(x => x.toString(16).padStart(2, '0')).join('');
}
function generateOtp6() {
  // Rejection sampling removes modulo bias
  const limit = 4294000000;
  const arr = new Uint32Array(1);
  let v;
  do { crypto.getRandomValues(arr); v = arr[0]; } while (v >= limit);
  return String(v % 1000000).padStart(6, '0');
}
function timingSafeEqualHex(a, b) {
  if (typeof a !== 'string' || typeof b !== 'string' || a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return diff === 0;
}
function toBase64Url(bytes) {
  let bin = '';
  for (let i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
  return btoa(bin).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}
function fromBase64Url(str) {
  const pad = str.length % 4 === 0 ? '' : '='.repeat(4 - (str.length % 4));
  const bin = atob(str.replace(/-/g, '+').replace(/_/g, '/') + pad);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}
async function ipHashKey(request) {
  const cfIp = (request.headers.get('CF-Connecting-IP') || '').trim();
  const xff = (request.headers.get('X-Forwarded-For') || '').split(',')[0].trim();
  const raw = cfIp || xff || 'unknown';
  return (await sha256hex('vof-ip-rl|' + raw)).slice(0, 20);
}
async function otpSigningKeyBytes(env) {
  const explicit = env && typeof env.OTP_TOKEN_SECRET === 'string' && env.OTP_TOKEN_SECRET.trim().length >= 16
    ? env.OTP_TOKEN_SECRET.trim() : '';
  const base = explicit || ((env && typeof env.BREVO_API_KEY === 'string' ? env.BREVO_API_KEY.trim() : '') + '|vof-otp-proof-v1');
  if (!explicit && (!env || !env.BREVO_API_KEY || env.BREVO_API_KEY.trim().length < 16)) {
    throw new Error('otp_signing_secret_missing');
  }
  const digest = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(base));
  return new Uint8Array(digest);
}
async function signOtpVerificationToken(env, email) {
  const now = Date.now();
  const payload = {
    email: email.trim().toLowerCase(),
    purpose: 'email_signup_verified',
    iat: now,
    exp: now + 600000, // 10 minutes
    nonce: randomHex(8),
  };
  const payloadB64 = toBase64Url(new TextEncoder().encode(JSON.stringify(payload)));
  const rawKey = await otpSigningKeyBytes(env);
  const key = await crypto.subtle.importKey('raw', rawKey, { name: 'HMAC', hash: 'SHA-256' }, false, ['sign']);
  const sigBuf = await crypto.subtle.sign('HMAC', key, new TextEncoder().encode(payloadB64));
  const sigB64 = toBase64Url(new Uint8Array(sigBuf));
  return payloadB64 + '.' + sigB64;
}
async function verifyOtpVerificationToken(env, token, expectedEmail) {
  if (typeof token !== 'string' || typeof expectedEmail !== 'string') return { ok: false, error: 'missing_token' };
  const parts = token.trim().split('.');
  if (parts.length !== 2 || parts[0].length < 12 || parts[1].length < 32) return { ok: false, error: 'malformed_token' };
  let rawKey;
  try { rawKey = await otpSigningKeyBytes(env); } catch (e) { return { ok: false, error: 'server_not_configured' }; }
  const key = await crypto.subtle.importKey('raw', rawKey, { name: 'HMAC', hash: 'SHA-256' }, false, ['sign']);
  const expectBuf = await crypto.subtle.sign('HMAC', key, new TextEncoder().encode(parts[0]));
  const expectB64 = toBase64Url(new Uint8Array(expectBuf));
  if (!timingSafeEqualHex(parts[1], expectB64)) return { ok: false, error: 'bad_token_signature' };
  let payload;
  try { payload = JSON.parse(new TextDecoder().decode(fromBase64Url(parts[0]))); } catch (e) {
    return { ok: false, error: 'malformed_payload' };
  }
  if (!payload || payload.purpose !== 'email_signup_verified') return { ok: false, error: 'wrong_purpose' };
  if (typeof payload.exp !== 'number' || Date.now() > payload.exp) return { ok: false, error: 'token_expired' };
  const normWant = expectedEmail.trim().toLowerCase();
  if (payload.email !== normWant) return { ok: false, error: 'email_mismatch' };
  return { ok: true, email: payload.email, exp: payload.exp };
}
async function handleOtpSend(request, env) {
  const g = await guard(request, env, 'otp-send', 'otp_send_ip', 20);
  if (g.error) return g.error;
  if (!otpEnabled(env)) {
    return json({ ok: true, otp_required: false, sender: otpSenderEmail(env),
      message: 'OTP is disabled until BREVO_API_KEY is configured.' });
  }
  const email = g.body && typeof g.body.email === 'string'
    ? g.body.email.trim().toLowerCase() : '';
  if (!isValidEmailStr(email)) return errJson('invalid_email', 'Enter a valid email address.', 400);
  if (email === ownerEmail(env)) {
    return errJson('owner_google_only', 'Owner account uses Google sign-in only.', 400);
  }
  const now = Date.now();
  const hourBucket = Math.floor(now / 3600000);
  // Hourly rate limit per IP (hashed — never stores raw IP; max 10/hr per IP)
  const ipKey = 'otp_hr_ip:' + (await ipHashKey(request)) + ':' + hourBucket;
  const ipCnt = parseInt((await kvGet(env, ipKey)) || '0', 10) || 0;
  if (ipCnt >= 10) {
    return errJson('ip_rate_limited', 'Too many OTP requests from this network. Try again in an hour.', 429);
  }
  const cdRaw = await kvGet(env, 'otp_cd:' + email);
  if (cdRaw) {
    const waitUntil = parseInt(cdRaw, 10) || 0;
    const retrySec = Math.max(1, Math.ceil((waitUntil - now) / 1000));
    if (waitUntil > now) {
      return json({ ok: false, error: 'resend_cooldown', retry_after_sec: retrySec,
        error_detail: { code: 'resend_cooldown', message: 'Please wait ' + retrySec + 's before resending OTP.' } }, 429);
    }
  }
  // Hourly rate limit per email (max 5/hr)
  const emKey = 'otp_hr_em:' + (await sha256hex(email)).slice(0, 20) + ':' + hourBucket;
  const emCnt = parseInt((await kvGet(env, emKey)) || '0', 10) || 0;
  if (emCnt >= 5) {
    return errJson('email_rate_limited', 'Too many OTP requests for this email. Try again in an hour.', 429);
  }
  // Hourly rate limit per phone/install_id (max 5/hr)
  const install = g.body && typeof g.body.install_id === 'string' ? g.body.install_id : '';
  let devKey = '';
  let devCnt = 0;
  if (/^[A-Za-z0-9_-]{8,64}$/.test(install)) {
    devKey = 'otp_hr_dev:' + (await sha256hex(install)).slice(0, 20) + ':' + hourBucket;
    devCnt = parseInt((await kvGet(env, devKey)) || '0', 10) || 0;
    if (devCnt >= 5) {
      return errJson('device_rate_limited', 'Too many OTP requests from this phone. Try again later.', 429);
    }
  }
  const code = generateOtp6();
  const salt = randomHex(16);
  const hash = await sha256hex(salt + '|' + email + '|' + code + '|vof-otp-v1');
  const exp = now + 600000; // 10 minutes
  const sender = otpSenderEmail(env);
  const textBody = 'Voice Over Flow OTP Code: ' + code + '\n\n'
    + 'यह Voice Over Flow का वेरिफिकेशन कोड है। यह 10 मिनट में समाप्त होगा। इसे किसी को मत बताओ।\n'
    + 'This is your Voice Over Flow verification code (valid for 10 minutes). Do not share it with anyone.';
  const htmlBody = '<div style="font-family:sans-serif;max-width:480px;margin:0 auto;padding:24px;border:1px solid #e2e8f0;border-radius:12px">'
    + '<h2 style="margin:0 0 8px;color:#0f172a">Voice Over Flow</h2>'
    + '<p style="margin:0 0 12px;color:#334155">यह <b>Voice Over Flow</b> का वेरिफिकेशन कोड है। इसे किसी को मत बताओ।</p>'
    + '<p style="margin:0 0 16px;color:#334155">This is your <b>Voice Over Flow</b> code. Do not share it with anyone.</p>'
    + '<div style="font-size:32px;font-weight:700;letter-spacing:8px;text-align:center;padding:16px;background:#f1f5f9;border-radius:10px;color:#0f172a">'
    + code + '</div>'
    + '<p style="margin:16px 0 0;font-size:13px;color:#64748b">यह कोड 10 मिनट में समाप्त हो जाएगा · Valid for 10 minutes.</p>'
    + '</div>';
  try {
    const resp = await fetch('https://api.brevo.com/v3/smtp/email', {
      method: 'POST',
      headers: {
        'api-key': env.BREVO_API_KEY.trim(),
        'Content-Type': 'application/json',
        'Accept': 'application/json',
      },
      body: JSON.stringify({
        sender: { name: 'Voice Over Flow', email: sender },
        to: [{ email }],
        subject: 'Voice Over Flow — OTP Code',
        textContent: textBody,
        htmlContent: htmlBody,
      }),
    });
    if (!resp || !resp.ok) {
      const errStatus = resp ? resp.status : 0;
      return json({ ok: false, error: 'brevo_send_failed', status: errStatus,
        error_detail: { code: 'brevo_send_failed', message: 'Email delivery failed (provider status ' + errStatus + ').' } }, 502);
    }
  } catch (e) {
    return json({ ok: false, error: 'brevo_network_error',
      error_detail: { code: 'brevo_network_error', message: 'Could not reach email service.' } }, 502);
  }
  await kvPut(env, 'otp:' + email, JSON.stringify({
    hash, salt, exp, attempts: 0, locked: false, createdAt: new Date(now).toISOString(),
  }), 600);
  await kvPut(env, 'otp_cd:' + email, String(now + 60000), 65);
  await kvPut(env, ipKey, String(ipCnt + 1), 3700);
  await kvPut(env, emKey, String(emCnt + 1), 3700);
  if (devKey) await kvPut(env, devKey, String(devCnt + 1), 3700);
  return json({ ok: true, otp_required: true, expires_in_sec: 600,
    resend_after_sec: 60, sender, server_time: new Date(now).toISOString() });
}
async function handleOtpVerify(request, env) {
  const g = await guard(request, env, 'otp-verify', 'otp_verify_ip', 30);
  if (g.error) return g.error;
  if (!otpEnabled(env)) {
    return json({ ok: true, otp_required: false, verified: true });
  }
  const now = Date.now();
  const hourBucket = Math.floor(now / 3600000);
  // Hourly verify rate limit per IP (hashed; max 30/hr per IP)
  const ipKey = 'otp_vfy_ip:' + (await ipHashKey(request)) + ':' + hourBucket;
  const ipCnt = parseInt((await kvGet(env, ipKey)) || '0', 10) || 0;
  if (ipCnt >= 30) {
    return errJson('ip_rate_limited', 'Too many verification attempts from this network. Try again later.', 429);
  }
  await kvPut(env, ipKey, String(ipCnt + 1), 3700);

  const email = g.body && typeof g.body.email === 'string'
    ? g.body.email.trim().toLowerCase() : '';
  const code = g.body && typeof g.body.code === 'string' ? g.body.code.trim() : '';
  if (!isValidEmailStr(email)) return errJson('invalid_email', 'Invalid email.', 400);
  if (!/^\d{6}$/.test(code)) return errJson('invalid_code_format', 'Enter the 6-digit OTP code.', 400);
  const raw = await kvGet(env, 'otp:' + email);
  if (!raw) return errJson('otp_missing_or_expired', 'OTP expired or not requested. Request a new code.', 400);
  let rec;
  try { rec = JSON.parse(raw); } catch (e) { rec = null; }
  if (!rec || !rec.hash || !rec.salt) {
    await kvDel(env, 'otp:' + email);
    return errJson('otp_missing_or_expired', 'OTP expired. Request a new code.', 400);
  }
  if (now > rec.exp) {
    await kvDel(env, 'otp:' + email);
    return errJson('otp_expired', 'OTP expired (10 minutes passed). Request a new code.', 400);
  }
  if (rec.locked || rec.attempts >= 5) {
    return errJson('otp_locked', 'Too many wrong attempts (5/5). Request a new OTP.', 429);
  }
  const candidate = await sha256hex(rec.salt + '|' + email + '|' + code + '|vof-otp-v1');
  if (!timingSafeEqualHex(candidate, rec.hash)) {
    rec.attempts = (rec.attempts || 0) + 1;
    rec.locked = rec.attempts >= 5;
    const remTtl = Math.max(60, Math.ceil((rec.exp - now) / 1000));
    await kvPut(env, 'otp:' + email, JSON.stringify(rec), remTtl);
    if (rec.locked) {
      return json({ ok: false, error: 'otp_locked', attempts_left: 0,
        error_detail: { code: 'otp_locked', message: '5 wrong attempts. OTP locked — request a new code.' } }, 429);
    }
    const left = Math.max(0, 5 - rec.attempts);
    return json({ ok: false, error: 'otp_invalid', attempts_left: left,
      error_detail: { code: 'otp_invalid', message: 'Wrong OTP. ' + left + ' attempts left.' } }, 400);
  }
  await kvDel(env, 'otp:' + email);
  const verification_token = await signOtpVerificationToken(env, email);
  return json({
    ok: true,
    verified: true,
    email,
    verification_token,
    verification_token_expires_in_sec: 600,
    server_time: new Date(now).toISOString(),
  });
}
async function handleOtpVerifyToken(request, env) {
  const g = await guard(request, env, 'otp-verify-token', 'otp_tok_ip', 40);
  if (g.error) return g.error;
  if (!otpEnabled(env)) {
    return json({ ok: true, valid: true, otp_required: false });
  }
  const email = g.body && typeof g.body.email === 'string'
    ? g.body.email.trim().toLowerCase() : '';
  const token = g.body && typeof g.body.verification_token === 'string'
    ? g.body.verification_token.trim() : '';
  if (!isValidEmailStr(email)) return errJson('invalid_email', 'Invalid email.', 400);
  const check = await verifyOtpVerificationToken(env, token, email);
  if (!check.ok) {
    return json({ ok: false, valid: false, error: check.error }, 401);
  }
  return json({ ok: true, valid: true, email: check.email, exp: check.exp });
}
