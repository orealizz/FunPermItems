package su.funtime.permitems.configuration

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.minimessage.MiniMessage
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder
import org.bukkit.configuration.file.YamlConfiguration

class MessagesConfiguration(config: YamlConfiguration) {
    private val messages = requireNotNull(config.getConfigurationSection("messages"))
    private val prefixes = listOf("info", "error", "warning", "success").map {
        Placeholder.parsed("prefix_$it", requireNotNull(messages.getString("prefixes.$it")))
    }
    private val originalDefaults = mapOf(
        "not-found-item" to "<prefix_error><#FFFFE6>Модификатор не найден или предмет в руке изменился.",
        "successfully-activated" to "<prefix_success><name> <#FFFFE6>активирован на <#FFFF00><time><#FFFFE6>.",
        "busy" to "<prefix_warning><#FFFFE6>Дождитесь завершения предыдущей операции."
    )
    private val restoredDefaults = mapOf(
        "not-found-item" to "<prefix_error><#FFFFE6>Не найден предмет для активации!",
        "successfully-activated" to "<prefix_success><#FFFFE6>Модификатор активирован успешно!",
        "busy" to "<prefix_warning><#FFFFE6>Слишком много запросов. Попробуйте позже."
    )
    private val click = requireNotNull(messages.getString("history.hover"))

    fun text(key: String, name: Component = Component.empty(), time: String = "", player: String = ""): Component {
        val source = requireNotNull(messages.getString(key))
        val template = if (originalDefaults[key] == source) restoredDefaults.getValue(key) else source
        val line = template.replace('\u2014', '-').replace("<hover>", click).replace("</hover>", "</click>")
        return MiniMessage.miniMessage().deserialize(line, *prefixes.toTypedArray(),
            Placeholder.component("name", name), Placeholder.unparsed("time", time), Placeholder.unparsed("player", player))
    }
}
