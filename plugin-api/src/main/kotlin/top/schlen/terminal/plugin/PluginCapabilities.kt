// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal.plugin

enum class PluginCapability {
    NETWORK,
    FILESYSTEM,
    SHIZUKU,
    AGENT_IPC,
    INSTANCE_NETWORK,
    PROVIDER_REGISTRY,
}

data class PluginDescriptor(
    val id: String,
    val name: String,
    val version: String,
    val requiredCapabilities: Set<PluginCapability>,
)

interface PluginHostApi {
    fun descriptor(): PluginDescriptor
    fun onLoad()
    fun onStart()
    fun onStop()
    fun onUnload()
}
