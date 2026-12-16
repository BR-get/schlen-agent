// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal.pluginhost

import android.content.Context
import top.schlen.terminal.plugin.PluginCapability
import top.schlen.terminal.plugin.PluginManifest

/** Persists per-plugin capability grants and the explicit enabled state. */
class PluginPermissionStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isGranted(pluginId: String, capability: PluginCapability): Boolean =
        prefs.getBoolean("$pluginId:${capability.name}", false)

    fun setGranted(pluginId: String, capability: PluginCapability, granted: Boolean) {
        prefs.edit().putBoolean("$pluginId:${capability.name}", granted).apply()
        if (!granted && capability == PluginCapability.PROVIDER_REGISTRY) {
            ProviderRegistryStore(appContext).unregister(pluginId)
        }
    }

    fun missing(pluginId: String, required: Set<PluginCapability>): Set<PluginCapability> =
        required.filterNot { isGranted(pluginId, it) }.toSet()

    fun isEnabled(pluginId: String): Boolean = prefs.getBoolean("$pluginId:enabled", false)

    fun setEnabled(pluginId: String, enabled: Boolean) {
        prefs.edit().putBoolean("$pluginId:enabled", enabled).apply()
    }

    fun grantAll(plugin: PluginManifest) {
        val editor = prefs.edit()
        plugin.capabilities.forEach { editor.putBoolean("${plugin.id}:${it.name}", true) }
        editor.apply()
    }

    fun summary(plugin: PluginManifest): String {
        val missing = missing(plugin.id, plugin.capabilities)
        return if (missing.isEmpty()) "能力已全部授权" else "缺少授权：${missing.joinToString(", ") { it.name }}"
    }

    companion object {
        private const val PREFS = "schlen_plugin_permissions"
    }
}
