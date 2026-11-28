package com.app.compras

import android.app.Application
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.app.compras.data.local.ComprasDatabase
import com.app.compras.data.repository.*
import com.app.compras.domain.model.FontChoice
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class LocalPersistenceTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test fun profileSurvivesReopeningAndOnlyOneProfileIsStored() = runBlocking {
        val name = "test-${UUID.randomUUID()}.db"
        var database = Room.databaseBuilder(context, ComprasDatabase::class.java, name).build()
        try {
            val repository = LocalProfileRepository(database.profileDao())
            assertEquals("", repository.profile.first().displayName)
            repository.updateName("  Ana  ")
            repository.updateName("María")
            database.close()
            database = Room.databaseBuilder(context, ComprasDatabase::class.java, name).build()
            assertEquals("María", LocalProfileRepository(database.profileDao()).profile.first().displayName)
            database.openHelper.readableDatabase.query("SELECT COUNT(*) FROM user_profiles").use {
                assertTrue(it.moveToFirst()); assertEquals(1, it.getInt(0))
            }
        } finally { database.close(); context.deleteDatabase(name) }
    }

    @Test fun invalidNameDoesNotOverwriteExistingProfile() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(context, ComprasDatabase::class.java).build()
        try {
            val repository = LocalProfileRepository(database.profileDao())
            repository.updateName("Ana")
            try { repository.updateName("x".repeat(81)); fail("Expected validation") }
            catch (_: IllegalArgumentException) { }
            assertEquals("Ana", repository.profile.first().displayName)
        } finally { database.close() }
    }

    @Test fun tutorialAndTypographySurviveNewDataStoreInstance() = runBlocking {
        val file = File(context.filesDir, "${UUID.randomUUID()}.preferences_pb")
        val firstScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val secondScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val first = LocalSettingsRepository(PreferenceDataStoreFactory.create(scope = firstScope) { file })
            assertFalse(first.settings.first().tutorialCompleted)
            first.completeTutorial()
            first.setTypography(1.5f, FontChoice.SERIF)
            firstScope.coroutineContext.job.cancelAndJoin()
            val reopened = LocalSettingsRepository(PreferenceDataStoreFactory.create(scope = secondScope) { file })
            val actual = reopened.settings.first()
            assertTrue(actual.tutorialCompleted)
            assertEquals(1.5f, actual.fontScale)
            assertEquals(FontChoice.SERIF, actual.fontChoice)
            try { reopened.setTypography(Float.NaN, FontChoice.SANS); fail("Expected validation") }
            catch (_: IllegalArgumentException) { }
            assertEquals(actual, reopened.settings.first())
        } finally {
            firstScope.coroutineContext.job.cancelAndJoin()
            secondScope.coroutineContext.job.cancelAndJoin()
            file.delete()
        }
    }
}
