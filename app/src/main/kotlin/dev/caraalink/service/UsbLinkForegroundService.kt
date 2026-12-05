package dev.caraalink.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import dev.caraalink.link.CarSession
import android.hardware.usb.UsbAccessory
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import dev.caraalink.MainActivity
import dev.caraalink.connection.ConnectionPhase
import dev.caraalink.connection.ConnectionSnapshot
import dev.caraalink.connection.ConnectionStateHolder
import dev.caraalink.R
import dev.caraalink.settings.AppSettings
import dev.caraalink.connection.CarLink
import dev.caraalink.diagnostics.DiagnosticLogger

/**
 * Owns the QDLink cable session while the app is backgrounded: holds a partial wake lock so the CPU
 * doesn't doze mid-read (the screen may go off), creates and tears down [CarSession], and retries
 * after transport I/O failures while the cable is still plugged in.
 *
 * IBRAE Auto Bridge (2026-12): QDLink over cable only. The Wi-Fi Direct link, the USB sniffer/ADB
 * probe diagnostics and the support page were removed.
 */
class UsbLinkForegroundService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var wakeLock: PowerManager.WakeLock? = null
    private var session: CarSession? = null
    private var pendingAccessory: UsbAccessory? = null
    private var detachStopRunnable: Runnable? = null
    // The transport can die with "read failed: EIO" while the accessory is still attached.
    // Reusing the already-granted [pendingAccessory] retries without re-triggering Android's
    // accessory chooser; a real unplug is handled by [detachReceiver].
    private var transportReconnectAttempts = 0
    private var transportReconnectRunnable: Runnable? = null
    private var noVideoRunnable: Runnable? = null
    private var stopping = false

    private val phoneLog by lazy { DiagnosticLogger(this, "phone") }

    private val stateListener: (ConnectionSnapshot) -> Unit = {
        updateNotification(it)
        if (it.phase == ConnectionPhase.STREAMING) {
            handler.post { transportReconnectAttempts = 0; cancelNoVideoCheck() }
            AppSettings.setCarConnectedOnce(this)
        }
    }

    // Stop 30 s after an unplug unless the cable comes back: no lingering service or notification.
    private val detachReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            Log.i(TAG, "USB_ACCESSORY_DETACHED -- stopping in 30s unless reattached")
            detachStopRunnable?.let { handler.removeCallbacks(it) }
            val runnable = Runnable {
                Log.i(TAG, "detachStopRunnable: still unplugged after 30s, stopping")
                stopping = true
                stopSelfCleanly()
            }
            detachStopRunnable = runnable
            handler.postDelayed(runnable, 30_000L)
        }
    }

    // Testers report car blackouts on screen lock; this puts the lock next to them in the log.
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) =
            phoneLog.log(intent.action.orEmpty().substringAfterLast('.'))
    }

    /**
     * IBRAE Link (2026-12-05): with the default audio route the phone plays
     * Android Auto's sound over its own Bluetooth to the car, so whether that link is
     * up decides if there is sound. A drive on 2026-12-05 had no sound on the first
     * plug-in and the log could not say why; this records the phone's outputs (the
     * first callback lists the current ones) and where media plays, locally only.
     */
    private val audioDeviceLog = object : android.media.AudioDeviceCallback() {
        override fun onAudioDevicesAdded(added: Array<out android.media.AudioDeviceInfo>) = logOutputs("added", added)
        override fun onAudioDevicesRemoved(removed: Array<out android.media.AudioDeviceInfo>) = logOutputs("removed", removed)
    }

    private fun logOutputs(what: String, devices: Array<out android.media.AudioDeviceInfo>) {
        val outputs = devices.filter { it.isSink }
        if (outputs.isEmpty()) return
        phoneLog.log("audio outputs $what: " + outputs.joinToString { "${outputTypeName(it.type)} '${it.productName}'" })
        val am = getSystemService(android.media.AudioManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val media = android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).build()
            val route = runCatching { am.getAudioDevicesForAttributes(media) }.getOrDefault(emptyList())
            phoneLog.log("media plays on: " + route.joinToString { "${outputTypeName(it.type)} '${it.productName}'" }.ifEmpty { "nothing" })
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        getSystemService(android.media.AudioManager::class.java)?.registerAudioDeviceCallback(audioDeviceLog, handler)
        registerReceiver(screenReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF).apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        })
        ConnectionStateHolder.addListener(stateListener)
        val filter = IntentFilter(UsbManager.ACTION_USB_ACCESSORY_DETACHED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(detachReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(detachReceiver, filter)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.i(TAG, "onStartCommand: action=${intent?.action}")
        when (intent?.action) {
            ACTION_START_SESSION -> handleStart(intent)
            ACTION_STOP -> {
                Log.i(TAG, "onStartCommand: ACTION_STOP")
                stopping = true
                stopSelfCleanly()
            }
        }
        return START_NOT_STICKY
    }

    private fun handleStart(intent: Intent) {
        @Suppress("DEPRECATION")
        val accessory = intent.getParcelableExtra<UsbAccessory>(UsbManager.EXTRA_ACCESSORY)
        if (accessory == null) {
            Log.w(TAG, "handleStart: ${intent.action} with no EXTRA_ACCESSORY")
            return
        }
        Log.i(TAG, "handleStart: ${intent.action} with accessory=${accessory.manufacturer}/${accessory.model}")
        pendingAccessory = accessory
        detachStopRunnable?.let { handler.removeCallbacks(it) }
        detachStopRunnable = null
        // A fresh connect request (accessory attach), not an internal retry: reset the backoff.
        transportReconnectRunnable?.let { handler.removeCallbacks(it) }
        transportReconnectRunnable = null
        transportReconnectAttempts = 0
        stopping = false
        // Starting a connectedDevice-typed foreground service throws SecurityException once the
        // accessory's permission grant has lapsed (e.g. unplugged in between). Don't crash on it.
        val started = try {
            startForegroundWithMic()
            true
        } catch (e: SecurityException) {
            Log.w(TAG, "startForeground(connectedDevice) refused -- accessory permission likely lapsed", e)
            ConnectionStateHolder.update { it.copy(phase = ConnectionPhase.ERROR, lastError = "No USB accessory permission") }
            stopSelf()
            false
        }
        if (started) {
            acquireWakeLock()
            beginSession(accessory)
            scheduleNoVideoCheck()
        }
    }

    /**
     * IBRAE Link (2026-12-05): on the first plug-in of a drive the Emgrand's
     * head unit answered CAR_INFO and VIDEO_ARGS but never sent VIDEO_CTRL
     * PlayStatus=1 (3 of 3 drives in the 2026-12-05 logs). Each time, tapping Stop
     * (which releases the accessory) made the car attach again within 5-7 s
     * without touching the cable, and that attach got VIDEO_CTRL ~50 ms after
     * VIDEO_ARGS. Re-opening the old accessory instead does not work: in the first
     * drive every retry got "openAccessory() returned null" until a physical
     * replug. So do what Stop does, once, and let the new attach start the session.
     */
    private fun scheduleNoVideoCheck() {
        cancelNoVideoCheck()
        getSystemService(NotificationManager::class.java).cancel(REPLUG_NOTIFICATION_ID)
        val runnable = Runnable {
            noVideoRunnable = null
            val now = System.currentTimeMillis()
            if (stopping || session == null) return@Runnable
            if (!shouldReleaseForNoVideo(now, ConnectionStateHolder.snapshot.phase, lastNoVideoReleaseAt)) return@Runnable
            lastNoVideoReleaseAt = now
            phoneLog.log("the car didn't start video ${NO_VIDEO_MS / 1000}s after plug-in; releasing USB so it reconnects (same as Stop)")
            showReplugAlert()
            stopping = true
            stopSelfCleanly()
        }
        noVideoRunnable = runnable
        handler.postDelayed(runnable, NO_VIDEO_MS)
    }

    private fun cancelNoVideoCheck() {
        noVideoRunnable?.let { handler.removeCallbacks(it) }
        noVideoRunnable = null
    }

    private fun beginSession(accessory: UsbAccessory) {
        ConnectionStateHolder.update { it.copy(link = CarLink.CABLE) }
        Log.i(TAG, "beginSession: ${accessory.manufacturer}/${accessory.model}")
        session?.stop()
        lateinit var s: CarSession
        s = CarSession(this, accessory) { reason ->
            handler.post {
                Log.i(TAG, "session ended: $reason")
                // A replaced session's end must not stop the service under the new one.
                if (session !== s) return@post
                session = null
                if (!stopping && isTransportIoFailure(reason) && pendingAccessory != null) {
                    scheduleTransportReconnect()
                } else {
                    stopSelfCleanly()
                }
            }
        }
        session = s
        if (!s.start()) {
            ConnectionStateHolder.update { it.copy(phase = ConnectionPhase.ERROR, lastError = "openAccessory() returned null") }
            session = null
            if (!CarSession.isSupportedAccessory(accessory.manufacturer)) {
                stopSelfCleanly()
                return
            }
            // openAccessory() can fail for a beat right after a physical reconnect; retry instead of giving up.
            if (!stopping && pendingAccessory != null) {
                scheduleTransportReconnect()
            } else {
                stopSelfCleanly()
            }
        }
    }

    override fun onDestroy() {
        cancelNoVideoCheck()
        runCatching { getSystemService(android.media.AudioManager::class.java)?.unregisterAudioDeviceCallback(audioDeviceLog) }
        session?.stop()
        session = null
        ConnectionStateHolder.removeListener(stateListener)
        detachStopRunnable?.let { handler.removeCallbacks(it) }
        detachStopRunnable = null
        runCatching { unregisterReceiver(detachReceiver) }
        runCatching { unregisterReceiver(screenReceiver) }
        releaseWakeLock()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // An ERROR left by the last service instance isn't news. Treating it as new stopped a replugged cable's session.
    private var lastPhase: ConnectionPhase? = ConnectionStateHolder.snapshot.phase

    private fun maybeStopOnError(snapshot: ConnectionSnapshot) {
        val previous = lastPhase
        lastPhase = snapshot.phase
        if (!shouldStopOnError(previous, snapshot)) return
        // A cable session's end callback reopens or stops; stopping here left its reopen running unprotected.
        if (session != null) return
        stopSelfCleanly()
    }

    /**
     * Android 14 refuses a microphone- or location-typed start from the background (transport reconnects run
     * there), so try the richest set of types first and fall back rather than failing the session.
     * IBRAE Link (2026-12-05): the location type is added only when parked detection is on (ParkedSensor),
     * so GPS keeps working with the phone locked.
     */
    private fun startForegroundWithMic() {
        val notification = buildNotification(ConnectionStateHolder.snapshot)
        val micGranted = checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val wantsLocation = dev.caraalink.aa.ParkedSensor.enabled(this)
        val base = ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
        // The microphone type only exists from Android 11; on 10 it's an undeclared type and throws.
        val mic = if (micGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0
        val location = if (wantsLocation) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0
        for (types in listOf(base or mic or location, base or mic, base or location).distinct().filter { it != base }) {
            try {
                startForeground(NOTIFICATION_ID, notification, types)
                val hasMic = mic != 0 && (types and mic) != 0
                val hasLocation = location != 0 && (types and location) != 0
                phoneLog.log("service started with" + (if (hasMic) " microphone" else "") + (if (hasLocation) " location" else ""))
                return
            } catch (e: SecurityException) {
                Log.w(TAG, "startForeground with types=$types refused -- trying fewer", e)
            }
        }
        phoneLog.log("service started without microphone (permission=$micGranted)")
        startForeground(NOTIFICATION_ID, notification, base)
    }

    /** Transport-level read/write failure, as opposed to a clean close or a real unplug. */
    private fun isTransportIoFailure(reason: String): Boolean =
        reason.contains("read failed", ignoreCase = true) || reason.contains("write failed", ignoreCase = true) ||
            reason.startsWith("watchdog")

    /** QDLink keeps trying while plugged in; an unplug still stops the service through [detachReceiver]. */
    private fun scheduleTransportReconnect() {
        val accessory = pendingAccessory ?: return
        transportReconnectAttempts++
        val delayMs = reconnectDelayMs(transportReconnectAttempts)
        Log.i(TAG, "scheduleTransportReconnect: attempt $transportReconnectAttempts in ${delayMs}ms")
        val runnable = Runnable {
            transportReconnectRunnable = null
            if (!stopping) beginSession(accessory)
        }
        transportReconnectRunnable = runnable
        handler.postDelayed(runnable, delayMs)
    }

    private var cleaningUp = false

    private fun stopSelfCleanly() {
        // A session stopped in here reports ERROR, which reaches maybeStopOnError and calls back in.
        if (cleaningUp) return
        cleaningUp = true
        try {
            cleanUp()
        } finally {
            cleaningUp = false
        }
    }

    private fun cleanUp() {
        cancelNoVideoCheck()
        transportReconnectRunnable?.let { handler.removeCallbacks(it) }
        transportReconnectRunnable = null
        session?.stop()
        session = null
        dev.caraalink.aa.AaSessionProbe.active?.stop()
        ConnectionStateHolder.update { it.copy(link = CarLink.NONE) }
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ibrae:usb-link").apply {
            setReferenceCounted(false)
            acquire(/* no timeout — released explicitly on stop/destroy */)
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(CHANNEL_ID, getString(R.string.fgs_channel), NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        // IBRAE Link (2026-12-05): audible, because the driver is looking at the car screen, not the phone.
        val alerts = NotificationChannel(ALERT_CHANNEL_ID, getString(R.string.alert_channel), NotificationManager.IMPORTANCE_HIGH)
        getSystemService(NotificationManager::class.java).createNotificationChannel(alerts)
    }

    /**
     * IBRAE Link (2026-12-05): in the 2026-12-05 drives a car that never started video (phone plugged in before the
     * car was on) only came back after a physical replug, so say exactly that instead of failing silently.
     */
    private fun showReplugAlert() {
        val openAppIntent = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_bridge)
            .setContentTitle(getString(R.string.replug_title))
            .setContentText(getString(R.string.replug_text))
            .setStyle(NotificationCompat.BigTextStyle().bigText(getString(R.string.replug_text)))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setTimeoutAfter(REPLUG_ALERT_TIMEOUT_MS)
            .setContentIntent(openAppIntent)
            .build()
        runCatching { getSystemService(NotificationManager::class.java).notify(REPLUG_NOTIFICATION_ID, notification) }
    }

    private fun updateNotification(snapshot: ConnectionSnapshot) {
        maybeStopOnError(snapshot)
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(snapshot))
    }

    private fun buildNotification(snapshot: ConnectionSnapshot): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this, 0,
            Intent(this, UsbLinkForegroundService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        // Drivers see this on every drive, so plain words; the raw error stays in the logs.
        val statusText = when (snapshot.phase) {
            ConnectionPhase.STREAMING -> getString(R.string.fgs_connected)
            ConnectionPhase.ERROR -> getString(R.string.fgs_problem)
            else -> getString(R.string.fgs_connecting)
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_bridge)
            .setContentTitle(getString(R.string.app_name))
            .setSubText(getString(R.string.made_by))
            .setContentText(statusText)
            .setOngoing(true)
            .setContentIntent(openAppIntent)
            .addAction(0, getString(R.string.fgs_stop), stopIntent)
            .build()
    }

    companion object {
        private const val TAG = "UsbLinkForegroundService"
        private const val CHANNEL_ID = "usb_link"
        private const val NOTIFICATION_ID = 1
        private const val ALERT_CHANNEL_ID = "car_alerts"
        private const val REPLUG_NOTIFICATION_ID = 2
        private const val REPLUG_ALERT_TIMEOUT_MS = 10 * 60_000L
        /** QDLink ignores a cable session within 6 s of the last one (from QDLink's code). */
        private val QD_RECONNECT_DELAYS_MS = longArrayOf(6_000, 6_000, 10_000, 30_000, 60_000)

        const val ACTION_STOP = "dev.caraalink.service.action.STOP"
        const val ACTION_START_SESSION = "dev.caraalink.service.action.START_SESSION"

        internal fun outputTypeName(type: Int): String = when (type) {
            android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth A2DP"
            android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth call"
            android.media.AudioDeviceInfo.TYPE_BLE_HEADSET, android.media.AudioDeviceInfo.TYPE_BLE_SPEAKER -> "Bluetooth LE"
            android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "phone speaker"
            android.media.AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "earpiece"
            android.media.AudioDeviceInfo.TYPE_USB_ACCESSORY -> "USB accessory"
            android.media.AudioDeviceInfo.TYPE_USB_DEVICE, android.media.AudioDeviceInfo.TYPE_USB_HEADSET -> "USB audio"
            android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES, android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET -> "wired"
            else -> "type $type"
        }

        /**
         * How long after a fresh plug-in the car gets to start video before the USB is released once.
         * IBRAE Link (2026-12-05), Emgrand logs: a manual Stop ~21 s after plug-in (14:12:46, 14:40:40) made the car
         * re-attach in 5-7 s with VIDEO_CTRL; a release at 8 s (17:17:28, 2 s after the car's BT_ADDR) got no
         * re-attach at all. The car sends BT_ADDR 6-9 s after plug-in, so wait well past it.
         */
        internal const val NO_VIDEO_MS = 20_000L
        /** Release at most once in this window, so a car that never starts video can't cause a loop. */
        internal const val NO_VIDEO_RELEASE_GAP_MS = 120_000L
        @Volatile private var lastNoVideoReleaseAt = 0L

        internal fun shouldReleaseForNoVideo(now: Long, phase: ConnectionPhase, lastReleaseAt: Long): Boolean =
            phase == ConnectionPhase.ATTACHED && now - lastReleaseAt >= NO_VIDEO_RELEASE_GAP_MS

        /** A session that just failed stops the service; a leftover ERROR seen by a later update must not. */
        internal fun shouldStopOnError(previous: ConnectionPhase?, snapshot: ConnectionSnapshot): Boolean =
            snapshot.phase == ConnectionPhase.ERROR && previous != ConnectionPhase.ERROR

        /** Delay before reconnect attempt [attempt] (1-based); the last step repeats. */
        internal fun reconnectDelayMs(attempt: Int): Long =
            QD_RECONNECT_DELAYS_MS[attempt.coerceIn(1, QD_RECONNECT_DELAYS_MS.size) - 1]
    }
}
