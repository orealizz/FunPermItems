package su.funtime.permitems.item.permission

import su.funtime.permitems.hook.LuckPermsHook
import su.funtime.permitems.storage.PermItemStorage
import java.util.UUID

class PermissionManager(private val hook: LuckPermsHook) {
    fun change(db: PermItemStorage, uuid: UUID, id: String, previous: PermissionGrant?, next: PermissionGrant?) {
        db.save(uuid, id, next)
        try {
            hook.replace(uuid, previous, next)
        } catch (failure: Exception) {
            runCatching { db.save(uuid, id, previous) }.exceptionOrNull()?.let(failure::addSuppressed)
            throw failure
        }
    }
}
