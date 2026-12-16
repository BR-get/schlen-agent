// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal.shizuku

enum class ShizukuAvailability {
    UNKNOWN, UNAVAILABLE, AWAITING_INSTALL, AWAITING_AUTHORIZATION, AUTHORIZED, ERROR,
}

enum class ShizukuCapability { READ, WRITE, SHELL, SPECIAL_DIR }

enum class ShizukuCapabilityState { DISABLED, REQUESTING, GRANTED, DENIED, ERROR }

data class ShizukuEnvironment(
    val availability: ShizukuAvailability = ShizukuAvailability.UNKNOWN,
    val installed: Boolean = false,
    val serverRunning: Boolean = false,
    val uid: Int? = null,
    val userServiceSupported: Boolean = false,
    val apiVersion: Int? = null,
)

data class ShizukuBridgeSettings(
    val enabled: Boolean = false,
    val autoDetect: Boolean = true,
    val requirePerCapabilityAuthorization: Boolean = true,
) {
    fun effectiveAvailability(environment: ShizukuEnvironment): ShizukuAvailability =
        if (!enabled) ShizukuAvailability.UNAVAILABLE else environment.availability
}

object ShizukuBridgePolicy {
    fun isTrustedServerUid(uid: Int): Boolean = uid == 0 || uid == 2000

    fun canUseCapability(
        settings: ShizukuBridgeSettings,
        environment: ShizukuEnvironment,
        capability: ShizukuCapability,
        capabilityState: ShizukuCapabilityState,
    ): Boolean {
        if (!settings.enabled) return false
        if (environment.availability != ShizukuAvailability.AUTHORIZED) return false
        if (environment.uid == null || !isTrustedServerUid(environment.uid)) return false
        if (settings.requirePerCapabilityAuthorization) {
            return capabilityState == ShizukuCapabilityState.GRANTED
        }
        return capabilityState != ShizukuCapabilityState.DENIED && capabilityState != ShizukuCapabilityState.ERROR
    }
}
