package dev.caraalink.diagnostics

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

class DiagnosticLoggerTest {

    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun `lines from concurrent writers all reach the exported file in per-writer order`() {
        val context = mock(Context::class.java)
        `when`(context.getExternalFilesDir(null)).thenReturn(tmp.root)
        DiagnosticLogger.clearAll(context)

        val writers = (0 until 4).map { t ->
            Thread { DiagnosticLogger(context, "t$t").let { log -> repeat(500) { log.log("line $it") } } }
        }
        writers.forEach { it.start() }
        writers.forEach { it.join() }

        val lines = DiagnosticLogger(context, "export").latestLogFile().readLines()
        for (t in 0 until 4) {
            val mine = lines.filter { "[t$t] " in it }.map { it.substringAfter("line ").toInt() }
            assertEquals((0 until 500).toList(), mine)
        }
    }

    @Test
    fun `pruning keeps only the newest log files and leaves other files alone`() {
        val dir = tmp.newFolder("logs")
        val names = (1..8).map { "caraalink-20261201-00000$it.log" }
        names.forEach { java.io.File(dir, it).writeText("x") }
        java.io.File(dir, "notes.txt").writeText("keep me")

        DiagnosticLogger.pruneOldLogs(dir, keep = 3)

        assertEquals(names.takeLast(3) + "notes.txt", dir.list()!!.sorted())
    }

    @Test
    fun `pruning with fewer files than the limit deletes nothing`() {
        val dir = tmp.newFolder("few")
        java.io.File(dir, "caraalink-20261201-000001.log").writeText("x")

        DiagnosticLogger.pruneOldLogs(dir, keep = 3)

        assertEquals(listOf("caraalink-20261201-000001.log"), dir.list()!!.toList())
    }
}
