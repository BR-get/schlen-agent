// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal.agent

data class EngineCapabilities(
    val supportsSessionExport: Boolean = false,
    val supportsSessionImport: Boolean = false,
    val supportsSessionMigration: Boolean = false,
)

enum class MigrationPreference { AUTO, FULL, EXPORT_RESTORE, CHAT_HISTORY_ONLY }

enum class MigrationType { FULL_MIGRATION, EXPORT_RESTORE, CHAT_HISTORY_ONLY, UNSUPPORTED }

object MigrationResolver {
    fun resolve(
        preference: MigrationPreference,
        source: EngineCapabilities,
        target: EngineCapabilities,
    ): MigrationType = when (preference) {
        MigrationPreference.FULL -> if (source.supportsSessionMigration && target.supportsSessionImport) {
            MigrationType.FULL_MIGRATION
        } else {
            MigrationType.UNSUPPORTED
        }
        MigrationPreference.EXPORT_RESTORE -> if (source.supportsSessionExport && target.supportsSessionImport) {
            MigrationType.EXPORT_RESTORE
        } else {
            MigrationType.UNSUPPORTED
        }
        MigrationPreference.CHAT_HISTORY_ONLY -> MigrationType.CHAT_HISTORY_ONLY
        MigrationPreference.AUTO -> when {
            source.supportsSessionMigration && target.supportsSessionImport -> MigrationType.FULL_MIGRATION
            source.supportsSessionExport && target.supportsSessionImport -> MigrationType.EXPORT_RESTORE
            else -> MigrationType.CHAT_HISTORY_ONLY
        }
    }
}
