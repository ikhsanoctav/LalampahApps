package com.lalampah.app

import com.lalampah.app.data.repository.SecurityAuthManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityAuthManagerTest {

    @Test
    fun `hashPassword produces standard Argon2id PHC format and verifies correctly`() {
        val hash1 = SecurityAuthManager.hashPassword("Lalampah123!")
        val hash2 = SecurityAuthManager.hashPassword("Lalampah123!")

        assertTrue(hash1.startsWith("\$argon2id\$v=19\$m=65536,t=4,p=1\$"))
        assertTrue(hash1 != hash2)
        assertTrue(SecurityAuthManager.verifyArgon2id("Lalampah123!", hash1))
        assertTrue(SecurityAuthManager.verifyArgon2id("Lalampah123!", hash2))
        assertFalse(SecurityAuthManager.verifyArgon2id("SalahPassword123!", hash1))
    }
}
