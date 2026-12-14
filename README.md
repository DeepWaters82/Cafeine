# Caféine

Garde l’écran allumé le temps qu’il faut : **2 min, 5 min, 10 min ou sans limite**.
Appli Android en Material You, en français, sans connexion Internet ni dépendance (≈ 65 Ko).

- **Tuile des réglages rapides** : un appui lance la durée par défaut (ou arrête) sans fermer
  le panneau ; un appui long propose les autres durées. Le temps restant s’affiche sous la tuile.
- **Notification** avec compte à rebours, boutons Arrêter et +5 min. La tasse dans la barre
  d’état peut être masquée, la notification peut être balayée (Caféine continue, mais Android
  retire alors aussi la tasse).
- **Arrêts automatiques** : fin de la durée, extinction de l’écran (bouton Marche/Arrêt),
  batterie à 20 % ou moins hors charge.
- Luminosité normale ou écran tamisé pendant le maintien.

## Installation

- **F-Droid** (mises à jour automatiques) : Caféine est dans le même dépôt que
  [Still](https://github.com/DeepWaters82/Still) et [Andromate](https://github.com/DeepWaters82/Andromate).
  Dans F-Droid, Réglages › Dépôts › **+**, coller l’adresse ci-dessous (ou l’ouvrir sur le
  téléphone), puis chercher Caféine :
  `https://deepwaters82.github.io/Still/repo?fingerprint=BA48D774196C0C67E27DDC17EAAD0447BCB0E9DF7DEE97B56AC3B19058BA8ED1`
- **Obtainium** : ajouter `https://github.com/DeepWaters82/Cafeine` ;
- ou télécharger le dernier APK dans les [Releases](https://github.com/DeepWaters82/Cafeine/releases).

Android 10 ou plus récent. La tuile s’ajoute depuis l’appli (bouton « Ajouter la tuile »,
Android 13+) ou avec le crayon des réglages rapides.

**Signature** : APK signés avec la clé de Caféine. Empreinte SHA-256 du certificat :
`15:5f:10:70:6c:02:61:37:2a:5b:5f:cc:9d:95:54:24:b4:76:d6:8c:05:27:99:ef:47:8d:91:72:95:f2:de:30`.

## Autorisations

- **Notifications** : la notification du maintien (Android l’exige pour le service qui garde
  l’écran allumé).
- **Verrou d’écran, service de premier plan** : garder l’écran allumé.

Aucune autorisation Internet.

## Compiler

JDK 21 et SDK Android (API 36), Gradle 9.3.1 :

```
gradle assembleRelease
```

L’APK release est signé avec la clé de l’auteur si `%USERPROFILE%\.android-keys\cafeine.properties`
existe (créé par `tools/creer-cle.ps1`) ; sinon avec la clé de débogage.

## Licence

[GPL-3.0](LICENSE)
