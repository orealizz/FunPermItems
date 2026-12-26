package su.funtime.permitems.configuration

import org.bukkit.configuration.file.YamlConfiguration
import su.funtime.agui.configuration.gui.GUIConfigLoader
import su.funtime.permitems.item.PermItemRegistry
import su.funtime.permitems.storage.impl.*
import java.io.File

class PluginConfiguration(private val folder: File) {
    private fun yaml(path: String) = YamlConfiguration().apply { load(folder.resolve(path)) }
    private val config = yaml("config.yml")
    val registry = PermItemRegistry(requireNotNull(config.getConfigurationSection("items")))
    val messages = MessagesConfiguration(yaml("messages.yml"))
    val menu = GUIConfigLoader.load(folder.resolve("menus/confirm.json")).also {
        require(it.rows == 5 && it.pattern.positions('I').size == 1)
        it.pattern.positions('Y')
        it.pattern.positions('N')
    }

    fun connect() = with(requireNotNull(config.getConfigurationSection("storage"))) {
        val name = requireNotNull(getString("name"))
        require(name.matches(Regex("[a-zA-Z0-9_-]+")))
        when (getString("type")?.lowercase()) {
            "sqlite" -> SQLiteStorage(folder.resolve("$name.db").toPath())
            "mysql" -> MySQLStorage(requireNotNull(getString("host")), name,
                requireNotNull(getString("username")), getString("password", "")!!)
            else -> error("storage.type должен быть sqlite или mysql")
        }
    }
}
