package su.funtime.permitems.hook

import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import java.util.logging.Level

class AntiRelogHook(private val plugin: Plugin?) {
    private var reported = false
    private val getter = plugin?.let {
        runCatching { it.javaClass.getMethod("getPvpManager") }.getOrElse { error ->
            report(error)
            null
        }
    }
    private val combat = getter?.returnType?.getMethod("isInPvP", Player::class.java)
    private val silent = getter?.returnType?.getMethod("isInSilentPvP", Player::class.java)

    private fun report(error: Throwable) {
        if (!reported) {
            reported = true
            plugin?.logger?.log(Level.SEVERE, "Не удалось проверить статус боя AntiRelog", error)
        }
    }

    fun blocked(player: Player): Boolean {
        val hook = plugin ?: return false
        if (!hook.isEnabled || getter == null || combat == null || silent == null) return true
        return try {
            val manager = getter.invoke(hook) ?: return true
            combat.invoke(manager, player) as Boolean || silent.invoke(manager, player) as Boolean
        } catch (error: ReflectiveOperationException) {
            report(error)
            true
        }
    }
}
