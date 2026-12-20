package com.hayalos.launcher

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Full metadata index, separate from encrypted playback URLs and account secrets.
 * Launcher rails query bounded previews; catalog tools may query all rows in pages.
 */
internal class HayTvHomeIndex private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "haytv_home_index.db", null, 3) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE catalog (
                source_id TEXT NOT NULL, item_id TEXT NOT NULL, source_name TEXT NOT NULL,
                title TEXT NOT NULL, group_name TEXT NOT NULL, logo TEXT NOT NULL,
                kind TEXT NOT NULL, description TEXT NOT NULL, genre TEXT NOT NULL,
                release_year TEXT NOT NULL, rating TEXT NOT NULL, imdb_id TEXT NOT NULL, cast_names TEXT NOT NULL DEFAULT '',
                updated INTEGER NOT NULL, position INTEGER NOT NULL,
                PRIMARY KEY(source_id, item_id)
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX catalog_kind_order ON catalog(kind, updated DESC, source_id, position)")
        db.execSQL("CREATE INDEX catalog_source_kind ON catalog(source_id, kind, position)")
        db.execSQL("CREATE INDEX catalog_title ON catalog(title COLLATE NOCASE)")
        db.execSQL("CREATE TABLE metadata (name TEXT PRIMARY KEY, value TEXT NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) db.execSQL("ALTER TABLE catalog ADD COLUMN cast_names TEXT NOT NULL DEFAULT ''")
        if (oldVersion < 3) db.execSQL("UPDATE catalog SET kind='radio' WHERE kind='live' AND (source_id IN ('radio-browser','hayalos-builtin-radio-tr') OR lower(group_name) LIKE '%radyo%' OR lower(group_name) LIKE '%radio%')")
    }

    private fun values(item: IptvHomeItem, updated: Long, position: Int): ContentValues =
        ContentValues(15).apply {
            put("source_id", item.sourceId); put("item_id", item.id)
            put("source_name", item.sourceName); put("title", item.title)
            put("group_name", item.group); put("logo", item.logo)
            put("kind", if(hayRadioKind(item.kind,item.group,item.sourceId))"radio" else item.kind); put("description", item.description)
            put("genre", item.genre); put("release_year", item.releaseYear)
            put("rating", item.rating); put("imdb_id", item.imdbId); put("cast_names", item.cast)
            put("updated", updated); put("position", position)
        }

    @Synchronized
    fun migrateLegacy(items: List<IptvHomeItem>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val done = db.rawQuery("SELECT value FROM metadata WHERE name='legacy_migrated'", null).use { it.moveToFirst() }
            if (!done) {
                items.forEachIndexed { i, item ->
                    db.insertWithOnConflict("catalog", null, values(item, 0L, i), SQLiteDatabase.CONFLICT_IGNORE)
                }
                db.execSQL("INSERT INTO metadata(name,value) VALUES('legacy_migrated','1')")
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    @Synchronized
    fun replaceSource(source: IptvSource, entries: Sequence<IptvEntry>) {
        val db = writableDatabase
        val now = System.currentTimeMillis()
        db.beginTransaction()
        try {
            db.delete("catalog", "source_id=?", arrayOf(source.id))
            entries.filter { it.kind in setOf("live", "radio", "movie", "series", "episode") }.forEachIndexed { i, e ->
                val item = IptvHomeItem(e.id, source.id, source.name, e.name, e.group, e.logo, e.kind,
                    e.description, e.genre, e.releaseYear, e.imdbRating,
                    e.imdbId.ifBlank { e.seriesId.takeIf { it.startsWith("tt") }.orEmpty() }, e.cast)
                db.insertWithOnConflict("catalog", null, values(item, now, i), SQLiteDatabase.CONFLICT_REPLACE)
                    .also { check(it != -1L) { "Katalog kaydı yazılamadı." } }
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    /** Refresh public movie/series previews without deleting a kind whose request failed. */
    @Synchronized
    fun replaceSourceKinds(source: IptvSource, entries: Sequence<IptvEntry>) {
        val rows = entries.filter { it.kind == "movie" || it.kind == "series" }.toList()
        if (rows.isEmpty()) return
        val db = writableDatabase
        val now = System.currentTimeMillis()
        db.beginTransaction()
        try {
            rows.map { it.kind }.distinct().forEach { kind ->
                db.delete("catalog", "source_id=? AND kind=?", arrayOf(source.id, kind))
            }
            rows.forEachIndexed { i, e ->
                val item = IptvHomeItem(e.id, source.id, source.name, e.name, e.group, e.logo, e.kind,
                    e.description, e.genre, e.releaseYear, e.imdbRating, e.imdbId, e.cast)
                check(db.insertWithOnConflict("catalog", null, values(item, now, i), SQLiteDatabase.CONFLICT_REPLACE) != -1L)
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    @Synchronized
    fun removeSource(sourceId: String) {
        writableDatabase.delete("catalog", "source_id=?", arrayOf(sourceId))
    }

    fun count(sourceId: String? = null, kind: String? = null): Long {
        val clauses = mutableListOf<String>()
        val args = mutableListOf<String>()
        sourceId?.let { clauses += "source_id=?"; args += it }
        kind?.let { clauses += "kind=?"; args += it }
        val where = if (clauses.isEmpty()) "" else " WHERE " + clauses.joinToString(" AND ")
        return readableDatabase.rawQuery("SELECT COUNT(*) FROM catalog$where", args.toTypedArray()).use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0) else 0L
        }
    }

    fun page(sourceId: String? = null, kind: String? = null, offset: Int = 0, limit: Int = 100): List<IptvHomeItem> {
        require(offset >= 0 && limit in 1..2000)
        val clauses = mutableListOf<String>()
        val args = mutableListOf<String>()
        sourceId?.let { clauses += "source_id=?"; args += it }
        kind?.let { clauses += "kind=?"; args += it }
        return readableDatabase.query("catalog",
            arrayOf("item_id", "source_id", "source_name", "title", "group_name", "logo", "kind", "description", "genre", "release_year", "rating", "imdb_id", "cast_names"),
            clauses.takeIf { it.isNotEmpty() }?.joinToString(" AND "), args.toTypedArray(), null, null,
            "updated DESC, source_id, position, item_id", "$limit OFFSET $offset").use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(IptvHomeItem(
                    cursor.getString(0), cursor.getString(1), cursor.getString(2), cursor.getString(3),
                    cursor.getString(4), cursor.getString(5), cursor.getString(6), cursor.getString(7),
                    cursor.getString(8), cursor.getString(9), cursor.getString(10), cursor.getString(11), cursor.getString(12)
                ))
            }
        }
    }

    /** Search the full index, not the 500-card launcher preview. */
    fun matchDetails(kind:String,titles:List<String>,year:String,imdb:String):List<IptvHomeItem>{
        val result=mutableListOf<IptvHomeItem>()
        val clean=titles.filter{it.isNotBlank()}.distinct()
        readableDatabase.query("catalog",
            arrayOf("item_id","source_id","source_name","title","group_name","logo","kind","description","genre","release_year","rating","imdb_id","cast_names"),
            "kind=? AND source_id<>?",arrayOf(kind,"builtin-stremio-cinemeta"),null,null,"source_id, position").use{c->
            while(c.moveToNext()){
                val other=HayalMediaDetailMetadata.imdbId(c.getString(11).ifBlank{c.getString(0)})
                val match=if(imdb.isNotBlank()&&other.isNotBlank())imdb==other else
                    clean.any{HayalMediaDetailMetadata.sameTitle(it,c.getString(3))}&&HayalMediaDetailMetadata.compatibleYear(year,c.getString(9))
                if(match)result.add(IptvHomeItem(c.getString(0),c.getString(1),c.getString(2),c.getString(3),c.getString(4),c.getString(5),c.getString(6),c.getString(7),c.getString(8),c.getString(9),c.getString(10),c.getString(11),c.getString(12)))
            }
        }
        return result
    }

    fun selected(ids: Set<String>): List<IptvHomeItem> {
        if (ids.isEmpty()) return emptyList()
        val output = ArrayList<IptvHomeItem>()
        ids.chunked(200).forEach { chunk ->
            val marks = chunk.joinToString(",") { "?" }
            readableDatabase.query("catalog",
                arrayOf("item_id", "source_id", "source_name", "title", "group_name", "logo", "kind", "description", "genre", "release_year", "rating", "imdb_id", "cast_names"),
                "item_id IN ($marks) OR (source_id || '|' || item_id) IN ($marks)", (chunk + chunk).toTypedArray(),
                null, null, "updated DESC, source_id, position").use { cursor ->
                    while (cursor.moveToNext()) output.add(IptvHomeItem(
                        cursor.getString(0), cursor.getString(1), cursor.getString(2), cursor.getString(3),
                        cursor.getString(4), cursor.getString(5), cursor.getString(6), cursor.getString(7),
                        cursor.getString(8), cursor.getString(9), cursor.getString(10), cursor.getString(11), cursor.getString(12)
                    ))
                }
        }
        return output
    }

    companion object {
        @Volatile private var instance: HayTvHomeIndex? = null
        fun get(context: Context): HayTvHomeIndex = instance ?: synchronized(this) {
            instance ?: HayTvHomeIndex(context).also { instance = it }
        }
    }
}
