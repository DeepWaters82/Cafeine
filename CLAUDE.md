# CLAUDE.md — Caféine

**Caféine** : appli Android qui garde l'écran allumé pour une durée choisie (2 min, 5 min, 10 min, sans limite), depuis une tuile des réglages rapides ou l'appli. Reprise du module Caféine d'Andromate, avec des idées de « Keep Screen On » (F-Droid, arrêt sur batterie faible). Interface en français. Aucune autorisation Internet.

## Principes

- Même approche que `Still/` et `GamesHive/` : **Kotlin + vues du framework uniquement**, aucune dépendance, interface construite en code. APK release ≈ 65 Ko. Ne pas ajouter de bibliothèque sans le demander.
- Material You : couleurs du système (`res/values-v31`, `-v34`, variantes `-night`), palette café (`cafe.xml`) avant Android 12. Tout passe par `Pal` (Ui.kt), jamais de couleur en dur.
- Textes d'explication **courts** (13 sp, une ligne si possible) : demandé par l'utilisateur.

## Fichiers (`app/src/main/java/io/github/deepwaters82/cafeine/`)

| Fichier | Rôle |
|---|---|
| `Prefs.kt` | Préférences `cafeine` : durée par défaut, luminosité, arrêts (écran éteint, batterie ≤ `LOW_BATTERY` = 20 % hors charge), tasse dans la barre d'état, notification balayable ; état `until` (−1 inactif, 0 sans limite, sinon heure de fin), `lastMinutes`. `durationLabel` / `chipLabel` (« Infini ») / `remainingLabel` |
| `Awake.kt` | Commandes : `start(minutes)`, `extend`, `stop`, `refresh` (réglage changé), `isActive` (service lancé **et** durée non écoulée), `remainingMs`, écouteurs des écrans, `syncTile` |
| `AwakeService.kt` | Service de premier plan (`specialUse`) + verrou d'écran `SCREEN_BRIGHT`/`SCREEN_DIM` + `ON_AFTER_RELEASE`. Fin programmée (`Handler`), récepteurs écran éteint et batterie. Notification : compte à rebours (`setChronometerCountDown`), actions Arrêter et +5 min, vapeur animée 4 s au démarrage. Canaux `active` (tasse visible) et `quiet` (MIN). Relancé par Android (intent nul) : relit `until` |
| `CafeineTile.kt` | Tuile : appui = durée par défaut ou arrêt ; sous-titre = durée par défaut, « Encore 4:32 » ou « Sans limite » (rafraîchi chaque seconde volet ouvert) ; vapeur animée à l'activation |
| `DurationActivity.kt` | Appui long sur la tuile (`QS_TILE_PREFERENCES`) : carte flottante avec les 4 durées (défaut mise en avant), Arrêter, Réglages |
| `MainActivity.kt` | Carte d'état (accent quand actif, compte à rebours, Arrêter, +5 min), « Démarrer pour », réglages, tuile (`requestAddTileService`). Bande opaque derrière la barre d'état |
| `Ui.kt` | Repris de Games Hive : `Pal`, `Motion`, boutons, `M3Switch`, `card`, `chip` |

## Compiler

Comme Still et Games Hive : JDK 21 de `%LOCALAPPDATA%\Android\jdk21`, Gradle 9.3.1 hors ligne, AGP 9.1.1, Kotlin forcé en 2.4.21.

```powershell
$env:JAVA_HOME = "$env:LOCALAPPDATA\Android\jdk21"
& "$env:LOCALAPPDATA\Android\gradle-9.3.1\bin\gradle.bat" --offline assembleRelease
Copy-Item app\build\outputs\apk\release\app-release.apk dist\Cafeine-<version>.apk
```

**Signature** : clé de l'utilisateur `%USERPROFILE%\.android-keys\cafeine-release.jks` + `cafeine.properties` (alias `cafeine`, `CN=Cafeine`), créée par lui avec `tools/creer-cle.ps1` (ne jamais lire ni afficher le mot de passe). Empreinte SHA-256 : `155f10706c0261372a5b5fcc9d955424b476d68c052799ef478d917295f2de30`.

## Points d'attention

- **Tuile et panneau** : un appui ne ferme pas le panneau (vérifié sur le Nothing). L'appui long ouvre `DurationActivity`, et Android ferme alors toujours le panneau (ouverture d'une activité) : choix de l'utilisateur de garder l'appui = durée par défaut plutôt qu'un menu par-dessus le panneau (`TileService.showDialog`).
- **Notification** : Android exige une notification pour le service, et la tasse de la barre d'état n'existe que par elle. « Notification à balayer » (`setOngoing(false)`, Android 14+) : Caféine continue, la tasse disparaît avec. Pas vérifié par un vrai balayage.
- Tests par adb : lancer avec `am start -n io.github.deepwaters82.cafeine/.MainActivity`, **pas `monkey`** (il injecte un toucher au hasard : il a coupé « Luminosité normale » au premier essai). uiautomator peut lire des textes en retard : se fier aux captures. `cmd statusbar click-tile io.github.deepwaters82.cafeine/.CafeineTile` ne marche que si la tuile est ajoutée.
- Vérifié sur le Nothing (Android 16) : verrou clair, sans limite, 2 min (arrêt seul à la fin, verrou et notification retirés), choix des durées, réglages. Pas vérifié : arrêt sur batterie faible, arrêt par Marche/Arrêt, notification balayée.

## Publication (0.1.0, 2026-12-14)

- Dépôt public https://github.com/DeepWaters82/Cafeine (GPL-3.0, branche `main`, identité locale `DeepWaters82` + adresse noreply). `dist/` et les clés ne sont pas suivis.
- Livrer une version : monter `versionCode`/`versionName`, ajouter `fastlane/metadata/android/<langue>/changelogs/<versionCode>.txt`, compiler, vérifier la signature (`apksigner verify --print-certs`), copier dans `dist`, commit + étiquette `v<version>` + push, `gh release create v<version> dist\Cafeine-<version>.apk --repo DeepWaters82/Cafeine` (notes en français), puis `gh workflow run fdroid.yml --repo DeepWaters82/Still` (sinon le cron quotidien la prend). Publier demande l'accord de l'utilisateur.
- **F-Droid** : dans le dépôt de Still (« Still, Andromate, Caféine et Game Hive », `https://deepwaters82.github.io/Still/repo`), voir `APPS` dans `Still/.github/workflows/fdroid.yml` et `Still/fdroid/metadata/io.github.deepwaters82.cafeine.yml`.
- Captures (`fastlane/.../images/phoneScreenshots/1-4.png`, mêmes images dans les deux langues) : Nothing, actif, inactif, réglages, choix des durées.
