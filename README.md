# GameDex

[![Build & Release APK](https://github.com/Tycoz/GameDex/actions/workflows/build-apk.yml/badge.svg)](https://github.com/Tycoz/GameDex/actions/workflows/build-apk.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024)-3DDC84?logo=android&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)

**GameDex** est une application Android native de gestion de collection physique de jeux vidéo et de matériel (consoles, manettes et accessoires), inspirée de l'ergonomie de Discogs. Conçue en Kotlin et Jetpack Compose (Material Design 3), elle combine inventaire détaillé, suivi patrimonial, scanner de codes-barres hors ligne, enrichissement en ligne et sauvegarde portable.

## Aperçu

<!-- Ajoutez vos captures d'écran dans docs/screenshots/ en conservant les noms de fichiers ci-dessous. -->

| Collection | Matériel | Wishlist | Statistiques |
| :---: | :---: | :---: | :---: |
| ![Collection](docs/screenshots/collection.png) | ![Matériel](docs/screenshots/hardware.png) | ![Wishlist](docs/screenshots/wishlist.png) | ![Statistiques](docs/screenshots/stats.png) |

---

## Fonctionnalités principales

### 1. Gestion de la Collection (onglet `Collection`)

- **Synchronisation cloud sécurisée** : persistance temps réel dans Firebase Firestore, strictement cloisonnée par utilisateur connecté via Google Sign-In.
- **Navigation fluide et ergonomie de catalogue** : bascule **Liste / Grille** mémorisée entre les sessions, en-tête escamotable au défilement et sélecteur unique de console via une feuille inférieure (`ConsoleFilterBottomSheet`) affichant des compteurs dynamiques par plateforme.
- **Actions par lot** : sélection multiple pour modifier la plateforme ou gérer plusieurs titres simultanément.
- **Suivi collectionneur intégré** :
  - **Backlog** : suivi de l'avancement de jeu (`À faire`, `En cours`, `Terminé`, `100 %`, `Abandonné`) avec filtres dédiés dans la feuille de filtres avancés.
  - **Gestion des prêts** : enregistrement de l'emprunteur (`Prêté à`) et de la date, badge discret sur les cartes, bouton rapide « Marquer comme rendu » et filtre dédié « Jeux prêtés ».
  - **Doublons & revente** : statut de possession (`Conservé`, `À vendre ou à échanger`, `Vendu` masqué par défaut de la collection active) et suivi du prix de vente réellement encaissé.
  - **Métadonnées physiques** : type d'édition (`Standard`, `Collector`, `Platinum`, `Limited Run`, etc.), provenance d'achat et lieu de rangement.

### 2. Inventaire du Matériel (onglet `Matériel`)

- **Catalogue matériel complet** : inventaire dédié aux **Consoles**, **Manettes** et **Accessoires** associés au catalogue de plateformes de l'application.
- **Fiche détaillée orientée collectionneur** : variante ou coloris, édition limitée, présence de la boîte, de la notice et des câbles d'origine, numéro de série copiable en un clic, modifications matérielles ou logicielles (ex. `CFW`, écran `IPS`, `Recap`), état physique, valorisation et photo recadrable.
- **Recherche et filtrage** : recherche instantanée (incluant le numéro de série et les modifications) combinée aux filtres par catégorie.

### 3. Wishlist & Recherche multi-plateformes (onglet `Wishlist`)

- **Suivi de recherche ciblé** : bandeau de synthèse (compteur accordé au singulier/pluriel et budget estimé), édition rapide du prix cible maximum (avec suggestion automatique `-20 %`) et accès direct au recadrage de la jaquette par appui sur la vignette.
- **4 liens de recherche directe pré-filtrés** pour chaque titre recherché :
  - **Vinted**
  - **Leboncoin** (catégorie *Jeux vidéo*, plafond de prix maximum appliqué et tri du plus récent au plus ancien)
  - **eBay**
  - **eBay Vendus** (*Sold Listings*, pour vérifier les prix réellement conclus)

### 4. Statistiques & Suivi Patrimonial (onglet `Stats`)

- **Indicateurs financiers** : valeur estimée de la collection, total investi, plus-value estimée et rendement global, avec formatage monétaire français en euros (séparateur de milliers par espace insécable et deux décimales).
- **Évolution patrimoniale** : graphique natif Jetpack Compose (`ValuationHistoryChart`) traçant mois par mois la valeur estimée et le total investi à partir des instantanés mensuels Firestore (`valuation_snapshots`), alimentés automatiquement par `MonthlyPriceUpdateWorker` ainsi que lors des mises à jour manuelles.
- **Ventes & Plus-value réalisée** : distinction explicite entre la plus-value latente du patrimoine conservé et la plus-value réellement encaissée sur les jeux vendus.
- **Patrimoine Matériel & Global** : agrégation Jeux + Matériel, répartition du Backlog, distribution par console et par complétude, ainsi que le Top 5 des pièces les plus cotées.
- **Cotes PriceCharting.com** : actualisation manuelle à la demande ou automatisée chaque mois en arrière-plan via WorkManager.
- **Apparence globale** : le sélecteur de thème (**Clair / Sombre / Auto**) est accessible à tout moment depuis le menu profil situé en haut à droite de l'application (et non plus dans l'onglet Statistiques).

### 5. Scanner Code-barres (ML Kit), Photo IA, Éditeur de jaquette & Raccourcis Android

- **Scanner EAN/UPC hors ligne (Google ML Kit embarqué)** : décodage local sans téléchargement préalable (`com.google.mlkit:barcode-scanning`), viseur CameraX et contrôle de la lampe torche. Effectue une vérification instantanée dans la Collection et la Wishlist locales (zéro requête réseau, zéro quota API).
- **Résolution en ligne en cascade** : lorsqu'un code-barres est absent de la collection locale, `BarcodeOnlineLookupService` interroge successivement **PriceCharting**, puis **UPCitemdb**, avec bascule vers la reconnaissance Photo / IA pour pré-remplir automatiquement `GameFormDialog`.
- **Reconnaissance par Photo IA & Éditeur de jaquette** : identification visuelle de jaquettes via Firebase AI Logic et éditeur manuel inspiré de Google Photos (`CoverPhotoEditorDialog`) proposant recadrage libre, règle d'inclinaison de `-45°` à `+45°`, rotations `-90°` / `+90°`, miroir horizontal, recadrage automatique et stockage local privé (`GameCoverStorage`).
- **Raccourcis d'application Android (App Shortcuts)** : accès rapide par appui long sur l'icône GameDex aux actions *Scanner un jeu* et *Ajouter à la Wishlist*.

### 6. Scraper, Import universel, Export PDF Assurance & Sauvegarde complète ZIP

- **Scraper intégré** : récupération assistée de la jaquette, des métadonnées et des cotes PriceCharting depuis `GameScraperSheet`.
- **Export CSV** : encodage UTF-8 avec BOM, choix du séparateur (`,` ou `;`), filtrage par périmètre (`Collection`, `Wishlist`, `Tous`) et par console, incluant l'ensemble des champs collectionneur.
- **Export PDF natif « Dossier d'assurance »** : génération paginée au format A4 via `android.graphics.pdf.PdfDocument`, comprenant un récapitulatif financier, le tableau des jeux avec vignettes et une section matériel optionnelle intégrant les numéros de série.
- **Sauvegarde & restauration complète en archive `.ZIP`** : moteur natif basé sur `java.util.zip` (sans dépendance externe) regroupant `collection.csv`, le dossier `covers/` et le matériel optionnel. La restauration s'effectue directement depuis `ImportCollectionSheet` avec gestion intelligente des doublons et jaquettes manquantes ainsi qu'une protection contre l'attaque *Zip Slip*.
- **Import universel** : prise en charge des fichiers `.csv`, `.tsv`, `.xlsx`, `.xls`, `.ods`, `.odt`, `.vcs`, `.ics`, `.vcf`, des liens Google Sheets publics et du collage de texte brut.

---

## Architecture technique

| Couche | Technologies et composants utilisés |
| :--- | :--- |
| **Interface & Design** | Kotlin, Jetpack Compose, Material Design 3, affichage Edge-to-Edge (`enableEdgeToEdge`, gestion des `WindowInsets`) |
| **Architecture & État** | MVVM (`GameDexViewModel`, `HardwareViewModel`), Kotlin Coroutines, `StateFlow` / `collectAsStateWithLifecycle` |
| **Authentification & Cloud** | Jetpack `CredentialManager` (Google Sign-In), Firebase Authentication, Cloud Firestore (`users/{uid}/games`, `users/{uid}/hardware`, `users/{uid}/valuation_snapshots`) protégé par `firestore.rules` |
| **Réseau, Médias & Vision** | OkHttp (`NetworkClient`), Coil, CameraX, Google ML Kit Barcode Scanning embarqué, Firebase AI Logic, `FileProvider`, `PdfDocument`, `java.util.zip` |
| **Arrière-plan & Système** | `WorkManager` (`MonthlyPriceUpdateWorker`, `MonthlyPriceUpdateScheduler`), notifications locales (`PriceChartingNotificationHelper`), `ShortcutManagerCompat` (`AppShortcutsManager`) |

---

## Structure principale du projet

```text
GameDex/
├── .github/workflows/
│   └── build-apk.yml                    # Pipeline CI/CD de compilation et publication GitHub Release
├── firestore.rules                      # Règles de sécurité Firestore par utilisateur (games, hardware, valuation_snapshots)
└── app/
    ├── build.gradle.kts                 # Configuration Android (compileSdk 36, minSdk 24, targetSdk 36) et dépendances
    └── src/main/java/com/example/
        ├── GameDexApplication.kt        # Point d'entrée Application (initialisation WorkManager / Firebase)
        ├── MainActivity.kt              # Activité principale Edge-to-Edge et gestion des App Shortcuts
        ├── ai/                          # Services réseau & IA (BarcodeOnlineLookupService, GameImageRecognitionService, GameScraperService, PriceChartingScraper)
        ├── data/
        │   ├── model/                   # Modèles Firestore & enums (GameItem, GameCollectorEnums, HardwareItem, CollectionValuationSnapshot, ConsolePlatform, CatalogGame)
        │   ├── network/                 # Client HTTP partagé (NetworkClient)
        │   ├── preferences/             # Préférences d'affichage (CollectionViewPreferencesManager)
        │   ├── pricecharting/           # Préférences de mise à jour des cotes (PriceChartingPreferenceManager)
        │   ├── repository/              # Couche Firestore (GameRepository, HardwareRepository)
        │   ├── storage/                 # Stockage privé des jaquettes locales (GameCoverStorage)
        │   └── theme/                   # Préférences de thème Clair / Sombre / Auto (ThemePreferencesManager)
        ├── notification/                # Notifications locales de mise à jour des cotes (PriceChartingNotificationHelper)
        ├── ui/
        │   ├── GameDexApp.kt            # Shell principal, navigation par onglets et menu profil (thème)
        │   ├── GameDexViewModel.kt      # État et logique métier Collection, Wishlist, Stats, Import/Export
        │   ├── HardwareViewModel.kt     # État et logique métier de l'inventaire Matériel
        │   ├── auth/                    # Authentification Google / Firebase (AuthManager, SignInScreen)
        │   ├── tabs/                    # Écrans principaux (CollectionTab, HardwareTab, WishlistTab, StatsTab)
        │   ├── theme/                   # Palette Material 3, typographie et thème
        │   └── components/
        │       ├── detail/              # Sections de la fiche détaillée d'un jeu
        │       ├── exporting/           # Sections Export CSV, PDF Assurance et Sauvegarde ZIP
        │       ├── form/                # Sections modulaires du formulaire GameFormDialog
        │       ├── hardware/            # Cartes, fiche détail et formulaire Matériel
        │       ├── importing/           # Assistant d'import multi-formats et aperçu de restauration ZIP
        │       ├── qr/                  # Scanner code-barres CameraX/ML Kit et flux Photo IA
        │       └── *.kt                 # Cartes, éditeur de jaquette, filtres, graphique patrimonial, feuilles modales
        ├── util/
        │   ├── pdf/                     # Moteur modulaire de rendu PDF A4 (PdfPaints, PdfPageLayoutHelper, PdfGamesTableRenderer, PdfHardwareTableRenderer)
        │   └── *.kt                     # Analytique, formatage monétaire, lookup code-barres, liens marketplaces, CSV/multi-formats, PDF, ZIP, raccourcis
        └── worker/                      # Planification mensuelle des cotes (MonthlyPriceUpdateScheduler, MonthlyPriceUpdateWorker)
```

---

## Configuration, exécution et CI/CD GitHub Actions

### Prérequis

- **Android SDK** : `compileSdk 36`, `minSdk 24` (Android 7.0+), `targetSdk 36`.
- **JDK** : **JDK 17+** (**JDK 21 recommandé**, utilisé par la CI).
- **Firebase** : placez votre fichier `app/google-services.json` correspondant à l'`applicationId` du projet (`com.aistudio.gamedex.vzqpw`) avec un client OAuth Web (`client_type: 3`) configuré pour Google Sign-In, et déployez les règles `firestore.rules` sur votre projet Firestore.
- **Clé API Gemini (optionnelle selon votre configuration locale)** : renseignez `GEMINI_API_KEY` dans un fichier `.env` à la racine du dépôt (voir `.env.example`), injecté via le plugin Secrets Gradle.

### Commandes Gradle locales

```bash
# Compiler l'APK de débogage
./gradlew assembleDebug

# Exécuter les tests unitaires locaux (JVM / Robolectric)
./gradlew :app:testDebugUnitTest

# Lancer l'analyse Android Lint
./gradlew lintDebug
```

### Téléchargement direct de l'APK

Chaque exécution sur `main` / `master` ou sur un tag `v*` du workflow `.github/workflows/build-apk.yml` publie automatiquement la dernière version compilée sur GitHub Releases :

- **Lien direct de téléchargement** : [https://github.com/Tycoz/GameDex/releases/latest/download/GameDex.apk](https://github.com/Tycoz/GameDex/releases/latest/download/GameDex.apk)

### Secrets GitHub (optionnels)

Le workflow `.github/workflows/build-apk.yml` génère automatiquement un `debug.keystore` temporaire via `keytool` lorsqu'aucun keystore de débogage n'est présent dans le dépôt, ce qui permet de compiler un APK debug sans configuration préalable. Pour activer Firebase/Google Sign-In ou la signature d'un APK de release en CI, configurez les secrets suivants dans **Settings → Secrets and variables → Actions** :

| Secret | Description |
| :--- | :--- |
| `GOOGLE_SERVICES_JSON_BASE64` | Contenu de `app/google-services.json` encodé en Base64 (validé automatiquement par le workflow pour le package et le client OAuth Web) |
| `GEMINI_API_KEY` | Clé API écrite dans `.env` lors de la compilation CI si le fichier est absent |
| `RELEASE_KEYSTORE_BASE64` | Keystore de signature release (`.jks` / `.keystore`) encodé en Base64 pour produire `GameDex-release.apk` |
| `STORE_PASSWORD` | Mot de passe du keystore de release |
| `KEY_PASSWORD` | Mot de passe de la clé privée du keystore de release |

#### Commandes d'encodage Base64

- **Linux** :
  ```bash
  base64 -w 0 app/google-services.json
  ```
- **macOS** :
  ```bash
  base64 -i app/google-services.json | tr -d '\n'
  ```
- **Windows (PowerShell)** :
  ```powershell
  [Convert]::ToBase64String([IO.File]::ReadAllBytes("app/google-services.json"))
  ```

---

## Licence

Ce projet est distribué sous licence personnelle / privée par son auteur, sauf mention contraire ajoutée dans le dépôt.
