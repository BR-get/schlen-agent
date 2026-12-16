// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal.pluginhost

import top.schlen.terminal.plugin.InstalledPlugin
import top.schlen.terminal.plugin.PluginCapability

data class PluginLaunchPlan(
    val pluginId: String,
    val runnable: Boolean,
    val missingCapabilities: Set<PluginCapability>,
    val workingDir: String?,
    val command: String?,
    val env: Map<String, String>,
    val port: Int?,
    val healthUrl: String?,
    val managementUrl: String?,
    val reason: String?,
)

/**
 * Builds a generic launch plan from a plugin manifest. No plugin id or script name
 * is hardcoded here; values come from schlen-plugin.json runtime/management fields.
 */
class PluginRuntimePlanner(private val permissions: PluginPermissionStore) {
    fun plan(plugin: InstalledPlugin): PluginLaunchPlan {
        val manifest = plugin.manifest
        val runtime = manifest.runtime
        val missing = permissions.missing(manifest.id, manifest.capabilities)
        val workingDir = plugin.rootPath.takeUnless { it.startsWith("asset://") }
        val port = manifest.management?.port ?: runtime?.defaultPort
        val baseUrl = port?.let { "http://127.0.0.1:$it" }
        val healthUrl = runtime?.healthPath?.takeIf { it.isNotBlank() }?.let { path ->
            baseUrl?.plus(if (path.startsWith("/")) path else "/$path")
        }
        val managementUrl = manifest.management?.takeIf { it.type == "webview" }?.let { management ->
            val path = if (management.path.startsWith("/")) management.path else "/${management.path}"
            val mgmtPort = management.port ?: runtime?.defaultPort
            mgmtPort?.let { "http://127.0.0.1:$it$path" }
        }
        if (runtime == null) {
            return PluginLaunchPlan(
                pluginId = manifest.id,
                runnable = false,
                missingCapabilities = missing,
                workingDir = workingDir,
                command = null,
                env = emptyMap(),
                port = port,
                healthUrl = healthUrl,
                managementUrl = managementUrl,
                reason = "manifest 未声明 runtime",
            )
        }
        val resolvedPort = port ?: 8788
        val resolvedArgs = runtime.args.map { it.replace("\${PORT}", resolvedPort.toString()) }
        val env = LinkedHashMap<String, String>()
        env.putAll(runtime.env)
        env["SCHLEN_PLUGIN_ID"] = manifest.id
        env["SCHLEN_PLUGIN_ROOT"] = workingDir ?: plugin.rootPath
        env["PORT"] = resolvedPort.toString()
        val command = buildCommand(runtime.type, runtime.entry, resolvedArgs, env)
        val reason = when {
            missing.isNotEmpty() -> "缺少能力授权：${missing.joinToString(", ") { it.name }}"
            workingDir == null -> "插件代码未安装（仅有 manifest 描述，可放入 files/plugins/${manifest.id}/）"
            else -> null
        }
        return PluginLaunchPlan(
            pluginId = manifest.id,
            runnable = missing.isEmpty() && workingDir != null,
            missingCapabilities = missing,
            workingDir = workingDir,
            command = command,
            env = env,
            port = port,
            healthUrl = healthUrl,
            managementUrl = managementUrl,
            reason = reason,
        )
    }

    private fun buildCommand(
        type: String,
        entry: String,
        args: List<String>,
        env: Map<String, String>,
    ): String {
        val runner = when (type.lowercase()) {
            "python", "python3" -> "python3"
            "shell", "sh", "bash" -> "/system/bin/sh"
            else -> type
        }
        val envPrefix = env.entries.joinToString(" ") { "${it.key}=${shellQuote(it.value)}" }
        val tokens = listOf(runner, entry) + args
        val command = tokens.joinToString(" ") { shellQuote(it) }
        return (if (envPrefix.isNotBlank()) "env $envPrefix " else "") + command
    }

    private fun shellQuote(value: String): String =
        if (value.matches(Regex("[A-Za-z0-9_./:=@%+,-]+"))) value else "'${value.replace("'", "'\\''")}'"
}
