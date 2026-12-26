package su.funtime.permitems.item

import org.bukkit.configuration.ConfigurationSection

object PermItemFactory {
    fun parse(id: String, section: ConfigurationSection): PermItem {
        require(id.matches(Regex("[a-z0-9_-]{1,64}")))
        val key = requireNotNull(section.getString("key")).removePrefix("funitems:")
        val duration = requireNotNull(section.getString("duration"))
        val match = requireNotNull(Regex("([0-9]+)([smhd])").matchEntire(duration)) { "$id: $duration" }
        val scale = mapOf("s" to 1, "m" to 60, "h" to 3600, "d" to 86400).getValue(match.groupValues[2])
        val seconds = Math.multiplyExact(match.groupValues[1].toLong(), scale.toLong())
        val permissions = section.getStringList("permissions").toSet()
        require(key.isNotBlank() && seconds in 1..315360000 && permissions.isNotEmpty() && permissions.none { it.isBlank() })
        return PermItem(id, key, seconds, permissions)
    }
}
