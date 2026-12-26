package su.funtime.permitems.item.activation

import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import su.funtime.permitems.hook.AntiRelogHook
import su.funtime.permitems.item.*
import su.funtime.permitems.item.menu.ConfirmMenu
import su.funtime.permitems.item.permission.PermissionGrant
import su.funtime.permitems.item.activation.ActivationResult.*

class ActivationManager(private val manager: PermItemManager, private val combat: AntiRelogHook) {
    private val config get() = manager.config

    private fun send(player: Player, result: ActivationResult) {
        if (player.isOnline) player.sendMessage(config.messages.text(result.message))
    }

    fun use(player: Player, item: PermItem, stack: ItemStack) {
        if (combat.blocked(player)) return send(player, PVP)
        val slot = player.inventory.heldItemSlot
        val copy = stack.clone()
        val viewType = player.openInventory.type
        val skip = player.isSneaking
        val uuid = player.uniqueId
        val submitted = manager.submit(uuid, { send(player, FAILED) }, { db ->
            db.load(uuid, manager.now())[item.id]?.expires ?: 0L
        }) { expiry ->
            val session = ActivationSession(item, slot, copy, expiry)
            if (!valid(player, session) || player.openInventory.type != viewType) return@submit
            val preview = item.create() ?: return@submit send(player, CHANGED)
            if (skip) activate(player, session)
            else ConfirmMenu(manager.plugin, config.menu, preview, (expiry - manager.now()).coerceAtLeast(0)) {
                if (it === player) manager.scheduler.later(1L) { activate(player, session) }
            }.open(player)
        }
        if (!submitted) send(player, BUSY)
    }

    private fun valid(player: Player, session: ActivationSession): Boolean {
        if (!player.isOnline || player.isDead) return false
        if (combat.blocked(player)) {
            send(player, PVP)
            return false
        }
        if (player.inventory.heldItemSlot != session.slot || player.inventory.itemInMainHand != session.original ||
            config.registry.items[session.item.id] != session.item) {
            send(player, CHANGED)
            return false
        }
        return true
    }

    private fun activate(player: Player, session: ActivationSession) {
        if (!valid(player, session)) return
        val uuid = player.uniqueId
        val item = session.item
        val consumed = session.original.asOne()
        val label = consumed.effectiveName()
        var taken = false
        val refund = refund@ {
            if (!taken) return@refund
            taken = false
            val target = manager.plugin.server.getPlayer(uuid)
            if (target != null) {
                manager.give(target, consumed)
                send(target, FAILED)
            } else manager.refund(uuid, consumed)
        }
        val started = manager.submit(uuid, refund, { db ->
            val now = manager.now()
            val old = db.load(uuid, now)[item.id]
            if (old != null && old.expires != session.previousExpiry) false
            else {
                val grant = PermissionGrant(now + item.seconds, item.permissions)
                manager.permissions.change(db, uuid, item.id, old, grant)
                true
            }
        }, before = {
            if (!valid(player, session)) false
            else {
                player.inventory.setItemInMainHand(session.original.clone().subtract(1))
                taken = true
                true
            }
        }) { success ->
            if (!success) refund()
            else if (player.isOnline) player.sendMessage(config.messages.text(SUCCESS.message, label, remaining(item.seconds)))
        }
        if (!started) return send(player, BUSY)
    }
}
