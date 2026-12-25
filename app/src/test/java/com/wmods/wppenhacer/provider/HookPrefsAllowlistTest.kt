package com.wmods.wppenhacer.provider

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HookPrefsAllowlistTest {

    @Test
    fun secretKeysAreNotPartOfBulkPreferences() {
        for (key in HookPrefsAllowlist.SECRET_KEYS) {
            assertFalse(key, key in HookPrefsAllowlist.PUBLIC_KEYS)
        }
        assertTrue("groq_api_key" in HookPrefsAllowlist.SECRET_KEYS)
        assertTrue("assemblyai_key" in HookPrefsAllowlist.SECRET_KEYS)
    }

    @Test
    fun hookRequiredPreferencesAreIncluded() {
        val required = listOf(
            "download_local",
            "call_recording_path",
            "call_info",
            "call_info_ip_lookup",
            "wallpaper_file",
            "groq_api_key",
            "assemblyai_key",
            "custom_css",
            "custom_filters"
        )
        for (key in required) {
            assertTrue(
                key,
                key in HookPrefsAllowlist.PUBLIC_KEYS || key in HookPrefsAllowlist.SECRET_KEYS
            )
        }
    }

    @Test
    fun nonHookPreferencesAreNotExposed() {
        val uiOnly = listOf(
            "thememode",
            "force_english",
            "hide_launcher_icon",
            "wae_color_mode",
            "wae_color_preset"
        )
        for (key in uiOnly) {
            assertFalse(key, key in HookPrefsAllowlist.PUBLIC_KEYS)
            assertFalse(key, key in HookPrefsAllowlist.SECRET_KEYS)
        }
    }
}
