import {test} from 'node:test';
import assert from 'node:assert/strict';
import {readFile} from 'node:fs/promises';
const code = await readFile(new URL('../web/_worker.js', import.meta.url));
const {default: worker} = await import('data:text/javascript;base64,' + code.toString('base64'));
const db = new Map();
const env = {
  OWNER_EMAIL: 'owner@example.test',
  VOF_KV: {get:k=>db.get(k), put:(k,v)=>db.set(k,v), delete:k=>db.delete(k)},
  APP_LATEST_VERSION_CODE:'50', APP_UPDATE_URL:'https://example.test/app',
  ASSETS:{fetch:()=>new Response('site')}
};
function request(path, data, auth, context=env, handler=worker) {
  return handler.fetch(new Request('https://example.test/'+path, {
    method: data ? 'POST':'GET', body:data ? JSON.stringify(data):undefined,
    headers:auth ? {Authorization:'Bearer '+auth}:{}
  }),context);
}
test('static assets and health',async()=>{
  assert.equal(await (await request('')).text(),'site');
  const health=await (await request('api/health')).json();
  assert.equal(health.ok,true);
  assert.equal(health.service,'voice-over-flow');
  assert.equal((await (await request('api/app-config')).json()).support_email,'socialwhispercontact@gmail.com');
  assert.equal((await request('api/unknown')).status,404);
});
test('lock needs signed request, rejects stale and handles storage outage',async()=>{
  assert.equal((await request('api/lock-check',{})).status,400);
  const body={action:'lock',email:'user@example.test',install_id:crypto.randomUUID(),ts:Date.now()};
  const bytes=new TextEncoder().encode(body.install_id+'|'+body.ts+'|lock|vof1');
  body.sig=Buffer.from(await crypto.subtle.digest('SHA-256',bytes)).toString('hex');
  const response=await request('api/lock-check',body);
  assert.equal((await response.json()).signed,true);
  assert.equal((await request('api/lock-check',body,null,{VOF_KV:{get(){throw Error()}}})).status,503);
  body.ts-=700000;
  assert.equal((await request('api/lock-check',body)).status,401);
});
test('environment defaults cannot publish or enable ads',async()=>{
  assert.equal((await (await request('api/version-check?vc=48')).json()).update_available,false);
  assert.equal((await (await request('api/app-config')).json()).ads,false);
  assert.equal((await (await request('api/ads-config')).json()).ads,false);
});
test('verified owner publication only and explicit withdrawal',async t=>{
  const path='api/admin/version-config';
  const user=crypto.randomUUID();
  const data={latestVersionCode:50,updatePublished:true,updateUrl:'https://example.test/app'};
  let email='staff@example.test';
  t.mock.method(globalThis,'fetch',async()=>Response.json({email,email_verified:true}));
  assert.equal((await request(path,data)).status,401);
  assert.equal((await request(path,data,user)).status,403);
  email=env.OWNER_EMAIL;
  assert.equal((await request(path,{},user)).status,400);
  assert.equal((await request(path,{...data,updateUrl:'http://example.test'},user)).status,400);
  assert.equal((await request(path,{...data,updateUrl:'https://example.test/app#x'},user)).status,400);
  assert.equal((await (await request(path,data,user)).json()).durable,true);
  const live=(await (await request(path,null,user)).json()).config;
  assert.equal(live.savedLatestVersionCode,data.latestVersionCode);
  assert.equal(live.updateUrl,data.updateUrl);
  const available=async vc=>(await (await request('api/version-check?version=1.0&versionCode='+vc)).json()).update_available;
  assert.equal(await available(48),true);
  assert.equal(await available(50),false);
  assert.equal((await request(path,{updatePublished:false},user)).status,200);
  assert.equal(await available(48),false);
});
test('OAuth callback can be consumed once',async()=>{
  const state=crypto.randomUUID(),path='api/oauth-result?state='+state;
  assert.equal((await request(path)).status,404);
  assert.equal((await request('api/oauth-callback-store',{state,code:'fixture'})).status,200);
  assert.equal((await (await request(path)).json()).code,'fixture');
  assert.equal((await request(path)).status,404);
});
test('support submission returns ticket and validates input',async()=>{
  assert.equal((await request('api/support-submit',{})).status,400);
  const reply=await (await request('api/support-submit',{email:'user@example.test',text:'Mic check'})).json();
  assert.ok(reply.ticket && db.has('support:'+reply.ticket));
});
test('owner grants by email, isolated Workers see roles, limits, profile, config and revocation',async t=>{
  const owner=crypto.randomUUID(), staff=crypto.randomUUID(), recipient=crypto.randomUUID();
  const emails=new Map([[owner,env.OWNER_EMAIL],[staff,'creator@example.test'],[recipient,'viewer@example.test']]);
  t.mock.method(globalThis,'fetch',async(url,opts)=>{
    assert.equal(url,'https://openidconnect.googleapis.com/v1/userinfo');
    const email=emails.get(opts.headers.Authorization.slice(7));
    return Response.json({email,email_verified:!!email});
  });
  const memory=new Map();
  const ctx={...env,VOF_KV:{get:k=>memory.get(k)??null,put:(k,v)=>memory.set(k,v),delete:k=>memory.delete(k)},
    ENTITLEMENT_TOKEN_SECRET:crypto.randomUUID()};
  const send=async(path,body,auth,status=200)=>{
    const {default: isolated} = await import('data:text/javascript;base64,'+code.toString('base64')+'#'+crypto.randomUUID());
    const r=await request('api/'+path,body,auth,ctx,isolated);
    const data=await r.json();
    assert.equal(r.status,status,path+' '+data.error);
    return data;
  };
  const target={action:'upsert',email:'  CREATOR@example.test ',role:'manager',permissions:['premium_grant'],max_premium_months:3};
  assert.equal((await send('admin/managers',target,owner)).durable,true);
  assert.equal(JSON.parse(memory.get('staff_roles'))['creator@example.test'].role,'manager');
  const install_id=crypto.randomUUID(), ts=Date.now();
  const bytes=new TextEncoder().encode(install_id+'|'+ts+'|entitlement|vof1');
  const sig=Buffer.from(await crypto.subtle.digest('SHA-256',bytes)).toString('hex');
  const ent=await send('entitlement',{install_id,ts,sig,version:'1.0'},staff);
  assert.equal(ent.role,'manager');
  assert.deepEqual(ent.permissions,['premium_grant']);
  assert.equal(ent.signed,true);
  const proof={email:ent.email,entitlement_token:ent.entitlement_token,required_permission:'premium_grant'};
  assert.equal((await send('entitlement/verify',proof,staff)).valid,true);
  await send('admin/managers',target,staff,403);
  const grant={email:'viewer@example.test',months:3};
  await send('admin/premium',{...grant,months:12},staff,403);
  await send('admin/premium',{...grant,lifetime:true},staff,403);
  await send('admin/premium',grant,staff);
  assert.equal((await send('entitlement',{},recipient)).premium,true);
  assert.equal((await send('premium-status',{},recipient)).premium,true);
  assert.equal((await send('premium-status',grant,staff)).premium,false);
  await send('premium-status',grant,null,401);
  await send('admin/premium',{...grant,revoke:true},owner);
  assert.equal((await send('entitlement',{},recipient)).premium,false);
  await send('admin/managers',{...target,role:'admin',permissions:['view_audit']},owner);
  assert.equal((await send('manager-status',{},staff)).is_admin,true);
  await send('admin/managers',{...target,email:'other@example.test',role:'admin'},staff,403);
  await send('admin/config',{maintenance:true},staff,403);
  await send('admin/config',{maintenance:true,signups:false},owner);
  const config=await send('app-config');
  assert.equal(config.maintenance,true);
  assert.equal(config.signups,false);
  await send('profile',{name:'',avatar:''},staff,400);
  await send('profile',{name:'User',avatar:'not-jpeg'},staff,400);
  const avatar=btoa('\xff\xd8\xff\xd9');
  await send('profile',{name:'निर्माता',email:env.OWNER_EMAIL,avatar,role:'owner'},staff);
  assert.equal((await send('profile',null,staff)).profile.name,'निर्माता');
  assert.equal((await send('entitlement',{},staff)).profile.avatar,avatar);
  assert.equal((await send('profile',null,owner)).profile,null);
  await send('profile',null,crypto.randomUUID(),401);
  await send('admin/managers',{...target,action:'remove'},owner);
  memory.set('managers_list',JSON.stringify(['creator@example.test']));
  assert.equal((await send('entitlement',{},staff)).role,'user');
  await send('entitlement/verify',proof,staff,403);
  await send('admin/premium',grant,staff,403);
  assert.equal((await request('api/admin/managers',target,owner,{})).status,503);
  const bad={...ctx,VOF_KV:{get(){throw Error()},put(){assert.fail('must not overwrite')}}};
  assert.equal((await request('api/admin/managers',target,owner,bad)).status,503);
});
test('verified OAuth exchange issues a revocable session and does not persist Google tokens',async t=>{
  const access=crypto.randomUUID();
  t.mock.method(globalThis,'fetch',async url=>url.endsWith('/token')
    ? Response.json({access_token:access}) : Response.json({email:'creator@example.test',email_verified:true}));
  const ctx={...env,GOOGLE_CLIENT_ID:crypto.randomUUID(),GOOGLE_CLIENT_SECRET:crypto.randomUUID()};
  const body={code:crypto.randomUUID(),code_verifier:crypto.randomUUID(),device_session:true,
    redirect_uri:'https://voiceoverflow.pages.dev/oauth-callback.html'};
  const token=(await (await request('api/oauth-token',body,null,ctx)).json()).device_session;
  assert.ok(token);
  const down={...ctx,VOF_KV:{put(){throw new Error('storage unavailable')}}};
  const fallback=await (await request('api/oauth-token',body,null,down)).json();
  assert.equal(fallback.access_token,access);
  assert.equal(fallback.device_session,undefined);
  assert.equal([...db.values()].some(v=>v.includes(access)),false);
  assert.equal((await (await request('api/entitlement',{},token,ctx)).json()).email,'creator@example.test');
  assert.equal((await request('api/session/logout',{},token,ctx)).status,200);
  assert.equal((await request('api/entitlement',{},token,ctx)).status,401);
});
test('failed persistent writes never report publication, grants or profile success',async t=>{
  const user=crypto.randomUUID();
  t.mock.method(globalThis,'fetch',async()=>Response.json({email:env.OWNER_EMAIL,email_verified:true}));
  const failed={...env,VOF_KV:{get:()=>null,put(){throw new Error('storage unavailable')}}};
  const target='creator@example.test';
  for (const [path,body] of [
    ['admin/config',{signups:false}],
    ['admin/managers',{action:'upsert',role:'manager',email:target}],
    ['admin/version-config',{updatePublished:true,latestVersionCode:52,updateUrl:'https://example.test/52.apk'}],
    ['admin/premium',{email:target,months:3}],
    ['profile',{name:'Creator',avatar:''}]
  ]) {
    for(const ctx of [failed,{}]) {
      const r=await request('api/'+path,body,user,ctx);
      assert.equal(r.status,503,path);
      assert.equal((await r.json()).ok,false);
    }
  }
});
