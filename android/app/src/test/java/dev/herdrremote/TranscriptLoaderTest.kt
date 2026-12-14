package dev.herdrremote

import dev.herdrremote.net.TranscriptItem
import dev.herdrremote.net.TranscriptPage
import dev.herdrremote.ui.TranscriptLoader
import dev.herdrremote.ui.reloadWait
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TranscriptLoaderTest {
    private fun page(vararg t: String) =
        TranscriptPage("claude", items = t.map { TranscriptItem("assistant", "text", it, 1) })

    @Test
    fun waitSchedule() {
        // While the agent works: each second.
        assertEquals(listOf(1_000L, 1_000L, 1_000L), (1..3).map { reloadWait(true, it) })
        // After work ends: reloads at 1 s, 3 s, 8 s and 18 s, then each 30 s.
        assertEquals(
            listOf(1_000L, 2_000L, 5_000L, 10_000L, 30_000L, 30_000L),
            (1..6).map { reloadWait(false, it) },
        )
    }

    @Test
    fun aLateOlderPageNeverReplacesANewerOne() = runTest {
        val gate = CompletableDeferred<Unit>()
        var calls = 0
        val loader = TranscriptLoader {
            // The first request reads the file before the last record; its reply comes back last.
            if (++calls == 1) {
                gate.await()
                page("a", "b")
            } else page("a", "b", "c")
        }
        launch { loader.refresh() }
        launch { loader.refresh() }
        runCurrent()
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(page("a", "b", "c").items, loader.state.value.items)
    }
}
