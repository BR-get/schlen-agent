// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal.shizuku

import android.content.Context
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.util.concurrent.TimeUnit

data class ShizukuShellResult(
    val exitCode: Int,
    val output: String,
    val error: String? = null,
)

/** Real Shizuku SDK facade used by ST's permission page and runtime executors. */
object ShizukuBridge {
    const val REQUEST_CODE = 4201
    private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

    fun inspect(context: Context): ShizukuEnvironment {
        val installed = runCatching {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
        }.isSuccess
        val running = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val authorized = running && isAuthorized()
        val uid = if (authorized) runCatching { Shizuku.getUid() }.getOrNull() else null
        val apiVersion = if (running) runCatching { Shizuku.getVersion() }.getOrNull() else null
        val availability = when {
            !installed -> ShizukuAvailability.AWAITING_INSTALL
            !running -> ShizukuAvailability.UNAVAILABLE
            !authorized -> ShizukuAvailability.AWAITING_AUTHORIZATION
            else -> ShizukuAvailability.AUTHORIZED
        }
        return ShizukuEnvironment(
            availability = availability,
            installed = installed,
            serverRunning = running,
            uid = uid,
            userServiceSupported = runCatching { !Shizuku.isPreV11() }.getOrDefault(false),
            apiVersion = apiVersion,
        )
    }

    fun isPingAlive(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    fun isAuthorized(): Boolean = runCatching {
        Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun requestPermission(requestCode: Int = REQUEST_CODE): Boolean =
        runCatching { Shizuku.requestPermission(requestCode); true }.getOrDefault(false)

    fun addRequestPermissionResultListener(listener: Shizuku.OnRequestPermissionResultListener): Boolean =
        runCatching { Shizuku.addRequestPermissionResultListener(listener); true }.getOrDefault(false)

    fun removeRequestPermissionResultListener(listener: Shizuku.OnRequestPermissionResultListener): Boolean =
        runCatching { Shizuku.removeRequestPermissionResultListener(listener); true }.getOrDefault(false)

    fun runShell(command: String, timeoutSeconds: Long = 15): ShizukuShellResult {
        if (!isAuthorized()) {
            return ShizukuShellResult(-1, "", "Shizuku permission is not granted")
        }
        return runCatching {
            // API 13.1.5 keeps newProcess non-public; reflection invokes the same binder-backed
            // ShizukuRemoteProcess without adding a hidden-API dependency.
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java,
            )
            method.isAccessible = true
            val process = method.invoke(
                null,
                arrayOf("/system/bin/sh", "-c", command),
                null,
                null,
            ) as Process
            val output = StringBuilder()
            val errorOutput = StringBuilder()
            val outReader = Thread {
                runCatching {
                    process.inputStream.bufferedReader().useLines { lines ->
                        lines.forEach { output.appendLine(it) }
                    }
                }
            }
            val errReader = Thread {
                runCatching {
                    process.errorStream.bufferedReader().useLines { lines ->
                        lines.forEach { errorOutput.appendLine(it) }
                    }
                }
            }
            outReader.start()
            errReader.start()
            var exitCode = -1
            val waiter = Thread {
                exitCode = runCatching { process.waitFor() }.getOrDefault(-1)
            }
            waiter.start()
            waiter.join(TimeUnit.SECONDS.toMillis(timeoutSeconds))
            if (waiter.isAlive) {
                process.destroy()
                outReader.join(500)
                errReader.join(500)
                return ShizukuShellResult(-1, output.toString().trim(), "Shizuku command timed out")
            }
            outReader.join(1000)
            errReader.join(1000)
            ShizukuShellResult(
                exitCode,
                output.toString().trim(),
                errorOutput.toString().trim().ifEmpty { null },
            )
        }.getOrElse { error ->
            ShizukuShellResult(-1, "", error.message ?: error.javaClass.simpleName)
        }
    }
}
