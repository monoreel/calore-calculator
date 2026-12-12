package com.calore.tracker.data.sync

import androidx.sqlite.db.SupportSQLiteDatabase
import com.calore.tracker.data.db.SyncScope

/** How one shared table syncs: its row key, columns that stay on this phone, and rows that never sync. */
data class SyncTableSpec(
    val table: String,
    val key: String = "id",
    val localColumns: Set<String> = emptySet(),
    /** A condition on the row (`ROW` stands for NEW or OLD) that must hold for it to sync. */
    val rowFilter: String? = null,
    /** Values for phone-only columns that have no default, used when a row arrives from another phone. */
    val insertDefaults: Map<String, Any> = emptyMap(),
)

/**
 * M11.3 change capture: SQLite triggers on every shared table record which columns a local write
 * changed, in the same transaction as the write, with the time of the change (HH-5). They record only while the phone is in a
 * household and not while incoming ops are applied (`sync_state.mode` = 1). Private tables have no
 * triggers, so their writes can never become ops.
 */
object SyncTriggers {

    const val ALL = "*"
    const val DELETED = "__deleted"

    val SPECS: List<SyncTableSpec> = SyncScope.SHARED.sorted().map { table ->
        when (table) {
            // Basic foods have the same id on every phone and come with the app: never synced.
            "foods" -> SyncTableSpec(
                table,
                key = "uuid",
                localColumns = setOf("id", "lastUsedAt"),
                rowFilter = "ROW.`key` IS NULL",
                insertDefaults = mapOf("lastUsedAt" to 0L),
            )
            "household_devices" -> SyncTableSpec(table, localColumns = setOf("lastSeenAt", "seenVector"))
            else -> SyncTableSpec(table)
        }
    }

    fun spec(table: String): SyncTableSpec? = SPECS.firstOrNull { it.table == table }

    /**
     * In `sync_changes.column`, this before `*` or a column name marks a row that is only what this
     * phone had when it made or joined the household ([snapshot]), not a change.
     */
    const val SNAPSHOT = "~"

    /** Which rows of a table a household snapshot takes ([where], SQL on the row), and which columns (all when null). */
    data class SnapshotPart(val where: String?, val columns: List<String>? = null)

    /** A recipe someone made, changed or removed; the others are recipe-pack rows exactly as bundled. */
    private const val OWN_RECIPE = "`key` IS NULL OR userEdited = 1 OR deletedAt IS NOT NULL"

    /**
     * HH-2: what a phone sends when it makes or joins a household. Bundled data (the recipe packs,
     * the shops and their products, seed prices) has the same ids and values on every phone, so a
     * bundled row goes only if the user changed it, and then only what can be changed in it.
     * Tables not listed here go whole.
     */
    private val SNAPSHOT_PARTS: Map<String, List<SnapshotPart>> = mapOf(
        "recipes" to listOf(
            SnapshotPart(OWN_RECIPE),
            // A pack recipe this phone has cooked: how much it weighs cooked (A9).
            SnapshotPart("NOT ($OWN_RECIPE) AND learnedYieldCount > 0", listOf("learnedYield", "learnedYieldCount")),
        ),
        "recipe_ingredients" to listOf(SnapshotPart("recipeId IN (SELECT id FROM recipes WHERE $OWN_RECIPE)")),
        "recipe_steps" to listOf(SnapshotPart("recipeId IN (SELECT id FROM recipes WHERE $OWN_RECIPE)")),
        "stores" to listOf(
            SnapshotPart("`key` IS NULL"),
            // A bundled shop: only the user's choices.
            SnapshotPart("`key` IS NOT NULL AND (favorite != 0 OR defaultForSections NOT IN ('', '[]'))", listOf("favorite", "defaultForSections")),
        ),
        "store_products" to listOf(SnapshotPart("`key` IS NULL")),
        "prices" to listOf(SnapshotPart("source != 'SEED'")),
    )

    /** The parts of [spec]'s table that a household snapshot takes. */
    fun snapshotParts(spec: SyncTableSpec): List<SnapshotPart> = SNAPSHOT_PARTS[spec.table] ?: listOf(SnapshotPart(null))

    /** The SQL that records a household snapshot of [spec]'s table in `sync_changes` (HH-2). */
    fun snapshotSql(spec: SyncTableSpec): List<String> = snapshotParts(spec).flatMap { part ->
        val conditions = listOfNotNull(spec.rowFilter?.replace("ROW.", ""), part.where)
        val where = if (conditions.isEmpty()) "" else " WHERE " + conditions.joinToString(" AND ") { "($it)" }
        (part.columns ?: listOf(ALL)).map { column ->
            "INSERT INTO sync_changes (tableName, rowId, `column`) SELECT '${spec.table}', `${spec.key}`, '$SNAPSHOT$column' FROM `${spec.table}`$where"
        }
    }

    /**
     * Shared rows that point at a food. A food goes to the household only once one of these uses it,
     * so a food that is only in the (private) diary never leaves the phone.
     */
    val FOOD_REFS: Map<String, String> = mapOf(
        "recipe_ingredients" to "foodUuid",
        "batch_ingredients" to "foodUuid",
        "pantry_items" to "foodUuid",
        "store_products" to "foodUuid",
        "shopping_items" to "foodUuid",
    )

    /** The synced columns of a table, given all its columns. */
    fun syncedColumns(spec: SyncTableSpec, columns: List<String>): List<String> = columns.filter { it !in spec.localColumns }

    /** SQLite's "now" in milliseconds since 1970 (the phone's time, like `System.currentTimeMillis`). */
    const val NOW_MILLIS = "CAST(ROUND((julianday('now') - 2440587.5) * 86400000.0) AS INTEGER)"

    /** What a trigger records with each change (HH-5): when it was made, and the phone's clock then. */
    private const val MADE = "$NOW_MILLIS, (SELECT clock FROM sync_state WHERE id = 1)"

    /** The SQL that creates the three triggers of one table (temporary: made again whenever the database opens). */
    fun sql(spec: SyncTableSpec, columns: List<String>): List<String> {
        val t = spec.table
        val recording = "(SELECT mode FROM sync_state WHERE id = 1) = 1"
        fun filter(row: String) = spec.rowFilter?.let { " AND " + it.replace("ROW", row) }.orEmpty()
        val updated = syncedColumns(spec, columns).filter { it != spec.key }
        require(updated.isNotEmpty()) { "$t has no synced columns" }
        val into = "INSERT INTO sync_changes (tableName, rowId, `column`, madeAt, clock)"
        val updates = updated.joinToString(" ") { c ->
            "$into SELECT '$t', NEW.`${spec.key}`, '$c', $MADE WHERE OLD.`$c` IS NOT NEW.`$c`;"
        }
        return listOf(
            "DROP TRIGGER IF EXISTS temp.`sync_insert_$t`",
            "DROP TRIGGER IF EXISTS temp.`sync_update_$t`",
            "DROP TRIGGER IF EXISTS temp.`sync_delete_$t`",
            "CREATE TEMP TRIGGER `sync_insert_$t` AFTER INSERT ON `$t` WHEN $recording${filter("NEW")} BEGIN " +
                "$into VALUES ('$t', NEW.`${spec.key}`, '$ALL', $MADE); END",
            "CREATE TEMP TRIGGER `sync_update_$t` AFTER UPDATE ON `$t` WHEN $recording${filter("NEW")} BEGIN $updates END",
            "CREATE TEMP TRIGGER `sync_delete_$t` AFTER DELETE ON `$t` WHEN $recording${filter("OLD")} BEGIN " +
                "$into VALUES ('$t', OLD.`${spec.key}`, '$DELETED', $MADE); END",
        )
    }

    /** Called when the database opens: the state row, and the triggers of every shared table. */
    fun install(db: SupportSQLiteDatabase) {
        db.execSQL("INSERT OR IGNORE INTO sync_state (id, mode) VALUES (1, 0)")
        for (spec in SPECS) {
            val columns = db.query("PRAGMA table_info(`${spec.table}`)").use { c ->
                val name = c.getColumnIndexOrThrow("name")
                buildList { while (c.moveToNext()) add(c.getString(name)) }
            }
            if (columns.isEmpty()) continue
            sql(spec, columns).forEach(db::execSQL)
        }
    }
}
