package com.dndstats.android

import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StrictModePolicyTest {

    private fun violation(vararg classNames: String, cause: Throwable? = null) =
        RuntimeException("violation", cause).apply {
            stackTrace = classNames.map { StackTraceElement(it, "method", "File.kt", 1) }.toTypedArray()
        }

    @Test
    fun `a violation raised from app code is the app's`() {
        val violation = violation(
            "android.os.StrictMode\$AndroidBlockGuardPolicy",
            "java.io.File",
            "com.dndstats.gateways.AndroidCharacterStoreFactory",
        )

        assertTrue(isAppViolation(violation))
    }

    @Test
    fun `a violation raised only by system code is not the app's`() {
        val violation = violation(
            "android.os.StrictMode\$AndroidBlockGuardPolicy",
            "java.io.File",
            "com.android.server.hans.binderproxy.OplusBinderProxyManager",
            "com.android.server.accessibility.AccessibilityManagerService",
        )

        assertFalse(isAppViolation(violation))
    }

    @Test
    fun `app frames in the cause still count`() {
        val cause = violation("com.dndstats.android.ui.charactersheet.CharacterSheetViewModel")

        assertTrue(isAppViolation(violation("android.os.Handler", cause = cause)))
    }
}
