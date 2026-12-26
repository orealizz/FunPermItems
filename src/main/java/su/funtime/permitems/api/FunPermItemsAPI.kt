package su.funtime.permitems.api

import su.funtime.permitems.item.permission.PermissionGrant
import java.util.UUID
import java.util.concurrent.CompletableFuture

interface FunPermItemsAPI {
    fun active(uuid: UUID): CompletableFuture<Map<String, PermissionGrant>>
}
