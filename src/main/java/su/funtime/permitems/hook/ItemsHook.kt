package su.funtime.permitems.hook

import org.bukkit.inventory.ItemStack
import su.funtime.items.api.FunItemsAPI

object ItemsHook {
    fun create(key: String) = FunItemsAPI.getFTItem(key.removePrefix("funitems:"))
    fun id(stack: ItemStack?) = FunItemsAPI.getId(stack)?.removePrefix("funitems:")
}
