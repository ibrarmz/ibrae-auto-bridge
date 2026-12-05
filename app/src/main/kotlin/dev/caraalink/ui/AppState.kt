package dev.caraalink.ui

import dev.caraalink.connection.CarLink
import dev.caraalink.connection.ConnectionSnapshot
import dev.caraalink.connection.ConnectionPhase

// IBRAE Auto Bridge (2026-12): QDLink over cable only; the wireless states and auto-connect were removed.

enum class HomeState { READY, NEEDS_TAP, CONNECTED }

/** The server comes first: without it nothing works, car or not. */
fun homeState(serverRunning: Boolean, carConnected: Boolean): HomeState = when {
    !serverRunning -> HomeState.NEEDS_TAP
    carConnected -> HomeState.CONNECTED
    else -> HomeState.READY
}

/** A recreated activity gets its old plug-in event again; a running cable session must not restart for it. */
fun isRepeatedAttach(redelivered: Boolean, snapshot: ConnectionSnapshot): Boolean =
    redelivered && snapshot.link == CarLink.CABLE

fun ConnectionPhase.isCarConnected(): Boolean =
    this == ConnectionPhase.ATTACHED || this == ConnectionPhase.STREAMING || this == ConnectionPhase.RECONNECTING

data class SetupProgress(
    val permissionsGranted: Boolean,
    val devModeConfirmed: Boolean,
    val serverRunning: Boolean,
    val carConnectedOnce: Boolean,
)

/** First unfinished step, 1..4, or 5 when all are done. A running server proves developer mode is on. */
fun SetupProgress.currentStep(): Int = when {
    !permissionsGranted -> 1
    !(devModeConfirmed || serverRunning) -> 2
    !serverRunning -> 3
    !carConnectedOnce -> 4
    else -> 5
}
