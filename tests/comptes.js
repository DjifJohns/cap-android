/* dépenses sans compte précisé : compte courant, puis épargne */
const L=require('./lib'),{eq}=L;
const V=(o={})=>({v:1,id:100,tasks:[],events:[],projects:[],tx:[],debts:[],goals:[],habits:[],budgets:{},cfg:{ok:1,th:1,ord:1},accs:['Espèces','Compte courant','Compte épargne','Airtel Money','Moov Money'],start:{'Compte courant':10000,'Compte épargne':50000,'Airtel Money':20000},...o});
const dit=(p,t)=>p.evaluate(t=>capRun(t).join(' ; ').replace(/\s/g,' '),t),so=p=>p.evaluate(()=>['Espèces','Compte courant','Compte épargne','Airtel Money'].map(a=>capW.bal(a)));
L.run({
 regle:async()=>{const p=await L.open({s:V()});
  await dit(p,"J'ai dépensé 4 000 francs pour le taxi");eq(await so(p),[0,6000,50000,20000],'courant');
  const r=await dit(p,"J'ai dépensé 10 000 francs de courses");eq(await so(p),[0,0,46000,20000],'partagée');eq(/6 000 F sur Compte courant et 4 000 F sur Compte épargne/.test(r),true,r);
  await dit(p,"J'ai dépensé 1 000 francs de pain");eq(await so(p),[0,0,45000,20000],'épargne');
  await dit(p,"J'ai dépensé 2 000 francs pour le taxi avec Airtel Money");await dit(p,"J'ai payé 500 francs de pain en espèces");eq(await so(p),[-500,0,45000,18000],'compte dit');
  await dit(p,"J'ai reçu 3 000 francs de Marc");eq(await so(p),[2500,0,45000,18000],'argent reçu');
  await dit(p,"J'ai prêté 1 000 francs à Paul");eq(await so(p),[1500,0,45000,18000],'prêt');return r},
 supprime:async()=>{const p=await L.open({s:V()});await dit(p,"J'ai dépensé 15 000 francs de courses");eq(await so(p),[0,0,45000,20000],'avant');await dit(p,'Supprime la dernière dépense');eq(await p.evaluate(()=>capT.S.tx.length),0,'les deux parties');eq(await so(p),[0,10000,50000,20000],'rendu');return'ok'},
 reglage:async()=>{const p=await L.open({s:V({cfg:{ok:1,th:1}})});await dit(p,"J'ai dépensé 1 000 francs de pain");eq((await so(p))[0],-1000,'sans la règle');await p.evaluate(()=>capT.tab('set'));await p.click('[data-ord]');await p.selectOption('#ox','1');await p.click('#okf');await dit(p,"J'ai dépensé 1 000 francs de pain");eq(await so(p),[-1000,9000,50000,20000],'règle activée');return'ok'}
});
