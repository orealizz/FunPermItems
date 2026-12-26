package su.funtime.permitems.command

import org.bukkit.command.*
import org.bukkit.entity.Player
import su.funtime.library.extension.sendFormatted
import su.funtime.permitems.item.PermItemManager
import su.funtime.permitems.item.remaining

class PluginCommand(private val manager: PermItemManager) : TabExecutor {
    private val subcommands = listOf("give", "list", "revoke", "reload")
    private val plugin get() = manager.plugin
    private val items get() = manager.config.registry.items

    private fun CommandSender.reply(line: String, success: Boolean = false, vararg values: Pair<String, Any>) {
        val prefix = if (success) "<#00FF00>[✔]" else "<#FF0000>[✘]"
        sendFormatted("$prefix <#FFFFE6>$line", *values)
    }

    private fun help(sender: CommandSender) {
        listOf("give <игрок> <id> [1-64]", "list <игрок>", "revoke <игрок> <id>", "reload").forEach {
            sender.sendFormatted("<#FF6600>[i] <#FFFFE6><syntax>", "syntax" to "/funpermitems $it")
        }
    }

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        execute(sender, args)
        return true
    }

    private fun execute(sender: CommandSender, args: Array<out String>) {
        val action = args.firstOrNull()?.lowercase()
        if (action == "reload" && args.size == 1) {
            manager.reload { ok ->
                if (ok) sender.reply("Предметы, меню и сообщения обновлены.", true)
                else sender.reply("Не удалось обновить настройки. Проверьте консоль.")
            }
            return
        }
        when (action) {
            "give" -> if (args.size !in 3..4) return help(sender)
            "revoke" -> if (args.size != 3) return help(sender)
            "list" -> if (args.size != 2) return help(sender)
            else -> return help(sender)
        }
        val target = plugin.server.getPlayerExact(args[1]) ?: return sender.reply("Игрок не в сети.")
        val id = args.getOrNull(2)?.lowercase()
        if (action == "give") {
            val count = (args.getOrNull(3) ?: "1").toIntOrNull()
            if (count == null || count !in 1..64) return sender.reply("Укажите количество от 1 до 64.")
            val stack = items[id]?.create() ?: return sender.reply("Проверьте ID модификатора и наличие предмета в FunItems.")
            repeat(count) { manager.give(target, stack.clone()) }
            sender.reply("Игроку <#FFFF00><player> <#FFFFE6>выдано <#FFFF00><item> ×<amount>", true, "player" to target.name, "item" to id.orEmpty(), "amount" to count)
            return
        }
        inspect(sender, target, id)
    }

    private fun inspect(sender: CommandSender, player: Player, id: String?) {
        val uuid = player.uniqueId
        val name = player.name
        val error = { sender.reply("Ошибка хранилища или LuckPerms. Проверьте консоль.") }
        val started = manager.submit(uuid, error, { db ->
            val grants = db.load(uuid, manager.now())
            if (id != null && id in grants) manager.permissions.change(db, uuid, id, grants[id], null)
            grants
        }) { grants ->
            when {
                id == null -> {
                    sender.sendFormatted("<#FF6600>[i] <#FFFFE6><player> - активных модификаторов <#FFFF00><amount>", "player" to name, "amount" to grants.size)
                    for ((key, grant) in grants.toSortedMap()) {
                        sender.sendFormatted("<#FFFF00>● <#FFFFE6><item> <#00FF00><time>", "item" to key, "time" to remaining(grant.expires - manager.now()))
                    }
                }
                id in grants -> sender.reply("У игрока <#FFFF00><player> <#FFFFE6>снят модификатор <#FFFF00><item>", true, "player" to name, "item" to id.orEmpty())
                else -> sender.reply("Этот модификатор не активен.")
            }
        }
        if (!started) sender.sendMessage(manager.config.messages.text("busy"))
    }

    override fun onTabComplete(sender: CommandSender, command: Command, alias: String, args: Array<out String>): List<String>? {
        val options = when (args.size) {
            1 -> subcommands
            2 -> if (args[0] in listOf("give", "list", "revoke")) return null else emptyList()
            3 -> if (args[0] in listOf("give", "revoke")) items.keys else emptySet()
            4 -> if (args[0] == "give") listOf("1", "5", "10") else emptyList()
            else -> emptyList()
        }
        return options.filter { it.startsWith(args.last(), true) }
    }
}
