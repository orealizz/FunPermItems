package su.funtime.permitems

import su.funtime.permitems.item.permission.PermissionGrant
import su.funtime.permitems.storage.impl.SQLiteStorage
import java.nio.file.Files
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SQLiteStorageTest {
    @Test
    fun overwriteAndRevokeSurviveRestart() {
        val path = Files.createTempFile("funpermitems", ".db")
        val uuid = UUID.randomUUID()
        val flight = PermissionGrant(5000, setOf("a.fly", "b.fly"))
        val repair = PermissionGrant(2000, setOf("a.fix"))
        try {
            SQLiteStorage(path).use { db ->
                db.save(uuid, "fly", flight)
                db.save(uuid, "fix", repair)
                assertEquals(mapOf("fly" to flight, "fix" to repair), db.load(uuid, 1000))
                assertEquals(mapOf("fly" to flight), db.load(uuid, 2000))
                db.save(uuid, "fix", repair.copy(expires = 4000))
            }
            SQLiteStorage(path).use { db ->
                assertEquals(repair.copy(expires = 4000), db.load(uuid, 3000)["fix"])
                assertTrue(db.load(UUID.randomUUID(), 3000).isEmpty())
                db.save(uuid, "fix", null)
                assertEquals(mapOf("fly" to flight), db.load(uuid, 3000))
                assertTrue(db.load(uuid, 5000).isEmpty())
            }
        } finally {
            Files.deleteIfExists(path)
        }
    }
}
