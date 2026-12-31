package com.mylifeos.app

import com.mylifeos.app.data.preferences.AppLanguage
import com.mylifeos.app.data.preferences.AppThemeMode
import com.mylifeos.app.data.preferences.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Test

class PreferencesTest {
    @Test
    fun defaultPreferences_areSensibleAndOfflineFirst() {
        val prefs = UserPreferences()
        assertEquals(AppThemeMode.SYSTEM, prefs.themeMode)
        assertEquals(AppLanguage.EN, prefs.language)
        assertEquals("BDT", prefs.currency)
        assertEquals("12h", prefs.timeFormat)
    }

    @Test
    fun arabicLanguage_usesExpectedTag() {
        assertEquals("ar", AppLanguage.AR.tag)
        assertEquals("bn", AppLanguage.BN.tag)
        assertEquals("en", AppLanguage.EN.tag)
    }
}
