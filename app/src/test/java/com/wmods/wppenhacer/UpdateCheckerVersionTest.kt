package com.wmods.wppenhacer

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerVersionTest {

    @Test
    fun sameVersionTagIsNotAnUpdate() {
        assertFalse(UpdateChecker.isNewerVersion("v${BuildConfig.VERSION_NAME}"))
        assertFalse(UpdateChecker.isNewerVersion(BuildConfig.VERSION_NAME))
    }

    @Test
    fun newerVersionTagsAreDetected() {
        assertTrue(UpdateChecker.isNewerVersion("v99.0.0"))
        assertTrue(UpdateChecker.isNewerVersion("99.0.0"))
    }

    @Test
    fun olderVersionTagsAreIgnored() {
        assertFalse(UpdateChecker.isNewerVersion("v0.0.1"))
        assertFalse(UpdateChecker.isNewerVersion("v1.6.9"))
    }

    @Test
    fun legacyCommitTagsCompareCommits() {
        val installed = BuildConfig.GIT_COMMIT
        if (installed.isNotEmpty()) {
            assertFalse(UpdateChecker.isNewerVersion("${BuildConfig.VERSION_NAME}-$installed"))
            assertTrue(UpdateChecker.isNewerVersion("${BuildConfig.VERSION_NAME}-00000000"))
        }
    }
}
