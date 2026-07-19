package com.example.allergenguard.ui.scanner

import android.content.Context
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.moduleinstall.InstallStatusListener
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.android.gms.common.moduleinstall.ModuleInstallStatusCodes
import com.google.android.gms.common.moduleinstall.ModuleInstallStatusUpdate.InstallState.STATE_CANCELED
import com.google.android.gms.common.moduleinstall.ModuleInstallStatusUpdate.InstallState.STATE_COMPLETED
import com.google.android.gms.common.moduleinstall.ModuleInstallStatusUpdate.InstallState.STATE_FAILED
import com.google.mlkit.vision.codescanner.GmsBarcodeScanner
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import java.util.concurrent.CancellationException
import javax.inject.Inject

class BarcodeScannerWrapper @Inject constructor(
    @param:ApplicationContext private val context: Context
) : BarcodeScanner {
    private val options = GmsBarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E)
        .enableAutoZoom()
        .build()

    private val scanner: GmsBarcodeScanner = GmsBarcodeScanning.getClient(context, options)
    private val moduleInstallClient = ModuleInstall.getClient(context)

    override suspend fun scan(): String? {
        return try {
            ensureScannerModuleAvailable()
            val barcode = scanner.startScan().await()
            barcode.rawValue
        } catch (e: TimeoutCancellationException) {
            throw BarcodeScannerException(BarcodeScannerFailure.MODULE_UNAVAILABLE, e)
        } catch (e: CancellationException) {
            currentCoroutineContext().ensureActive()
            null
        } catch (e: ApiException) {
            if (e.statusCode == CommonStatusCodes.CANCELED) {
                null
            } else {
                throw BarcodeScannerException(e.toScannerFailure(), e)
            }
        } catch (e: BarcodeScannerException) {
            throw e
        } catch (e: Exception) {
            throw BarcodeScannerException(BarcodeScannerFailure.SCAN_FAILED, e)
        }
    }

    private suspend fun ensureScannerModuleAvailable() {
        val playServicesStatus = GoogleApiAvailability.getInstance()
            .isGooglePlayServicesAvailable(context)
        if (playServicesStatus != ConnectionResult.SUCCESS) {
            throw BarcodeScannerException(
                BarcodeScannerFailure.GOOGLE_PLAY_SERVICES_UNAVAILABLE
            )
        }

        val availability = moduleInstallClient.areModulesAvailable(scanner).await()
        if (availability.areModulesAvailable()) return

        withTimeout(MODULE_INSTALL_TIMEOUT_MS) {
            installScannerModule()
        }
    }

    private suspend fun installScannerModule() {
        val completion = CompletableDeferred<Unit>()
        lateinit var listener: InstallStatusListener
        listener = InstallStatusListener { update ->
            when (update.installState) {
                STATE_COMPLETED -> completion.complete(Unit)
                STATE_CANCELED, STATE_FAILED -> completion.completeExceptionally(
                    BarcodeScannerException(BarcodeScannerFailure.MODULE_UNAVAILABLE)
                )
            }
        }
        val request = ModuleInstallRequest.newBuilder()
            .addApi(scanner)
            .setListener(listener)
            .build()

        try {
            val response = moduleInstallClient.installModules(request).await()
            if (response.areModulesAlreadyInstalled()) return
            completion.await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: BarcodeScannerException) {
            throw e
        } catch (e: Exception) {
            throw BarcodeScannerException(BarcodeScannerFailure.MODULE_UNAVAILABLE, e)
        } finally {
            moduleInstallClient.unregisterListener(listener)
        }
    }

    private fun ApiException.toScannerFailure(): BarcodeScannerFailure = when (statusCode) {
        CommonStatusCodes.API_NOT_CONNECTED,
        ConnectionResult.SERVICE_DISABLED,
        ConnectionResult.SERVICE_VERSION_UPDATE_REQUIRED -> {
            BarcodeScannerFailure.GOOGLE_PLAY_SERVICES_UNAVAILABLE
        }
        ModuleInstallStatusCodes.UNKNOWN_MODULE,
        ModuleInstallStatusCodes.NOT_ALLOWED_MODULE,
        ModuleInstallStatusCodes.MODULE_NOT_FOUND,
        ModuleInstallStatusCodes.INSUFFICIENT_STORAGE,
        ModuleInstallStatusCodes.METERED_NETWORK_NOT_ALLOWED -> {
            BarcodeScannerFailure.MODULE_UNAVAILABLE
        }
        else -> BarcodeScannerFailure.SCAN_FAILED
    }

    private companion object {
        const val MODULE_INSTALL_TIMEOUT_MS = 60_000L
    }
}
