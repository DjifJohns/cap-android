/* listes d'achats, quantités, étapes, intitulés propres, mots vagues */
const L=require('./lib'),{eq}=L;
const V=(o={})=>({v:1,id:100,tasks:[],events:[],projects:[],tx:[],debts:[],goals:[],habits:[],budgets:{},cfg:{ok:1,th:1},accs:['Espèces','Compte courant','Compte épargne','Airtel Money','Moov Money'],start:{},...o});
const dit=(p,t)=>p.evaluate(t=>{const n=capT.S.id;capRun(t);return capT.S.tx.filter(x=>x.id>n).map(x=>[x.t,x.a,x.c,x.w])},t);
const essai=async(p,t,z)=>eq(await dit(p,t),z.map(x=>x.length<4?[...x,'Espèces']:x),t);
const VE='Vêtements',AL='Alimentation',BE='Beauté et soins';
L.run({
 quantite:async()=>{const p=await L.open({s:V()});
  await essai(p,"Ok j'ai acheté deux chaussures à 20 000 chacune au marché aujourd'hui",[['2 chaussures au marché',40000,VE]]);
  await essai(p,"Ok j'ai acheté deux chaussures de 2000 chacun dans 40 miles au marché aujourd'hui",[['2 chaussures au marché',40000,VE]]);
  await essai(p,"J'ai acheté trois polos à 18 000, 6 000 chacun",[['3 polos',18000,VE]]);
  await essai(p,"J'ai payé 2 shawarma à 1 000 francs chacun",[['2 shawarma',2000,AL]]);
  await essai(p,"J'ai dépensé 5 000 francs pour le taxi",[['Taxi',5000,'Transport']]);eq(await p.evaluate(()=>capT.S.tasks.length),0,'pas de tâche Ok');return'ok'},
 liste:async()=>{const p=await L.open({s:V()}),A=[['2 chaussures',40000,VE],['3 polos',18000,VE],['Pardessus',15000,VE],['4 ensembles complets pour hommes',60000,VE],['Jean',5000,VE],['Polo',5000,VE],['2 shawarma',2000,AL]];
  await essai(p,"J'ai acheté deux chaussures à 20 000 chacune donc ça fait 40 000, trois polos à 18 000 donc 6 000 chacun, un pardessus à 15 000, quatre ensembles complets pour hommes à 15 000 chacun donc au total 60 000, un jean à 5 000 et un autre polo à 5 000, deux shawarma à 1 000 francs chacun",A);
  await essai(p,"Voici les courses faites au marché aujourd'hui deux chaussures à 20 000 chacune trois polos à 6 000 chacun un pardessus à 15 000",A.slice(0,3));
  await essai(p,"J'ai acheté du pain à 1 000 francs, du savon à 500 francs et du riz à 12 000 francs, le tout avec Airtel Money",[['Pain',1000,AL,'Airtel Money'],['Savon',500,BE,'Airtel Money'],['Riz',12000,AL,'Airtel Money']]);
  await essai(p,"J'ai dépensé 5 000 francs pour le taxi et 3 000 francs pour le pain",[['Taxi',5000,'Transport'],['Pain',3000,AL]]);await essai(p,"voilà il y a deux chaussures au prix de gros de 20 000 chacune donc ça fait 40 000 achetées et trois polos qui ont été pris à 18 000 donc ça revenait à 6 000 chacun",[['2 chaussures',40000,VE],['3 polos',18000,VE]]);return'ok'},
 don:async()=>{const p=await L.open({s:V()}),D="Offrande à l'Éternel",A='Airtel Money';await essai(p,"J'ai donné 6 000 francs comme offrande à l'église avec Airtel Money",[["Offrande à l'église",6000,D,A]]);await essai(p,"6 000 donnés comme offrande à l'église aujourd'hui sortis du compte Airtel Money",[["Offrande à l'église",6000,D,A]]);await essai(p,"J'ai donné 5 000 francs à Paul",[['Paul',5000,'Autre']]);await essai(p,'Marc m\'a donné 5 000 francs',[['Marc',5000,'Revenu']]);await p.evaluate(()=>capRun('Rappelle-moi de donner 5 000 francs à Paul demain'));eq(await p.evaluate(()=>capT.S.tasks.length),1,'rappel');return'ok'},
 remis:async()=>{const p=await L.open({s:V()}),A='Airtel Money',P='Argent de poche';await essai(p,"J'ai aussi acheté un dîner aujourd'hui au boulot pour 2 000. 600 francs CFA",[['Dîner au boulot',2600,'Alimentation']]);await essai(p,"J'ai acheté un poulet à 5 000. Rappelle-moi d'appeler Paul demain",[['Poulet',5000,'Alimentation']]);await essai(p,"Enlève 30 000 dans le Airtel Money parce que j'ai remis à Paul son argent de poche",[['Paul son argent de poche',30000,P,A]]);await essai(p,"J'ai remis 10 000 francs à Paul avec Airtel Money",[['Paul',10000,'Autre',A]]);return'ok'},
 total:async()=>{const p=await L.open({s:V()});await p.evaluate(x=>{CapN.mic=()=>setTimeout(()=>{capEv('mic',{s:'ready'});capEv('mic',{s:'final',t:x})},30)},"J'ai acheté deux polos à 6 000 chacun, un jean à 5 000 et du pain à 1 000");await p.click('#mic');await p.waitForSelector('text=C\'est rangé');eq((await p.innerText('#sh')).replace(/\s/g,' ').includes('Total : 18 000 F pour 3 dépenses'),true,'total annoncé');await p.screenshot({path:L.S+'liste.png'});return'ok'},
 titres:async()=>{const p=await L.open({s:V({learn:{rajoute:'Autre',donc:'Autre',achat:'Appareils',sacs:'Autre'}})});eq(await p.evaluate(()=>Object.keys(capT.S.learn)),['sacs'],'mots vagues oubliés');
  await essai(p,"Rajoute 70 000 francs de dépenses pour des écouteurs",[['Écouteurs',70000,'Appareils']]);
  await essai(p,"Rajoute 4 500 francs de dépenses pour les sacs au marché",[['Sacs au marché',4500,'Autre']]);
  await essai(p,"Dépenses effectuées pour des croissants et de l'eau 3 000 francs",[["Croissants et de l'eau",3000,AL]]);
  await essai(p,"Rajoute 12 000 francs de dépenses pour les sous-vêtements donc débardeur et calcif",[['Sous-vêtements : débardeur et calcif',12000,VE]]);
  await essai(p,"J'ai dépensé 3 000 francs pour l'achat du déjeuner",[['Déjeuner',3000,AL]]);
  await essai(p,"Rajoute 300 000 avance pour l'achat d'un nouveau téléphone Samsung",[["Avance pour l'achat d'un nouveau téléphone Samsung",300000,'Appareils']]);
  await essai(p,"J'ai payé 10 000 francs d'eau",[['Eau',10000,'Logement']]);return'ok'},
 etapes:async()=>{const p=await L.open({s:V()});await p.evaluate(t=>capRun(t),"Je dois aller chez le coiffeur demain à 10 heures et après je dois aller à la microfinance pour un dépôt de chèque et après j'irai au marché faire des courses");
  eq(await p.evaluate(()=>capT.S.events.map(e=>[e.t,e.h])),[['Chez le coiffeur','10:00'],['Microfinance pour un dépôt de chèque','11:00'],['Au marché faire des courses','12:00']],'trois');
  await p.evaluate(()=>{capT.S.events=[];capRun("Je dois aller chez le coiffeur dans 5 minutes et après aux alentours de 15 heures je dois aller à la banque")});eq(await p.evaluate(()=>{const q=new Date(Date.now()+3e5),e=capT.S.events;return[e.length,Math.abs(new Date(e[0].d+'T'+e[0].h)-q)<12e4,e[1]?.h]}),[2,true,'15:00'],'dans 5 minutes');
  await p.evaluate(()=>{capT.S.events=[];capRun('Je dois appeler Paul demain')});eq(await p.evaluate(()=>[capT.S.tasks.length,capT.S.events.length]),[1,0],'une tâche reste une tâche');return'ok'}
});
