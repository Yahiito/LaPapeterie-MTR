<div align="center">

# 🚆 La Papeterie - MTR

**Addon pour Minecraft Transit Railway : des voies parfaitement droites à la pente exacte (3:1, 4:1, 5:1…), au lieu des seules 16 directions de MTR.**

![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-62B47A)
![Forge](https://img.shields.io/badge/Forge-47.x-E04E14)
![Java](https://img.shields.io/badge/Java-17-007396)
![Langue](https://img.shields.io/badge/langue-fran%C3%A7ais-1F3E8C)
![MTR](https://img.shields.io/badge/MTR-4.0.5%2B-2E7D32)
![Côté](https://img.shields.io/badge/c%C3%B4t%C3%A9-client%20%2B%20serveur-555555)

</div>

---

## Sommaire

- [Fonctionnalités](#-fonctionnalités)
- [Installation](#-installation)
- [Prise en main](#-prise-en-main)
- [Commandes et configuration](#-commandes-et-configuration)
- [Fonctionnement technique](#-fonctionnement-technique)
- [Compiler depuis les sources](#-compiler-depuis-les-sources)
- [La suite La Papeterie](#-la-suite-la-papeterie)
- [Crédits et licence](#-crédits-et-licence)

## ✨ Fonctionnalités

- **Règle de voie** : pose des rails MTR **parfaitement droits** entre deux nœuds, quel que soit le décalage. Par exemple « 5 blocs en avant pour 1 sur le côté » donne une vraie ligne droite, et pas une courbe en S.
- **Rapport de pente au choix** : libre, puis de 1:1 à 20:1. Le nœud d'arrivée est posé automatiquement au bon endroit.
- **Rails rapides** : vitesse max réglable jusqu’à **1000 km/h** (MTR s’arrête à 300 km/h avec le rail diamant).
- **Enchaînement** : le nœud d'arrivée devient le départ suivant, ce qui permet de tracer une ligne entière d'un seul geste.
- Les rails droits restent des rails MTR normaux : signaux, styles de rail, quais, voies de garage, vitesse.

*À venir : outil d'édition des rails, nouveaux styles de voie, rames, blocs de gare.*

## 📦 Installation

1. Installer **Forge 1.20.1** (47.x) et **Minecraft Transit Railway 4.0.5** ou plus récent.
2. Mettre `lapapeterie_mtr-X.Y.Z.jar` dans le dossier `mods/` **du serveur et de chaque client** : le tracé des rails est calculé des deux côtés.

## 🎮 Prise en main

Récupérer la **Règle de voie** dans l'onglet créatif *La Papeterie - MTR*.

| Action | Effet |
|---|---|
| Clic droit sur un nœud MTR | Choisit le nœud de départ |
| Clic droit sur un autre nœud | Rail droit entre les deux nœuds |
| Clic droit sur un bloc | Pose un nœud à l'endroit qui respecte la pente choisie, puis le relie |
| Accroupi + molette | Rapport de pente : libre, 1:1 … 20:1 |
| Ctrl + molette | Vitesse max : 20 → 1000 km/h |
| Accroupi + clic droit dans le vide | Vitesse suivante, ou annule la sélection en cours |

En survie, chaque nœud posé par la règle consomme un nœud de rail de l'inventaire.

> MTR n'oriente ses nœuds que dans 16 directions (tous les 22,5°). Le nœud prend la direction la plus proche de la pente, et le rail lui-même suit la pente exacte. Au raccord avec une voie MTR classique, le train change donc légèrement de cap (au plus 11°).

## 💬 Commandes et configuration

Aucune commande ni configuration pour l'instant. La vitesse et la pente sont réglées directement sur l'outil.

## 🔧 Fonctionnement technique

- Les rails droits portent le marqueur `lapapeterie_straight` dans leur liste de styles. MTR l'enregistre et le synchronise lui-même.
- Un mixin sur `org.mtr.core.data.Rail` recalcule le tracé (`RailMath`) en ligne droite pour ces rails, avec les formules de segment droit de MTR, valables pour n'importe quel angle.
- Changer le style d'un rail droit avec le sélecteur de MTR conserve le marqueur.

## 🛠️ Compiler depuis les sources

1. Copier `MTR-forge-4.0.5+1.20.1.jar` dans `libs/MTR-forge-4.0.5.jar` (voir `libs/README.md`).
2. Lancer :

```
./gradlew build
```

Le jar est créé dans `build/libs/`.

## 🧩 La suite La Papeterie

La Papeterie est une suite de mods développée par **Bready**, en collaboration avec **Yahiito**. Les projets restent indépendants : leurs dépendances sont indiquées dans chaque dépôt.

| Mod | Auteur | Description |
|---|---|---|
| [La Papeterie - ArchitectureCraft](https://github.com/Bready214/LaPapeterie-ArchitectureCraft) | Bready | Portage 1.20.1 d'ArchitectureCraft : toits, colonnes, arches, fenêtres, escaliers… |
| [La Papeterie - Casino](https://github.com/Bready214/LaPapeterie-Casino) | Bready | Jetons de casino et caisse de change pour MineVegas Casino. |
| [La Papeterie - CinemaTV](https://github.com/Bready214/LaPapeterie-CinemaTV) | Bready | Écrans de cinéma et télévisions avec un OS intégré et un navigateur web. |
| [La Papeterie - ColonyLife](https://github.com/Bready214/LaPapeterie-ColonyLife) | Bready | Citoyens MineColonies vivants : discussions par IA, mémoire, affinité. |
| [La Papeterie - EarthHudFix](https://github.com/Bready214/LaPapeterie-EarthHudFix) | Bready | Masque les lignes de debug d'Earth Platform quand l'écran F3 est fermé. |
| [La Papeterie - Économie](https://github.com/Yahiito/LaPapeterie-Economie) | Yahiito | Euros, comptes bancaires, cartes bancaires avec code, distributeurs. |
| [La Papeterie - Electricity](https://github.com/Bready214/LaPapeterie-Electricity) | Bready | Électricité réaliste : volts, ampères, câbles, générateurs, batteries et machines. |
| [La Papeterie - EssentialsX](https://github.com/Yahiito/LaPapeterie-EssentialsX) | Yahiito | Commandes essentielles (téléportation, admin, chat, modération) avec rôles et permissions. |
| [La Papeterie - FlenixRoads](https://github.com/Bready214/LaPapeterie-FlenixRoads) | Bready | Portage 1.20.1 de FlenixRoads : routes à hauteur variable, peintures au sol, trottoirs. |
| [La Papeterie - MalisisDoors](https://github.com/Bready214/LaPapeterie-MalisisDoors) | Bready | Portage 1.20.1 de MalisisDoors : portes animées et coulissantes, rideaux, digicode… |
| [La Papeterie - MinePhone](https://github.com/Bready214/LaPapeterie-MinePhone) | Bready | Téléphones fonctionnels : carte SIM, appels, messages, photos, store d'applications, MineChats. |
| [La Papeterie - MTR](https://github.com/Yahiito/LaPapeterie-MTR) | Yahiito | Addon Minecraft Transit Railway : voies droites à pente exacte et outils pour les rails. |
| [La Papeterie - NoCraft](https://github.com/Yahiito/LaPapeterie-NoCraft) | Yahiito | Désactivation des recettes de craft en jeu, par recette ou par mod. |
| [La Papeterie - PersoManager](https://github.com/Bready214/LaPapeterie-PersoManager) | Bready | Création et personnalisation du personnage (taille, carrure, tête, couleur, nom RP). |
| [La Papeterie - Véhicules](https://github.com/Yahiito/LaPapeterie-Vehicules) | Yahiito | Addon Immersive Vehicles : stations-service, radars, avis de contravention, cartes grises. |
| [La Papeterie - WorldGuard](https://github.com/Yahiito/LaPapeterie-WorldGuard) | Yahiito | Régions protégées avec flags, membres et règles pour chaque mod installé. |
## 📄 Crédits et licence

- Addon pour [Minecraft Transit Railway](https://github.com/Minecraft-Transit-Railway/Minecraft-Transit-Railway) de Jonathan Ho et ses contributeurs. Mod non affilié à l'équipe MTR.
- Développé par **Yahiito** pour la suite La Papeterie. Tous droits réservés.
