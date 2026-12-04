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
  Pas d'internet. Pas de pub. Pas de compte. Juste tes applis, une belle horloge et ta musique.
</p>

<p align="center">
  <img alt="Android 13+" src="https://img.shields.io/badge/Android-13%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-Compose-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Zéro internet" src="https://img.shields.io/badge/permission%20INTERNET-aucune-black">
</p>

---

## Yoo, c'est quoi ?

Yoo Launcher remplace l'écran d'accueil de ton téléphone par une seule liste, propre, que tu parcours du pouce avec une barre de lettres sur le côté. Tout le reste disparaît jusqu'à ce que tu en aies besoin.

Et surtout : **l'appli n'a pas la permission internet**. Rien ne sort de ton téléphone, jamais. Tes réglages, tes stats d'usage, tes thèmes restent chez toi.

## Ce qu'il sait faire

**L'accueil**
- 🕐 **19 horloges** au choix (Fin, Gras, Relief, Bebas, LCD, Matrix, Freshman…), qui se recadrent toutes seules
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

## L'installer

Télécharge l'APK de la dernière [release](../../releases), installe-le, puis choisis **Yoo Launcher** comme écran d'accueil par défaut.

Pour le lecteur de musique, autorise l'accès aux notifications. Pour les suggestions et le tri, autorise l'accès aux données d'utilisation (Réglages → Productivité te guide).

## Le compiler

```bash
./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

Android 13 minimum, Kotlin + Jetpack Compose, aucune dépendance en dehors d'AndroidX.

## Crédits

- **Polices** : Manrope, Bebas Neue, Big Shoulders et Pinyon Script (SIL Open Font License), plus des polices d'horloge venues de DaFont. Coolvetica, Nasalization et Digital 7 sont gratuites pour un usage personnel seulement.
- **Fonds d'écran** : photos CC0 (Wikimedia Commons, copies Unsplash) de Christopher Burns, Darren Coleshill, adrian aows, Austin Schmid et Matt Alaniz. Le fond Papier est fait maison.

---

<p align="center"><i>Fait par Paul, pour son téléphone. Yoo 👋</i></p>
