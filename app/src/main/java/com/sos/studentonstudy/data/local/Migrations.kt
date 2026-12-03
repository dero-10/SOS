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

/** v6: answers + transactions caches for the online answer flow, and requests.status. SQL copied from schemas/6.json. */
internal val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE requests ADD COLUMN status TEXT NOT NULL DEFAULT 'open'")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `answers` (`id` INTEGER NOT NULL, `requestRemoteId` INTEGER NOT NULL, " +
                "`requestTitle` TEXT NOT NULL, `requestBudget` INTEGER NOT NULL, `requestStatus` TEXT NOT NULL, " +
                "`requesterRemoteId` TEXT NOT NULL, `requesterName` TEXT NOT NULL, `helperRemoteId` TEXT NOT NULL, " +
                "`helperName` TEXT NOT NULL, `content` TEXT NOT NULL, `attachmentName` TEXT, `status` TEXT NOT NULL, " +
                "`revisionNote` TEXT, `rating` INTEGER, `reviewNote` TEXT, `createdAt` INTEGER NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_answers_requestRemoteId` ON `answers` (`requestRemoteId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_answers_helperRemoteId` ON `answers` (`helperRemoteId`)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `transactions` (`id` INTEGER NOT NULL, `userRemoteId` TEXT NOT NULL, " +
                "`amount` INTEGER NOT NULL, `kind` TEXT NOT NULL, `description` TEXT NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_userRemoteId` ON `transactions` (`userRemoteId`)")
    }
}

internal val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_4_5, MIGRATION_5_6)
