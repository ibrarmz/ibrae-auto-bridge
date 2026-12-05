package dev.caraalink.aa

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import dev.caraalink.settings.AppSettings
import java.util.concurrent.atomic.AtomicInteger

/**
 * IBRAE Link (2026-12-05): feeds the phone's GPS speed into [ParkedDetector] during an Android Auto session.
 * Only runs when the user turned on "Quitar la pausa de seguridad al estar detenido" and granted precise
 * location. Positions are never stored, logged or sent anywhere: only "parked / moving" reaches Android Auto,
 * which is on this same phone.
 */
class ParkedSensor(private val context: Context, private val log: (String) -> Unit) {
    private val detector = ParkedDetector()
    private val status = AtomicInteger(NOTHING)
    private var manager: LocationManager? = null

    private val listener = LocationListener { location: Location ->
        val speed = if (location.hasSpeed()) location.speed else null
        synchronized(this) { update(detector.onFix(System.currentTimeMillis(), speed)) }
    }

    /** Starts GPS updates if allowed; returns false (and does nothing) otherwise. Call on any thread. */
    fun start(): Boolean {
        if (!enabled(context)) return false
        val lm = context.getSystemService(LocationManager::class.java) ?: return false
        if (!lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) { log("parked detection: GPS is off"); return false }
        return try {
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1_000L, 0f, listener, Looper.getMainLooper())
            manager = lm
            log("parked detection: on")
            true
        } catch (e: SecurityException) {
            log("parked detection: location refused ($e)")
            false
        }
    }

    fun stop() {
        manager?.removeUpdates(listener)
        manager = null
    }

    /** Polled by the session loop: the driving status to send now, or null when it hasn't changed. */
    fun pendingStatus(sent: Int?): Int? {
        synchronized(this) { update(detector.onTick(System.currentTimeMillis())) }
        val now = status.get().takeIf { it != NOTHING }
        return if (now != null && now != sent) now else null
    }

    /** Callers hold this object's lock (the detector is used from the GPS thread and the session thread). */
    private fun update(changed: Boolean) {
        if (!changed) return
        status.set(ParkedDetector.statusFor(detector.state) ?: NOTHING)
        log("parked detection: ${detector.state}")
    }

    companion object {
        private const val NOTHING = -1

        fun hasPreciseLocation(context: Context): Boolean =
            context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

        fun enabled(context: Context): Boolean = AppSettings.parkedUnlock(context) && hasPreciseLocation(context)
    }
}
