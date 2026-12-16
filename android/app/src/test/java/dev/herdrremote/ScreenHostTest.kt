package dev.herdrremote

import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composition
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.ReusableComposeNode
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import dev.herdrremote.ui.ScreenHost
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** A screen change from one agent to another must not reuse the old screen's nodes. */
class ScreenHostTest {
    private class Node

    private class NodeApplier : AbstractApplier<Node>(Node()) {
        override fun insertTopDown(index: Int, instance: Node) {}

        override fun insertBottomUp(index: Int, instance: Node) {}

        override fun remove(index: Int, count: Int) {}

        override fun move(from: Int, to: Int, count: Int) {}

        override fun onClear() {}
    }

    private var created = 0

    /** A reusable node, as a LayoutNode is. */
    @Composable
    private fun Leaf() =
        ReusableComposeNode<Node, NodeApplier>(factory = { Node().also { created++ } }, update = {})

    /** The nodes made for the screens "agent:a", then "agent:b" in the same place. */
    private fun nodesMade(host: @Composable (SaveableStateHolder, String) -> Unit): Int {
        created = 0
        var key by mutableStateOf("agent:a")
        runTest {
            val clock = BroadcastFrameClock()
            val recomposer = Recomposer(coroutineContext + clock)
            val job = launch(clock) { recomposer.runRecomposeAndApplyChanges() }
            val composition = Composition(NodeApplier(), recomposer)
            composition.setContent { host(rememberSaveableStateHolder(), key) }
            key = "agent:b"
            Snapshot.sendApplyNotifications()
            advanceUntilIdle()
            clock.sendFrame(0L)
            advanceUntilIdle()
            composition.dispose()
            recomposer.cancel()
            job.cancel()
        }
        return created
    }

    @Test
    fun aNewScreenGetsNewNodes() {
        // The cause: the plain provider reuses the first screen's node for the second.
        assertEquals(1, nodesMade { holder, key -> holder.SaveableStateProvider(key) { Leaf() } })
        // ScreenHost makes the second screen's node new.
        assertEquals(2, nodesMade { holder, key -> ScreenHost(holder, key) { Leaf() } })
    }
}
