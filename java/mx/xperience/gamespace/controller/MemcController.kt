/*
 * Copyright (C) 2026 The XPerience Project
 * SPDX-License-Identifier: Apache-2.0
 */
package mx.xperience.gamespace.controller

import android.os.SystemProperties
import android.util.Log
import mx.xperience.gamespace.sysfs.SysFsManager
import java.io.File

/**
 * Abstraction for platform-specific hardware MEMC / frame interpolation backends.
 */
interface MemcBackend {
    val name: String
    fun isSupported(): Boolean
    fun isEnabled(): Boolean
    fun setEnabled(enabled: Boolean): Boolean
}

/**
 * MediaTek FPSGO MFRC backend using /sys/kernel/fpsgo/composer/mfrc_active.
 */
class MtkMemcBackend : MemcBackend {
    override val name: String = "MTK_MFRC"

    override fun isSupported(): Boolean {
        val platform = SystemProperties.get("ro.vendor.mediatek.platform", "")
        if (platform.isEmpty()) return false
        val node = File(MFRC_ACTIVE_NODE)
        return node.exists() && node.canWrite()
    }

    override fun isEnabled(): Boolean {
        return SysFsManager.tryReadFileAsLong(MFRC_ACTIVE_NODE) == 1L
    }

    override fun setEnabled(enabled: Boolean): Boolean {
        return try {
            val node = File(MFRC_ACTIVE_NODE)
            if (!node.exists() || !node.canWrite()) return false
            val value = if (enabled) "1" else "0"
            node.writeText(value)
            Log.i(TAG, "Set MTK MFRC to $value")
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed to set MTK MFRC to $enabled", e)
            false
        }
    }

    companion object {
        private const val TAG = "MtkMemcBackend"
        const val MFRC_ACTIVE_NODE = "/sys/kernel/fpsgo/composer/mfrc_active"
    }
}

/**
 * Selects the first supported MEMC backend for the current device.
 * Additional backends (e.g. QCOM / OnePlus) can be added to [backends].
 */
class MemcController(
    private val backends: List<MemcBackend> = listOf(
        MtkMemcBackend()
    )
) {
    private val activeBackend: MemcBackend? by lazy {
        backends.firstOrNull { it.isSupported() }?.also {
            Log.i(TAG, "Selected MEMC backend: ${it.name}")
        }
    }

    fun isSupported(): Boolean = activeBackend != null

    fun isEnabled(): Boolean = activeBackend?.isEnabled() ?: false

    fun setEnabled(enabled: Boolean): Boolean = activeBackend?.setEnabled(enabled) ?: false

    fun backendName(): String? = activeBackend?.name

    companion object {
        private const val TAG = "MemcController"
    }
}
