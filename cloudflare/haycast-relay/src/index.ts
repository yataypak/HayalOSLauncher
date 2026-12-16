const UI_HTML = "<!doctype html>\n<html lang=\"tr\">\n<head>\n<meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1,viewport-fit=cover\">\n<meta name=\"theme-color\" content=\"#101827\"><meta name=\"description\" content=\"HayalOS HayCast kontrol merkezi\">\n<link rel=\"manifest\" href=\"./manifest.webmanifest\">\n<title>HayCast • Kontrol Merkezi</title>\n<style>\n:root{color-scheme:dark;--bg:#080b13;--panel:#111827;--panel2:#182235;--line:#28364d;--gold:#e7bd67;--muted:#93a2b8;--text:#f4f6fb}\n*{box-sizing:border-box}body{margin:0;background:radial-gradient(ellipse at 50% -20%,#23324d 0,transparent 55%),var(--bg);color:var(--text);font:15px system-ui,-apple-system,Segoe UI,sans-serif;min-height:100vh}\nheader{position:sticky;top:0;z-index:5;display:flex;align-items:center;justify-content:space-between;padding:14px max(16px,env(safe-area-inset-left));background:#080b13eF;border-bottom:1px solid var(--line);backdrop-filter:blur(16px)}\n.brand{font-weight:850;letter-spacing:.12em}.brand span{color:var(--gold)}#connection{font-size:12px;color:var(--muted)}main{max-width:1100px;margin:auto;padding:18px 14px 48px}.connect{display:flex;gap:8px;flex-wrap:wrap}.connect input{flex:1;min-width:180px}input,textarea,button{font:inherit;color:inherit;border:1px solid var(--line);border-radius:12px;background:var(--panel2);padding:12px}button{cursor:pointer;touch-action:manipulation}button:focus-visible,input:focus-visible{outline:2px solid var(--gold);outline-offset:2px}button.primary{background:linear-gradient(135deg,#d6a84f,#f2d58c);color:#1a1a1a;border:0;font-weight:800}button:active{transform:scale(.98)}.grid{display:grid;grid-template-columns:repeat(12,1fr);gap:12px;margin-top:14px}.card{grid-column:span 6;background:linear-gradient(145deg,var(--panel),#0e1522);border:1px solid var(--line);border-radius:18px;padding:16px;min-width:0}.wide{grid-column:span 12}.card h2{font-size:16px;margin:0 0 14px}.muted{color:var(--muted);font-size:13px}.pad{display:grid;grid-template-columns:repeat(3,minmax(52px,1fr));gap:8px;max-width:330px;margin:auto}.pad button{min-height:58px;font-size:20px}.gold{color:var(--gold)}.actions{display:flex;gap:8px;flex-wrap:wrap}.screen{width:100%;aspect-ratio:16/9;background:#05070b;border:1px solid var(--line);border-radius:12px;display:grid;place-items:center;overflow:hidden}.screen img{width:100%;height:100%;object-fit:contain}.screen img[hidden]{display:none}.field{width:100%;margin:6px 0}.tabs{display:flex;gap:7px;overflow:auto;padding:4px 0 12px}.tabs button{white-space:nowrap}.tabs button[aria-selected=true]{border-color:var(--gold);color:var(--gold)}.hidden{display:none!important}.keygrid{display:grid;grid-template-columns:repeat(4,1fr);gap:7px}.keygrid button{padding:15px 4px}.touchpad{height:190px;border:1px dashed #65738a;border-radius:15px;display:grid;place-items:center;background:repeating-linear-gradient(135deg,#131d2d,#131d2d 10px,#172236 10px,#172236 20px);touch-action:none;user-select:none}.foot{margin-top:18px;color:var(--muted);font-size:12px;line-height:1.5}\n@media(max-width:650px){.card{grid-column:span 12}header{padding-top:calc(12px + env(safe-area-inset-top))}.grid{gap:10px}.card{padding:14px}}\n</style></head>\n<body>\n<header><div class=\"brand\">HAYALOS <span>HAYCAST</span></div><div id=\"connection\">Bağlantı bekleniyor</div></header>\n<main>\n<section class=\"card wide\"><h2>TV bağlantısı</h2><div class=\"connect\"><input id=\"base\" inputmode=\"url\" autocomplete=\"url\" placeholder=\"http://192.168.1.x:port\"><input id=\"token\" autocomplete=\"off\" placeholder=\"Eşleştirme kodu / token\"><button class=\"primary\" id=\"connect\">Bağlan</button><button id=\"blefind\">BLE ile TV'yi bul</button></div><p class=\"muted\" id=\"hint\">TV'deki HayCast QR kodunu tarayın veya BLE ile keşfedin. BLE taraması için HTTPS destekleyen bir tarayıcı gerekir.</p></section>\n<nav class=\"tabs\" aria-label=\"Kontrol bölümleri\"><button data-tab=\"remote\" aria-selected=\"true\">Kumanda</button><button data-tab=\"touch\">Dokunmatik</button><button data-tab=\"media\">Medya</button><button data-tab=\"screen\">Ekran</button><button data-tab=\"keyboard\">Klavye</button><button data-tab=\"devices\">Cihazlar</button></nav>\n<div id=\"remote\" class=\"grid panel\"><section class=\"card\"><h2>Yön kumandası</h2><div class=\"pad\"><span></span><button data-action=\"up\">▲</button><span></span><button data-action=\"left\">◀</button><button data-action=\"ok\" class=\"primary\">OK</button><button data-action=\"right\">▶</button><span></span><button data-action=\"down\">▼</button><span></span></div><div class=\"actions\" style=\"justify-content:center;margin-top:12px\"><button data-action=\"back\">Geri</button><button data-action=\"home\">Ana ekran</button><button data-action=\"menu\">Menü</button></div></section>\n<section class=\"card\"><h2>Hızlı kontroller</h2><div class=\"keygrid\"><button data-action=\"vol_up\">Ses +</button><button data-action=\"vol_down\">Ses −</button><button data-action=\"mute\">Sessiz</button><button data-action=\"play_pause\">Oynat / Duraklat</button><button data-action=\"prev\">Önceki</button><button data-action=\"next\">Sonraki</button><button data-action=\"seek_back\">−10 sn</button><button data-action=\"seek_forward\">+10 sn</button><button data-action=\"epg\">EPG</button><button data-action=\"pip\">PiP</button><button data-action=\"sources\">Kaynaklar</button><button data-action=\"settings\">Ayarlar</button></div></section><section class=\"card wide\"><h2>Oyun kolu</h2><p class=\"muted\">Telefona veya tablete Bluetooth/USB oyun kolu bağlayın. Tarayıcı algıladığında tuşları TV kumandasına aktarır. TV’ye doğrudan bağlanan oyun kollarının desteği Android ve oyuna bağlıdır.</p><p id=\"gamepadstatus\" class=\"muted\">Oyun kolu bekleniyor…</p></section></div>\n<div id=\"touch\" class=\"grid panel hidden\"><section class=\"card wide\"><h2>Dokunmatik yüzey / fare</h2><div id=\"touchpad\" class=\"touchpad\">TV ekranında dokunmak veya kaydırmak için sürükleyin</div><p class=\"muted\">Dokunma ve kaydırma komutları TV'deki erişilebilirlik hizmetine iletilir.</p></section></div>\n<div id=\"media\" class=\"grid panel hidden\"><section class=\"card wide\"><h2>Medya merkezi</h2><div class=\"actions\"><button data-action=\"play_pause\">▶ / Ⅱ</button><button data-action=\"prev\">Önceki</button><button data-action=\"next\">Sonraki</button><button data-action=\"seek_back\">Geri sar</button><button data-action=\"seek_forward\">İleri sar</button><button data-action=\"mute\">Sessiz</button></div><p id=\"nowplaying\" class=\"muted\">Oynatma bilgisi için bağlanın.</p><div class=\"divider\"></div><h2 class=\"gold\">PLAYER'A YANSIT</h2><p class=\"muted\">Telefon veya tabletteki site / uygulama video bağlantısını yapıştır. HayCast sayfayı tarar, yalnızca açıkça sunulan video akışını bulur ve TV'deki HayTv Player'a gönderir.</p><input id=\"casturl\" class=\"field\" type=\"url\" inputmode=\"url\" autocomplete=\"url\" placeholder=\"Site veya uygulama video bağlantısı (https://…)\"><button class=\"primary wide\" id=\"sendcast\" style=\"width:100%\">Player'a yansıt</button><p id=\"caststatus\" class=\"muted\" aria-live=\"polite\">Video bağlantısı bekleniyor.</p><div class=\"divider\"></div><h2 class=\"gold\">DOSYA GÖNDER / AL</h2><p class=\"muted\">Telefondan TV'ye medya gönder veya TV'de HayCast ile kaydedilen ekran ve ses dosyalarını indir.</p><input id=\"uploadfile\" class=\"field\" type=\"file\" accept=\"video/*,audio/*,image/*\"><button class=\"wide\" id=\"uploadfilebtn\">Seçilen dosyayı TV'ye gönder</button><p id=\"transferstatus\" class=\"muted\" aria-live=\"polite\">Dosya aktarımı bekleniyor.</p><div id=\"transferlist\" class=\"muted\">Kayıtlı dosyalar için yenileye basın.</div><button id=\"refreshtransfers\">Dosyaları yenile</button></section></div>\n<div id=\"screen\" class=\"grid panel hidden\"><section class=\"card wide\"><h2>Canlı ekran görüntüsü</h2><div class=\"screen\"><img id=\"preview\" alt=\"TV ekran önizlemesi\" hidden><span id=\"screenmsg\" class=\"muted\">Henüz ekran görüntüsü yok.</span></div><div class=\"actions\" style=\"margin-top:12px\"><button class=\"primary\" id=\"snap\">Ekranı yenile</button><button id=\"record\">Önizlemeyi kaydet</button><button id=\"stoprecord\" disabled>Kaydı durdur</button></div><p class=\"muted\">Bu kayıt, alınan önizleme karelerinden oluşur; gerçek cihaz ekran videosu değildir. Gerçek kayıt için Android MediaProjection izni ve TV tarafında kayıt servisi gerekir. DRM/güvenli ekranlar yakalanamaz.</p></section></div>\n<div id=\"keyboard\" class=\"grid panel hidden\"><section class=\"card wide\"><h2>Klavye</h2><input id=\"text\" class=\"field\" maxlength=\"512\" placeholder=\"TV'deki seçili metin alanına yazın\"><button class=\"primary\" id=\"sendtext\">Metni TV'ye gönder</button><p class=\"muted\">Metin gönderimi, TV'de yazılabilir bir alan ve gerekli erişilebilirlik izni gerektirir.</p></section></div>\n<div id=\"devices\" class=\"grid panel hidden\"><section class=\"card wide\"><h2>Bağlantı ve cihazlar</h2><div class=\"actions\"><button id=\"refresh\">Bağlantıyı denetle</button><button id=\"disconnect\">Oturumu kapat</button></div><p class=\"muted\">Wi-Fi/LAN bağlantısı mevcut TV sunucusunu kullanır. İnternet geçidi ve Bluetooth GATT desteği TV tarafında henüz sağlanmadı; bu arayüz tek başına bunları etkinleştirmez.</p><p id=\"statusdetail\" class=\"muted\">Durum: bağlı değil</p></section></div>\n<p class=\"foot\">Güvenlik: Eşleştirme isteğini TV ekranından onaylayın. Ekran paylaşımı, metin ve kumanda izinleri ayrı ayrı verilmelidir. İnternet üzerinden erişim için HTTPS kullanan güvenli bir röle gerekir; yerel HTTP adresi internete açılmamalıdır.</p>\n</main>\n<script>\n(()=>{'use strict';\nconst $=id=>document.getElementById(id);let base=location.origin+(location.pathname.startsWith('/v1/')?location.pathname:''),pairCode=new URLSearchParams(location.search).get('pairCode')||'',clientId='',approved=false,recording=null,parts=[],timer=null,lastPoint=null,pairTimer=null;\nconst tokenStorageKey=()=> 'haycast_token_'+base.replace(/\\/+$/,'').replace(/[^a-z0-9]/gi,'_');\nlet token=new URLSearchParams(location.search).get('token')||localStorage.getItem(tokenStorageKey())||'';\n$('base').value=base;$('token').value=token;\nconst clientStorageKey=()=> 'haycast_pair_client_'+base.replace(/\\/+$/,'').replace(/[^a-z0-9]/gi,'_');\ntry{clientId=localStorage.getItem(clientStorageKey())||crypto.randomUUID();localStorage.setItem(clientStorageKey(),clientId)}catch(e){clientId=crypto.randomUUID()}\nfunction setStatus(s){$('connection').textContent=s;$('statusdetail').textContent='Durum: '+s}\nfunction api(path,opts={}){if(!base)throw Error('Önce TV bağlantı adresini girin.');const root=base.replace(/\\/?$/,'/');const u=new URL(path.replace(/^\\//,''),root);if(token)u.searchParams.set('token',token);else if(pairCode){u.searchParams.set('pairCode',pairCode);u.searchParams.set('clientId',clientId)}return fetch(u,{credentials:'include',cache:'no-store',...opts})}\nasync function command(action){try{const r=await api('/command',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({action})});if(!r.ok)throw Error((await r.text()).slice(0,180)||'Komut reddedildi');}catch(e){setStatus('Komut gönderilemedi');$('hint').textContent=e.message}}\nasync function connect(){try{const nextBase=$('base').value.trim().replace(/\\/$/,'');if(!/^https?:\\/\\//i.test(nextBase))throw Error('Bağlantı adresi http:// veya https:// ile başlamalı.');const changed=nextBase!==base;base=nextBase;const enteredToken=$('token').value.trim();if(enteredToken)token=enteredToken;else if(changed||!token)token=localStorage.getItem(tokenStorageKey())||'';const r=await api('/pairing-status');if(!r.ok)throw Error('Eşleştirme doğrulanamadı. TV ekranındaki isteği onaylayın.');const p=await r.json();if(p.approved&&p.token){token=p.token;$('token').value=token}if(!p.approved){setStatus('TV onayı bekleniyor');$('hint').textContent='TV ekranındaki eşleştirme isteğini onaylayın; bu sayfa otomatik kontrol edecek.';return}approved=true;if(token)localStorage.setItem(tokenStorageKey(),token);if(pairTimer){clearInterval(pairTimer);pairTimer=null}setStatus('Bağlandı');$('hint').textContent='TV bağlantısı kuruldu.';await refreshStatus()}catch(e){setStatus('Bağlanamadı');$('hint').textContent=e.message}}\nasync function refreshStatus(){try{const r=await api('/status');if(!r.ok)throw Error('Durum izni verilmemiş.');const s=await r.json();$('nowplaying').textContent=[s.title,s.program,s.playing?'Oynatılıyor':'Duraklatıldı'].filter(Boolean).join(' • ')||'Oynatma bilgisi yok';setStatus('Bağlı')}catch(e){setStatus('Bağlantı/izin gerekli')}}\nasync function snapshot(){try{const r=await api('/screen');if(!r.ok){let j={};try{j=await r.json()}catch{}throw Error(j.error||'Ekran görüntüsü alınamadı')}const blob=await r.blob();$('preview').src=URL.createObjectURL(blob);$('preview').hidden=false;$('screenmsg').hidden=true}catch(e){$('screenmsg').textContent=e.message;$('screenmsg').hidden=false}}\ndocument.querySelectorAll('[data-action]').forEach(b=>b.addEventListener('click',()=>command(b.dataset.action)));\n$('connect').onclick=connect;$('refresh').onclick=refreshStatus;$('snap').onclick=snapshot;async function discoverBle(){const hint=$('hint');if(!window.isSecureContext||!navigator.bluetooth){hint.textContent='BLE taraması için HTTPS ve Web Bluetooth destekleyen Chrome tabanlı tarayıcı gerekir. Yerel HTTP adresinde bu özellik kapalıdır.';return}try{const device=await navigator.bluetooth.requestDevice({filters:[{services:['b1c0a501-6f8d-4d35-9a3c-484159414c4f']}]});hint.textContent='TV ile güvenli Bluetooth eşleştirmesi yapılıyor…';const server=await device.gatt.connect();const service=await server.getPrimaryService('b1c0a501-6f8d-4d35-9a3c-484159414c4f');const characteristic=await service.getCharacteristic('b1c0a502-6f8d-4d35-9a3c-484159414c4f');const value=await characteristic.readValue();const address=new TextDecoder().decode(value);const target=new URL(address);if(target.searchParams.get('pairCode')){pairCode=target.searchParams.get('pairCode')||'';base=target.origin+target.pathname;token='';localStorage.removeItem(tokenStorageKey());$('base').value=base;$('token').value='';}else{pairCode='';base=target.origin;token=target.searchParams.get('token')||'';$('base').value=base;$('token').value=token;}await connect();if(pairCode)beginPairPolling();}catch(e){hint.textContent=e.message||'BLE cihaz keşfi başarısız.'}}$('blefind').onclick=discoverBle;\nasync function refreshTransfers(){const box=$('transferlist');try{const r=await api('/transfer/status');if(!r.ok)throw Error('Dosya listesi için medya aktarımı izni gerekli.');const data=await r.json();box.innerHTML='';const files=data.completed||[];if(!files.length){box.textContent='Henüz indirilebilir dosya yok.';return}for(const file of files){const row=document.createElement('div');row.className='actions';const label=document.createElement('span');label.textContent=file.name+' • '+Math.round(file.bytes/1024/1024*10)/10+' MB';const link=document.createElement('a');const url=new URL('transfer/download',base.replace(/\\/?$/,'/'));url.searchParams.set('id',file.id);if(token)url.searchParams.set('token',token);link.href=url.toString();link.textContent='İndir';link.rel='noopener';row.append(label,link);box.appendChild(row)}}catch(e){box.textContent=e.message||'Dosya listesi alınamadı.'}}\nasync function uploadSelectedFile(){const file=$('uploadfile').files[0];const out=$('transferstatus');if(!file){out.textContent='Önce gönderilecek bir dosya seçin.';return}if(!approved){await connect();if(!approved){out.textContent='Önce TV eşleştirmesini onaylayın.';return}}let id='';try{out.textContent='Dosya aktarımı başlatılıyor…';let r=await api('/transfer/start',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({name:file.name,type:file.type||'application/octet-stream',size:file.size})});let data=await r.json();if(!r.ok)throw Error(data.error||'Aktarım başlatılamadı.');id=data.id;let offset=data.offset||0;while(offset<file.size){const bytes=new Uint8Array(await file.slice(offset,offset+256*1024).arrayBuffer());let binary='';for(let i=0;i<bytes.length;i++)binary+=String.fromCharCode(bytes[i]);r=await api('/transfer/chunk',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({id,offset,data:btoa(binary)})});data=await r.json();if(!r.ok)throw Error(data.error||'Dosya parçası gönderilemedi.');offset=data.received;out.textContent='Gönderiliyor: '+Math.round(offset/file.size*100)+'%'}r=await api('/transfer/complete',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({id})});data=await r.json();if(!r.ok)throw Error(data.error||'Dosya tamamlanamadı.');out.textContent='Dosya TV’ye gönderildi: '+data.name;$('uploadfile').value='';await refreshTransfers()}catch(e){out.textContent=e.message||'Dosya gönderilemedi.';if(id)api('/transfer/cancel',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({id})}).catch(()=>{})}}\n$('uploadfilebtn').onclick=uploadSelectedFile;$('refreshtransfers').onclick=refreshTransfers;\nasync function sendCast(){const out=$('caststatus');let parsed;try{parsed=new URL($('casturl').value.trim());if(!['http:','https:'].includes(parsed.protocol)||parsed.username||parsed.password)throw Error('Yalnızca kullanıcı bilgisi içermeyen http/https bağlantıları desteklenir.')}catch(e){out.textContent=e.message||'Geçerli bir site veya uygulama bağlantısı girin.';return}if(!approved){await connect();if(!approved){out.textContent='Önce TV ekranındaki HayCast eşleştirme isteğini onaylayın.';return}}if(!window.confirm('Bu bağlantı TV’ye gönderilecek. HayCast yalnızca açık video akışını arar; Player’da açmak için TV’de ayrıca onay gerekir. Devam edilsin mi?'))return;out.textContent='Video kaynağı aranıyor…';try{const r=await api('/cast',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({url:parsed.toString()})});let data={};try{data=await r.json()}catch{}if(!r.ok)throw Error(data.error||'Video bağlantısı TV’ye gönderilemedi.');out.textContent=data.message||'Video bağlantısı TV’ye gönderildi. TV onayı bekleniyor.'}catch(e){out.textContent=e.message||'Video bağlantısı gönderilemedi.'}};$('sendcast').onclick=sendCast;\n\ndocument.querySelectorAll('[data-tab]').forEach(b=>b.onclick=()=>{document.querySelectorAll('[data-tab]').forEach(x=>x.setAttribute('aria-selected',String(x===b)));document.querySelectorAll('.panel').forEach(x=>x.classList.toggle('hidden',x.id!==b.dataset.tab));if(b.dataset.tab==='screen')snapshot();if(b.dataset.tab==='media')refreshStatus()});\n$('sendtext').onclick=async()=>{try{const r=await api('/text',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({text:$('text').value})});if(!r.ok)throw Error('Metin gönderilemedi');$('text').value=''}catch(e){$('hint').textContent=e.message}};\n$('disconnect').onclick=async()=>{try{await api('/disconnect',{method:'POST'})}catch{}approved=false;setStatus('Oturum kapatıldı')};\nconst pad=$('touchpad');pad.addEventListener('pointerdown',e=>{lastPoint=[e.offsetX/pad.clientWidth,e.offsetY/pad.clientHeight];pad.setPointerCapture(e.pointerId)});\npad.addEventListener('pointerup',async e=>{if(!lastPoint)return;const end=[e.offsetX/pad.clientWidth,e.offsetY/pad.clientHeight];try{if(Math.hypot(end[0]-lastPoint[0],end[1]-lastPoint[1])<.025)await api('/tap',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({x:end[0],y:end[1]})});else await api('/swipe',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({x1:lastPoint[0],y1:lastPoint[1],x2:end[0],y2:end[1],duration:280})})}catch{}lastPoint=null});\n$('record').onclick=()=>{const img=$('preview');if(img.hidden||!img.src){$('screenmsg').textContent='Önce ekran görüntüsü alın.';return}if(!window.MediaRecorder){$('screenmsg').textContent='Bu tarayıcı video kaydını desteklemiyor.';return}const canvas=document.createElement('canvas'),ctx=canvas.getContext('2d');canvas.width=960;canvas.height=540;const stream=canvas.captureStream(1);recording=new MediaRecorder(stream);parts=[];recording.ondataavailable=e=>{if(e.data.size)parts.push(e.data)};recording.onstop=()=>{const a=document.createElement('a'),blob=new Blob(parts,{type:recording.mimeType||'video/webm'});a.href=URL.createObjectURL(blob);a.download='haycast-ekran-onizleme.webm';a.click();URL.revokeObjectURL(a.href)};recording.start();timer=setInterval(()=>{if(img.complete)ctx.drawImage(img,0,0,canvas.width,canvas.height)},1000);$('record').disabled=true;$('stoprecord').disabled=false};\n$('stoprecord').onclick=()=>{if(recording&&recording.state!=='inactive')recording.stop();clearInterval(timer);$('record').disabled=false;$('stoprecord').disabled=true};\nfunction beginPairPolling(){if(pairTimer)clearInterval(pairTimer);pairTimer=setInterval(()=>{if(!approved)connect();else{clearInterval(pairTimer);pairTimer=null}},3000)}\nlet gamepadPrev={},gamepadAxisAt=0;const gamepadActions={0:'ok',1:'back',2:'apps',3:'menu',4:'prev',5:'next',6:'vol_down',7:'vol_up',8:'ok',9:'menu',12:'up',13:'down',14:'left',15:'right'};\nfunction pollGamepads(){const pads=navigator.getGamepads?Array.from(navigator.getGamepads()).filter(Boolean):[];if(pads.length){const pad=pads[0];$('gamepadstatus').textContent='Bağlı: '+pad.id;const previous=gamepadPrev[pad.index]||[];pad.buttons.forEach((button,index)=>{const pressed=button.pressed||button.value>0.65;if(pressed&&!previous[index]&&gamepadActions[index]&&approved)command(gamepadActions[index]);previous[index]=pressed});gamepadPrev[pad.index]=previous;const axes=pad.axes||[];let action='';if(axes[0]<-0.65)action='left';else if(axes[0]>0.65)action='right';else if(axes[1]<-0.65)action='up';else if(axes[1]>0.65)action='down';if(action&&approved&&Date.now()-gamepadAxisAt>220){command(action);gamepadAxisAt=Date.now()}}else $('gamepadstatus').textContent='Oyun kolu bekleniyor…';requestAnimationFrame(pollGamepads)}\nwindow.addEventListener('gamepadconnected',e=>$('gamepadstatus').textContent='Bağlı: '+e.gamepad.id);window.addEventListener('gamepaddisconnected',()=>$('gamepadstatus').textContent='Oyun kolu bağlantısı kesildi.');if(navigator.getGamepads)requestAnimationFrame(pollGamepads);\nif(pairCode){base=location.origin+location.pathname;token='';localStorage.removeItem(tokenStorageKey());$('base').value=base;$('token').value='';connect();beginPairPolling()}if('serviceWorker'in navigator&&location.protocol==='https:')navigator.serviceWorker.register('./sw.js').catch(()=>{});\n})();\n</script></body></html>\n";
const UI_MANIFEST = "{\n  \"id\": \"./\",\n  \"name\": \"HayCast Kontrol Merkezi\",\n  \"short_name\": \"HayCast\",\n  \"description\": \"HayalOS TV için çok cihazlı uzaktan kumanda ve medya kontrol merkezi.\",\n  \"lang\": \"tr\",\n  \"start_url\": \"./\",\n  \"scope\": \"./\",\n  \"display\": \"standalone\",\n  \"orientation\": \"any\",\n  \"background_color\": \"#080b13\",\n  \"theme_color\": \"#101827\",\n  \"categories\": [\n    \"utilities\",\n    \"entertainment\"\n  ],\n  \"icons\": [\n    {\n      \"src\": \"./icon.svg\",\n      \"sizes\": \"any\",\n      \"type\": \"image/svg+xml\",\n      \"purpose\": \"any maskable\"\n    }\n  ]\n}";
const UI_SW = "const CACHE = \"haycast-shell-v2\";\nconst SHELL = [\"./\", \"./index.html\", \"./manifest.webmanifest\", \"./icon.svg\"];\nself.addEventListener(\"install\", event => {\n  event.waitUntil(caches.open(CACHE).then(cache => cache.addAll(SHELL)));\n  self.skipWaiting();\n});\nself.addEventListener(\"activate\", event => {\n  event.waitUntil(caches.keys().then(keys => Promise.all(keys.filter(key => key !== CACHE).map(key => caches.delete(key)))));\n  self.clients.claim();\n});\nself.addEventListener(\"fetch\", event => {\n  const request = event.request;\n  if (request.method !== \"GET\") return;\n  const url = new URL(request.url);\n  const isShellAsset = /\\/(index\\.html|manifest\\.webmanifest|icon\\.svg|sw\\.js)$/.test(url.pathname);\n  if (isShellAsset) {\n    event.respondWith(caches.match(request).then(hit => hit || fetch(request).then(response => {\n      if (response.ok) caches.open(CACHE).then(cache => cache.put(request, response.clone()));\n      return response;\n    })));\n    return;\n  }\n  if (request.mode === \"navigate\") {\n    event.respondWith(fetch(request).catch(() => caches.match(\"./index.html\")));\n  }\n  // API GETs (status, screen, content, transfers and pairing) always go to the network.\n});\n";
const UI_ICON = "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 512 512\">\n  <rect width=\"512\" height=\"512\" rx=\"112\" fill=\"#080b13\"/>\n  <circle cx=\"256\" cy=\"256\" r=\"188\" fill=\"none\" stroke=\"#e7bd67\" stroke-width=\"22\"/>\n  <path d=\"M150 140h42v92h128v-92h42v232h-42v-100H192v100h-42z\" fill=\"#f4f6fb\"/>\n  <path d=\"M256 72v42M256 398v42\" stroke=\"#e7bd67\" stroke-width=\"14\" stroke-linecap=\"round\"/>\n</svg>";
const SCOPES = ["remote", "screen", "apps", "player", "content", "media"];
const ROUTES = [
  [/^\/(command|text|tap|swipe)(\?|$)/, "remote"],
  [/^\/status(\?|$)/, "player"],
  [/^\/(content|play)(\?|$)/, "content"],
  [/^\/screen(\?|$)/, "screen"],
  [/^\/cast(\?|$)/, "media"],
  [/^\/transfer\/(status|start|chunk|complete|cancel|download)(\?|$)/, "media"],
  [/^\/disconnect(\?|$)/, "remote"]
];
const MAX_BODY = 780000;
export class HayCastRoom {
  constructor(state) { this.state = state; this.pendingRequests = new Map(); }
  async fetch(request) {
    const url = new URL(request.url), role = url.searchParams.get("role");
    if (request.headers.get("Upgrade")?.toLowerCase() === "websocket") {
      const pair = new WebSocketPair(), client = pair[0], server = pair[1];
      if (role === "tv") {
        const secret = (request.headers.get("Authorization") || "").replace(/^Bearer\s+/i, "");
        if (secret.length < 40) return new Response("Unauthorized", { status: 401 });
        const hash = await this.hash(secret), saved = await this.state.storage.get("tvHash");
        if (saved && saved !== hash) return new Response("Unauthorized", { status: 401 });
        if (!saved) await this.state.storage.put("tvHash", hash);
        for (const old of this.state.getWebSockets("tv")) try { old.close(4001, "TV reconnected"); } catch {}
        server.serializeAttachment({ role: "tv" }); this.state.acceptWebSocket(server, ["tv"]);
        return new Response(null, { status: 101, webSocket: client });
      }
      return new Response("Unsupported WebSocket role", { status: 400 });
    }
    if (request.method === "GET" && (url.pathname === "/" || url.pathname === "/index.html")) {
      return new Response(UI_HTML, { headers: { "Content-Type": "text/html; charset=utf-8", "Cache-Control": "no-store", "Content-Security-Policy": "default-src 'self'; img-src 'self' data: blob:; style-src 'self' 'unsafe-inline'; script-src 'self' 'unsafe-inline'; connect-src 'self'; base-uri 'none'; frame-ancestors 'none'", "X-Content-Type-Options": "nosniff", "Referrer-Policy": "no-referrer" } });
    }
    if (request.method === "GET" && url.pathname === "/manifest.webmanifest") return new Response(UI_MANIFEST, { headers: { "Content-Type": "application/manifest+json; charset=utf-8", "Cache-Control": "no-store" } });
    if (request.method === "GET" && url.pathname === "/sw.js") return new Response(UI_SW, { headers: { "Content-Type": "application/javascript; charset=utf-8", "Cache-Control": "no-store" } });
    if (request.method === "GET" && url.pathname === "/icon.svg") return new Response(UI_ICON, { headers: { "Content-Type": "image/svg+xml", "Cache-Control": "public, max-age=86400" } });
    if (request.method === "GET" && url.pathname === "/health") return Response.json({ ok: true, service: "HayCast Relay", protocol: 3 });
    if (request.method === "POST" && url.pathname === "/pair/open") {
      if (!await this.authorizeTv(request)) return new Response("Unauthorized", { status: 401 });
      const body = await request.json().catch(() => ({})), code = String(body.code || "");
      if (code.length < 24 || code.length > 128) return new Response("Invalid code", { status: 400 });
      await this.state.storage.put("pair", { code, expires: Date.now() + 600000 });
      return Response.json({ ok: true, expiresIn: 600 });
    }
    if (request.method === "GET" && url.pathname === "/pairing-status") {
      const token = url.searchParams.get("token") || "";
      if (token) {
        const record = await this.phoneRecord(token);
        if (!record) return Response.json({ ok: false, error: "Oturum geçersiz veya iptal edildi." }, { status: 403 });
        return Response.json({ ok: true, approved: true, pending: false, scopes: record.scopes || [] }, { headers: { "Cache-Control": "no-store" } });
      }
      const code = url.searchParams.get("pairCode") || "", pair = await this.state.storage.get("pair");
      if (!pair || pair.expires < Date.now() || pair.code !== code) return Response.json({ ok: false, error: "Eşleştirme kodu süresi doldu." }, { status: 403 });
      const clientId = url.searchParams.get("clientId") || "";
      if (!/^[a-f0-9-]{16,100}$/i.test(clientId)) return Response.json({ ok: false, error: "Telefon oturum kimliği geçersiz." }, { status: 400 });
      const clientHash = await this.hash(code + ":" + clientId), existingId = await this.state.storage.get("pairClient:" + clientHash);
      let pairRequest = existingId ? await this.state.storage.get("pairRequest:" + existingId) : null;
      if (!pairRequest) {
        const tv = this.state.getWebSockets("tv")[0];
        if (!tv) return Response.json({ ok: false, error: "TV röleye bağlı değil." }, { status: 503 });
        const requestId = crypto.randomUUID();
        pairRequest = { requestId, clientHash, name: (request.headers.get("user-agent") || "Telefon / tablet").slice(0, 100), created: Date.now(), expires: Date.now() + 600000, approved: false, rejected: false };
        await this.state.storage.put("pairClient:" + clientHash, requestId);
        await this.state.storage.put("pairRequest:" + requestId, pairRequest);
        tv.send(JSON.stringify({ type: "pair_request", requestId, deviceName: pairRequest.name }));
      }
      if (pairRequest.rejected || pairRequest.expires < Date.now()) return Response.json({ ok: false, error: "TV eşleştirme isteğini reddetti veya süre doldu." }, { status: 403 });
      return Response.json({ ok: true, approved: !!pairRequest.approved, pending: !pairRequest.approved, token: pairRequest.approved ? pairRequest.token : undefined, scopes: pairRequest.scopes || [] }, { headers: { "Cache-Control": "no-store" } });
    }
    if (request.method === "POST" && url.pathname === "/pair/approve") {
      if (!await this.authorizeTv(request)) return new Response("Unauthorized", { status: 401 });
      const body = await request.json().catch(() => ({})), requestId = String(body.requestId || "");
      const pairRequest = await this.state.storage.get("pairRequest:" + requestId);
      if (!pairRequest || pairRequest.expires < Date.now() || pairRequest.rejected) return Response.json({ ok: false, error: "Bekleyen eşleştirme bulunamadı." }, { status: 404 });
      const scopes = Array.isArray(body.scopes) ? body.scopes.filter(x => SCOPES.includes(x)) : ["remote"];
      if (!scopes.length) return Response.json({ ok: false, error: "En az bir izin seçilmelidir." }, { status: 400 });
      const token = this.randomToken(), hash = await this.hash(token);
      await this.state.storage.put("phone:" + hash, { name: pairRequest.name, created: Date.now(), expires: Date.now() + 2592000000, revoked: false, scopes });
      pairRequest.approved = true; pairRequest.token = token; pairRequest.scopes = scopes;
      await this.state.storage.put("pairRequest:" + requestId, pairRequest);
      return Response.json({ ok: true, deviceId: hash });
    }
    if (request.method === "POST" && url.pathname === "/pair/reject") {
      if (!await this.authorizeTv(request)) return new Response("Unauthorized", { status: 401 });
      const body = await request.json().catch(() => ({})), requestId = String(body.requestId || "");
      const pairRequest = await this.state.storage.get("pairRequest:" + requestId);
      if (pairRequest) { pairRequest.rejected = true; await this.state.storage.put("pairRequest:" + requestId, pairRequest); }
      return Response.json({ ok: true });
    }
    if (request.method === "GET" && url.pathname === "/devices") {
      if (!await this.authorizeTv(request)) return new Response("Unauthorized", { status: 401 });
      const entries = await this.state.storage.list({ prefix: "phone:" });
      return Response.json({ devices: Array.from(entries, ([key, value]) => ({ id: key.slice(6), name: value.name, scopes: value.scopes || [], created: value.created, expires: value.expires, revoked: !!value.revoked })) });
    }
    if (request.method === "POST" && url.pathname === "/phone/revoke") {
      if (!await this.authorizeTv(request)) return new Response("Unauthorized", { status: 401 });
      const body = await request.json().catch(() => ({})), hash = String(body.tokenHash || "");
      if (!/^[a-f0-9]{64}$/i.test(hash)) return new Response("Invalid device id", { status: 400 });
      const record = await this.state.storage.get("phone:" + hash);
      if (record) await this.state.storage.put("phone:" + hash, { ...record, revoked: true });
      return Response.json({ ok: true });
    }
    if (request.method === "POST" && url.pathname === "/phone/scopes") {
      if (!await this.authorizeTv(request)) return new Response("Unauthorized", { status: 401 });
      const body = await request.json().catch(() => ({})), hash = String(body.tokenHash || "");
      if (!/^[a-f0-9]{64}$/i.test(hash)) return new Response("Invalid device id", { status: 400 });
      const record = await this.state.storage.get("phone:" + hash);
      if (!record || record.revoked || record.expires < Date.now()) return new Response("Device not found", { status: 404 });
      const scopes = Array.isArray(body.scopes) ? body.scopes.filter(x => SCOPES.includes(x)) : [];
      if (!scopes.length) return new Response("At least one permission is required", { status: 400 });
      await this.state.storage.put("phone:" + hash, { ...record, scopes });
      return Response.json({ ok: true, scopes });
    }
    let permission = ROUTES.find(([pattern]) => pattern.test(url.pathname + url.search))?.[1];
    if (!permission || !["GET", "POST"].includes(request.method)) return new Response("Not found", { status: 404 });
    if (url.pathname === "/command" && request.method === "POST") {
      const action = String((await request.clone().json().catch(() => ({}))).action || "");
      const playerActions = new Set(["epg", "pip", "sources", "tools", "library", "settings", "search", "vol_up", "vol_down", "play_pause", "prev", "next", "seek_back", "seek_forward", "mute", "aspect"]);
      permission = action === "apps" || action === "recent" ? "apps" : playerActions.has(action) ? "player" : "remote";
    }
    const token = url.searchParams.get("token") || "", record = await this.phoneRecord(token), phoneHash = token ? await this.hash(token) : "";
    if (!record) return Response.json({ ok: false, error: "Cihaz oturumu geçersiz veya iptal edildi." }, { status: 403 });
    if (!(record.scopes || []).includes(permission)) return Response.json({ ok: false, error: "Bu cihaz için TV izni verilmedi." }, { status: 403 });
    let body = "";
    if (request.method === "POST") {
      const bytes = await request.arrayBuffer();
      if (bytes.byteLength > MAX_BODY) return new Response("Request too large", { status: 413 });
      body = new TextDecoder().decode(bytes);
    }
    const tv = this.state.getWebSockets("tv")[0];
    if (!tv) return Response.json({ ok: false, error: "TV çevrimdışı." }, { status: 503 });
    if (this.pendingRequests.size >= 8) return new Response("Too many requests", { status: 429 });
    const id = crypto.randomUUID(), headers = { "content-type": request.headers.get("content-type") || "application/json" };
    let resolveStart;
    const startPromise = new Promise(resolve => { resolveStart = resolve; });
    const state = { controller: null, started: false, resolveStart, timer: null, resetTimeout: null };
    const stream = new ReadableStream({ start(controller) { state.controller = controller; } });
    state.resetTimeout = () => {
      clearTimeout(state.timer);
      state.timer = setTimeout(() => {
        this.pendingRequests.delete(id);
        if (!state.started) state.resolveStart({ type: "rpc_response", status: 504, body: "TV yanıt vermedi." });
        else { try { state.controller?.error(new Error("TV yanıt akışı zaman aşımına uğradı.")); } catch {} }
      }, 60000);
    };
    this.pendingRequests.set(id, state);
    state.resetTimeout();
    tv.send(JSON.stringify({ type: "rpc", id, deviceId: phoneHash, method: request.method, path: url.pathname + url.search, headers, body }));
    const first = await startPromise;
    if (first.type !== "rpc_response_start") {
      clearTimeout(state.timer);
      this.pendingRequests.delete(id);
      const responseHeaders = new Headers(first.headers || {});
      responseHeaders.set("Cache-Control", "no-store");
      if (first.encoding === "base64") {
        const binary = Uint8Array.from(atob(String(first.body || "")), c => c.charCodeAt(0));
        return new Response(binary, { status: first.status || 502, headers: responseHeaders });
      }
      if (!responseHeaders.has("Content-Type")) responseHeaders.set("Content-Type", "application/json; charset=utf-8");
      return new Response(String(first.body || ""), { status: first.status || 502, headers: responseHeaders });
    }
    state.started = true;
    const responseHeaders = new Headers(first.headers || {});
    responseHeaders.set("Cache-Control", "no-store");
    if (!responseHeaders.has("Content-Type")) responseHeaders.set("Content-Type", "application/octet-stream");
    return new Response(stream, { status: first.status || 200, headers: responseHeaders });
  }
  async phoneRecord(token) {
    if (token.length < 40) return null;
    const hash = await this.hash(token), record = await this.state.storage.get("phone:" + hash);
    return !record || record.revoked || record.expires < Date.now() ? null : record;
  }
  async authorizeTv(request) {
    const secret = (request.headers.get("Authorization") || "").replace(/^Bearer\s+/i, "");
    const saved = await this.state.storage.get("tvHash");
    return secret.length >= 40 && !!saved && saved === await this.hash(secret);
  }
  async hash(value) {
    const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value));
    return Array.from(new Uint8Array(digest), b => b.toString(16).padStart(2, "0")).join("");
  }
  randomToken() { return Array.from(crypto.getRandomValues(new Uint8Array(32)), b => b.toString(16).padStart(2, "0")).join(""); }
  async webSocketMessage(socket, message) {
    const attachment = socket.deserializeAttachment() || {};
    let data;
    try { data = JSON.parse(typeof message === "string" ? message : new TextDecoder().decode(message)); }
    catch { socket.close(4000, "Invalid message"); return; }
    if (attachment.role === "tv" && typeof data.id === "string") {
      const pending = this.pendingRequests.get(data.id);
      if (!pending) return;
      if (data.type === "rpc_response_start") {
        pending.started = true;
        pending.resolveStart(data);
        pending.resetTimeout();
      } else if (data.type === "rpc_response_chunk") {
        pending.resetTimeout();
        try {
          const bytes = Uint8Array.from(atob(String(data.body || "")), c => c.charCodeAt(0));
          pending.controller?.enqueue(bytes);
        } catch (error) {
          clearTimeout(pending.timer);
          this.pendingRequests.delete(data.id);
          try { pending.controller?.error(error); } catch {}
        }
      } else if (data.type === "rpc_response_end") {
        clearTimeout(pending.timer);
        this.pendingRequests.delete(data.id);
        try { pending.controller?.close(); } catch {}
      } else if (data.type === "rpc_response") {
        clearTimeout(pending.timer);
        this.pendingRequests.delete(data.id);
        if (pending.started) {
          try { pending.controller?.error(new Error(String(data.body || "TV yanıt akışı kesildi."))); } catch {}
        } else pending.resolveStart(data);
      }
    }
  }
  async webSocketClose(socket) { try { socket.close(); } catch {} }
  async webSocketError(socket) { try { socket.close(1011, "Socket error"); } catch {} }
}
export default {
  async fetch(request, env) {
    const url = new URL(request.url), match = url.pathname.match(/^\/v1\/([a-f0-9]{32})(\/.*)?$/i);
    if (!match) return url.pathname === "/health" ? Response.json({ ok: true, service: "HayCast Relay", protocol: 3 }) : new Response("Not found", { status: 404 });
    const id = env.HAYCAST_ROOMS.idFromName(match[1].toLowerCase()), stub = env.HAYCAST_ROOMS.get(id), target = new URL(request.url);
    target.pathname = match[2] || "/";
    return stub.fetch(new Request(target, request));
  }
};