<p align="center">
  <img src="docs/icon.png" alt="Icône Yoo Launcher" width="120">
</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/logo-dark.png">
    <img src="docs/logo.png" alt="Yoo Launcher" width="380">
  </picture>
</p>

<p align="center">
  <b>L'écran d'accueil qui fleurit quand tu lâches ton téléphone.</b><br>
  Un launcher Android minimaliste, avec un jardin vivant en fond.<br>
  Plus tu scrolles sur les réseaux, plus tes fleurs fanent. Chaque nuit, elles repoussent.
</p>

<p align="center">
  <a href="../../releases/latest"><img alt="Dernière version" src="https://img.shields.io/github/v/release/PaulGournay/Yoo-Launcher?label=version&color=black"></a>
  <img alt="Android 13+" src="https://img.shields.io/badge/Android-13%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin Compose" src="https://img.shields.io/badge/Kotlin-Compose-7F52FF?logo=kotlin&logoColor=white">
  <a href="LICENSE"><img alt="Licence GPL-3.0" src="https://img.shields.io/badge/licence-GPL--3.0-2ea44f"></a>
</p>

<p align="center">
  <a href="../../releases/latest"><b>Télécharger</b></a> ·
  <a href="#installer">Installer</a> ·
  <a href="#fonctionnalités">Fonctionnalités</a> ·
  <a href="#vie-privée">Vie privée</a> ·
  <a href="#compiler">Compiler</a>
</p>

<p align="center">
  <a href="docs/demo.mp4"><img src="docs/demo.webp" alt="Démo : le jardin éclot, fane, suit les heures, puis changement de thème, barre de lettres et recherche" width="800"></a>
</p>
<p align="center"><sub>Filmé dans l'appli. <a href="docs/demo.mp4">Voir la vidéo en haute qualité</a> (32 s, sans son)</sub></p>

## En bref

- **Un jardin sur ton accueil.** Quinze jardins modélisés en 3D puis dessinés en caractères ASCII. Ils éclosent à chaque déverrouillage et l'herbe ondule au vent.
- **Ton temps d'écran, sans chiffres.** Dès 15 minutes de réseaux dans la journée, les couleurs ternissent. À 2 heures, les têtes penchent et les pétales tombent.
- **Rien de superflu.** Une horloge, ton agenda, ta musique, tes favoris et une barre de lettres.
- **Rien ne sort de ton téléphone.** Pas de compte, pas de pub, pas de statistiques.

<p align="center">
  <img src="docs/jour.png" alt="Accueil avec le thème Jardin jour" width="195">
  <img src="docs/nuit.png" alt="Accueil avec le thème Jardin de curé" width="195">
  <img src="docs/themes.png" alt="Page Thèmes des réglages" width="195">
  <img src="docs/recherche.png" alt="Recherche avec une conversion de kilomètres en miles" width="195">
</p>

## Fonctionnalités

### Le jardin

<p align="center">
  <img src="docs/jardins.png" alt="Les huit jardins composés : Jardin de curé, Avril, Fin d'été, Jardin blanc, Bord de champ, Prairie pastel, Muret fleuri, Terrasse" width="720">
</p>

- **8 jardins composés** (ci-dessus) et **7 bouquets** : lys, roses, tournesols, coquelicots, tulipes, marguerites, dahlias. Tous en version jour et nuit.
- **Fleurs qui fanent** avec ton temps sur les réseaux : seuil de 30 min à 4 h, liste d'applis modifiable, retour à zéro à minuit.
- **Horloge de fleurs** : chaque espèce s'ouvre et se ferme à son heure.
- **Économe** : le jardin se fige après 10 secondes sans toucher l'écran.

### Et le reste

<details>
<summary><b>Accueil et favoris</b> : 29 horloges, agenda, glisser-déposer, tablette</summary>
<br>

- 29 horloges, avec ton prochain événement d'agenda et ta batterie en dessous
- Widget déplaçable, dont chaque élément se redimensionne
- Favoris à réordonner par glisser-déposer, avec taille des icônes et des noms réglable
- Glisse un favori vers la droite pour voir ses raccourcis (et ses notifications dans la version complète)
- Suggestion de l'appli que tu ouvres d'habitude à cette heure-là, si tu l'actives
- Mode paysage en option sur téléphone, mode tablette automatique
</details>

<details>
<summary><b>Applis et recherche</b> : barre de lettres, calculs, conversions, actions rapides</summary>
<br>

- Barre de lettres : glisse le pouce, la liste suit avec une vague
- Calculs (`12×3`) et conversions (`5 km en miles`) : longueurs, masses, volumes, vitesses, températures
- Contacts, appels, SMS, minuteurs et réveils
- Rien trouvé ? Un appui pour chercher sur le Play Store ou le web
- Tri par utilisation, dossiers, applis renommées ou masquées
</details>

<details>
<summary><b>Thèmes</b> : 20 thèmes prêts, éditeur en direct, historique</summary>
<br>

- 20 thèmes prêts, dont 12 avec un jardin
- Éditeur avec aperçu en direct : horloge, police, couleur, icônes, fond
- « Mes thèmes » pour garder tes créations, et un historique pour revenir en arrière
- Icônes en couleur, au trait ou masquées, et packs d'icônes
- Seul le fond de l'accueil change : ton écran verrouillé reste tel quel
</details>

<details>
<summary><b>Musique</b> : lecteur et fond animé aux couleurs de la pochette</summary>
<br>

- Lecteur à côté ou sous l'horloge dès que ça joue (version complète)
- Fond animé aux couleurs de la pochette : Nuage ou Pochette animée (version complète)
- Tes applis de musique en haut dès que tu connectes un casque ou une enceinte
</details>

<details>
<summary><b>Mode dodo, sauvegarde et accessibilité</b></summary>
<br>

- Accueil assombri la nuit, aux heures que tu choisis, et applis de ton choix masquées jusqu'au matin
- Sauvegarde et restauration dans un simple fichier
- Mise à jour depuis l'appli, seulement quand tu le demandes
- Descriptions pour TalkBack, et des actions à la place des gestes de l'accueil
</details>

### Les gestes

| Geste | Effet |
|---|---|
| Glisser sur les lettres | Tes applis défilent sous le pouce, de A à Z |
| Glisser vers le haut | Ouvre la recherche |
| Glisser vers le bas | Ouvre les notifications |
| Appui long sur le fond | Ouvre les réglages de Yoo |
| Toucher l'heure ou la date | Ouvre tes réveils ou ton calendrier |
| Appui long sur l'horloge | Change son style et ce qui s'affiche autour |
| Glisser un favori vers la droite | Affiche ses raccourcis |
| Appui long sur un favori | Relâche pour ouvrir son menu, ou glisse pour le déplacer |
| Glisser le lecteur sur le côté | Le cache jusqu'à la prochaine lecture (version complète) |

Tu les retrouves dans Réglages → Gestes, avec une démonstration animée de chacun.

## Installer

Chaque [version](../../releases/latest) a deux APK :
- **Sans lecteur** (`YooLauncher-<version>.apk`) : recommandé, s'installe directement.
- **Complet** (`YooLauncher-complet-<version>.apk`) : avec le lecteur de musique et les notifications dans les favoris.

1. Sur ton téléphone, télécharge l'APK de ton choix.
2. Ouvre-le. Android demande d'autoriser ton navigateur à installer des applis : accepte.
3. Si Play Protect affiche « Appli non analysée », choisis **Analyser l'appli**, puis **Installer**.
4. Appuie sur le bouton Accueil et choisis **Yoo Launcher** comme écran d'accueil par défaut.

<details>
<summary><b>Android bloque la version complète ?</b> (« Appli bloquée pour protéger votre appareil »)</summary>
<br>

Google bloque les applis installées hors Play Store qui demandent l'accès aux notifications, et Yoo en a besoin pour le lecteur. Pour l'installer quand même :
1. Play Store → ta photo de profil → **Play Protect** → ⚙.
2. Désactive **Analyser les applis avec Play Protect**.
3. Installe l'APK.
4. **Réactive** l'option.

Ce contournement n'a pas encore été testé : si ça ne marche pas, ouvre une [issue](../../issues).
</details>

**Les mises à jour** se font depuis l'appli : Réglages → Système → Chercher une mise à jour. Tu restes sur la même version, sans lecteur ou complète. La première fois, Android te demande d'autoriser Yoo à installer des applis.

**Les autorisations**, à donner seulement si tu veux la fonction :

| Autorisation | Pour quoi |
|---|---|
| Données d'utilisation | Fleurs qui fanent, tri par utilisation, suggestions |
| Accès aux notifications | Lecteur de musique, notifications dans la pop-up des favoris (version complète) |
| Agenda | Ton prochain événement sous l'horloge |
| Contacts | Tes contacts dans la recherche |

## Vie privée

Yoo a la permission internet pour une seule chose : quand tu appuies sur « Chercher une mise à jour », il demande à GitHub quelle est la dernière version publiée, puis télécharge l'APK si tu choisis de l'installer. Il n'y a aucune vérification en arrière-plan et aucune statistique envoyée. Ton temps d'écran, tes réglages et tes thèmes restent sur ton téléphone.

## Compiler

```bash
./gradlew assembleGithubRelease
adb install -r app/build/outputs/apk/github/release/app-github-release.apk
```

Il y a trois versions :

| Commande | Lecteur et notifications | Mise à jour depuis l'appli |
|---|---|---|
| `assembleGithubRelease` | Non | Oui |
| `assembleCompletRelease` | Oui | Oui |
| `assembleFdroidRelease` | Oui | Non, et pas de permission internet |

La release est signée avec ta propre clé : mets `YOO_STORE_FILE`, `YOO_STORE_PASSWORD`, `YOO_KEY_ALIAS` et `YOO_KEY_PASSWORD` dans `~/.gradle/gradle.properties`. Sans elles, la compilation des versions `Github` et `Complet` s'arrête, et la version `Fdroid` sort non signée.

Android 13 minimum, Kotlin + Jetpack Compose, aucune dépendance en dehors d'AndroidX. Le bouquet est rendu par un shader AGSL.

**Les bouquets** sont générés par les scripts Python de [`tools/bouquet`](tools/bouquet) : chaque fleur est modélisée en 3D, éclairée, puis convertie en caractères.

<p align="center">
  <img src="docs/lys-3d.gif" alt="Un lys en 3D avant sa conversion en ASCII" width="240">
</p>

## Crédits

- **Licence** : GPL-3.0, texte complet dans [LICENSE](LICENSE).
- **Polices** : toutes sous licence libre (SIL OFL ou CC0), liste complète dans [docs/FONTS.md](docs/FONTS.md).
- **Fonds d'écran** : photos CC0 (Wikimedia Commons, copies Unsplash) de Christopher Burns, Darren Coleshill, adrian aows, Austin Schmid et Matt Alaniz. Les fonds Papier, Blanc et Noir sont faits maison.

---

<p align="center"><i>Fait par Paul, pour son téléphone, puis pour ses potes. Yoo 👋</i></p>
