package su.funtime.permitems.command

import net.kyori.adventure.text.Component
import org.bukkit.command.*
import org.bukkit.entity.Player
import su.funtime.permitems.item.PermItemManager
import su.funtime.permitems.item.remaining

class ModifiersCommand(private val manager: PermItemManager) : CommandExecutor {
    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        val messages = manager.config.messages
        if (sender !is Player) sender.sendMessage(messages.text("player-only"))
        else {
            val uuid = sender.uniqueId
            val error = { sender.sendMessage(messages.text("unavailable")) }
            if (!manager.submit(uuid, error, { it.load(uuid, manager.now()) }) { active ->
                if (!sender.isOnline) return@submit
                val now = manager.now()
                val entries = active.filterValues { it.expires > now }
                if (entries.isEmpty()) sender.sendMessage(messages.text("history.empty"))
                else {
                    sender.sendMessage(messages.text("history.header", player = sender.name))
                    for ((id, grant) in entries.toSortedMap()) {
                        val name = manager.config.registry.items[id]?.create()?.effectiveName() ?: Component.text(id)
                        sender.sendMessage(messages.text("history.format", name, remaining(grant.expires - now)))
                    }
                }
            }) sender.sendMessage(messages.text("busy"))
        }
        return true
    }
}
