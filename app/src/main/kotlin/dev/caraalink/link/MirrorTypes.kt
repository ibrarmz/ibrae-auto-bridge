package dev.caraalink.link

import java.nio.ByteBuffer
import java.nio.ByteOrder

// IBRAE Auto Bridge (2026-12): reduced from AA Bridge's MirrorChannels.kt to the types the
// QDLink transport uses. The CarbitLink mirror channels, PXC and their framing were removed.

/** What [CarSession] needs from a link to the car. */
interface CarTransport {
    fun stop(reason: String = "stopped")
}

/** The car's video request: its screen size, frame rate and bitrate. */
data class CaptureConfig(
    val width: Int,
    val height: Int,
    val wantFps: Int,
    val wantEncoder: Int,
    val bitRate: Int,
    val orientation: Int,
    val displayId: Int,
    val supportExtendProtocol: Int,
    /** Encoder sizes are rounded down to a multiple of this; QDLink only rounds to even. */
    val align: Int = 16,
) {
    val encodeWidth get() = width and (align - 1).inv()
    val encodeHeight get() = height and (align - 1).inv()
}

/** A stream video frames are written to; implemented by a fake in pure-JVM tests. */
interface MirrorStream {
    val localId: Int
    val closed: Boolean
    fun write(data: ByteArray)
    /** How long the oldest queued write has waited; 0 when nothing is queued. */
    fun backlogAgeMs(): Long
    fun clearBacklog()
}

/** A write waiting in a transport queue, stamped so [MirrorStream.backlogAgeMs] can tell how stale the link is. */
class Queued(val bytes: ByteArray, val video: Boolean = true) {
    private val at = System.nanoTime()
    fun ageMs() = (System.nanoTime() - at) / 1_000_000
}

/** Callbacks from the car transport into [CarSession]. */
interface MirrorHost {
    fun onCaptureConfig(config: CaptureConfig)
    fun onStartVideo(): Boolean
    fun onTouch(action: Int, x: Int, y: Int)
    fun onDataStreamOpen(stream: MirrorStream)
}

/** How [CarSession] hands encoded video to a [MirrorStream]: int32 LE length + Annex-B bytes per frame. */
object MirrorFrames {
    fun frame(data: ByteArray): ByteArray =
        ByteBuffer.allocate(4 + data.size).order(ByteOrder.LITTLE_ENDIAN).putInt(data.size).put(data).array()
}
