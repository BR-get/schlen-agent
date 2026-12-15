// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal.agent

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineRegistryTest {
    @Test
    fun sourceBuildStrategyIsRecorded() {
        assertTrue(EngineRegistryDefaults.grokBuild.source.buildScript != null)
        assertTrue(EngineRegistryDefaults.openCode.source.buildScript != null)
    }

    @Test
    fun freehandUsesConfirmedRepositoryAndSourceInstall() {
        val freehand = EngineRegistryDefaults.freehand
        assertFalse(freehand.name.isBlank())
        assertTrue(freehand.source.repository == "https://github.com/microsoft/FreeHand")
        assertTrue(freehand.source.buildScript == "tools/agent-packages/build_freehand_package.sh")
    }

    @Test
    fun firstEnginesSupportBothRuntimes() {
        assertTrue(EngineRegistryDefaults.grokBuild.runtimeSupport.supportsProot)
        assertTrue(EngineRegistryDefaults.grokBuild.runtimeSupport.supportsQemu)
        assertTrue(EngineRegistryDefaults.openCode.runtimeSupport.supportsQemu)
    }
}
