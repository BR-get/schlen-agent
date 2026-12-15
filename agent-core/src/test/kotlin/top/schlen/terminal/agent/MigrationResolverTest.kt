// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal.agent

import org.junit.Assert.assertEquals
import org.junit.Test

class MigrationResolverTest {
    @Test
    fun resolvesFullMigrationOnlyWhenEngineSupportsIt() {
        val source = EngineCapabilities(true, true, true)
        val target = EngineCapabilities(true, true, true)
        assertEquals(MigrationType.FULL_MIGRATION, MigrationResolver.resolve(MigrationPreference.FULL, source, target))
    }

    @Test
    fun unsupportedFullMigrationDoesNotSilentlyBecomeSuccess() {
        val source = EngineCapabilities(false, false, false)
        val target = EngineCapabilities(false, false, false)
        assertEquals(MigrationType.UNSUPPORTED, MigrationResolver.resolve(MigrationPreference.FULL, source, target))
    }
}
