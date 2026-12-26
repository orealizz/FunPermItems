package su.funtime.permitems.item.menu

import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.Plugin
import su.funtime.agui.configuration.gui.GUIConfigFile
import su.funtime.agui.surface.SingleGUISurface
import su.funtime.permitems.item.remaining

class ConfirmMenu(
    plugin: Plugin,
    private val config: GUIConfigFile,
    private val preview: ItemStack,
    private val seconds: Long,
    private val confirm: (Player) -> Unit
) : SingleGUISurface(5, plugin) {
    private var accepted = false

    override fun onUpdateNodes() {
        fromConfig(config)
        val pattern = config.pattern
        val active = seconds > 0
        iconAt(pattern.pos('I')) { item(preview) }
        iconsAt(pattern.positions('Y')) {
            template(config, if (active) "overwrite" else "confirm", "time" to remaining(seconds))
            onClick {
                if (!accepted) {
                    accepted = true
                    val viewer = player
                    close()
                    confirm(viewer)
                }
            }
        }
        iconsAt(pattern.positions('N')) {
            template(config, if (active) "keep" else "cancel")
            onClick { close() }
        }
    }
}
