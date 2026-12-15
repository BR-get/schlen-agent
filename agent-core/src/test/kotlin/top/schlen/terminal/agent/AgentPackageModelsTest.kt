// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentPackageModelsTest {
    @Test
    fun onePackageTargetsBothRuntimes() {
        val pkg = SharedAgentPackage(
            id = "opencode",
            version = "1.0.0",
            architecture = "aarch64",
            libc = "musl",
            distroFamily = "alpine",
            runtimeTargets = setOf("PROOT", "QEMU_TCG"),
            artifactRef = "packages/opencode-1.0.0-aarch64-alpine-musl.tar.zst",
            sha256 = "test",
        )
        assertTrue("PROOT" in pkg.runtimeTargets)
        assertTrue("QEMU_TCG" in pkg.runtimeTargets)
        assertEquals(2, pkg.runtimeTargets.size)
    }

    @Test
    fun promptLayerIsAppendOnlyByDefault() {
        val layer = AgentPromptLayer(
            id = "schlen-runtime-context",
            engines = setOf("freehand", "opencode", "grok-build"),
            contentRef = "prompts/runtime-context.md",
        )
        assertEquals(PromptLayerMode.APPEND_ONLY, layer.mode)
    }
}
