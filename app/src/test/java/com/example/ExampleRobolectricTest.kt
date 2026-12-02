package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.InitialDataSeed
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("DISCOVER", appName)
    }

    @Test
    fun `verify initial catalog contains required categories including NASA`() {
        val categories = InitialDataSeed.episodes.map { it.category }.toSet()
        assertTrue(categories.contains("NASA"))
        assertTrue(categories.contains("Psychologie"))
        assertTrue(categories.contains("Sciences"))
        assertTrue(categories.contains("Philosophie"))
        assertTrue(categories.contains("Culture générale"))
    }

    @Test
    fun `verify RG3 rule visual timestamp selection`() {
        val ep1Visuals = InitialDataSeed.visualResources.filter { it.episode_id == 1L }
        val firstTimestamp = ep1Visuals.first().timestamp
        assertEquals(15, firstTimestamp)

        val pos1 = 10
        val active1 = ep1Visuals.filter { it.timestamp <= pos1 }.maxByOrNull { it.timestamp }
        assertEquals(null, active1)

        val pos2 = 50
        val active2 = ep1Visuals.filter { it.timestamp <= pos2 }.maxByOrNull { it.timestamp }
        assertNotNull(active2)
        assertEquals(48, active2!!.timestamp)
        assertEquals("L'Effet McGurk : Illusion Multisensorielle", active2.title)
    }

    @Test
    fun `verify Welcome to the Dark Side section visuals match PDF timeline`() {
        val darkSideVisuals = InitialDataSeed.visualResources
            .filter { it.episode_id == 6L }
            .sortedBy { it.timestamp }
        assertEquals(8, darkSideVisuals.size)

        fun visualAt(sec: Int) =
            darkSideVisuals.filter { it.timestamp <= sec }.maxByOrNull { it.timestamp }?.file_path

        assertEquals(null, visualAt(15))
        assertEquals("vis_nasa_euclid_launch", visualAt(30))
        assertEquals("vis_nasa_dark_matter", visualAt(120))
        assertEquals("vis_nasa_cosmic_web", visualAt(210))
        assertEquals("vis_nasa_dark_energy", visualAt(300))
        assertEquals("vis_nasa_gravitational_lensing", visualAt(480))
        assertEquals("vis_nasa_supernova_1987a", visualAt(660))
        assertEquals("vis_nasa_roman_telescope", visualAt(840))
        assertEquals("vis_nasa_andromeda", visualAt(960))
    }

    @Test
    fun `verify Episode fields and NASA podcasts are seeded cleanly`() {
        val episodes = InitialDataSeed.episodes
        assertEquals(6, episodes.size)

        episodes.forEach { ep ->
            assertTrue(
                "Level must be Découverte, Intermédiaire or Avancé: ${ep.level}",
                ep.level in listOf("Découverte", "Intermédiaire", "Avancé")
            )
            assertTrue("DurationMinutes must be > 0", ep.durationMinutes > 0)
            assertTrue("Tags must not be empty", ep.tags.isNotBlank())
            assertTrue("Category must not be empty", ep.category.isNotBlank())
            assertTrue("Source must not be empty", ep.source.isNotBlank())
        }

        val voyager = episodes.first { it.id == 5L }
        assertEquals("NASA", voyager.category)
        assertEquals("audio_voyager", voyager.audio_path)
        assertEquals("cover_nasa_voyager", voyager.cover_path)

        val darkSide = episodes.first { it.id == 6L }
        assertEquals("NASA", darkSide.category)
        assertEquals("audio_dark_side", darkSide.audio_path)
        assertEquals("cover_nasa_dark_side", darkSide.cover_path)
    }

    @Test
    fun `verify VisualResource fields and Android resource resolution`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val visuals = InitialDataSeed.visualResources
        assertEquals(34, visuals.size)

        val fallbackAudioId = context.resources.getIdentifier("audio_psychology", "raw", context.packageName)
        assertTrue("Missing fallback raw audio resource audio_psychology", fallbackAudioId != 0)

        InitialDataSeed.episodes.forEach { ep ->
            val rawId = context.resources.getIdentifier(ep.audio_path, "raw", context.packageName)
            if (ep.id <= 4L) {
                assertTrue("Missing raw audio resource ${ep.audio_path}", rawId != 0)
            } else {
                assertTrue("Audio resource or fallback must exist for ${ep.audio_path}", rawId != 0 || fallbackAudioId != 0)
            }
            val coverId = context.resources.getIdentifier(ep.cover_path, "drawable", context.packageName)
            assertTrue("Missing cover drawable ${ep.cover_path}", coverId != 0)
        }

        visuals.forEach { visual ->
            if (visual.episode_id <= 4L) {
                assertEquals("Image provisoire", visual.credit)
                assertEquals("N/A", visual.license)
            } else {
                assertTrue("NASA visual credit must be present", visual.credit.isNotBlank())
                assertTrue("NASA visual sourceUrl must be present", visual.sourceUrl.isNotBlank())
            }
            val drawableId = context.resources.getIdentifier(visual.file_path, "drawable", context.packageName)
            assertTrue("Missing visual drawable ${visual.file_path}", drawableId != 0)
        }
    }

    @Test
    fun `verify synchronized transcripts cover full duration of all episodes`() {
        InitialDataSeed.episodes.forEach { ep ->
            val segments = com.example.data.local.EpisodeTranscriptSeed.getForEpisode(ep.id)
            assertTrue("Episode ${ep.id} must have transcript segments", segments.isNotEmpty())
            assertEquals(0, segments.first().startSeconds)
            assertEquals(ep.duration, segments.last().endSeconds)
            segments.zipWithNext().forEach { (prev, next) ->
                assertEquals(prev.endSeconds, next.startSeconds)
            }
        }
    }

    @Test
    fun `verify available profile preference topics match specification`() {
        val topics = com.example.data.repository.UserPreferencesRepository.AVAILABLE_TOPICS
        assertTrue(topics.contains("NASA"))
        assertTrue(topics.contains("Sciences"))
        assertTrue(topics.contains("Histoire"))
        assertTrue(topics.contains("IA"))
        assertTrue(topics.contains("Psychologie"))
        assertTrue(topics.contains("Philosophie"))
    }

    @Test
    fun `verify 24h AI recommendations cache validation and persistence`() {
        kotlinx.coroutines.runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val prefsRepo = com.example.data.repository.UserPreferencesRepository(context)
            val now = 1_700_000_000_000L
            val signature = "1,2,3|NASA,Sciences|1"
            val ranked = listOf(
                com.example.utils.RecommendedEpisodeScore(1L, "Correspond à votre écoute récente."),
                com.example.utils.RecommendedEpisodeScore(2L, "Dans vos thèmes favoris.")
            )

            prefsRepo.saveCachedRecommendations(
                signature = signature,
                headline = "Sélection du jour",
                ranked = ranked,
                cachedAtMs = now
            )

            val loaded = prefsRepo.getCachedRecommendations()
            assertNotNull(loaded)
            assertEquals("Sélection du jour", loaded!!.headline)
            assertEquals(2, loaded.ranked.size)
            assertTrue(
                prefsRepo.isRecommendationCacheValid(
                    cache = loaded,
                    currentSignature = signature,
                    nowMs = now + 60_000L
                )
            )
            assertTrue(
                !prefsRepo.isRecommendationCacheValid(
                    cache = loaded,
                    currentSignature = signature,
                    nowMs = now + com.example.data.repository.UserPreferencesRepository.RECOMMENDATIONS_CACHE_TTL_MS + 1L
                )
            )
            assertTrue(
                !prefsRepo.isRecommendationCacheValid(
                    cache = loaded,
                    currentSignature = "1,2,3|IA|1",
                    nowMs = now + 60_000L
                )
            )
        }
    }

    @Test
    fun `verify resolveDrawableId cache returns consistent resource IDs`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val first = com.example.utils.resolveDrawableId(context, "cover_nasa_voyager")
        val second = com.example.utils.resolveDrawableId(context, "cover_nasa_voyager")
        assertTrue(first != 0)
        assertEquals(first, second)
    }

    @Test
    fun `verify InputValidator handles invalid and valid user inputs`() {
        // Profil : champs vides, trop courts, trop longs, caractères interdits
        assertNotNull(com.example.utils.InputValidator.validateProfileName(""))
        assertNotNull(com.example.utils.InputValidator.validateProfileName("   "))
        assertNotNull(com.example.utils.InputValidator.validateProfileName("A"))
        assertNotNull(com.example.utils.InputValidator.validateProfileName("12345"))
        assertNotNull(com.example.utils.InputValidator.validateProfileName("Nourane@2026"))
        assertNotNull(com.example.utils.InputValidator.validateProfileName("A".repeat(41)))

        // Profil valide (accents, espaces, tirets, apostrophes, ou identifiant avec chiffre)
        assertEquals(null, com.example.utils.InputValidator.validateProfileName("Nourane Baccouche"))
        assertEquals(null, com.example.utils.InputValidator.validateProfileName("Jean-Luc O'Connor"))
        assertEquals(null, com.example.utils.InputValidator.validateProfileName("Nourane TP6"))

        // Chat IA : question vide ou trop longue
        assertNotNull(com.example.utils.InputValidator.validateChatQuestion(""))
        assertNotNull(com.example.utils.InputValidator.validateChatQuestion("   "))
        assertNotNull(com.example.utils.InputValidator.validateChatQuestion("x".repeat(501)))
        assertEquals(null, com.example.utils.InputValidator.validateChatQuestion("Explique l'effet McGurk"))

        // Recherche : normalisation
        assertEquals("euclid", com.example.utils.InputValidator.normalizeSearchQuery("  euclid  "))
    }

    @Test
    fun `verify Room SQLite persists favorites history progress preferences and profile`() {
        kotlinx.coroutines.runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val db = com.example.data.local.DiscoverDatabase.getDatabase(context)
            val dao = db.discoverDao()
            val repo = com.example.data.repository.DiscoverRepository(dao)
            val prefsRepo = com.example.data.repository.UserPreferencesRepository(context)

            repo.ensureDataSeeded()

            // 1. Favoris
            repo.toggleFavorite(6L)
            val favIds = dao.getFavoriteEpisodeIds().first()
            assertTrue("L'épisode 6 doit être persisté dans favorites", favIds.contains(6L))

            // 2. Historique d'écoute + progression
            repo.recordListening(6L, timestamp = 1_700_000_123L)
            repo.saveProgress(6L, 245)
            val savedProgress = repo.getProgressSync(6L)
            assertNotNull(savedProgress)
            assertEquals(245, savedProgress!!.position_seconds)
            val history = dao.getAllListeningHistory().first()
            assertTrue("L'historique doit contenir l'épisode 6", history.any { it.episodeId == 6L })

            // 3. Profil et préférences dans user_profile
            val updatedOk = prefsRepo.updateUserName("Nourane TP6")
            assertTrue(updatedOk)
            val rejectedInvalid = prefsRepo.updateUserName("123!!")
            assertTrue(!rejectedInvalid)

            prefsRepo.toggleTopic("Culture générale")
            val storedProfile = dao.getUserProfileSync()
            assertNotNull(storedProfile)
            assertEquals("Nourane TP6", storedProfile!!.displayName)
            assertTrue(storedProfile.preferredTopics.contains("Culture générale"))
        }
    }

    @Test
    fun `verify auth username and password validation rules`() {
        // Nom d'utilisateur invalide
        assertNotNull(com.example.utils.InputValidator.validateUsername(""))
        assertNotNull(com.example.utils.InputValidator.validateUsername("  "))
        assertNotNull(com.example.utils.InputValidator.validateUsername("ab"))
        assertNotNull(com.example.utils.InputValidator.validateUsername("a".repeat(31)))
        assertNotNull(com.example.utils.InputValidator.validateUsername("user@bad!"))
        assertEquals(null, com.example.utils.InputValidator.validateUsername("nourane_tp6"))
        assertEquals(null, com.example.utils.InputValidator.validateUsername("Nourane B"))

        // Mot de passe invalide
        assertNotNull(com.example.utils.InputValidator.validatePassword(""))
        assertNotNull(com.example.utils.InputValidator.validatePassword("     "))
        assertNotNull(com.example.utils.InputValidator.validatePassword("12345"))
        assertNotNull(com.example.utils.InputValidator.validatePassword("a".repeat(65)))
        assertEquals(null, com.example.utils.InputValidator.validatePassword("discover2026"))
    }

    @Test
    fun `verify PasswordHasher generates unique salts and verifies PBKDF2 hashes`() {
        val hash1 = com.example.utils.PasswordHasher.hashPassword("MonMotDePasse123")
        val hash2 = com.example.utils.PasswordHasher.hashPassword("MonMotDePasse123")

        assertTrue("Le sel doit être aléatoire et distinct", hash1.salt != hash2.salt)
        assertTrue("Le hachage ne doit jamais contenir le mot de passe en clair", !hash1.hash.contains("MonMotDePasse123"))
        assertTrue(
            com.example.utils.PasswordHasher.verifyPassword(
                password = "MonMotDePasse123",
                storedHash = hash1.hash,
                storedSalt = hash1.salt
            )
        )
        assertTrue(
            !com.example.utils.PasswordHasher.verifyPassword(
                password = "MauvaisMotDePasse",
                storedHash = hash1.hash,
                storedSalt = hash1.salt
            )
        )
        assertTrue(
            !com.example.utils.PasswordHasher.verifyPassword(
                password = "MonMotDePasse123",
                storedHash = "corrupted",
                storedSalt = "corrupted"
            )
        )
    }

    @Test
    fun `verify AuthRepository registers logs in persists session and logs out`() {
        kotlinx.coroutines.runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val authRepo = com.example.data.repository.AuthRepository(context)

            // 1. Inscription valide
            val registerResult = authRepo.register("nourane_test", "secret2026")
            assertTrue(registerResult is com.example.data.repository.AuthResult.Success)
            val createdUser = (registerResult as com.example.data.repository.AuthResult.Success).user
            assertEquals("nourane_test", createdUser.username)
            assertTrue(createdUser.passwordHash != "secret2026")

            // Vérifier la session persistée après inscription
            val sessionAfterRegister = authRepo.sessionState.first()
            assertTrue(sessionAfterRegister is com.example.data.repository.AuthSessionState.Authenticated)
            assertEquals(
                "nourane_test",
                (sessionAfterRegister as com.example.data.repository.AuthSessionState.Authenticated).user.username
            )

            // 2. Doublon de nom d'utilisateur refusé (insensible à la casse)
            val duplicateResult = authRepo.register("Nourane_Test", "autreSecret99")
            assertTrue(duplicateResult is com.example.data.repository.AuthResult.Error)
            assertEquals(
                "Ce nom d'utilisateur est déjà utilisé.",
                (duplicateResult as com.example.data.repository.AuthResult.Error).message
            )

            // 3. Déconnexion supprime la session
            authRepo.logout()
            val sessionAfterLogout = authRepo.sessionState.first()
            assertTrue(sessionAfterLogout is com.example.data.repository.AuthSessionState.Unauthenticated)

            // 4. Connexion avec utilisateur inexistant / mauvais mot de passe
            val unknownResult = authRepo.login("inconnu_xyz", "secret2026")
            assertTrue(unknownResult is com.example.data.repository.AuthResult.Error)
            assertEquals(
                "Utilisateur introuvable.",
                (unknownResult as com.example.data.repository.AuthResult.Error).message
            )

            val wrongPwdResult = authRepo.login("nourane_test", "mauvais123")
            assertTrue(wrongPwdResult is com.example.data.repository.AuthResult.Error)
            assertEquals(
                "Mot de passe incorrect.",
                (wrongPwdResult as com.example.data.repository.AuthResult.Error).message
            )

            // 5. Reconnexion valide restaure la session
            val loginOk = authRepo.login("nourane_test", "secret2026")
            assertTrue(loginOk is com.example.data.repository.AuthResult.Success)
            val sessionAfterLogin = authRepo.sessionState.first()
            assertTrue(sessionAfterLogin is com.example.data.repository.AuthSessionState.Authenticated)
        }
    }
}
