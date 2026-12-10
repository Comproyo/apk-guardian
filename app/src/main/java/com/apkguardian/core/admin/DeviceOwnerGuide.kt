package com.apkguardian.core.admin

/** Texto del comando para activar Device Owner. APK Guardian nunca lo ejecuta por sí sola. */
object DeviceOwnerGuide {
    fun command(packageName: String, receiverClass: String): String {
        val short = if (receiverClass.startsWith("$packageName.")) receiverClass.removePrefix(packageName) else receiverClass
        return "adb shell dpm set-device-owner $packageName/$short"
    }
}
