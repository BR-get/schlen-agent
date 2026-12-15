// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal.agent

import top.schlen.terminal.runtime.api.AgentConfigProjectionPlanner
import top.schlen.terminal.runtime.api.Architecture
import top.schlen.terminal.runtime.api.PackageIdentity
import top.schlen.terminal.runtime.api.RuntimePromptContext
import top.schlen.terminal.runtime.api.RuntimeType

enum class SessionMigrationBlocker {
    RUNNING_SESSION,
    TARGET_RUNTIME_UNSUPPORTED,
    ENGINE_MIGRATION_UNSUPPORTED,
    PACKAGE_NOT_INSTALLED,
    PACKAGE_VERSION_MISMATCH,
    CREDENTIAL_REF_MISSING,
    WORKING_DIRECTORY_MISSING,
}

data class SessionMigrationStep(
    val id: String,
    val operation: String,
    val rollback: String? = null,
)

data class SessionMigrationRequest(
    val sessionId: String,
    val title: String,
    val engineId: String,
    val sourceInstanceId: String,
    val targetInstanceId: String,
    val sourceRuntime: RuntimeType,
    val targetRuntime: RuntimeType,
    val sourceCapabilities: EngineCapabilities,
    val targetCapabilities: EngineCapabilities,
    val preference: MigrationPreference = MigrationPreference.AUTO,
    val sessionRunning: Boolean = false,
    val sourcePackage: PackageIdentity? = null,
    val targetInstalledPackages: Set<PackageIdentity> = emptySet(),
    val requiredCredentialRefs: List<String> = emptyList(),
    val availableCredentialRefs: Set<String> = emptySet(),
    val targetRuntimeSupportsEngine: Boolean = true,
    val targetDistribution: String = "Alpine",
    val targetArchitecture: Architecture = Architecture.AARCH64,
    val workspacePath: String = "/workspace",
    val workingDirectory: String? = null,
    val keepSourceBackup: Boolean = true,
    val includeRuntimeContextPrompt: Boolean = true,
)

data class SessionMigrationPlan(
    val sessionId: String,
    val allowed: Boolean,
    val migrationType: MigrationType,
    val blockers: List<SessionMigrationBlocker>,
    val steps: List<SessionMigrationStep>,
    val projectedPromptLayerPath: String?,
)

object SessionMigrationPlanner {
    fun plan(request: SessionMigrationRequest): SessionMigrationPlan {
        val blockers = mutableListOf<SessionMigrationBlocker>()
        if (request.sessionRunning) blockers += SessionMigrationBlocker.RUNNING_SESSION
        if (!request.targetRuntimeSupportsEngine) blockers += SessionMigrationBlocker.TARGET_RUNTIME_UNSUPPORTED
        if (request.workingDirectory != null && request.workingDirectory.isBlank()) {
            blockers += SessionMigrationBlocker.WORKING_DIRECTORY_MISSING
        }
        val migrationType = MigrationResolver.resolve(
            request.preference,
            request.sourceCapabilities,
            request.targetCapabilities,
        )
        if (migrationType == MigrationType.UNSUPPORTED) {
            blockers += SessionMigrationBlocker.ENGINE_MIGRATION_UNSUPPORTED
        }
        val sourcePackage = request.sourcePackage
        if (sourcePackage != null) {
            if (sourcePackage !in request.targetInstalledPackages) {
                val sameId = request.targetInstalledPackages.filter { it.id == sourcePackage.id }
                blockers += if (sameId.isEmpty()) {
                    SessionMigrationBlocker.PACKAGE_NOT_INSTALLED
                } else {
                    SessionMigrationBlocker.PACKAGE_VERSION_MISMATCH
                }
            }
        }
        val missingCredentials = request.requiredCredentialRefs.filter { it !in request.availableCredentialRefs }
        if (missingCredentials.isNotEmpty()) blockers += SessionMigrationBlocker.CREDENTIAL_REF_MISSING

        val promptLayerPath = if (request.includeRuntimeContextPrompt) {
            val context = RuntimePromptContext(
                instanceId = request.targetInstanceId,
                runtimeType = request.targetRuntime,
                distribution = request.targetDistribution,
                architecture = request.targetArchitecture,
                workspacePath = request.workspacePath,
                migratedFromInstanceId = request.sourceInstanceId,
            )
            runCatching {
                AgentConfigProjectionPlanner.plan(request.engineId, context)
                    .promptLayers.firstOrNull()?.relativePath
            }.getOrNull()
        } else {
            null
        }

        val steps = mutableListOf(
            SessionMigrationStep("preflight", "verify stopped session, target runtime, package set and credential refs"),
            SessionMigrationStep("snapshot_session", "create recovery snapshot of source session", "restore source snapshot"),
            SessionMigrationStep("export_session", "export session data as ${migrationType.name}", "remove exported staging data"),
        )
        if (promptLayerPath != null) {
            steps += SessionMigrationStep(
                "project_config",
                "project shared config and append runtime context layer to $promptLayerPath",
                "restore previous target config files",
            )
        }
        steps += SessionMigrationStep("transfer", "transfer exported session data to ${request.targetInstanceId}", "delete target staging data")
        steps += SessionMigrationStep("verify_target", "verify target session integrity and engine import", "mark migration failed and keep source binding")
        steps += SessionMigrationStep("rebind_session", "rebind AgentSession ${request.sessionId} to ${request.targetInstanceId}", "rebind to ${request.sourceInstanceId}")
        if (request.keepSourceBackup) {
            steps += SessionMigrationStep("retain_backup", "retain source session snapshot as rollback point")
        } else {
            steps += SessionMigrationStep("cleanup_source", "remove source session data after verification", "recreate from snapshot")
        }

        return SessionMigrationPlan(
            sessionId = request.sessionId,
            allowed = blockers.isEmpty(),
            migrationType = migrationType,
            blockers = blockers,
            steps = steps,
            projectedPromptLayerPath = promptLayerPath,
        )
    }
}
