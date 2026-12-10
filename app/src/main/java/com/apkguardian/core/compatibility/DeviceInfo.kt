package com.apkguardian.core.compatibility

import android.os.Build

/** Información real del dispositivo. No contiene datos simulados. */
data class DeviceInfo(
    val manufacturer: String,
    val model: String,
    val androidRelease: String,
    val apiLevel: Int,
) {
    val isSupported: Boolean get() = apiLevel >= MIN_API

    companion object {
        const val MIN_API = Build.VERSION_CODES.Q // Android 10

        fun read(): DeviceInfo = DeviceInfo(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            androidRelease = Build.VERSION.RELEASE.orEmpty(),
            apiLevel = Build.VERSION.SDK_INT,
        )
    }
}
