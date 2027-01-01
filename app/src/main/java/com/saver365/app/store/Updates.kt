package com.saver365.app.store

import android.content.Context
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.saver365.app.BuildConfig
import com.saver365.app.ads.DebugTools
import com.saver365.app.data.PhoneNotes
import com.saver365.app.growth.Growth

enum class UpdateStep { NOTHING, OFFER, DEMAND, INSTALL }

/** [must]: this version is older than `min_version_code`. An optional update is offered once per version. */
fun updateStep(must: Boolean, available: Boolean, running: Boolean, canDemand: Boolean, canOffer: Boolean, downloaded: Boolean, version: Int, offered: Int, inSetup: Boolean): UpdateStep = when {
    downloaded -> UpdateStep.INSTALL
    must && (available || running) && canDemand -> UpdateStep.DEMAND
    available && canOffer && version > offered && !inSetup -> UpdateStep.OFFER
    else -> UpdateStep.NOTHING
}

/** Updates through Google Play. Without Play or internet nothing happens. [onReady]: an update was loaded and waits for a restart. */
class Updates(private val context: Context, private val growth: Growth, private val notes: PhoneNotes, private val onReady: () -> Unit) {
    private val listener = InstallStateUpdatedListener { if (it.installStatus() == InstallStatus.DOWNLOADED) onReady() }

    /** Made for the first check, so that the start of the app does not wait for it. */
    private val made = lazy { (DebugTools.updates(context) ?: AppUpdateManagerFactory.create(context)).also { it.registerListener(listener) } }
    private val manager by made

    /** Whenever the app comes to the front. So a demanded update comes back when it was left. */
    fun check(launcher: ActivityResultLauncher<IntentSenderRequest>, inSetup: Boolean) {
        manager.appUpdateInfo.addOnSuccessListener { info ->
            val step = updateStep(
                must = BuildConfig.VERSION_CODE < (DebugTools.minVersion ?: growth.values.app.minVersionCode.toLong()),
                available = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE,
                running = info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS,
                canDemand = info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE), canOffer = info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE),
                downloaded = info.installStatus() == InstallStatus.DOWNLOADED,
                version = info.availableVersionCode(), offered = notes.offeredVersion, inSetup = inSetup,
            )
            val type = when (step) {
                UpdateStep.NOTHING -> return@addOnSuccessListener
                UpdateStep.INSTALL -> return@addOnSuccessListener onReady()
                UpdateStep.OFFER -> AppUpdateType.FLEXIBLE
                UpdateStep.DEMAND -> AppUpdateType.IMMEDIATE
            }
            if (step == UpdateStep.OFFER) notes.offeredVersion = info.availableVersionCode()
            // The app may have been left in the meantime.
            runCatching { manager.startUpdateFlowForResult(info, launcher, AppUpdateOptions.defaultOptions(type)) }
        }
    }

    fun install() { manager.completeUpdate() }
    fun close() { if (made.isInitialized()) manager.unregisterListener(listener) }
}
