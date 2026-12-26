package su.funtime.permitems.storage.impl

import su.funtime.library.database.provider.impl.MySQLDatabaseProvider
import su.funtime.permitems.storage.PermItemStorage

class MySQLStorage(host: String, name: String, user: String, password: String) :
    PermItemStorage(MySQLDatabaseProvider("jdbc:mysql://$host/$name", user, password, 2), true)
