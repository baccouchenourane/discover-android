package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.Episode
import com.example.data.model.Favorite
import com.example.data.model.ListeningHistory
import com.example.data.model.PlaybackProgress
import com.example.data.model.User
import com.example.data.model.UserProfile
import com.example.data.model.VisualResource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Base de données Room (SQLite) de l'application DISCOVER.
 * Stocke le catalogue d'épisodes, les visuels synchronisés, les favoris,
 * la progression de lecture, l'historique d'écoute, le profil et les comptes utilisateurs.
 */
@Database(
    entities = [
        Episode::class,
        VisualResource::class,
        Favorite::class,
        PlaybackProgress::class,
        ListeningHistory::class,
        UserProfile::class,
        User::class
    ],
    version = 5,
    exportSchema = false
)
abstract class DiscoverDatabase : RoomDatabase() {

    abstract fun discoverDao(): DiscoverDao

    companion object {
        const val DEFAULT_PROFILE_NAME = "Nourane Baccouche"
        const val DEFAULT_PROFILE_TOPICS_CSV = "NASA,Sciences,Histoire,IA,Psychologie,Philosophie"

        @Volatile
        private var INSTANCE: DiscoverDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE episodes ADD COLUMN level TEXT NOT NULL DEFAULT 'Découverte'")
                db.execSQL("ALTER TABLE episodes ADD COLUMN durationMinutes INTEGER NOT NULL DEFAULT 3")
                db.execSQL("ALTER TABLE episodes ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE visual_resources ADD COLUMN credit TEXT NOT NULL DEFAULT 'Image provisoire'")
                db.execSQL("ALTER TABLE visual_resources ADD COLUMN license TEXT NOT NULL DEFAULT 'N/A'")
                db.execSQL("ALTER TABLE visual_resources ADD COLUMN sourceUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS listening_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        episode_id INTEGER NOT NULL,
                        last_played_at INTEGER NOT NULL,
                        FOREIGN KEY(episode_id) REFERENCES episodes(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_listening_history_episode_id ON listening_history(episode_id)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE episodes ADD COLUMN source TEXT NOT NULL DEFAULT 'DISCOVER Originals'")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS user_profile (
                        id INTEGER NOT NULL PRIMARY KEY,
                        display_name TEXT NOT NULL,
                        preferred_topics TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO user_profile (id, display_name, preferred_topics)
                    VALUES (1, '$DEFAULT_PROFILE_NAME', '$DEFAULT_PROFILE_TOPICS_CSV')
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS users (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        username TEXT NOT NULL,
                        password_hash TEXT NOT NULL,
                        salt TEXT NOT NULL,
                        created_at INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_users_username ON users(username)")
            }
        }

        /**
         * Retourne l'instance singleton de [DiscoverDatabase].
         */
        fun getDatabase(context: Context, scope: CoroutineScope = CoroutineScope(Dispatchers.IO)): DiscoverDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    DiscoverDatabase::class.java,
                    "discover_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration()
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // Peuplement initial du catalogue et du profil par défaut à la création
                            scope.launch(Dispatchers.IO) {
                                INSTANCE?.discoverDao()?.let { dao ->
                                    dao.insertEpisodes(InitialDataSeed.episodes)
                                    dao.insertVisualResources(InitialDataSeed.visualResources)
                                    if (dao.getUserProfileSync() == null) {
                                        dao.upsertUserProfile(
                                            UserProfile(
                                                id = 1L,
                                                displayName = DEFAULT_PROFILE_NAME,
                                                preferredTopics = DEFAULT_PROFILE_TOPICS_CSV
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
