# Guide de validation universitaire — DISCOVER

Ce document présente le scénario de démonstration pas à pas, la cartographie des fonctionnalités dans le code source ainsi que les emplacements exacts où sont gérées la validation des saisies invalides et la persistance SQLite (Room).

---

## 1. Compatibilité Android Studio (poste standard)

- **Gradle Wrapper inclus** : `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar` et `gradle/wrapper/gradle-wrapper.properties` (Gradle 9.3.1).
- **Signature debug conditionnelle** (`app/build.gradle.kts`) : la configuration `debugConfig` n'est appliquée que si `debug.keystore` existe à la racine du projet. En son absence, Android Studio utilise automatiquement le keystore debug standard (`~/.android/debug.keystore`), permettant à `./gradlew assembleDebug` de réussir directement après téléchargement.
- **Configuration Firebase optionnelle** :
  - `app/google-services.json` est ignoré dans `.gitignore` ; un modèle `app/google-services.json.example` est fourni.
  - `MissingGoogleServicesStrategy.WARN` (`app/build.gradle.kts`) et `googleServices.missing.passthrough=true` (`gradle.properties`) garantissent que le projet compile et démarre sans `google-services.json`.
  - Pour activer les appels Gemini en ligne sur appareil réel/émulateur, copier `app/google-services.json.example` vers `app/google-services.json` avec les identifiants du projet Firebase.

---

## 2. Scénario de démonstration étape par étape

1. **Lancement & écran d'accueil (`Découvrir`)**
   - Ouvrir l'application : le catalogue initial (6 épisodes dont les 2 épisodes **NASA**) est automatiquement peuplé dans Room (`discover_database`).
   - Vérifier la section **Recommandé pour vous** : affichage de la carte mise en avant `#1 Pour vous`, du bandeau de reprise rapide (si une écoute est en cours) et du bouton **Voir tout >** qui ouvre le classement complet.
   - Cliquer sur le filtre **NASA** puis sur **Toutes** pour démontrer le filtrage instantané par catégorie.

2. **Recherche & gestion des résultats vides (`Explorer`)**
   - Ouvrir l'onglet **Explorer** dans la barre inférieure.
   - Saisir `Voyager` ou `Euclid` : seuls les épisodes correspondants apparaissent.
   - Saisir une requête inexistante (ex. `xyz123`) : l'écran affiche proprement l'état vide *« Aucun récit ne correspond à votre recherche »* sans erreur ni plantage, puis effacer via l'icône `X`.

3. **Fiche détaillée & Galerie visuelle**
   - Ouvrir l'épisode **Welcome to the Dark Side** (catégorie **NASA**).
   - Montrer la fiche : source, durée, niveau, tags, chronologie complète des 8 visuels documentés avec horodatages.
   - Ouvrir **Galerie**, filtrer par type (*Document*, *Image*, *Illustration*), puis toucher un visuel pour ouvrir la fiche d'inspection détaillée (`VisualInspectionDialog`) et utiliser **Aller à ce moment** pour lancer le lecteur directement à cet horodatage.

4. **Lecteur audio-visuel immersif**
   - Lancer la lecture : observer la synchronisation automatique des visuels par section (pour *Welcome to the Dark Side*, les 8 visuels tirés du PDF s'enchaînent selon le temps écoulé), le mouvement Ken Burns, la palette dynamique extraite de l'image, le spectre vocal animé et les sous-titres **karaoké** synchronisés.
   - Basculer en **Mode immersion** (plein écran) puis revenir à l'écran normal avec le bouton retour.
   - Tester la vitesse de lecture (`1.0x`, `1.25x`, `1.5x`) et le bouton de synthèse vocale (TTS).

5. **Assistant IA contextuel (« Demander à l'IA ») & mode hors-ligne**
   - Depuis le lecteur ou la fiche d'épisode, toucher **Demander à l'IA**.
   - Envoyer une question vide avec la touche Envoi du clavier : un message d'erreur clair s'affiche sous le champ sans crash.
   - Couper le réseau (mode avion) puis envoyer une question ou actualiser les recommandations : l'application affiche un message français explicite (*« Aucune connexion réseau détectée... »*) avec un bouton **Réessayer** et bascule sur le classement local déterministe pour les recommandations.
   - Rétablir le réseau (avec `google-services.json` configuré) pour montrer la réponse en streaming contextualisée sur la transcription et les visuels de l'épisode.

6. **Bibliothèque (`Ma bibliothèque`) & reprise d'écoute**
   - Mettre un épisode en **favori** (icône signet) et avancer la lecture dans le lecteur puis mettre en pause.
   - Ouvrir **Ma bibliothèque** : vérifier la présence de l'épisode dans l'onglet **Favoris** et dans l'onglet **Historique** (section *En cours d'écoute*).

7. **Profil, validation de saisie & persistance après fermeture**
   - Ouvrir l'onglet **Profil**, toucher le crayon **Modifier le profil**.
   - Tester des saisies invalides (champ vide, `A`, `12345`, `Test@!`) : un message d'erreur explicite s'affiche sous le champ et le bouton **Enregistrer** reste bloqué.
   - Saisir un nom valide (ex. `Nourane TP6`), enregistrer et modifier les thèmes favoris dans **Mes préférences**.
   - **Fermer complètement l'application** (retirer des applications récentes) puis la **rouvrir** :
     - le nom modifié et les thèmes favoris sont conservés ;
     - les favoris, l'historique d'écoute et la position de lecture exacte (carte *Reprendre la lecture*) sont retrouvés à l'identique.

---

## 3. Cartographie des fonctionnalités

| Fonctionnalité | Description | Fichier(s) d'implémentation |
| --- | --- | --- |
| Point d'entrée & navigation | `MainActivity`, navigation 4 onglets + pile d'écrans + sauvegarde `onStop()` | `app/src/main/java/com/example/MainActivity.kt` |
| Logique métier & états | `DiscoverViewModel` (flux Room, filtres, lecture, chat IA, recommandations) | `app/src/main/java/com/example/ui/DiscoverViewModel.kt` |
| Accueil (`Découvrir`) | Reprise rapide, recommandations IA `#1`, filtres catégories, recherche | `app/src/main/java/com/example/ui/home/HomeScreen.kt`<br>`app/src/main/java/com/example/ui/welcome/WelcomeHeader.kt` |
| Catalogue (`Explorer`) | Recherche par mots-clés, filtres par catégorie (incl. **NASA**) | `app/src/main/java/com/example/ui/explore/CatalogScreen.kt` |
| Fiche épisode & timeline | Métadonnées, liste chronologique des visuels, accès lecteur/galerie/IA | `app/src/main/java/com/example/ui/explore/EpisodeDetailScreen.kt` |
| Galerie & inspection | Grille mosaïque filtrable + dialogue source/crédit/horodatage | `app/src/main/java/com/example/ui/explore/GalleryScreen.kt`<br>`app/src/main/java/com/example/ui/player/VisualInspectionDialog.kt` |
| Lecteur audio-visuel | Lecture `MediaPlayer`, TTS, Ken Burns, palette dynamique, karaoké, mode immersion | `app/src/main/java/com/example/ui/player/AudioPlaybackManager.kt`<br>`app/src/main/java/com/example/ui/player/PlayerScreen.kt` |
| Assistant IA & recommandations | Streaming Gemini par session, JSON structuré des recommandations | `app/src/main/java/com/example/utils/EpisodeAiService.kt`<br>`app/src/main/java/com/example/ui/player/EpisodeAiChatSheet.kt` |
| Bibliothèque (`Favoris` / `Historique`) | Onglets Favoris & Historique / En cours d'écoute | `app/src/main/java/com/example/ui/library/CollectionScreen.kt` |
| Profil & préférences | Édition du nom, thèmes favoris, badges, paramètres lecture & FAQ | `app/src/main/java/com/example/ui/profile/ProfileScreen.kt` |
| Base de données Room (SQLite) | Schéma v4, migrations, DAO et peuplement initial (catalogue + transcriptions) | `app/src/main/java/com/example/data/local/DiscoverDatabase.kt`<br>`app/src/main/java/com/example/data/local/DiscoverDao.kt`<br>`app/src/main/java/com/example/data/local/InitialDataSeed.kt`<br>`app/src/main/java/com/example/data/local/EpisodeTranscriptSeed.kt` |
| Repositories | Accès données Room + cache recommandations 24 h | `app/src/main/java/com/example/data/repository/DiscoverRepository.kt`<br>`app/src/main/java/com/example/data/repository/UserPreferencesRepository.kt` |
| Composants UI & thème | Cartes réutilisables, chargement d'images local, palette sombre | `app/src/main/java/com/example/adapter/DiscoverListComponents.kt`<br>`app/src/main/java/com/example/ui/theme/Theme.kt` |

---

## 4. Gestion des saisies invalides

Toutes les validations sont centralisées dans `app/src/main/java/com/example/utils/InputValidator.kt` et reliées à l'interface :

1. **Profil utilisateur — Nom affiché invalide ou vide** :
   - Règles (`InputValidator.validateProfileName`) : refus des chaînes vides, < 2 caractères, > 40 caractères, ne commençant pas par une lettre ou contenant des symboles spéciaux (regex `^[\p{L}][\p{L}\p{N}\s'\-.]*$`).
   - Interface (`app/src/main/java/com/example/ui/profile/ProfileScreen.kt`) : le champ `OutlinedTextField` affiche `isError = true`, un message d'erreur explicite dans `supportingText`, et désactive le bouton **Enregistrer**.
   - Sécurité supplémentaire dans `DiscoverViewModel.updateUserName` et `UserPreferencesRepository.updateUserName`.

2. **Assistant IA — Question vide ou excessive** :
   - Règles (`InputValidator.validateChatQuestion`) : refus des questions vides ou dépassant 500 caractères.
   - Interface (`app/src/main/java/com/example/ui/player/EpisodeAiChatSheet.kt`) : affichage du message d'erreur sous le champ (`supportingText`) lors d'une validation clavier, bouton d'envoi désactivé si vide.
   - Double vérification dans `DiscoverViewModel.sendChatMessage`.

3. **Recherche sans résultat & espaces superflus** :
   - Normalisation (`InputValidator.normalizeSearchQuery`) dans `DiscoverViewModel.filterEpisodeList`.
   - Affichage d'états vides explicites sans plantage dans `HomeScreen.kt` (*« Aucun épisode trouvé »*) et `CatalogScreen.kt` (*« Aucun récit ne correspond à votre recherche »*).

4. **Absence de réseau & erreurs Firebase / App Check** :
   - Vérification préalable via `ConnectivityManager` (`InputValidator.isNetworkAvailable`, permission normale `ACCESS_NETWORK_STATE` dans `AndroidManifest.xml`).
   - Dans `DiscoverViewModel.fetchSmartRecommendationsInternal` et `DiscoverViewModel.sendChatMessage` : affichage d'un message clair en français (*« Aucune connexion réseau détectée... »*) avec bouton **Réessayer** et repli local (`buildDeterministicFallback`) pour les recommandations.
   - `DiscoverViewModel.formatAiError` traduit les exceptions réseau (`UnknownHostException`, `ConnectException`, `SocketTimeoutException`), les erreurs App Check (`HTTP 403`) et l'absence de `google-services.json` en messages lisibles.

---

## 5. Persistance des données (Room / SQLite)

Toutes les données utilisateur sont stockées dans la base SQLite locale `discover_database` (`DiscoverDatabase`, version 4) et survivront à la fermeture complète et à la réouverture de l'application :

| Donnée persistée | Table Room (`@Entity`) | DAO / Repository | Moment de sauvegarde |
| --- | --- | --- | --- |
| **Favoris** | `favorites` (`Favorite.kt`) | `DiscoverDao.addFavorite` / `removeFavorite` via `DiscoverRepository.toggleFavorite` | Instantanément au clic sur le signet |
| **Historique d'écoute** | `listening_history` (`ListeningHistory.kt`) | `DiscoverDao.upsertListeningHistory` via `DiscoverRepository.recordListening` | Au lancement ou saut sur un épisode |
| **Position de lecture** | `playback_progress` (`PlaybackProgress.kt`) | `DiscoverDao.saveProgress` via `AudioPlaybackManager.saveCurrentProgress` | À la pause, lors d'un seek et dans `MainActivity.onStop()` |
| **Profil utilisateur** | `user_profile` (`UserProfile.kt`, `display_name`) | `DiscoverDao.upsertUserProfile` via `UserPreferencesRepository.updateUserName` | À la validation du dialogue profil |
| **Préférences de thèmes** | `user_profile` (`UserProfile.kt`, `preferred_topics`) | `DiscoverDao.upsertUserProfile` via `UserPreferencesRepository.toggleTopic` | À chaque sélection d'un thème favori |

> *Note complémentaire :* Le cache technique des recommandations IA générées (valable 24 heures) est stocké séparément dans DataStore (`UserPreferencesRepository.saveCachedRecommendations`) afin d'éviter des appels réseau redondants à chaque démarrage.
