# Suivi de Cap

Ce fichier permet de reprendre le projet dans une nouvelle conversation. État au 27 décembre 2026 : **version 1.3 livrée** (comptes courant et épargne, revenus réguliers) ; dictée d'une dépense réussie sur le Galaxy S23 Ultra. Depuis, tout avance dans la **page de suivi** ; ses changements ne sont pas encore dans l'application Android.

## Reprendre dans une autre conversation

1. Joindre `Cap-1.3-projet-et-cle.zip` (dossier Cap du Drive ; tout y est sauf le modèle vocal, que `voix.sh` retélécharge), ou donner le dépôt GitHub **et** la clé `cle/`, qui n'est pas dans le dépôt.
2. Écrire par exemple : « Voici mon application Cap. Lis SUIVI-CAP.md, puis corrige ceci : … », avec une capture d'écran si possible.
3. Pour chaque nouvelle version : augmenter `versionCode` et `versionName` dans `app/build.gradle`, signer avec la **même clé**, puis installer par-dessus l'ancienne. Ne pas désinstaller Cap, sinon les données sont perdues (faire une sauvegarde avant, dans Réglages).

## Page de suivi (artefact)

Depuis le 27 décembre 2026, Cap s'utilise et se corrige d'abord dans une page privée, l'artefact « Cap, tableau de bord ». L'application Android sera mise à jour plus tard, quand tout sera validé.

- La page fait tourner le **même code** que l'application (`web/`), avec `artefact/pont.js` à la place du téléphone (base privée, dictée, téléchargements) et `artefact/tableau.js` pour le tableau de bord et le suivi. Dans `web/app.js`, `WEB` masque ce qui n'existe que sur le téléphone.
- Fichiers à envoyer : tout `web/`, puis `artefact/` par-dessus.
- Base de la page : `cap/etat` (données), `copies` (une par jour), `modifs` (demandes, réponse dans `r`), `tests`, `phrases` (phrase dite `p`, rangement `r`, corrections `c`, avis `v`, ce qu'il fallait `a`).
- **Pour préparer une nouvelle version :** lire `phrases`, `modifs` et `tests`, transformer les corrections en règles de rangement et en tests, corriger `web/app.js`, mettre la page à jour, puis seulement construire l'APK.
- Jamais de données personnelles dans ce dépôt.

### Fait dans la page, à porter dans la prochaine version Android

Le code est déjà dans `web/app.js` : il suffira de construire l'APK.

- **Compte par défaut** : une dépense sans compte précisé sort du compte courant, puis de l'épargne ; elle est coupée en deux lignes liées (`sp`) si le compte courant ne suffit pas. Réglage `cfg.ord`, dans Réglages > Dépenses sans compte précisé. Tests : `tests/comptes.js`.
- **Listes d'achats** (`liste`) : une dépense par article, total annoncé.
- **Quantité x prix** : seulement avec « chacun », « pièce » ; le total dit l'emporte, avec « À vérifier » s'il ne correspond pas.
- **Étapes** : « et après j'irai… » crée un rendez-vous par étape, une heure plus tard si l'heure n'est pas dite.
- **Intitulés** (`net`) sans mots de remplissage ; mots vagues (`VAGUE`) jamais appris pour le classement ; « Ok » en début de phrase ignoré.
- **Dons** : « J'ai donné 5 000 francs… » et « sortis du compte Airtel Money » sont compris comme une dépense.
- **Dépenses de chaque mois** (`S.mens` avec `k:-1`) : dîme, loyer, envoi à la famille… Ajoutées seules au jour dit, après les revenus du même jour, une seule fois, et rattrapées si Cap est restée fermée. Jour fixe, ou jour de semaine qui suit une date (`js` : « le dimanche qui suit le 25 », toujours après le 25, parfois le mois suivant ; `mq` garde le mois compté). Finances > Chaque mois, ou à la voix (`mensDep`). Tests : `tests/mensuel.js`.
- **Rubrique « Offrande à l'Éternel »** (`OFF`) : offrandes, dîmes, quêtes, église ; « Dons et cadeaux » garde les cadeaux.
- **Reformulations** (`redit`) : « 2 000. 600 francs » = 2 600 ; « enlève 30 000 dans Airtel Money, j'ai remis… » = une dépense sur ce compte.
- Tests : `tests/consignes.js`. Page entière : essayée avec une base simulée et la vraie base, sur petit et grand écran.

### Reste à faire

- Essayer les listes avec une vraie voix, puis cocher les tests dans la page.
- Lire `phrases` et `modifs` avant chaque reprise.
- Quand tout convient : version 1.4 (`versionCode` 5), même clé, puis transfert des données de la page vers le téléphone par une sauvegarde.

## Le besoin

Une application personnelle et professionnelle pour Android (Galaxy S23 Ultra), utilisable hors ligne et surtout **à la voix** : on parle, Cap range. Tâches, agenda, finances, projets, objectifs, habitudes, rappels et rapports, pour ne rien oublier.

## Déroulement et décisions

| Étape | Demande | Décision |
|---|---|---|
| 1. Plan | Application complète, bien dessinée, plan validé avant de lancer | Recherche, plan, puis maquette avant tout développement |
| 2. Nom | Une bonne proposition de nom | **Cap** |
| 3. Voix | Donner des instructions audio | Bouton « Parler » partout ; une phrase peut contenir plusieurs demandes |
| 4. Design | Boutons 3D, rendu plus propre | Boutons en relief, dégradé bleu-violet, police Geist |
| 5. Agenda | Vues semaine et mois, Google Agenda | Synchronisation dans les deux sens par l'agenda du téléphone |
| 6. Suivi | Objectifs, projets, aucun oubli | Objectifs par étapes, montant, nombre, pourcentage ou projet |
| 7. Rapports | Par jour, mois ou période | Rapports sur toute période, export PDF et Excel |
| 8. Images | S'inspirer de l'application d'habitudes Streaks | Images 3D par type de tâche, anneaux de progression |
| 9. Habitudes | Les ajouter | Habitudes quotidiennes, certains jours ou x fois par semaine |
| 10. Lancement | Bien vérifier avant l'envoi | Application Android native, testée puis livrée en 1.0 |
| 11. Sauvegarde | Dépôt public, Drive, fichier de suivi | Clé de signature **exclue** du dépôt public, gardée dans le Drive privé |

Autres choix : montants en FCFA ; comptes Espèces, Banque, Airtel Money et Moov Money ; aucune permission internet ; données chiffrées sur le téléphone avec 7 copies quotidiennes ; verrou par empreinte ou code, facultatif ; sauvegarde protégée par mot de passe.

## Travail réalisé

- **Interface** (`web/`) : accueil, tâches, agenda, objectifs, finances, projets, habitudes, rapports, réglages, premier démarrage.
- **Compréhension des phrases** (`web/app.js`) : dates, heures, montants, répétitions, comptes, catégories, transferts, dettes, corrections, questions.
- **Partie Android** (`app/src/main/java/app/cap/perso/`) :
  - `MainActivity` : page, pont `CapN`, verrou, autorisations, partage
  - `Coffre` : stockage chiffré et copies
  - `Rappels`, `Alarme`, `Reveil` : notifications à l'heure, boutons « Fait » et « Dans 10 min », reprise après redémarrage
  - `Agenda` : agenda du téléphone ; Cap ne supprime que ce que Cap a créé
  - `Micro` : reconnaissance du téléphone, sinon Vosk français embarqué
- **Tests** (`tests/`) : voir `LISEZ-MOI.md`.

## Vérifié

- Android 14 virtuel : démarrage, dictée simulée, réouverture avec données conservées, rappel reçu à la minute avec Cap fermée, bouton « Fait », agenda, PDF et partage, verrou par code, ouverture du micro hors ligne.
- Version optimisée essayée dans sa variante pour téléphone virtuel. Le fichier livré est la même application compilée pour les vrais téléphones (arm64) : signature, alignement et contenu contrôlés, mais il n'a pas été exécuté.
- Tests de l'interface : tous passés.

## Versions

- **1.0** : s'ouvre bien sur le Galaxy S23 Ultra, mais « Parler » restait bloqué sur « Le micro se prépare… ».
- **1.1** : si le service vocal du téléphone ne répond pas en 2,5 s, Cap passe au micro intégré, puis évite ce service pendant un jour. L'écran ne peut plus attendre plus de 20 s. Une fenêtre système devant Cap ne fige plus l'écoute. Reproduit et testé avec un service vocal muet (`TelephoneTest#microMuet`, `tests/muet.js`). La cause exacte sur le S23 est déduite du code, pas mesurée.
- **1.2** : Cap crée seul une catégorie quand il reconnaît un thème nouveau (12 thèmes, table `THM` dans `web/app.js`). Mot inconnu : bouton « Choisir ou créer une catégorie », puis Cap s'en souvient. Catégories ajoutées : renommer ou supprimer dans Réglages. Les dépenses déjà dans « Autre » sont reclassées une fois au premier lancement. Le premier mot reconnu l'emporte (« taxi du marché » va dans Transport). Tests : `tests/categories.js`.
- **1.3** : « Banque » est séparée en compte courant et compte épargne (Cap demande où va l'argent déjà noté, `accTo`). Revenus de chaque mois (`S.mens`) : réglés une fois, ajoutés seuls au jour dit, rattrapés si Cap est restée fermée, jamais deux fois. Versements attendus (`S.deps`) : Cap demande chaque jour prévu, l'argent n'entre qu'après « Reçu » (accueil, notification ou voix) ; décompte par mois. Aucun montant réel n'est écrit dans le code. Tests : `tests/revenus.js`.

## Pas encore vérifié

- Vrai Samsung (surtout la mise en veille), davantage de phrases avec la vraie voix, vrai compte Google Agenda, empreinte.
- Rappels après un redémarrage complet du téléphone, et raccourcis de l'icône.

## Points connus

- Voix hors ligne : 35 phrases sur 44 rangées à l'identique avec une voix de synthèse. « Cinq mille » a parfois été compris « cent mille » : toujours relire le montant.
- En mode Automatique, la voix peut passer par le service de Google ou de Samsung. Réglages > Voix > « Toujours hors ligne » l'évite.
- Rendez-vous mensuel le 29 ou le 30 : Google Agenda saute février, Cap garde le dernier jour du mois.

## Suite proposée

1. Installer la 1.3 et répondre à la question sur « Banque » dans Finances, toucher Réglages > Tester un rappel, dicter quelques phrases.
2. Noter ce qui est mal compris ou mal affiché.
3. Corriger dans une version 1.3.

## Construire (pour le développeur)

JDK 21, SDK Android 36, AGP 8.13.2. Copier la clé dans `cle/`, lancer `sh voix.sh` si le modèle vocal manque, puis `gradle assembleRelease lintRelease`. Résultat : `app/build/outputs/apk/release/app-release.apk`. Essai sur émulateur : ajouter `-Pabi=x86_64`. Tests : Node et Playwright.
