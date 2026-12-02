package com.sos.studentonstudy.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Room migrations. Version 4 is the baseline (its schema is exported to app/schemas/).
 * When the schema changes: bump `version` in [SosDatabase], write a `Migration(from, to)` that
 * alters the tables with plain SQL, and add it to [ALL_MIGRATIONS]. Never edit an old migration.
 *
 * Example for a future version 5 that adds a column:
 * ```
 * val MIGRATION_4_5 = object : Migration(4, 5) {
 *     override fun migrate(db: SupportSQLiteDatabase) {
 *         db.execSQL("ALTER TABLE requests ADD COLUMN priority INTEGER NOT NULL DEFAULT 0")
 *     }
 * }
 * ```
 */
/** v5: users.remoteId / requests.remoteId link cached rows to their Supabase records. */
internal val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE users ADD COLUMN remoteId TEXT")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_users_remoteId ON users (remoteId)")
        db.execSQL("ALTER TABLE requests ADD COLUMN remoteId INTEGER")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_requests_remoteId ON requests (remoteId)")
    }
}

/** v6: helpers, replies and chat messages can mirror Supabase rows too. */
internal val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE helpers ADD COLUMN remoteId TEXT")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_helpers_remoteId ON helpers (remoteId)")
        db.execSQL("ALTER TABLE replies ADD COLUMN remoteId INTEGER")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_replies_remoteId ON replies (remoteId)")
        db.execSQL("ALTER TABLE chat_messages ADD COLUMN remoteId INTEGER")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_chat_messages_remoteId ON chat_messages (remoteId)")
    }
}

/** v7: setup-flow profile fields on users (role, experience, expertise, interests, photo), requests.maxResponses and the transactions log. */
internal val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE users ADD COLUMN role TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE users ADD COLUMN experience TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE users ADD COLUMN expertise TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE users ADD COLUMN interests TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE users ADD COLUMN photoPath TEXT")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS transactions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, userId INTEGER NOT NULL, " +
                "title TEXT NOT NULL, amount INTEGER NOT NULL, createdAt INTEGER NOT NULL, " +
                "FOREIGN KEY(userId) REFERENCES users(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_userId ON transactions (userId)")
        db.execSQL("ALTER TABLE requests ADD COLUMN maxResponses INTEGER NOT NULL DEFAULT 10")
    }
}

/** v8: helpers.listed, so students who chat with a Mentor/Teacher can be cached without showing up as helpers. */
internal val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE helpers ADD COLUMN listed INTEGER NOT NULL DEFAULT 1")
    }
}

/** v9: answer flow on requests (status, answer, revision note, assigned to me, rated) and server ids on transactions. */
internal val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE requests ADD COLUMN status TEXT NOT NULL DEFAULT 'open'")
        db.execSQL("ALTER TABLE requests ADD COLUMN answer TEXT")
        db.execSQL("ALTER TABLE requests ADD COLUMN answerLink TEXT")
        db.execSQL("ALTER TABLE requests ADD COLUMN revisionNote TEXT")
        db.execSQL("ALTER TABLE requests ADD COLUMN assignedToMe INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE requests ADD COLUMN rated INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE transactions ADD COLUMN remoteId INTEGER")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_transactions_remoteId ON transactions (remoteId)")
    }
}

internal val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
