package su.funtime.permitems.hook

import net.luckperms.api.LuckPerms
import net.luckperms.api.model.user.User
import net.luckperms.api.node.types.PermissionNode
import su.funtime.permitems.item.permission.PermissionGrant
import java.time.Instant
import java.util.UUID
import java.util.concurrent.TimeUnit

class LuckPermsHook(private val api: LuckPerms) {
    fun replace(uuid: UUID, old: PermissionGrant?, next: PermissionGrant?) {
        val user = api.userManager.getUser(uuid) ?: api.userManager.loadUser(uuid).get(15, TimeUnit.SECONDS)
        val previous = nodes(old)
        val requested = nodes(next)
        val removed = mutableListOf<PermissionNode>()
        val added = mutableListOf<PermissionNode>()
        try {
            for (node in previous) {

                val exact = user.data().toCollection().any {
                    it.key == node.key && it.value && it.expiry == node.expiry && it.contexts.isEmpty
                }
                if (exact && user.data().remove(node).wasSuccessful()) removed.add(node)
            }
            for (node in requested) {
                if (user.data().add(node).wasSuccessful()) added.add(node)
            }
            save(user)
        } catch (failure: Exception) {
            added.forEach { user.data().remove(it) }
            removed.forEach { user.data().add(it) }
            runCatching { save(user) }.exceptionOrNull()?.let(failure::addSuppressed)
            throw failure
        }
    }

    private fun save(user: User) = api.userManager.saveUser(user).get(15, TimeUnit.SECONDS)

    private fun nodes(grant: PermissionGrant?) = grant?.permissions.orEmpty().map {
        PermissionNode.builder(it).expiry(Instant.ofEpochSecond(requireNotNull(grant).expires)).build()
    }
}
