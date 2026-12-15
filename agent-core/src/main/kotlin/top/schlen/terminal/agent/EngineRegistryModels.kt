// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal.agent

data class EngineRuntimeSupport(
    val supportsProot: Boolean,
    val supportsQemu: Boolean,
    val guestArchitectures: List<String> = listOf("aarch64"),
)

data class EngineSourceSpec(
    val repository: String? = null,
    val commit: String? = null,
    val buildScript: String? = null,
    val dependencyScript: String? = null,
    val artifactPath: String? = null,
)

data class EngineRegistryRecord(
    val id: String,
    val name: String,
    val runtimeSupport: EngineRuntimeSupport,
    val source: EngineSourceSpec,
    val configPaths: List<String> = emptyList(),
    val restartRequiredOnProviderChange: Boolean = true,
)

object EngineRegistryDefaults {
    val grokBuild = EngineRegistryRecord(
        id = "grok-build",
        name = "GrokBuild TUI",
        runtimeSupport = EngineRuntimeSupport(true, true),
        source = EngineSourceSpec(
            repository = "https://github.com/xai-org/grok-build",
            commit = "2bdd1d6a6369de0e8c68132ea4539e9abd9e14a8",
            buildScript = "tools/agent-packages/build_grokbuild_package.sh",
            dependencyScript = "rustup toolchain 1.94.0 + protoc 29.3 + aarch64-linux-musl cross compiler",
            artifactPath = "/usr/local/bin/grok",
        ),
        configPaths = listOf("~/.grok/config.toml", "~/.grok/auth.json"),
    )

    val openCode = EngineRegistryRecord(
        id = "opencode",
        name = "OpenCode CLI",
        runtimeSupport = EngineRuntimeSupport(true, true),
        source = EngineSourceSpec(
            repository = "https://github.com/anomalyco/opencode",
            commit = "216c0dd36820fe4b43cb978fe9ae2ad36192d111",
            buildScript = "tools/agent-packages/build_opencode_package.sh",
            dependencyScript = "bun 1.4.4 + upstream packages/cli build (linux-arm64-musl)",
            artifactPath = "/usr/local/bin/opencode",
        ),
        configPaths = listOf("~/.config/opencode/opencode.json", "~/.config/opencode/opencode.jsonc"),
        restartRequiredOnProviderChange = false,
    )

    val freehand = EngineRegistryRecord(
        id = "freehand",
        name = "Freehand",
        runtimeSupport = EngineRuntimeSupport(true, true),
        source = EngineSourceSpec(
            repository = "https://github.com/microsoft/FreeHand",
            commit = "source-tarball",
            buildScript = "tools/agent-packages/build_freehand_package.sh",
            dependencyScript = "python3 + prebuilt musllinux aarch64 wheels",
            artifactPath = "/usr/local/bin/freehand",
        ),
        configPaths = listOf(
            "~/.freehand/config.json",
            "~/.freehand/auth.json",
            "~/.freehand/AGENTS.md",
        ),
        restartRequiredOnProviderChange = true,
    )
}
