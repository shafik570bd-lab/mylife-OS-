package com.mylifeos.app

import android.app.Application
import androidx.room.Room
import com.mylifeos.app.data.backup.BackupManager
import com.mylifeos.app.data.local.MyLifeDatabase
import com.mylifeos.app.data.preferences.UserPreferencesRepository
import com.mylifeos.app.data.repository.HealthRepository
import com.mylifeos.app.data.repository.LifeModulesRepository
import com.mylifeos.app.data.repository.PlannerRepository
import com.mylifeos.app.data.repository.StudyRepository
import com.mylifeos.app.planner.PlannerAlarmScheduler
import com.mylifeos.app.planner.ReminderNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MyLifeApplication : Application() {
    lateinit var database: MyLifeDatabase
        private set

    lateinit var preferencesRepository: UserPreferencesRepository
        private set

    lateinit var plannerRepository: PlannerRepository
        private set

    lateinit var healthRepository: HealthRepository
        private set

    lateinit var studyRepository: StudyRepository
        private set

    lateinit var lifeModulesRepository: LifeModulesRepository
        private set

    lateinit var backupManager: BackupManager
        private set

    lateinit var alarmScheduler: PlannerAlarmScheduler
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Never use fallbackToDestructiveMigration() — preserve all personal records safely.
        database = Room.databaseBuilder(
            applicationContext,
            MyLifeDatabase::class.java,
            MyLifeDatabase.DATABASE_NAME
        )
            .addMigrations(*MyLifeDatabase.ALL_MIGRATIONS)
            .build()

        preferencesRepository = UserPreferencesRepository(applicationContext)
        plannerRepository = PlannerRepository(
            database.plannerTaskDao(),
            database.routineDao(),
            database.goalMilestoneDao()
        )
        healthRepository = HealthRepository(
            database.mealDao(),
            database.waterLogDao(),
            database.exerciseDao(),
            database.physicalHealthDao(),
            database.wellbeingDao(),
            database.sleepDao()
        )
        studyRepository = StudyRepository(database.studyDao())
        lifeModulesRepository = LifeModulesRepository(database.lifeModulesDao())
        backupManager = BackupManager(database, preferencesRepository)
        alarmScheduler = PlannerAlarmScheduler(applicationContext)
        ReminderNotificationHelper.ensureChannel(applicationContext)
        appScope.launch {
            runCatching {
                val activeReminders = database.plannerTaskDao().getActiveReminders()
                alarmScheduler.rescheduleAll(activeReminders)
            }
        }
    }
}
