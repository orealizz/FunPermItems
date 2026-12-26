package su.funtime.permitems.storage

import su.funtime.library.database.provider.SQLDatabaseProvider
import su.funtime.permitems.item.permission.PermissionGrant
import java.util.UUID

abstract class PermItemStorage(private val db: SQLDatabaseProvider, mysql: Boolean) : AutoCloseable {
    init {
        try {
            db.execute("""CREATE TABLE IF NOT EXISTS fun_modifiers (
                uuid VARCHAR(36) NOT NULL, modifier VARCHAR(64) NOT NULL, expires BIGINT NOT NULL,
                permissions TEXT NOT NULL, PRIMARY KEY(uuid, modifier))""")
        } catch (failure: Exception) {
            db.close()
            throw failure
        }
    }

    private val upsert = "INSERT INTO fun_modifiers(uuid, modifier, expires, permissions) VALUES(?,?,?,?) " +
        if (mysql) "ON DUPLICATE KEY UPDATE expires = ?, permissions = ?"
        else "ON CONFLICT(uuid,modifier) DO UPDATE SET expires = ?, permissions = ?"

    fun load(uuid: UUID, now: Long) = db.query(
        "SELECT modifier, expires, permissions FROM fun_modifiers WHERE uuid=? AND expires>?", uuid.toString(), now
    ) { it.getString(1) to PermissionGrant(it.getLong(2), it.getString(3).split('\n').toSet()) }.toMap()

    fun save(uuid: UUID, id: String, grant: PermissionGrant?) {
        if (grant == null) {
            db.execute("DELETE FROM fun_modifiers WHERE uuid=? AND modifier=?", uuid.toString(), id)
        } else {
            val nodes = grant.permissions.joinToString("\n")
            db.execute(upsert, uuid.toString(), id, grant.expires, nodes, grant.expires, nodes)
        }
    }

    override fun close() = db.close()
}
