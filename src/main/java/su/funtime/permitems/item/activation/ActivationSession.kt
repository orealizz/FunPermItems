package su.funtime.permitems.item.activation

import org.bukkit.inventory.ItemStack
import su.funtime.permitems.item.PermItem

data class ActivationSession(val item: PermItem, val slot: Int, val original: ItemStack, val previousExpiry: Long)
