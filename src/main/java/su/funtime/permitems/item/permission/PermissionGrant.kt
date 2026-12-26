package su.funtime.permitems.item.permission

data class PermissionGrant(val expires: Long, val permissions: Set<String>)
