// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal.plugin

data class PluginRuntimeSpec(
    val type: String,
    val entry: String,
    val args: List<String> = emptyList(),
    val defaultPort: Int? = null,
    val healthPath: String? = null,
    val env: Map<String, String> = emptyMap(),
)

data class PluginManagementSpec(
    val type: String,
    val path: String,
    val port: Int? = null,
    val isPublic: Boolean = false,
)

data class PluginProviderSpec(
    val id: String,
    val displayName: String,
    val baseUrl: String,
    val envVar: String,
    val defaultModel: String,
    val models: List<String> = emptyList(),
    val apiKeyRef: String? = null,
)

data class PluginManifest(
    val schemaVersion: Int,
    val id: String,
    val name: String,
    val version: String,
    val kind: String,
    val description: String,
    val license: String,
    val source: String,
    val capabilities: Set<PluginCapability>,
    val runtime: PluginRuntimeSpec? = null,
    val management: PluginManagementSpec? = null,
    val promptHookProfile: String? = null,
    val provider: PluginProviderSpec? = null,
)

data class InstalledPlugin(
    val manifest: PluginManifest,
    val source: String,
    val rootPath: String,
)
