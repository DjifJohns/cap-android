# Cap, application Android

- `web/` : l'interface (app.js, style.css, images). Aucun outil de construction.
- `app/` : la partie Android en Java (stockage chiffré, rappels, agenda, voix, verrou, fichiers).
- `SUIVI-CAP.md` : l'historique, les décisions et la suite.
- `cle/` : la clé de signature, absente du dépôt public. **À garder précieusement et à ne jamais partager** : sans elle, une mise à jour ne peut pas s'installer par-dessus l'application existante.
- `tests/` : tests de l'interface (`node tests/a.js`, `tests/multi.js`, `tests/ecrans.js`) avec un téléphone simulé.

Construire : JDK 21, SDK Android 36, puis `gradle assembleRelease`.
Le modèle vocal (`app/src/main/assets/voix-fr`) vient de https://alphacephei.com/vosk/models/vosk-model-small-fr-0.22.zip  : `sh voix.sh` l'installe.
Augmenter `versionCode` dans `app/build.gradle` à chaque nouvelle version.

Licences : Vosk et son modèle français (Apache 2.0), Fluent Emoji (MIT), Lucide (ISC), Geist (OFL), jsPDF (MIT), fflate (MIT), AndroidX (Apache 2.0).
