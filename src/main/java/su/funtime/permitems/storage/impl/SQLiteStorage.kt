package su.funtime.permitems.storage.impl

import su.funtime.library.database.provider.impl.SQLiteDatabaseProvider
import su.funtime.permitems.storage.PermItemStorage
import java.nio.file.Path

class SQLiteStorage(file: Path) : PermItemStorage(SQLiteDatabaseProvider(file), false)
