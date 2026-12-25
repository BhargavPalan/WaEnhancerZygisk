package com.wmods.wppenhacer.xposed.bridge.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File
import java.nio.file.Files

class BridgePathPolicyTest {

    @Test
    fun allowsPathsInsideAllowedRoot() {
        val root = Files.createTempDirectory("wae-root").toFile()
        val policy = BridgePathPolicy(listOf(root))

        val expected = File(root, "nested/file.txt").canonicalFile
        assertEquals(expected, policy.resolve(File(root, "nested/file.txt").path, true))
    }

    @Test
    fun rejectsTraversalOutsideAllowedRoot() {
        val base = Files.createTempDirectory("wae-base").toFile()
        val root = File(base, "allowed").apply { mkdirs() }
        val policy = BridgePathPolicy(listOf(root))

        assertNull(policy.resolve(File(root, "../outside.txt").path, true))
        assertNull(policy.resolve(File(base, "outside.txt").path, false))
        assertNull(policy.resolve(File(root, "nested/../../outside.txt").path, true))
    }

    @Test
    fun rejectsSiblingWithSamePrefix() {
        val base = Files.createTempDirectory("wae-base").toFile()
        val root = File(base, "allowed").apply { mkdirs() }
        val sibling = File(base, "allowed-other").apply { mkdirs() }
        val policy = BridgePathPolicy(listOf(root))

        assertNull(policy.resolve(File(sibling, "file.txt").path, true))
    }

    @Test
    fun configuredReadOnlyFileCanOnlyBeRead() {
        val base = Files.createTempDirectory("wae-base").toFile()
        val wallpaper = File(base, "wallpaper.jpg").apply { writeText("image") }
        val policy = BridgePathPolicy(emptyList(), listOf(wallpaper))

        assertEquals(wallpaper.canonicalFile, policy.resolve(wallpaper.path, false))
        assertNull(policy.resolve(wallpaper.path, true))
    }

    @Test
    fun failsClosedWithoutRoots() {
        val file = Files.createTempFile("wae-file", ".txt").toFile()
        val policy = BridgePathPolicy(emptyList())

        assertNull(policy.resolve(file.path, false))
        assertNull(policy.resolve("", false))
    }
}
