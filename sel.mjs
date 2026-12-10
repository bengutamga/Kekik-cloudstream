import fs from 'node:fs';
import path from 'node:path';
import http2 from 'node:http2';
const root='E:/deepseek/denememe/kekik-repo';
const mods=[];
for(const d of fs.readdirSync(root)){
  const dir=path.join(root,d);
  if(!fs.existsSync(path.join(dir,'build.gradle.kts'))) continue;
  let prov=null;
  const walk=(p)=>{ for(const f of fs.readdirSync(p,{withFileTypes:true})){ const fp=path.join(p,f.name); if(f.isDirectory()) walk(fp); else if(f.name.endsWith('.kt')){ const t=fs.readFileSync(fp,'utf8'); if(/override var mainUrl/.test(t)){ prov={file:fp,text:t}; } } } };
  if(fs.existsSync(path.join(dir,'src'))) walk(path.join(dir,'src'));
  if(!prov) continue;
  const url=(prov.text.match(/override var mainUrl\s*=\s*"([^"]+)"/)||[])[1];
  const gp=prov.text.match(/override suspend fun getMainPage[\s\S]{0,900}/);
  const sel=gp ? (gp[0].match(/select\("([^"]+)"/)||[])[1] : null;
  mods.push({mod:d,url,sel});
}
const UA='Mozilla/5.0 (Linux; Android 14) SM-S918B) Chrome/131.0 Mobile';
function get(u){return new Promise(res=>{let url;try{url=new URL(u);}catch(e){return res({st:0,body:''});}let c;try{c=http2.connect('https://'+url.hostname);}catch(e){return res({st:0,body:''});}c.on('error',()=>{});const r=c.request({':method':'GET',':path':(url.pathname+url.search)||'/',':scheme':'https',':authority':url.hostname,'user-agent':UA,'accept':'text/html','accept-language':'tr-TR','sec-fetch-dest':'document','sec-fetch-mode':'navigate','sec-fetch-site':'none'});let st=0,b='';r.on('response',x=>st=x[':status']);r.on('data',d=>{if(b.length<3000000)b+=d.toString('utf8');});r.on('end',()=>{c.close();res({st,body:b});});r.on('error',e=>{c.close();res({st:0,body:''});});r.setTimeout(15000,()=>{r.destroy();res({st:0,body:'timeout'});});r.end();});}
for(const m of mods){
  const r=await get(m.url);
  let hit='-';
  if(r.body && m.sel){ const cnt=r.body.split(m.sel).length-1; hit=cnt>0?('VAR('+cnt+')'):'yok'; }
  console.log(`${String(r.st).padStart(3)} | ${m.mod.padEnd(20)} | sel=${String(m.sel).slice(0,28).padEnd(28)} | ${hit}`);
}
