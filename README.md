<p align="center">
  <img src="docs/icon.png" alt="Icône Yoo Launcher" width="160">
</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/logo-dark.png">
    <img src="docs/logo.png" alt="Yoo Launcher" width="420">
  </picture>
</p>

<p align="center">
  <b>Un écran d'accueil Android minimaliste, perso, et qui ne parle à personne.</b><br>
  Pas de pub. Pas de compte. Pas de pisteur. Juste tes applis, une belle horloge et ta musique.
</p>

<p align="center">
  <img alt="Android 13+" src="https://img.shields.io/badge/Android-13%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-Compose-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Internet seulement pour les mises à jour" src="https://img.shields.io/badge/internet-seulement%20pour%20les%20mises%20%C3%A0%20jour-black">
</p>

---

## Yoo, c'est quoi ?

Yoo Launcher remplace l'écran d'accueil de ton téléphone par une seule liste, propre, que tu parcours du pouce avec une barre de lettres sur le côté. Tout le reste disparaît jusqu'à ce que tu en aies besoin.

Et surtout : **rien ne sort de ton téléphone**. L'appli a la permission internet pour une seule chose : quand tu appuies sur « Chercher une mise à jour », elle fait une requête à GitHub pour lire la dernière version publiée, et télécharge l'APK si tu choisis de l'installer. Aucune vérification en arrière-plan, aucune statistique envoyée. Tes réglages, tes stats d'usage, tes thèmes restent chez toi.

## Ce qu'il sait faire

**L'accueil**
- 🕐 **29 horloges** au choix (Fin, Gras, Relief, Bebas, LCD, Matrix, Holtwood, Monoton, VT323, Caveat…), qui se recadrent toutes seules
- 📅 Ton **prochain événement** d'agenda sous la date, et la batterie
- 🎵 Un **lecteur de musique** qui apparaît quand ça joue (à côté ou sous l'horloge) et qui s'efface d'un glissement
- 🎧 Tes **applis de musique en haut** dès que tu branches un casque
- ⭐ Tes **favoris**, plus **une seule suggestion** quand c'est vraiment l'heure de l'appli que tu ouvres d'habitude

**Trouver une appli**
- 🔤 **Barre de lettres** : glisse le pouce, la liste suit avec une vague
- 🔎 **Recherche** d'un glissement vers le haut, avec tes applis fréquentes
- 📊 Chaque lettre **triée par utilisation** (statistiques Android, calculées sur le téléphone)
- 📁 Dossiers, renommage, applis masquées, packs d'icônes, icônes au trait en gris

**Thèmes**
- 🎨 **6 thèmes prêts** : Papier, Nuit, Aube, Sable, Océan, Rétro, chacun avec son fond, son horloge, sa police et sa couleur
- ✏️ Un **éditeur avec aperçu en direct** : icônes, horloge, police, couleur, fond
- 💾 **Mes thèmes** pour garder tes créations, et un **historique** pour revenir au thème d'avant en un appui
- 🔒 Seul le fond de l'accueil change, ton écran verrouillé reste tel quel

**Le reste**
- 📦 **Sauvegarde / restauration** dans un fichier JSON lisible (dans Téléchargements), pour changer de téléphone en deux secondes
- ⚙️ Réglages tout en bas de la barre de lettres
- 🔄 **Mise à jour sur demande** : Réglages → Paramètres avancés → Chercher une mise à jour

## L'installer

1. Sur ton téléphone, télécharge l'APK de la dernière [release](../../releases).
2. Ouvre-le. Android demande d'autoriser ton navigateur à installer des applis : accepte.
3. Si Play Protect affiche « Appli non analysée », choisis **Analyser l'appli** (« Scan app »), puis **Installer**.
4. Appuie sur le bouton Accueil et choisis **Yoo Launcher** comme écran d'accueil par défaut.

Les versions suivantes s'installent depuis l'appli : Réglages → Paramètres avancés → Chercher une mise à jour. La première fois, Android te demande d'autoriser Yoo à installer des applis.

Pour le lecteur de musique, autorise l'accès aux notifications. Pour les suggestions et le tri, autorise l'accès aux données d'utilisation (Réglages → Productivité te guide).

## Le compiler

```bash
./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

La release est signée avec ta propre clé : mets `YOO_STORE_FILE`, `YOO_STORE_PASSWORD`, `YOO_KEY_ALIAS` et `YOO_KEY_PASSWORD` dans `~/.gradle/gradle.properties`, sinon la compilation s'arrête.

Android 13 minimum, Kotlin + Jetpack Compose, aucune dépendance en dehors d'AndroidX.

## Crédits

- **Polices** : Manrope, Bebas Neue, Big Shoulders, Pinyon Script, Archivo, Audiowide, DSEG7 et d'autres : la liste complète avec leurs licences est dans [docs/FONTS.md](docs/FONTS.md).
- **Fonds d'écran** : photos CC0 (Wikimedia Commons, copies Unsplash) de Christopher Burns, Darren Coleshill, adrian aows, Austin Schmid et Matt Alaniz. Le fond Papier est fait maison.

---

<p align="center"><i>Fait par Paul, pour son téléphone. Yoo 👋</i></p>
