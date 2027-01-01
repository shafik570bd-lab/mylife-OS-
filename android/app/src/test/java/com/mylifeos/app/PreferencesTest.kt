package com.mylifeos.app

import com.mylifeos.app.data.preferences.AppLanguage
import com.mylifeos.app.data.preferences.AppThemeMode
import com.mylifeos.app.data.preferences.PreferencesValidation
import com.mylifeos.app.data.preferences.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PreferencesTest {
    @Test
    fun defaultPreferences_areSensibleAndOfflineFirst() {
        val prefs = UserPreferences()
        assertEquals(AppThemeMode.SYSTEM, prefs.themeMode)
        assertEquals(AppLanguage.EN, prefs.language)
        assertEquals("BDT", prefs.currency)
        assertEquals("Saturday", prefs.weekStart)
        assertEquals("12h", prefs.timeFormat)
        assertTrue(prefs.aiRequireApproval)
        assertTrue(prefs.dashboardShowPrayerCard)
        assertTrue(prefs.dashboardShowQuickCapture)
        assertEquals("", prefs.aiBackendBaseUrl)
        assertEquals(false, prefs.appLockEnabled)
        assertTrue(prefs.appLockOnBackground)
        assertEquals(0, prefs.appLockTimeoutSeconds)
        assertTrue(0 in PreferencesValidation.ALLOWED_LOCK_TIMEOUTS_SECONDS)
        assertTrue(30 in PreferencesValidation.ALLOWED_LOCK_TIMEOUTS_SECONDS)
        assertTrue(300 in PreferencesValidation.ALLOWED_LOCK_TIMEOUTS_SECONDS)
    }

    @Test
    fun arabicLanguage_usesExpectedTag() {
        assertEquals("ar", AppLanguage.AR.tag)
        assertEquals("bn", AppLanguage.BN.tag)
        assertEquals("en", AppLanguage.EN.tag)
    }

    @Test
    fun backendUrlValidation_allowsHttpsOrBlankOnly() {
        assertEquals("", PreferencesValidation.normalizeHttpsBackendUrl("   "))
        assertEquals(
            "https://example.run.app",
            PreferencesValidation.normalizeHttpsBackendUrl("https://example.run.app/")
        )
        assertNull(PreferencesValidation.normalizeHttpsBackendUrl("http://insecure.example.com"))
        assertNull(PreferencesValidation.normalizeHttpsBackendUrl("ftp://example.com"))
        assertNull(PreferencesValidation.normalizeHttpsBackendUrl("https://bad url.com"))
    }
}
