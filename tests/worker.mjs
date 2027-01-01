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
function request(path, data, auth, context=env) {
  return worker.fetch(new Request('https://example.test/'+path, {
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
  assert.equal((await request(path,data,user)).status,200);
  const available=async vc=>(await (await request('api/version-check?vc='+vc)).json()).update_available;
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
