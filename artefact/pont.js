/* Remplace le téléphone : données gardées dans la base privée de la page, dictée, téléchargements.
   cap/etat = {j: données en JSON (ou z: compressées), n: numéro, at, by} ; copies/<jour> = copie du matin */
{
const el=i=>document.getElementById(i),sid=Math.random().toString(36).slice(2),LS='cap-attente',theme0=document.documentElement.dataset.theme;
const etat=(t,ko)=>{el('w-etat').textContent=t;el('w-etat').classList.toggle('ko',!!ko)};
const stock={get(){try{return JSON.parse(localStorage.getItem(LS))}catch{return null}},set(v){try{v?localStorage.setItem(LS,JSON.stringify(v)):localStorage.removeItem(LS)}catch{}}};
const use=n=>window.claude?.use?window.claude.use(n).catch(()=>null):Promise.resolve(null);
const flux=async(b,C)=>new Uint8Array(await new Response(new Blob([b]).stream().pipeThrough(C)).arrayBuffer());
const b64=u=>{let s='';for(let i=0;i<u.length;i+=32768)s+=String.fromCharCode(...u.subarray(i,i+32768));return btoa(s)},ub=s=>Uint8Array.from(atob(s),c=>c.charCodeAt(0));
/* un document est limité à 256 Ko : au-delà, on compresse */
const range=async j=>new TextEncoder().encode(j).length<200000?{j}:{z:b64(await flux(new TextEncoder().encode(j),new CompressionStream('gzip')))};
const ouvre=async d=>d.j??new TextDecoder().decode(await flux(ub(d.z),new DecompressionStream('gzip')));
let db,doc,n=0,cur='',att=null,busy=0,dict=null,dl=null,tim=0,essai=0;
const W=window.CapPont={db:null,sid,etat,change(){},use,ouvre,range};
const pousse=async()=>{if(busy||att===null)return;busy=1;const j=att;etat('Enregistrement…');
 try{await doc.set({...await range(j),n:n+1,at:new Date().toISOString(),by:sid});n++;cur=j;essai=0;if(att===j){att=null;stock.set(null);etat('Enregistré')}busy=0;if(att!==null)pousse()}
 catch(e){busy=0;essai++;etat('Pas encore enregistré, nouvel essai…',1);setTimeout(pousse,Math.min(60000,3000*essai))}};
const recu=async s=>{if(!s.exists||s.metadata?.fromCache)return;const d=s.data();if(d.by===sid||d.n<=n)return;const j=await ouvre(d);if(j===cur)return;
 if(att!==null||busy){try{await db.doc('copies/conflit-'+d.n+'-'+sid).set({...await range(j),at:d.at,conflit:1})}catch{}n=Math.max(n,d.n);return}
 n=d.n;cur=j;window.capW.adopt(JSON.parse(j));W.change();etat('Mis à jour depuis un autre appareil')};
let parle='',veille=0,ecoute=0;const fin=()=>{clearTimeout(veille);veille=setTimeout(()=>{if(ecoute)dict.stop().catch(()=>{})},2600)};
window.CapN={web:1,load:()=>cur,save(z){if(z===cur&&att===null||z===att)return;att=z;stock.set({j:z,n});clearTimeout(tim);tim=setTimeout(pousse,350);clearTimeout(W.r);W.r=setTimeout(()=>W.change(),30)},
 phrase:(p,L)=>setTimeout(()=>W.phrase?.(p,L),0),
 status:()=>JSON.stringify({notif:1,exact:1,batt:1,mic:1,cal:0,lock:0,bio:0,inst:'page',ver:'1.3, page de suivi'}),
 auto(){if(theme0)document.documentElement.dataset.theme=theme0;else delete document.documentElement.dataset.theme},
 ask(){},pend:()=>'[]',bar(){},test(){},lock(){},calList:()=>'[]',calRead:()=>'[]',calPut:()=>'',calGet:()=>'',calDel(){},calSync(){},calOpen(){},
 schedule(s){clearTimeout(W.al);const x=JSON.parse(s).L.find(x=>x.at>Date.now()&&x.at<Date.now()+864e5);if(x)W.al=setTimeout(()=>{W.toast?.('Rappel : '+x.t);window.capEv('resume',{go:''})},x.at-Date.now()+50)},
 mic(){if(!dict){setTimeout(()=>window.capEv('mic',{s:'err'}),0);return}parle='';ecoute=1;dict.start().catch(()=>{ecoute=0;window.capEv('mic',{s:'err'})})},
 micStop(){if(ecoute)dict.stop().catch(()=>{})},
 share(...a){this.saveAs(...a)},async saveAs(nom,mime,b){try{if(!dl)throw 0;await dl.save({filename:nom,data:new Blob([ub(b)],{type:mime})});window.capEv('saved',{ok:1})}catch{W.toast?.('Le fichier n\'a pas été téléchargé.')}},
 shareText(t){navigator.clipboard.writeText(t).then(()=>W.toast?.('Rapport copié'),()=>W.toast?.('Copie refusée par le navigateur'))},
 pick(){const i=document.createElement('input');i.type='file';i.onchange=async()=>{const f=i.files[0];if(f)window.capEv('file',{d:b64(new Uint8Array(await f.arrayBuffer()))})};i.click()}};
const script=u=>new Promise((ok,ko)=>{const s=document.createElement('script');s.src=u;s.onload=ok;s.onerror=ko;document.body.append(s)});
const panne=t=>{etat('Hors service',1);document.querySelector('.w-att').textContent=t};
(async()=>{
 const lent=setTimeout(()=>panne('Le chargement est long. Vérifiez votre connexion, puis rouvrez la page. Vos données ne sont pas perdues.'),12000);
 db=W.db=await use('db');if(!db){clearTimeout(lent);return panne('Vos données ne sont pas accessibles ici. Ouvrez cette page connecté à votre compte Claude.')}
 doc=db.doc('cap/etat');let ok=0;
 doc.onSnapshot(async s=>{if(ok)return recu(s);if(s.metadata?.fromCache)return;ok=1;clearTimeout(lent);
  if(s.exists){const d=s.data();n=d.n;cur=await ouvre(d)}
  const p=stock.get();if(p&&p.j!==cur){if(p.n===n){cur=p.j;att=p.j}else{try{await db.doc('copies/conflit-'+n+'-'+sid).set({...await range(p.j),at:new Date().toISOString(),conflit:1})}catch{}stock.set(null)}}
  if(cur)copie(cur);
  try{await script('app.js');await script('tableau.js')}catch{return panne('Une partie de la page n\'a pas pu se charger. Rouvrez-la.')}
  etat('Enregistré');if(att!==null)pousse()},()=>panne('Vos données n\'ont pas pu être lues. Rouvrez la page dans un instant.'));
 dl=await use('downloads');dict=await use('dictation');
 if(dict){dict.onPartial(({text})=>{fin();window.capEv('mic',{s:'part',t:(parle+' '+text).trim()})});dict.onFinal(({text})=>{fin();parle=(parle+' '+text).trim();window.capEv('mic',{s:'part',t:parle})});
  dict.onState(({state})=>{if(state==='listening')window.capEv('mic',{s:'ready'});else if(state==='idle'&&ecoute){ecoute=0;clearTimeout(veille);window.capEv('mic',{s:'final',t:parle})}})}
})();
/* une copie par jour, les 30 dernières gardées */
const copie=async j=>{const d=new Date(),k=d.getFullYear()+'-'+String(d.getMonth()+1).padStart(2,'0')+'-'+String(d.getDate()).padStart(2,'0');try{const c=db.doc('copies/'+k),s=await c.get();if(!s.exists)await c.set({...await range(j),at:d.toISOString()});const L=(await db.collection('copies').get()).docs.filter(x=>/^\d{4}-/.test(x.id)).sort((a,b)=>b.id.localeCompare(a.id));for(const x of L.slice(30))await db.doc('copies/'+x.id).delete()}catch{}};
document.addEventListener('visibilitychange',()=>{if(!document.hidden&&window.capEv)window.capEv('resume',{go:''})});
}
