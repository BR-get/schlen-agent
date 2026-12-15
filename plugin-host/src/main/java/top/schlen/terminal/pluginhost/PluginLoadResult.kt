package top.schlen.terminal.pluginhost

data class PluginLoadResult(
    val pluginId: String,
    val accepted: Boolean,
    val reason: String,
)

interface PluginLoaderStub {
    fun validateSignedPackage(path: String): PluginLoadResult
}
