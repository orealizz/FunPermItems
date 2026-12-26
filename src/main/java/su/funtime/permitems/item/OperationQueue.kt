package su.funtime.permitems.item

internal class OperationQueue<K>(private val perKey: Int = 16, private val capacity: Int = 512) : AutoCloseable {
    private class Operation(val start: (() -> Unit) -> Unit, val cancel: () -> Unit)
    private val queues = mutableMapOf<K, ArrayDeque<Operation>>()
    private var size = 0
    private var closed = false

    init { require(perKey > 0 && capacity > 0) }

    fun submit(key: K, cancel: () -> Unit, start: (() -> Unit) -> Unit): Boolean {
        if (closed || size >= capacity || (queues[key]?.size ?: 0) >= perKey) return false
        val queue = queues.getOrPut(key) { ArrayDeque() }
        val operation = Operation(start, cancel)
        queue.addLast(operation)
        size++
        if (queue.size == 1) launch(key, operation)
        return true
    }

    private fun launch(key: K, operation: Operation) {
        var finished = false
        val finish = {
            if (!finished) {
                finished = true
                if (!closed) {
                    val queue = queues.getValue(key)
                    check(queue.removeFirst() === operation)
                    size--
                    if (queue.isEmpty()) queues.remove(key) else launch(key, queue.first())
                }
            }
        }
        try {
            operation.start(finish)
        } catch (error: Exception) {
            try { operation.cancel() } finally { finish() }
            throw error
        }
    }

    override fun close() {
        closed = true
        val pending = queues.values.flatMap { it.drop(1) }
        queues.clear()
        size = 0
        pending.forEach { it.cancel() }
    }
}
