package su.funtime.permitems.item

import org.bukkit.configuration.ConfigurationSection

class PermItemRegistry(section: ConfigurationSection) {
    val items = section.getKeys(false).associateWith { id ->
        PermItemFactory.parse(id, requireNotNull(section.getConfigurationSection(id)))
    }
    val byKey = items.values.associateBy { it.key }
    init {
        require(items.isNotEmpty() && byKey.size == items.size)
    }
}
