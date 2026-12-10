import fs from 'node:fs';
import path from 'node:path';
import http2 from 'node:http2';
import https from 'node:https';
const root='E:/deepseek/denememe/kekik-repo';
const mods=[];
for(const d of fs.readdirSync(root)){
  const dir=path.join(root,d);
  if(!fs.existsSync(path.join(dir,'build.gradle.kts'))) continue;
  const walk=(p)=>{ for(const f of fs.readdirSync(p,{withFileTypes:true})){ const fp=path.join(p,f.name); if(f.isDirectory()) walk(fp); else if(f.name.endsWith('.kt')){ const t=fs.readFileSync(fp,'utf8'); const m=t.match(/override var mainUrl\s*=\s*"([^"]+)"/); if(m){ mods.push({mod:d,url:m[1]}); return true; } } } return false; };
  if(fs.existsSync(path.join(dir,'src'))) walk(path.join(dir,'src'));
}
const UA='Mozilla/5.0 (Linux; Android 14; SM-S918B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36';
function h2(u){return new Promise(res=>{let url;try{url=new URL(u);}catch(e){return res({st:0,title:'bad url'});}let c;try{c=http2.connect('https://'+url.hostname);}catch(e){return res({st:0,title:'conn err'});}c.on('error',()=>{});const r=c.request({':method':'GET',':path':(url.pathname+url.search)||'/',':scheme':'https',':authority':url.hostname,'user-agent':UA,'accept':'text/html,application/xhtml+xml,*/*;q=0.8','accept-language':'tr-TR,tr;q=0.9','sec-ch-ua':'"Chromium";v="131", "Not_A Brand";v="24"','sec-ch-ua-mobile':'?1','sec-ch-ua-platform':'"Android"','sec-fetch-dest':'document','sec-fetch-mode':'navigate','sec-fetch-site':'none','upgrade-insecure-requests':'1'});let st=0,b='';r.on('response',x=>st=x[':status']);r.on('data',d=>{if(b.length<4000)b+=d.toString('utf8');});r.on('end',()=>{c.close();res({st,title:(b.match(/<title[^>]*>([^<]*)/i)||[])[1]||'',len:b.length});});r.on('error',e=>{c.close();res({st:0,title:e.code||'err'});});r.setTimeout(12000,()=>{r.destroy();res({st:0,title:'timeout'});});r.end();});}
for(const m of mods){
  const r=await h2(m.url);
  const parked = /namesilo|domain (is )?for sale|welcome to|parked|undefined/i.test(r.title||'');
  console.log(`${String(r.st).padStart(3)} | ${m.mod.padEnd(20)} | ${(r.title||'').slice(0,42).padEnd(42)} | ${m.url.slice(0,50)}${parked?'  <<PARKED>>':''}`);
}
