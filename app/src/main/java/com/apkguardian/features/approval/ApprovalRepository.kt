package com.apkguardian.features.approval

import android.content.Context
import com.apkguardian.core.apps.AppScanner
import com.apkguardian.core.apps.ApprovalLogic
import com.apkguardian.core.apps.InstalledApp
import com.apkguardian.features.parental.ChildModeStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

object ApprovalRepository {
    /** Apps nuevas que esperan aprobación. La primera vez fija el punto de partida (no marca las que ya tenías). */
    suspend fun pending(context: Context): List<InstalledApp> = withContext(Dispatchers.Default) {
        val store = ChildModeStore(context)
        val baseline = store.ensureBaseline(System.currentTimeMillis())
        ApprovalLogic.pending(
            installed = AppScanner.userAppsInstalledAfter(context, baseline),
            allowed = store.allowed.first(),
            reviewed = store.reviewed.first(),
            baselineMillis = baseline,
        )
    }
}
