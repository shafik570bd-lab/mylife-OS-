package com.mylifeos.app

import android.app.Application
import androidx.room.Room
import com.mylifeos.app.ai.AiActionExecutor
import com.mylifeos.app.ai.HybridAiCoordinator
import com.mylifeos.app.ai.NetworkAvailabilityMonitor
import com.mylifeos.app.ai.OfflineLocalAssistant
import com.mylifeos.app.ai.OnlineGeminiClient
import com.mylifeos.app.ai.RepositoryAiActionTarget
import com.mylifeos.app.data.backup.BackupManager
import com.mylifeos.app.data.local.AiActionLogEntity
import com.mylifeos.app.data.local.MyLifeDatabase
import com.mylifeos.app.data.preferences.PreferencesValidation
import com.mylifeos.app.data.preferences.UserPreferencesRepository
import com.mylifeos.app.data.repository.HealthRepository
import com.mylifeos.app.data.repository.LifeModulesRepository
import com.mylifeos.app.data.repository.PlannerRepository
import com.mylifeos.app.data.repository.StudyRepository
import com.mylifeos.app.planner.PlannerAlarmScheduler
import com.mylifeos.app.planner.ReminderNotificationHelper
import com.mylifeos.app.security.AppLockSessionGuard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicReference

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

    lateinit var networkMonitor: NetworkAvailabilityMonitor
        private set

    lateinit var onlineGeminiClient: OnlineGeminiClient
        private set

    lateinit var hybridAiCoordinator: HybridAiCoordinator
        private set

    val appLockGuard = AppLockSessionGuard()

    private val aiBackendUrlCache = AtomicReference("")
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
        networkMonitor = NetworkAvailabilityMonitor(applicationContext).also { it.start() }
        onlineGeminiClient = OnlineGeminiClient(
            baseUrlProvider = { aiBackendUrlCache.get() }
        )
        val actionTarget = RepositoryAiActionTarget(
            plannerRepository = plannerRepository,
            studyRepository = studyRepository,
            healthRepository = healthRepository,
            lifeModulesRepository = lifeModulesRepository,
            alarmScheduler = alarmScheduler
        )
        hybridAiCoordinator = HybridAiCoordinator(
            onlineProvider = onlineGeminiClient,
            offlineAssistant = OfflineLocalAssistant(),
            actionExecutor = AiActionExecutor(actionTarget),
            isNetworkAvailable = { networkMonitor.checkCurrentlyConnected() },
            isBackendConfigured = {
                !PreferencesValidation.normalizeHttpsBackendUrl(aiBackendUrlCache.get()).isNullOrBlank()
            },
            onAuditLog = { prompt, actionSummary, status ->
                runCatching {
                    database.aiActionLogDao().insert(
                        AiActionLogEntity(
                            userPrompt = prompt.take(200),
                            proposedAction = actionSummary.take(240),
                            approvalStatus = status
                        )
                    )
                }
            }
        )
        appScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                aiBackendUrlCache.set(prefs.aiBackendBaseUrl)
            }
        }
        ReminderNotificationHelper.ensureChannel(applicationContext)
        appScope.launch {
            runCatching {
                val activeReminders = database.plannerTaskDao().getActiveReminders()
                alarmScheduler.rescheduleAll(activeReminders)
            }
        }
    }
}
