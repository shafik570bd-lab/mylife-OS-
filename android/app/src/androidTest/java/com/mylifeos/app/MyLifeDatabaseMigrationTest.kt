package com.mylifeos.app

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mylifeos.app.data.local.MyLifeDatabase
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

/**
 * Instrumented Room migration test (requires Android Studio + emulator/device + exported schemas/).
 * Verifies non-destructive upgrades from version 1 through version 5 preserve user data.
 */
@RunWith(AndroidJUnit4::class)
class MyLifeDatabaseMigrationTest {

    private val testDbName = "migration_test_mylife.db"

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        MyLifeDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    @Throws(IOException::class)
    fun migrate1To5_preservesCoreRowsAndMatchesSchema() {
        helper.createDatabase(testDbName, 1).apply {
            execSQL(
                "INSERT INTO `quick_captures` (`id`, `content`, `category`, `createdAtEpochMs`) " +
                    "VALUES (1, 'Saved v1 note', 'note', 1735689600000)"
            )
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(
            testDbName,
            5,
            true,
            *MyLifeDatabase.ALL_MIGRATIONS
        )

        migratedDb.query("SELECT content FROM quick_captures WHERE id = 1").use { cursor ->
            assert(cursor.moveToFirst()) { "Expected quick_captures row to survive migration 1 -> 5" }
            assert(cursor.getString(0) == "Saved v1 note")
        }

        // Confirm upgraded database opens cleanly with Room without destructive fallback.
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        Room.databaseBuilder(context, MyLifeDatabase::class.java, testDbName)
            .addMigrations(*MyLifeDatabase.ALL_MIGRATIONS)
            .build()
            .close()
    }
}
