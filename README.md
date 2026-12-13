# GameDex

[![Build & Release APK](https://github.com/Tycoz/GameDex/actions/workflows/build-apk.yml/badge.svg)](https://github.com/Tycoz/GameDex/actions/workflows/build-apk.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024)-3DDC84?logo=android&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)

**GameDex** est une application Android native de gestion de collection de jeux vidéo physiques inspirée de Discogs. Elle permet de cataloguer vos jeux possédés et votre wishlist, d'évaluer l'état physique de chaque exemplaire, de suivre la valeur marchande de votre ludothèque et de lancer des recherches pré-filtrées sur Vinted et eBay.

## Aperçu

<!-- Déposez vos captures d'écran dans un dossier docs/screenshots/ et mettez à jour les noms de fichiers ci-dessous -->
| Collection (Vue Grille) | Wishlist & Prix max | Statistiques | Éditeur de jaquette |
| :---: | :---: | :---: | :---: |
| ![Collection](docs/screenshots/collection.png) | ![Wishlist](docs/screenshots/wishlist.png) | ![Statistiques](docs/screenshots/stats.png) | ![Éditeur photo](docs/screenshots/editor.png) |

## Fonctionnalités principales

### 1. Gestion de la Collection (onglet Collection)

- **Catalogue personnel synchronisé dans le cloud :** affichage des jeux possédés avec jaquette, plateforme, région, complétude, année, note et cote estimée.
- **Double mode d'affichage (Vue Liste / Vue Grille) :**
  - Bascule instantanée entre la Vue Liste détaillée et la Vue Grille en mosaïque de jaquettes grâce au bouton dédié aligné à droite du sélecteur de consoles.
  - Préférence d'affichage mémorisée automatiquement sur l'appareil.
- **Recherche, tri et filtrage avancés :**
  - Barre de recherche instantanée (titre, console, éditeur, code-barres).
  - Tri par titre (A-Z), valeur estimée (↓), note (↓), année de sortie (↓) ou derniers ajouts, et filtre par complétude (CIB, Loose, Boîte sans notice, Neuf scellé).
  - **Sélecteur unique de consoles avec Bottom Sheet :** bouton pilule affichant `Toutes les consoles (X)` (ou `[Console] (Y)` avec croix `✕` de réinitialisation rapide), ouvrant une feuille inférieure listant les consoles présentes dans votre collection avec leurs compteurs dynamiques.
- **En-tête rétractable au défilement :** lorsque vous faites défiler vers le bas (en Vue Liste comme en Vue Grille), les filtres se replient pour laisser un maximum d'espace à la collection et réapparaissent automatiquement dès que vous remontez.
- **Sélection multiple & changement de console en lot :** un appui long sur n'importe quelle carte active le mode sélection multiple afin de sélectionner plusieurs jeux (ou tout sélectionner/désélectionner) et modifier leur console cible en une seule opération.

### 2. Wishlist & Recherche intelligente Vinted / eBay (onglet Wishlist)

- **Résumé des recherches :** encart récapitulatif indiquant le nombre de jeux recherchés (accord singulier/pluriel), le budget total estimé et le sélecteur de consoles pleine largeur avec Bottom Sheet (en-tête rétractable au défilement).
- **Prix maximum souhaité par jeu :**
  - Encart dédié directement sur chaque carte avec édition rapide au crayon (et mise en avant ambre en pointillés lorsqu'aucun prix max n'est encore défini).
  - Pré-remplissage rapide (`-20 %` de la cote estimée).
- **Boutons de recherche directe pré-filtrés Vinted & eBay :**
  - Génération automatique de liens dynamiques pré-remplis combinant le titre, la console (plus `complet` si l'état souhaité est CIB), le prix maximum défini et le tri par nouveauté.
- **Accès rapide à la jaquette :** un appui direct sur la miniature d'un jeu dans la Wishlist ouvre un menu rapide pour recadrer la jaquette existante, prendre ou importer une nouvelle photo à recadrer, ou accéder à la fiche complète.
- **Ajout contextuel :** le bouton flottant ambre `+` sur l'onglet Wishlist ouvre le formulaire avec la destination **Wishlist** pré-sélectionnée par défaut.

### 3. Statistiques, Valorisation & Apparence (onglet Stats)

- **Tableau de bord financier :** valeur marchande estimée totale, total investi, plus-value estimée et rendement en pourcentage.
- **Actualisation des cotes via PriceCharting :**
  - Mise à jour manuelle de toute la collection (ou par jeu depuis sa fiche) selon la complétude (Loose, CIB, Neuf/Scellé, Gradé).
  - Mise à jour automatique mensuelle en arrière-plan avec historique de la dernière passe et notification récapitulative.
- **Analyses visuelles :** compteurs Collection vs Wishlist, répartition par console/plateforme, répartition par complétude physique et Top 5 des pièces les plus cotées.
- **Thème Clair, Sombre ou Système :** sélecteur d'apparence accessible depuis le menu profil en haut à droite et dans l'onglet Stats, avec sauvegarde automatique de la préférence.

### 4. Fiche descriptive & Formulaire d'ajout / édition

- **Fiche descriptive du jeu :**
  - Affichage complet des métadonnées (titre, console, éditeur, année, région, format, note en étoiles, code-barres, date d'achat, notes).
  - **Affichage plein écran de la jaquette :** un clic sur la jaquette ouvre une visionneuse dédiée en grand format (`FullScreenCoverDialog`).
  - **Gradation physique :** état de la boîte, de la notice et du support (cartouche/disque).
  - Actualisation unitaire PriceCharting et enrichissement automatique des informations/jaquette.
  - Pour les jeux en wishlist : boutons de recherche directe Vinted & eBay, édition du prix max souhaité et bouton **« Transférer dans ma Collection »** lors de l'acquisition.
- **Formulaire complet :** création et modification de jeux avec sélecteur de consoles multi-générations (1re à 9e génération), destination Collection ou Wishlist, prix max souhaité, notation, gradation et gestion de la jaquette.

### 5. Scanner photo & Éditeur manuel de jaquette (façon Google Photos)

- **Scan par photo ou galerie :** capture via l'appareil photo ou sélection sans permission large via le sélecteur photo Android (`PickVisualMedia`), avec identification assistée et préremplissage des champs.
- **Éditeur manuel interactif** (accessible après capture/import, depuis le formulaire ou en un clic sur une miniature de la Wishlist) :
  - **Recadrage libre tactile :** poignées sur les 4 coins, les 4 bords et déplacement du cadre avec grille des tiers.
  - **Redressement fin :** règle graduée de rotation de `-45°` à `+45°` avec zoom automatique anti-bordures noires.
  - **Actions rapides :** rotation `-90°`, `+90°`, Miroir horizontal, recadrage Auto intelligent des bords et Réinitialiser.
  - **Stockage local sécurisé** des jaquettes recadrées dans le stockage privé interne de l'application.

### 6. Scraper, Import & Export multi-formats

- **Scraper intégré :** recherche par nom de jeu et console optionnelle pour récupérer automatiquement jaquette, éditeur, année, genre, description et cotes PriceCharting (Loose, CIB, Neuf).
- **Import universel :**
  - Fichiers pris en charge : `.csv`, `.tsv`, `.xlsx`, `.xls`, `.ods`, `.odt`, `.vcs` / `.ics` / `.vcf`.
  - Import direct via un lien Google Sheets partagé ou par collage de texte CSV/TSV.
  - Détection automatique du séparateur, correspondance souple des en-têtes (FR/EN) et aperçu avant import en lot dans Firestore.
- **Export CSV structuré :**
  - Encodage UTF-8 avec BOM (compatible accents français sous Excel, Google Sheets et Numbers) et choix du séparateur (`,` ou `;`).
  - Filtrage par périmètre (Jeux possédés, Wishlist, Tous les jeux) et par console.
  - Enregistrement local sur l'appareil (Storage Access Framework), envoi vers Google Drive, partage système ou copie dans le presse-papiers.

## Architecture technique

| Couche | Technologies et composants |
| :--- | :--- |
| **Langage & UI** | Kotlin, Jetpack Compose, Material Design 3 (mode clair/sombre adaptatif, affichage edge-to-edge) |
| **Architecture** | MVVM (`GameDexViewModel` avec `StateFlow` / `collectAsStateWithLifecycle` et états scellés `UiState`) |
| **Authentification** | Google Sign-In via Jetpack `CredentialManager` et Firebase Authentication |
| **Base de données** | Firebase Firestore avec synchronisation temps réel et isolation par utilisateur (`users/{uid}/games`) contrôlée par `firestore.rules` |
| **Réseau & médias** | OkHttp (scraping et requêtes API), Coil (chargement et cache mémoire/disque via `ImageLoaderFactory`), `FileProvider` |
| **Arrière-plan** | WorkManager (`MonthlyPriceUpdateWorker` mensuel) avec canal de notifications dédié (`PriceChartingNotificationHelper`) |

## Structure principale du projet

- `app/src/main/java/com/example/MainActivity.kt` & `GameDexApplication.kt` : point d'entrée, gestion du thème et de l'authentification, configuration globale du chargeur d'images.
- `app/src/main/java/com/example/ui/` :
  - `GameDexApp.kt` & `GameDexViewModel.kt` : navigation par onglets, coordination des modales, compteurs dynamiques par console et logique de filtrage/tri/batch.
  - `tabs/` : `CollectionTab.kt`, `WishlistTab.kt`, `StatsTab.kt`.
  - `components/` : `GameCard.kt`, `GameGridCard.kt`, `WishlistGameCard.kt`, `WishlistCoverQuickEditSheet.kt`, `GameDetailSheet.kt`, `FullScreenCoverDialog.kt`, `GameFormDialog.kt`, `ConsoleFilterBottomSheet.kt`, `ConsolePickerSheet.kt`, `CollapsibleHeaderScrollState.kt`, `CoverPhotoEditorDialog.kt`, `CropOverlayCanvas.kt`, `QrScanDialog.kt`, `GameScraperSheet.kt`, `ImportCollectionSheet.kt`, `ExportCollectionSheet.kt`, `ThemeModeSelector.kt`.
    - `detail/` : sous-composants modulaires de la fiche détaillée (`GameDetailSheet`).
    - `form/` : gestion d'état et sections modulaires du formulaire (`GameFormDialog`).
    - `importing/` : étapes et cartes d'aperçu de l'import multi-formats (`ImportCollectionSheet`).
    - `qr/` : sous-composants du scanner photo et codes (`QrScanDialog`).
  - `auth/` : `SignInScreen.kt`, `AuthManager.kt`.
  - `theme/` : `Color.kt`, `Theme.kt`, `Type.kt`.
- `app/src/main/java/com/example/data/` : modèles (`GameItem`, `ConsolePlatform`, `CatalogGame`), dépôt Firestore (`GameRepository.kt`), stockage local sécurisé des jaquettes (`GameCoverStorage.kt`) et préférences (`ThemePreferencesManager.kt`, `CollectionViewPreferencesManager.kt`, `PriceChartingPreferenceManager.kt`).
- `app/src/main/java/com/example/ai/` : reconnaissance photo (`GameImageRecognitionService.kt`), scraping jeu (`GameScraperService.kt`) et cotes (`PriceChartingScraper.kt`).
- `app/src/main/java/com/example/util/` : géométrie et recadrage photo (`CropGeometry.kt`, `GameCoverCropUtil.kt`, `CameraPhotoHelper.kt`), génération d'URL Vinted/eBay (`MarketplaceSearchUrlBuilder.kt`), import (`CsvImportUtil.kt`, `MultiFormatImportUtil.kt`) et export (`CsvExportUtil.kt`).
- `app/src/main/java/com/example/worker/` & `notification/` : planification périodique mensuelle (`MonthlyPriceUpdateWorker.kt`, `MonthlyPriceUpdateScheduler.kt`) et notifications locales (`PriceChartingNotificationHelper.kt`).

## Configuration et exécution

### Prérequis

- **Android SDK :** `compileSdk 36`, `minSdk 24`, `targetSdk 36`.
- **JDK :** JDK 17+ (JDK 21 recommandé, utilisé par le pipeline CI).
- **Firebase :** projet configuré avec `app/google-services.json`, Authentification Google activée et base Firestore provisionnée.
- **API IA :** clé `GEMINI_API_KEY` renseignée dans `.env` (voir `.env.example`) pour l'identification photo avancée.

### Commandes utiles

```bash
# Compiler l'application (APK debug)
./gradlew assembleDebug

# Lancer la suite de tests unitaires
./gradlew :app:testDebugUnitTest

# Exécuter l'analyse statique Android Lint
./gradlew lintDebug
```

## Télécharger l'APK directement depuis GitHub

Un workflow GitHub Actions (`.github/workflows/build-apk.yml`) compile automatiquement l'application, exécute les tests unitaires et publie le fichier `GameDex.apk` dans les **GitHub Releases** à chaque push sur `main`/`master`, à chaque tag `v*`, ou sur déclenchement manuel.

### Lien de téléchargement direct

1. **Téléchargement direct du dernier APK :** [https://github.com/Tycoz/GameDex/releases/latest/download/GameDex.apk](https://github.com/Tycoz/GameDex/releases/latest/download/GameDex.apk)
2. **Via l'interface GitHub :** ouvrez l'onglet **Releases** à droite du dépôt et cliquez directement sur `GameDex.apk` (aucune archive `.zip` à décompresser).
3. **Déclenchement manuel :** dans l'onglet **Actions → Build & Release APK → Run workflow**.

> **Installation sur Android :** ouvrez le fichier `GameDex.apk` téléchargé sur votre smartphone et autorisez l'installation depuis des sources inconnues si Android le demande (Android 7.0 / API 24 minimum).

### Secrets GitHub optionnels

Le workflow génère `GameDex.apk` sans configuration bloquante : si le fichier `debug.keystore` (ou `debug.keystore.base64`) n'est pas présent dans le dépôt, le pipeline génère automatiquement une clé de débogage temporaire à la volée via `keytool -genkeypair`.

Pour activer l'ensemble des fonctionnalités cloud et IA dans l'APK compilé sur GitHub, ajoutez les secrets suivants dans **Settings → Secrets and variables → Actions** :

| Secret | Rôle |
| :--- | :--- |
| `GOOGLE_SERVICES_JSON_BASE64` | **Recommandé pour Google Sign-In & Firebase.** Contenu encodé en Base64 de `app/google-services.json` (doit correspondre au package `com.aistudio.gamedex.vzqpw` et inclure le client OAuth Web `client_type: 3`). |
| `GEMINI_API_KEY` | Clé API injectée automatiquement dans `.env` lors du build CI pour l'identification photo. |
| `RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD` | Si ces trois secrets sont définis, le workflow génère et publie en complément un APK signé en mode release (`GameDex-release.apk`). |

Commandes d'encodage en Base64 pour `app/google-services.json` :

```bash
# Linux
base64 -w 0 app/google-services.json

# macOS
base64 -i app/google-services.json | tr -d '\n'

# Windows (PowerShell)
[Convert]::ToBase64String([IO.File]::ReadAllBytes("app\google-services.json"))
```

## Licence

Ce projet est développé à des fins personnelles. Toute réutilisation ou redistribution est soumise à l'autorisation préalable de son auteur (ou remplacez cette mention par la licence open source de votre choix, par exemple **MIT**).
