package su.funtime.permitems

import su.funtime.permitems.item.OperationQueue
import kotlin.test.*

class OperationQueueTest {
    @Test fun serializesOnePlayerAndAllowsOthers() {
        val queue = OperationQueue<String>()
        val started = mutableListOf<Int>()
        val finish = mutableMapOf<Int, () -> Unit>()
        fun submit(player: String, id: Int) = queue.submit(player, { error("cancelled") }) { done ->
            started.add(id)
            finish[id] = done
        }
        assertTrue(submit("a", 1))
        assertTrue(submit("a", 2))
        assertTrue(submit("b", 3))
        assertEquals(listOf(1, 3), started)
        finish.getValue(1)()
        assertEquals(listOf(1, 3, 2), started)
        finish.getValue(1)()
        assertEquals(listOf(1, 3, 2), started)
        finish.getValue(2)()
        assertTrue(submit("a", 4))
        assertEquals(listOf(1, 3, 2, 4), started)
    }

    @Test fun boundsEachPlayerAndTotalWork() {
        val queue = OperationQueue<Int>(perKey = 16, capacity = 18)
        val finish = mutableListOf<() -> Unit>()
        repeat(16) { assertTrue(queue.submit(1, {}) { finish.add(it) }) }
        assertFalse(queue.submit(1, {}) { error("limit exceeded") })
        repeat(2) { assertTrue(queue.submit(2, {}) { finish.add(it) }) }
        assertFalse(queue.submit(3, {}) { error("limit exceeded") })
        finish.first()()
        assertTrue(queue.submit(3, {}) { finish.add(it) })
    }

    @Test fun releasesQueueAfterFailedStart() {
        val queue = OperationQueue<Int>()
        var cancelled = 0
        assertFailsWith<IllegalStateException> {
            queue.submit(1, { cancelled++ }) { error("failed to start") }
        }
        assertEquals(1, cancelled)
        var started = false
        assertTrue(queue.submit(1, {}) { started = true })
        assertTrue(started)
    }

    @Test fun shutdownCancelsOnlyWaitingOperations() {
        val queue = OperationQueue<Int>()
        val cancelled = mutableListOf<Int>()
        lateinit var finish: () -> Unit
        assertTrue(queue.submit(1, { cancelled.add(1) }) { finish = it })
        assertTrue(queue.submit(1, { cancelled.add(2) }) { error("must not start") })
        assertTrue(queue.submit(1, { cancelled.add(3) }) { error("must not start") })
        queue.close()
        assertEquals(listOf(2, 3), cancelled)
        finish()
        assertFalse(queue.submit(2, {}) { error("closed") })
        queue.close()
        assertEquals(listOf(2, 3), cancelled)
    }

    @Test fun reentrantSubmissionStaysBehindExistingWork() {
        val queue = OperationQueue<Int>()
        val started = mutableListOf<Int>()
        lateinit var first: () -> Unit
        lateinit var second: () -> Unit
        queue.submit(1, {}) { finish ->
            started.add(1)
            first = finish
        }
        queue.submit(1, {}) { finish ->
            started.add(2)
            second = finish
        }
        queue.submit(1, {}) { finish ->
            started.add(3)
            finish()
        }
        first()
        assertEquals(listOf(1, 2), started)
        second()
        assertEquals(listOf(1, 2, 3), started)
    }
}
