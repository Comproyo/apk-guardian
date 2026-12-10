package com.apkguardian.core.apps

enum class InstallSource(val label: String) {
    GOOGLE_PLAY("Google Play"),
    TIENDA("Otra tienda de aplicaciones"),
    SISTEMA("Sistema"),
    ARCHIVO_APK("Archivo APK (instalador del sistema)"),
    ADB("USB / ADB"),
    OTRA_APP("Instalada por otra aplicación"),
    DESCONOCIDA("Origen desconocido");

    /** Tiendas y componentes del sistema; el resto se considera instalación manual. */
    val isTrusted: Boolean get() = this == GOOGLE_PLAY || this == TIENDA || this == SISTEMA
}

object InstallSourceClassifier {
    const val PLAY_STORE = "com.android.vending"

    private val stores = setOf(
        "com.sec.android.app.samsungapps",
        "com.xiaomi.market",
        "com.xiaomi.mipicks",
        "com.huawei.appmarket",
        "com.heytap.market",
        "com.oppo.market",
        "com.bbk.appstore",
        "com.vivo.appstore",
        "com.amazon.venezia",
    )

    private val systemInstallers = setOf(
        "com.google.android.packageinstaller",
        "com.android.packageinstaller",
        "com.samsung.android.packageinstaller",
        "com.miui.packageinstaller",
        "com.oplus.packageinstaller",
    )

    fun classify(installer: String?, isSystem: Boolean): InstallSource {
        if (installer == null) return if (isSystem) InstallSource.SISTEMA else InstallSource.DESCONOCIDA
        return when {
            installer == PLAY_STORE -> InstallSource.GOOGLE_PLAY
            installer in stores -> InstallSource.TIENDA
            installer in systemInstallers -> InstallSource.ARCHIVO_APK
            installer == "com.android.shell" -> InstallSource.ADB
            isSystem -> InstallSource.SISTEMA
            else -> InstallSource.OTRA_APP
        }
    }
}
