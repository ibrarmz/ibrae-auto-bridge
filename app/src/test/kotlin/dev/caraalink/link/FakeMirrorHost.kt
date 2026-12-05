package dev.caraalink.link

/** Records every [MirrorHost] callback a transport fires, for assertions. */
class FakeMirrorHost(private val startVideoResult: Boolean = true) : MirrorHost {
    val capturedConfigs = mutableListOf<CaptureConfig>()
    val touches = mutableListOf<Triple<Int, Int, Int>>()
    val opened = mutableListOf<MirrorStream>()
    var startVideoCalls = 0

    override fun onCaptureConfig(config: CaptureConfig) {
        capturedConfigs.add(config)
    }

    override fun onStartVideo(): Boolean {
        startVideoCalls++
        return startVideoResult
    }

    override fun onTouch(action: Int, x: Int, y: Int) {
        touches.add(Triple(action, x, y))
    }

    override fun onDataStreamOpen(stream: MirrorStream) {
        opened.add(stream)
    }
}
