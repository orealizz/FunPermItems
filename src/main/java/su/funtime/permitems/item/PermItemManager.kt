package su.funtime.permitems.item

import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.java.JavaPlugin
import su.funtime.library.scheduler.AsyncScheduler
import su.funtime.library.scheduler.ScheduleManager
import su.funtime.permitems.api.FunPermItemsAPI
import su.funtime.permitems.configuration.PluginConfiguration
import su.funtime.permitems.item.permission.*
import su.funtime.permitems.storage.PermItemStorage
import java.time.Instant
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.logging.Level

class PermItemManager(val plugin: JavaPlugin, initial: PluginConfiguration, val permissions: PermissionManager) :
    FunPermItemsAPI, AutoCloseable {
    var config = initial
        private set
    private val refunds = mutableMapOf<UUID, MutableList<ItemStack>>()
    private val worker = AsyncScheduler(2, 512)
    private val log = plugin.logger
    private val mainScheduler = plugin.server.scheduler
    val scheduler = ScheduleManager(plugin, worker)
    private val database = scheduler.supplyAsync { initial.connect() }
    private val operations = OperationQueue<UUID>()
    private val running = mutableSetOf<CompletableFuture<*>>()
    @Volatile private var closed = false

    init {
        database.whenComplete { _, error ->
            if (error != null) log.log(Level.SEVERE, "Ошибка подключения к хранилищу", error)
        }
    }

    fun now() = Instant.now().epochSecond

    override fun active(uuid: UUID): CompletableFuture<Map<String, PermissionGrant>> =
        database.thenApplyAsync({ it.load(uuid, now()).toMap() }, worker::execute)

    fun <T> submit(uuid: UUID, failure: () -> Unit, work: (PermItemStorage) -> T, before: () -> Boolean = { true }, done: (T) -> Unit): Boolean {
        check(Bukkit.isPrimaryThread())
        if (closed) return false
        return operations.submit(uuid, failure) launch@ { finish ->
            if (!before()) {
                finish()
                return@launch
            }
            val future = database.thenApplyAsync(work, worker::execute)
            running.add(future)
            future.whenComplete { result, error ->
                if (error != null) log.log(Level.SEVERE, "Ошибка операции для $uuid", error)
                if (!closed) mainScheduler.runTask(plugin, Runnable {
                    if (closed) return@Runnable
                    running.remove(future)
                    try {
                        if (error == null) done(result) else failure()
                    } finally { finish() }
                })
            }
        }
    }

    fun reload(callback: (Boolean) -> Unit) {
        val folder = plugin.dataFolder
        scheduler.supplyAsync { PluginConfiguration(folder) }.whenComplete { updated, failure ->
            if (failure != null) log.log(Level.SEVERE, "Ошибка конфигурации", failure)
            if (!closed) scheduler.sync {
                if (failure == null) config = updated
                callback(failure == null)
            }
        }
    }

    fun refund(uuid: UUID, item: ItemStack) {
        refunds.getOrPut(uuid) { mutableListOf() }.add(item)
    }

    fun returnItems(player: Player) {
        refunds.remove(player.uniqueId)?.forEach { give(player, it) }
    }

    fun give(player: Player, stack: ItemStack) {
        player.inventory.addItem(stack).values.forEach { player.world.dropItem(player.location, it) }
    }

    override fun close() {
        closed = true
        operations.close()
        val pending = running.map { it.handle { _, _ -> null } }.toTypedArray()
        CompletableFuture.allOf(*pending).thenCompose {
            database.thenAcceptAsync({ it.close() }, worker::execute)
        }.whenComplete { _, error ->
            if (error != null) log.log(Level.SEVERE, "Ошибка закрытия хранилища", error)
            worker.close()
        }
    }
}
