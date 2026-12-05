package dev.caraalink.aa

/**
 * IBRAE Auto Bridge (2026-12-05): pure decisions for [AaAudioPlayer], kept
 * free of Android types so they can be unit-tested.
 *
 * Evidence (real exported log, 2026-12-05, Galaxy S24+ to car over A2DP):
 * with the app playing AA media itself, logcat showed the track being
 * restored by AudioFlinger ("restoreTrack_l(...): dead IAudioTrack, PCM,
 * creating a new one") every 40-100 ms for minutes, plus "disabled due to
 * previous underrun, restarting". Each restore is an audible gap, and it
 * only stopped when a new track was built (next song). So: give the track
 * enough buffer to ride out jitter, and when it keeps underrunning, build a
 * fresh one instead of waiting for the next song.
 */
object AudioHealth {
    /** Track buffer target: enough for Bluetooth/TLS jitter without adding noticeable delay. */
    const val BUFFER_MS = 250

    /** Bytes written before play(), so playback starts with a cushion instead of an empty buffer. */
    const val PREROLL_MS = 100

    /** Underruns within [WINDOW_MS] that count as "stuck in a restore loop". */
    const val UNDERRUNS_TO_REBUILD = 5
    const val WINDOW_MS = 3_000L

    /** Never rebuild more often than this, so a genuinely starved stream can't rebuild in a loop either. */
    const val MIN_REBUILD_GAP_MS = 5_000L

    fun bytesFor(ms: Int, sampleRate: Int, channelCount: Int): Int =
        (sampleRate.toLong() * channelCount * 2 * ms / 1000).toInt()

    /** Track buffer size in bytes: the larger of the platform minimum (×2) and [BUFFER_MS]. */
    fun bufferBytes(minBuf: Int, sampleRate: Int, channelCount: Int): Int =
        maxOf(minBuf.coerceAtLeast(4096) * 2, bytesFor(BUFFER_MS, sampleRate, channelCount))

    /** Bytes to queue before play(): [PREROLL_MS], but never more than half the buffer (write() would block forever). */
    fun prerollBytes(bufferBytes: Int, sampleRate: Int, channelCount: Int): Int =
        minOf(bytesFor(PREROLL_MS, sampleRate, channelCount), bufferBytes / 2)
}

/** Counts underruns over a sliding window; [shouldRebuild] says when the track should be replaced. */
class UnderrunWatch {
    private var windowStart = -1L
    private var countAtWindowStart = 0
    private var lastRebuild = Long.MIN_VALUE / 2

    /** Start counting from [underruns] for a freshly built track. */
    fun reset(now: Long, underruns: Int) {
        windowStart = now
        countAtWindowStart = underruns
    }

    /** [underruns] is the track's running total (AudioTrack.getUnderrunCount()). */
    fun shouldRebuild(now: Long, underruns: Int): Boolean {
        if (windowStart < 0 || underruns < countAtWindowStart) {
            reset(now, underruns)
            return false
        }
        if (now - windowStart > AudioHealth.WINDOW_MS) {
            reset(now, underruns)
            return false
        }
        if (underruns - countAtWindowStart < AudioHealth.UNDERRUNS_TO_REBUILD) return false
        if (now - lastRebuild < AudioHealth.MIN_REBUILD_GAP_MS) return false
        lastRebuild = now
        return true
    }
}
