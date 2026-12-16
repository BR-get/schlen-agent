// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal.pluginhost

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import top.schlen.terminal.plugin.InstalledPlugin
import top.schlen.terminal.plugin.PluginCapability

data class RegisteredProvider(
    val pluginId: String,
    val providerId: String,
    val displayName: String,
    val baseUrl: String,
    val envVar: String,
    val defaultModel: String,
    val models: List<String>,
    val apiKeyRef: String?,
    val health: String = "unknown",
)

/** Registry for providers contributed by installed plugins (manifest-driven). */
class ProviderRegistryStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun registerFrom(plugin: InstalledPlugin, permissions: PluginPermissionStore): Boolean {
        val manifest = plugin.manifest
        val provider = manifest.provider ?: return false
        val granted = manifest.capabilities.contains(PluginCapability.PROVIDER_REGISTRY) &&
            permissions.isGranted(manifest.id, PluginCapability.PROVIDER_REGISTRY)
        val enabled = permissions.isEnabled(manifest.id)
        if (!granted || !enabled) {
            unregister(manifest.id)
            return false
        }
        val port = manifest.management?.port ?: manifest.runtime?.defaultPort ?: 8788
        val baseUrl = provider.baseUrl.replace("\${PORT}", port.toString())
        val json = JSONObject().apply {
            put("pluginId", manifest.id)
            put("providerId", provider.id)
            put("displayName", provider.displayName)
            put("baseUrl", baseUrl)
            put("envVar", provider.envVar)
            put("defaultModel", provider.defaultModel)
            put("models", JSONArray(provider.models))
            provider.apiKeyRef?.let { put("apiKeyRef", it) }
            put("health", "unknown")
        }
        prefs.edit().putString(manifest.id, json.toString()).apply()
        return true
    }

    fun unregister(pluginId: String) {
        prefs.edit().remove(pluginId).apply()
    }

    fun setHealth(pluginId: String, health: String) {
        val raw = prefs.getString(pluginId, null) ?: return
        runCatching {
            val json = JSONObject(raw)
            json.put("health", health)
            prefs.edit().putString(pluginId, json.toString()).apply()
        }
    }

    fun list(): List<RegisteredProvider> {
        val out = mutableListOf<RegisteredProvider>()
        prefs.all.keys.sorted().forEach { key ->
            val raw = prefs.all[key] as? String ?: return@forEach
            runCatching {
                val obj = JSONObject(raw)
                val models = mutableListOf<String>()
                obj.optJSONArray("models")?.let { arr -> for (i in 0 until arr.length()) models += arr.optString(i) }
                out += RegisteredProvider(
                    pluginId = obj.optString("pluginId", key),
                    providerId = obj.optString("providerId"),
                    displayName = obj.optString("displayName"),
                    baseUrl = obj.optString("baseUrl"),
                    envVar = obj.optString("envVar"),
                    defaultModel = obj.optString("defaultModel"),
                    models = models,
                    apiKeyRef = obj.optString("apiKeyRef").takeIf { it.isNotBlank() },
                    health = obj.optString("health", "unknown"),
                )
            }
        }
        return out
    }

    fun findByProviderId(providerId: String): RegisteredProvider? =
        list().firstOrNull { it.providerId == providerId }

    fun syncAll(plugins: List<InstalledPlugin>, permissions: PluginPermissionStore) {
        plugins.forEach { registerFrom(it, permissions) }
    }

    companion object {
        private const val PREFS = "schlen_provider_registry"
    }
}
