package com.apkguardian

import com.apkguardian.core.admin.DeviceOwnerGuide
import org.junit.Assert.assertEquals
import org.junit.Test

class DeviceOwnerGuideTest {
    @Test fun comandoConNombreCorto() {
        assertEquals(
            "adb shell dpm set-device-owner com.apkguardian/.admin.AdminReceiver",
            DeviceOwnerGuide.command("com.apkguardian", "com.apkguardian.admin.AdminReceiver"),
        )
    }

    @Test fun comandoConClaseDeOtroPaquete() {
        assertEquals(
            "adb shell dpm set-device-owner com.apkguardian/com.otro.Receiver",
            DeviceOwnerGuide.command("com.apkguardian", "com.otro.Receiver"),
        )
    }
}
