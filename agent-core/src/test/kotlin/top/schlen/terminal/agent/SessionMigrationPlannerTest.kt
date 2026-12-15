// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import top.schlen.terminal.runtime.api.PackageIdentity
import top.schlen.terminal.runtime.api.RuntimeType

class SessionMigrationPlannerTest {
    private fun baseRequest() = SessionMigrationRequest(
        sessionId = "s1",
        title = "demo",
        engineId = "opencode",
        sourceInstanceId = "p1",
        targetInstanceId = "q1",
        sourceRuntime = RuntimeType.PROOT,
        targetRuntime = RuntimeType.QEMU_TCG,
        sourceCapabilities = EngineCapabilities(true, true, true),
        targetCapabilities = EngineCapabilities(true, true, true),
        preference = MigrationPreference.AUTO,
        sourcePackage = PackageIdentity("opencode", "2.5.1"),
        targetInstalledPackages = setOf(PackageIdentity("opencode", "2.5.1")),
        requiredCredentialRefs = listOf("cred-ref-1"),
        availableCredentialRefs = setOf("cred-ref-1"),
    )

    @Test
    fun plansFullMigrationBetweenRuntimes() {
        val plan = SessionMigrationPlanner.plan(baseRequest())
        assertTrue(plan.allowed)
        assertEquals(MigrationType.FULL_MIGRATION, plan.migrationType)
        assertEquals("~/.config/opencode/AGENTS.md", plan.projectedPromptLayerPath)
        assertTrue(plan.steps.any { it.id == "rebind_session" })
        assertTrue(plan.steps.any { it.id == "retain_backup" })
    }

    @Test
    fun blocksRunningSessionMissingPackageAndMissingCredential() {
        val running = SessionMigrationPlanner.plan(baseRequest().copy(sessionRunning = true))
        assertFalse(running.allowed)
        assertTrue(SessionMigrationBlocker.RUNNING_SESSION in running.blockers)

        val missingPackage = SessionMigrationPlanner.plan(baseRequest().copy(targetInstalledPackages = emptySet()))
        assertTrue(SessionMigrationBlocker.PACKAGE_NOT_INSTALLED in missingPackage.blockers)

        val mismatch = SessionMigrationPlanner.plan(
            baseRequest().copy(targetInstalledPackages = setOf(PackageIdentity("opencode", "2.6.0"))),
        )
        assertTrue(SessionMigrationBlocker.PACKAGE_VERSION_MISMATCH in mismatch.blockers)

        val missingCredential = SessionMigrationPlanner.plan(baseRequest().copy(availableCredentialRefs = emptySet()))
        assertTrue(SessionMigrationBlocker.CREDENTIAL_REF_MISSING in missingCredential.blockers)
    }

    @Test
    fun fallsBackToChatHistoryOnlyForLimitedEngines() {
        val request = baseRequest().copy(
            sourceCapabilities = EngineCapabilities(false, false, false),
            targetCapabilities = EngineCapabilities(false, false, false),
        )
        val plan = SessionMigrationPlanner.plan(request)
        assertTrue(plan.allowed)
        assertEquals(MigrationType.CHAT_HISTORY_ONLY, plan.migrationType)
    }
}
