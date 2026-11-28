# DISCOVER — Écoute • Vois • Apprends

Application Android de **Visual Storytelling audio-visuel synchronisé** : chaque podcast narratif déclenche automatiquement des schémas, photographies d'archives et fiches documentées au moment exact où ils sont évoqués.

---

## Aperçu & Documentation

- **Cahier des charges :** [`docs/cahier-des-charges.pdf`](docs/cahier-des-charges.pdf)
- **Maquette mobile :** [`docs/maquette-mobile.png`](docs/maquette-mobile.png)
- **Captures d'écran :** [`docs/screenshots/`](docs/screenshots/) *(ajoutez vos captures `01-accueil.png`, `02-explorer.png`, `03-lecteur.png`, etc. dans ce dossier)*

---

## Fonctionnalités principales

- **Catalogue thématique & Recherche :** Filtrage par catégories (*NASA*, *Sciences*, *Psychologie*, *Philosophie*, *Culture générale*) et recherche instantanée sur l'accueil et l'onglet *Explorer*.
- **Lecteur audio-visuel synchronisé :** Changement automatique des visuels documentés selon l'horodatage courant, effets **Ken Burns** fluides, palette de couleurs dynamique (**Palette API**) et mode **Immersion** plein écran.
- **Sous-titres karaoké & Visualiseur vocal :** Suivi phrase par phrase / mot par mot synchronisé avec la narration (pistes MP3 réelles ou synthèse vocale intégrée) et onde sonore animée.
- **Galerie exploratoire & Inspection :** Grille mosaïque indépendante de la lecture audio avec filtres par type, crédits, licences et saut direct à l'horodatage correspondant.
- **Assistant & Recommandations IA :** Mini-chat contextuel (*« Demander à l'IA »*) ancré dans le contenu de l'épisode et classement intelligent personnalisé selon les préférences du profil et l'historique d'écoute.
- **Bibliothèque & Profil :** Reprise rapide de lecture, gestion des favoris, historique d'écoute, thèmes préférés persistés localement et badges de progression.

---

## Technologies utilisées

- **Langage & UI :** Kotlin, Jetpack Compose, Material Design 3, ressources XML Android (`strings.xml`, `themes.xml`, `AndroidManifest.xml`)
- **Base de données & Persistance :** SQLite via **Room** (`Episode`, `VisualResource`, `Favorite`, `PlaybackProgress`, `ListeningHistory`) et **DataStore Preferences**
- **Médias & Visuels :** `MediaPlayer` / `TextToSpeech`, Coil, `androidx.palette:palette-ktx`
- **IA & Sécurité :** Firebase AI Logic (Gemini) + Firebase App Check
- **Tests :** JUnit 4, Robolectric, Coroutines Test

---

## Structure du projet

```text
DISCOVER/
├── README.md
├── .gitignore
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradle/
│   └── libs.versions.toml
├── docs/
│   ├── cahier-des-charges.pdf
│   ├── maquette-mobile.png
│   └── screenshots/
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    ├── google-services.json.example
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── java/com/example/
        │   │   ├── MainActivity.kt
        │   │   ├── ui/
        │   │   │   ├── DiscoverViewModel.kt
        │   │   │   ├── welcome/
        │   │   │   ├── home/
        │   │   │   ├── explore/
        │   │   │   ├── player/
        │   │   │   ├── library/
        │   │   │   ├── profile/
        │   │   │   └── theme/
        │   │   ├── data/
        │   │   │   ├── local/
        │   │   │   ├── model/
        │   │   │   └── repository/
        │   │   ├── adapter/
        │   │   └── utils/
        │   └── res/
        └── test/java/com/example/
```

---

## Installation & Configuration

1. **Cloner le dépôt :**
   ```bash
   git clone <url-du-depot>
   cd DISCOVER
   ```
2. **Configurer Firebase :**
   Copiez le modèle fourni et renseignez vos identifiants Firebase :
   ```bash
   cp app/google-services.json.example app/google-services.json
   ```
3. **Ouvrir dans Android Studio** (ou compiler en ligne de commande) :
   ```bash
   ./gradlew assembleDebug
   ```
   Pour lancer les tests unitaires / Robolectric :
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```

---

## Auteure

**Baccouche Nourane** — Projet individuel universitaire (TP6).
