import { lookup } from 'node:dns/promises';
import { isIP } from 'node:net';
import { Readable } from 'node:stream';
export const config = { maxDuration: 60 };
const MAX_BYTES=250*1024*1024;
function private4(ip){const p=ip.split('.').map(Number);if(p.length!==4||p.some(n=>!Number.isInteger(n)||n<0||n>255))return true;const[a,b]=p;return a===0||a===10||a===127||a>=224||(a===100&&b>=64&&b<=127)||(a===169&&b===254)||(a===172&&b>=16&&b<=31)||(a===192&&(b===0||b===168))||(a===198&&(b===18||b===19))}
async function publicHost(host){const h=host.replace(/^\[|\]$/g,'');const v=isIP(h);if(v===4&&private4(h))throw Error('Private network URLs are not allowed.');if(v===6&&!h.toLowerCase().startsWith('2'))throw Error('Private network URLs are not allowed.');if(!v){const rs=await lookup(h,{all:true,verbatim:true});if(!rs.length||rs.some(r=>r.family===4?private4(r.address):!r.address.toLowerCase().startsWith('2')))throw Error('This host does not resolve to a public address.')}}
function error(res,status,message){res.statusCode=status;res.setHeader('Content-Type','application/json; charset=utf-8');res.setHeader('Access-Control-Allow-Origin','*');res.end(JSON.stringify({error:message}))}
export default async function handler(req,res){
 res.setHeader('Access-Control-Allow-Origin','*');res.setHeader('Access-Control-Allow-Methods','GET, OPTIONS');res.setHeader('Access-Control-Allow-Headers','Range, Content-Type');res.setHeader('Access-Control-Expose-Headers','Content-Length, Content-Type, Content-Disposition');
 if(req.method==='OPTIONS'){res.statusCode=204;return res.end()}if(req.method!=='GET')return error(res,405,'Use GET to import a video URL.');
 let target;try{target=new URL(String(req.query.url||''));if(target.protocol!=='https:'||!target.hostname||target.username||target.password)throw Error('Paste a complete secure HTTPS link to a video file.');if(/(^|\.)youtube\.com$|(^|\.)youtu\.be$|(^|\.)googlevideo\.com$/i.test(target.hostname))throw Error('YouTube links can be previewed, but are not downloadable through this importer. Use a direct video-file link you own or have permission to edit.')}catch(e){return error(res,400,e.message||'Invalid video URL.')}
 try{
  let upstream;for(let n=0;n<=4;n++){await publicHost(target.hostname);upstream=await fetch(target,{redirect:'manual',signal:AbortSignal.timeout(55000)});if([301,302,303,307,308].includes(upstream.status)){const loc=upstream.headers.get('location');if(!loc||n===4)throw Error('The video host redirected too many times.');target=new URL(loc,target);if(target.protocol!=='https:')throw Error('Only secure HTTPS links are supported.');continue}break}
  if(!upstream||!upstream.ok||!upstream.body)throw Error('The video host did not return a readable video file.');
  const type=(upstream.headers.get('content-type')||'').split(';')[0].toLowerCase(),path=target.pathname.toLowerCase(),ext=/\.(mp4|webm|mov|m4v|mkv|avi)$/.test(path);
  if(!type.startsWith('video/')&&!(type==='application/octet-stream'&&ext))throw Error('That link must point directly to a video file (MP4, WebM, or MOV).');
  const declared=Number(upstream.headers.get('content-length')||0);if(declared>MAX_BYTES)throw Error('This video exceeds the 250 MB import limit.');
  res.statusCode=200;res.setHeader('Content-Type',type);res.setHeader('Cache-Control','no-store');if(declared)res.setHeader('Content-Length',String(declared));
  const filename=(path.split('/').pop()||'linked-video.mp4').replace(/[^a-zA-Z0-9._-]/g,'_').slice(0,100);res.setHeader('Content-Disposition','attachment; filename="'+filename+'"');
  let total=0;const stream=Readable.fromWeb(upstream.body);stream.on('data',chunk=>{total+=chunk.length;if(total>MAX_BYTES){stream.destroy();if(!res.headersSent)error(res,413,'This video exceeds the 250 MB import limit.');else res.destroy()}});stream.on('error',()=>{if(!res.destroyed)res.destroy()});stream.pipe(res);
 }catch(e){if(!res.headersSent)error(res,422,e.message||'The video link could not be imported.');else res.destroy()}
}
