// HayFeed device OAuth broker. No user tokens, codes or secrets are persisted or logged.
const headers={"content-type":"application/json; charset=utf-8","cache-control":"no-store","x-content-type-options":"nosniff"};
const json=(v,status=200)=>new Response(JSON.stringify(v),{status,headers});
const enc=new TextEncoder();
const b64=b=>btoa(String.fromCharCode(...b)).replace(/\+/g,"-").replace(/\//g,"_").replace(/=+$/,"");
const unb64=s=>Uint8Array.from(atob(s.replace(/-/g,"+").replace(/_/g,"/")+"=".repeat((4-s.length%4)%4)),c=>c.charCodeAt(0));
async function key(env){return crypto.subtle.importKey("raw",enc.encode(env.HAYFEED_TICKET_SECRET),{name:"HMAC",hash:"SHA-256"},false,["sign","verify"]);}
async function sign(env,payload){const part=b64(enc.encode(JSON.stringify(payload)));return part+"."+b64(new Uint8Array(await crypto.subtle.sign("HMAC",await key(env),enc.encode(part))));}
async function verify(env,ticket){
  if(typeof ticket!=="string"||ticket.length>4096)return null;
  const p=ticket.split(".");if(p.length!==2||!p.every(x=>/^[A-Za-z0-9_-]+$/.test(x)))return null;
  try{if(!await crypto.subtle.verify("HMAC",await key(env),unb64(p[1]),enc.encode(p[0])))return null;
    const value=JSON.parse(new TextDecoder().decode(unb64(p[0])));
    return typeof value.device==="string"&&value.exp>Date.now()&&value.exp<=Date.now()+1800000?value:null;
  }catch{return null;}
}
async function google(url,form,token){
  const h={"accept":"application/json"};if(form)h["content-type"]="application/x-www-form-urlencoded";if(token)h.authorization="Bearer "+token;
  const res=await fetch(url,{method:form?"POST":"GET",headers:h,body:form?new URLSearchParams(form):undefined,redirect:"error",signal:AbortSignal.timeout(12000)});
  const data=await res.json();return {ok:res.ok,data};
}
export default {async fetch(request,env){
  try{
    const path=new URL(request.url).pathname;
    if(path==="/health"&&request.method==="GET")return json({configured:!!(env.GOOGLE_TV_CLIENT_ID&&env.GOOGLE_TV_CLIENT_SECRET&&env.HAYFEED_TICKET_SECRET&&env.START_LIMIT&&env.POLL_LIMIT)});
    if(request.method!=="POST"||!["/youtube/start","/youtube/poll"].includes(path))return json({error:"not_found"},404);
    if(!env.GOOGLE_TV_CLIENT_ID||!env.GOOGLE_TV_CLIENT_SECRET||!env.HAYFEED_TICKET_SECRET||env.HAYFEED_TICKET_SECRET.length<32||!env.START_LIMIT||!env.POLL_LIMIT)return json({error:"not_configured"},503);
    const ip=request.headers.get("CF-Connecting-IP")||"unknown";
    const limiter=path.endsWith("/start")?env.START_LIMIT:env.POLL_LIMIT;
    if(!(await limiter.limit({key:ip})).success)return json({error:"slow_down"},429);
    if(path.endsWith("/start")){
      const g=await google("https://oauth2.googleapis.com/device/code",{client_id:env.GOOGLE_TV_CLIENT_ID,scope:"https://www.googleapis.com/auth/youtube.readonly"});
      if(!g.ok)return json({error:"provider_start_failed"},502);
      const v=g.data;const address=new URL(v.verification_url||v.verification_uri);
      if(address.protocol!=="https:"||!["google.com","www.google.com","accounts.google.com","g.co"].includes(address.hostname))return json({error:"invalid_verification_url"},502);
      const expires=Math.min(1800,Math.max(1,Number(v.expires_in)||0));
      if(typeof v.device_code!=="string"||typeof v.user_code!=="string")return json({error:"invalid_provider_response"},502);
      const ticket=await sign(env,{device:v.device_code,exp:Date.now()+expires*1000});
      return json({ticket,user_code:v.user_code,verification_url:address.href,expires_in:expires,interval:Math.max(5,Math.min(120,Number(v.interval)||5))});
    }
    const size=Number(request.headers.get("content-length")||0);if(size>5000)return json({error:"request_too_large"},413);
    const raw=await request.text();if(raw.length>5000)return json({error:"request_too_large"},413);
    const p=await verify(env,JSON.parse(raw).ticket);if(!p)return json({error:"expired_token"},400);
    const t=await google("https://oauth2.googleapis.com/token",{client_id:env.GOOGLE_TV_CLIENT_ID,client_secret:env.GOOGLE_TV_CLIENT_SECRET,device_code:p.device,grant_type:"urn:ietf:params:oauth:grant-type:device_code"});
    if(!t.ok){const e=t.data.error;return json({error:["authorization_pending","slow_down","access_denied","expired_token"].includes(e)?e:"provider_token_failed"});}
    const token=t.data.access_token;if(typeof token!=="string")return json({error:"provider_token_failed"},502);
    const channels=[];let page="";
    for(let i=0;i<10;i++){
      const url=new URL("https://www.googleapis.com/youtube/v3/subscriptions");url.searchParams.set("part","snippet");url.searchParams.set("mine","true");url.searchParams.set("maxResults","50");if(page)url.searchParams.set("pageToken",page);
      const q=await google(url.toString(),null,token);if(!q.ok)return json({error:"subscriptions_failed"},502);
      for(const row of q.data.items||[]){const id=row?.snippet?.resourceId?.channelId;if(typeof id==="string"&&/^UC[A-Za-z0-9_-]{22}$/.test(id))channels.push({id,title:String(row.snippet.title||id).slice(0,200)});}
      page=q.data.nextPageToken;if(!page)break;
    }
    return json({channels:[...new Map(channels.map(c=>[c.id,c])).values()]});
  }catch{return json({error:"connection_failed"},502);}
}};
