package su.funtime.permitems.item


import su.funtime.library.text.TextFormatter
import net.kyori.adventure.text.format.TextDecoration
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer

data class PermItem(val id: String, val key: String, val seconds: Long, val permissions: Set<String>) {
    fun create() = su.funtime.permitems.hook.ItemsHook.create(key)?.apply {
        val lines = lore() ?: return@apply
        val index = lines.indexOfFirst { PlainTextComponentSerializer.plainText().serialize(it).contains("Длительность:") }
        if (index >= 0) {
            val updated = lines.toMutableList()
            updated[index] = TextFormatter.trusted("<dark_gray> ●<gray> Длительность:<blue> " + remaining(seconds))
                .decoration(TextDecoration.ITALIC, false)
            lore(updated)
        }
    }
}

fun remaining(seconds: Long): String = listOf(seconds / 86400 to "д", seconds / 3600 % 24 to "ч",
    seconds / 60 % 60 to "м", seconds % 60 to "с").filter { it.first > 0 }
    .joinToString(" ") { (n, unit) -> "$n$unit" }.ifEmpty { "0с" }
