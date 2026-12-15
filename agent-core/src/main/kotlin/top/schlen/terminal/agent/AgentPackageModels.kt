// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal.agent

data class SharedAgentPackage(
    val id: String,
    val version: String,
    val architecture: String,
    val libc: String,
    val distroFamily: String,
    val runtimeTargets: Set<String>,
    val artifactRef: String,
    val sha256: String,
    val sourceCommit: String? = null,
    val buildCommand: String? = null,
)

enum class PromptLayerMode { APPEND_ONLY }

data class AgentPromptLayer(
    val id: String,
    val engines: Set<String>,
    val mode: PromptLayerMode = PromptLayerMode.APPEND_ONLY,
    val contentRef: String,
    val includeRuntimeContext: Boolean = true,
    val includeMigrationContext: Boolean = true,
)

data class AgentInstallTarget(
    val runtimeType: String,
    val instanceId: String,
    val packageId: String,
    val packageVersion: String,
)
