package com.mylifeos.app

import android.app.Application
import androidx.room.Room
import com.mylifeos.app.data.local.MyLifeDatabase
import com.mylifeos.app.data.preferences.UserPreferencesRepository

class MyLifeApplication : Application() {
    lateinit var database: MyLifeDatabase
        private set

    lateinit var preferencesRepository: UserPreferencesRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(
            applicationContext,
            MyLifeDatabase::class.java,
            MyLifeDatabase.DATABASE_NAME
        ).build()
        preferencesRepository = UserPreferencesRepository(applicationContext)
    }
}
