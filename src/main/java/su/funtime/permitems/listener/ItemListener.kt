package su.funtime.permitems.listener

import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.inventory.EquipmentSlot
import su.funtime.permitems.hook.ItemsHook
import su.funtime.permitems.item.PermItemManager
import su.funtime.permitems.item.activation.ActivationManager

class ItemListener(private val manager: PermItemManager, private val activation: ActivationManager) : Listener {
    @EventHandler(priority = EventPriority.HIGH)
    fun interact(event: PlayerInteractEvent) {
        if (event.hand != EquipmentSlot.HAND || !event.action.isRightClick) return
        val stack = event.item ?: return
        val id = ItemsHook.id(stack) ?: return
        val item = manager.config.registry.byKey[id] ?: return
        event.isCancelled = true
        activation.use(event.player, item, stack)
    }

    @EventHandler
    fun join(event: PlayerJoinEvent) = manager.returnItems(event.player)
}
