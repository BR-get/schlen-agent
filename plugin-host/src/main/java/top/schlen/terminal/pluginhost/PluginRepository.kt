// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal.pluginhost

import android.content.Context
import android.util.Log
import org.json.JSONObject
import top.schlen.terminal.plugin.InstalledPlugin
import top.schlen.terminal.plugin.PluginCapability
import top.schlen.terminal.plugin.PluginManagementSpec
import top.schlen.terminal.plugin.PluginManifest
import top.schlen.terminal.plugin.PluginProviderSpec
import top.schlen.terminal.plugin.PluginRuntimeSpec
import java.io.File

/**
 * Discovers plugin manifests from app-private plugin directories and bundled asset
 * descriptors. App code stays generic: plugin ids, capabilities and WebView
 * management endpoints come entirely from schlen-plugin.json.
 */
class PluginRepository(private val context: Context) {
    private val manifestName = "schlen-plugin.json"

    fun scan(): List<InstalledPlugin> {
        val byId = LinkedHashMap<String, InstalledPlugin>()
        // Bundled descriptors first; installed copies override them by plugin id.
        scanBundled().forEach { byId[it.manifest.id] = it }
        scanInstalled().forEach { byId[it.manifest.id] = it }
        return byId.values.sortedBy { it.manifest.name.lowercase() }
    }

    fun managementUrl(plugin: InstalledPlugin): String? {
        val management = plugin.manifest.management ?: return null
        if (management.type != "webview") return null
        val port = management.port ?: plugin.manifest.runtime?.defaultPort ?: return null
        val path = if (management.path.startsWith("/")) management.path else "/${management.path}"
        return "http://127.0.0.1:$port$path"
    }

    private fun scanInstalled(): List<InstalledPlugin> {
        val root = File(context.filesDir, "plugins")
        val dirs = root.listFiles() ?: return emptyList()
        return dirs.filter { it.isDirectory }.mapNotNull { dir ->
            val file = File(dir, manifestName)
            if (!file.isFile) return@mapNotNull null
            runCatching {
                InstalledPlugin(parseManifest(file.readText()), "installed", dir.absolutePath)
            }.onFailure {
                Log.w(TAG, "ignoring invalid plugin manifest ${file.absolutePath}: ${it.message}")
            }.getOrNull()
        }
    }

    private fun scanBundled(): List<InstalledPlugin> {
        val entries = runCatching { context.assets.list("plugins") }.getOrNull() ?: return emptyList()
        return entries.mapNotNull { entry ->
            val path = "plugins/$entry/$manifestName"
            val text = runCatching {
                context.assets.open(path).bufferedReader().use { it.readText() }
            }.getOrNull() ?: return@mapNotNull null
            runCatching {
                InstalledPlugin(parseManifest(text), "bundled", "asset://$path")
            }.onFailure {
                Log.w(TAG, "ignoring invalid bundled plugin manifest $path: ${it.message}")
            }.getOrNull()
        }
    }

    private fun parseManifest(json: String): PluginManifest {
        val root = JSONObject(json)
        val schemaVersion = root.optInt("schemaVersion", 0)
        require(schemaVersion == 1) { "unsupported plugin schemaVersion: $schemaVersion" }
        val id = root.optString("id").trim()
        val name = root.optString("name").trim()
        val version = root.optString("version").trim()
        require(id.isNotEmpty()) { "plugin id is required" }
        require(name.isNotEmpty()) { "plugin name is required" }
        require(version.isNotEmpty()) { "plugin version is required" }
        val capabilities = parseCapabilities(root.optJSONArray("capabilities"))
        val runtime = root.optJSONObject("runtime")?.let { parseRuntime(it) }
        val management = root.optJSONObject("management")?.let { parseManagement(it) }
        val provider = root.optJSONObject("provider")?.let { parseProvider(it) }
        return PluginManifest(
            schemaVersion = schemaVersion,
            id = id,
            name = name,
            version = version,
            kind = root.optString("kind", "plugin"),
            description = root.optString("description", ""),
            license = root.optString("license", ""),
            source = root.optString("source", ""),
            capabilities = capabilities,
            runtime = runtime,
            management = management,
            promptHookProfile = root.optJSONObject("promptHook")?.optString("defaultProfile")?.takeIf { it.isNotBlank() },
            provider = provider,
        )
    }

    private fun parseProvider(obj: JSONObject): PluginProviderSpec? {
        val id = obj.optString("id").trim()
        val baseUrl = obj.optString("baseUrl").trim()
        val envVar = obj.optString("envVar").trim()
        val defaultModel = obj.optString("defaultModel").trim()
        if (id.isEmpty() || baseUrl.isEmpty() || envVar.isEmpty() || defaultModel.isEmpty()) return null
        val models = mutableListOf<String>()
        obj.optJSONArray("models")?.let { arr -> for (i in 0 until arr.length()) models += arr.optString(i) }
        if (models.isEmpty()) models += defaultModel
        return PluginProviderSpec(
            id = id,
            displayName = obj.optString("displayName", id),
            baseUrl = baseUrl,
            envVar = envVar,
            defaultModel = defaultModel,
            models = models,
            apiKeyRef = obj.optString("apiKeyRef").takeIf { it.isNotBlank() },
        )
    }

    private fun parseCapabilities(array: org.json.JSONArray?): Set<PluginCapability> {
        if (array == null) return emptySet()
        val out = linkedSetOf<PluginCapability>()
        for (i in 0 until array.length()) {
            val raw = array.optString(i).trim().lowercase().replace('_', '-')
            val capability = when (raw) {
                "network" -> PluginCapability.NETWORK
                "filesystem" -> PluginCapability.FILESYSTEM
                "shizuku" -> PluginCapability.SHIZUKU
                "agent-ipc" -> PluginCapability.AGENT_IPC
                "instance-network" -> PluginCapability.INSTANCE_NETWORK
                "provider-registry" -> PluginCapability.PROVIDER_REGISTRY
                else -> throw IllegalArgumentException("unknown plugin capability: $raw")
            }
            out += capability
        }
        return out
    }

    private fun parseRuntime(obj: JSONObject): PluginRuntimeSpec {
        val type = obj.optString("type").trim()
        val entry = obj.optString("entry").trim()
        require(type.isNotEmpty()) { "runtime.type is required" }
        require(entry.isNotEmpty()) { "runtime.entry is required" }
        val args = mutableListOf<String>()
        obj.optJSONArray("args")?.let { arr -> for (i in 0 until arr.length()) args += arr.optString(i) }
        val env = linkedMapOf<String, String>()
        obj.optJSONObject("env")?.let { envObj ->
            val keys = envObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                env[key] = envObj.optString(key)
            }
        }
        return PluginRuntimeSpec(
            type = type,
            entry = entry,
            args = args,
            defaultPort = obj.optInt("defaultPort", 0).takeIf { it > 0 },
            healthPath = obj.optString("healthPath").takeIf { it.isNotBlank() },
            env = env,
        )
    }

    private fun parseManagement(obj: JSONObject): PluginManagementSpec {
        val type = obj.optString("type", "webview").trim()
        val path = obj.optString("path", "/manage").trim()
        require(path.startsWith("/")) { "management.path must start with '/'" }
        return PluginManagementSpec(
            type = type,
            path = path,
            port = obj.optInt("port", 0).takeIf { it > 0 },
            isPublic = obj.optBoolean("public", false),
        )
    }

    companion object {
        private const val TAG = "SchlenPlugins"
    }
}
