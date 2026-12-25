package com.orbit.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class User(val id: Long, val username: String, val email: String, val bio: String, val displayName: String = username)
data class Post(val id: Long, val username: String, val body: String, val createdAt: Long, val imagePath: String? = null)
data class Community(val id: Long, val name: String, val description: String, val memberCount: Int, val isMember: Boolean = false)
data class Friend(val id: Long, val username: String, val displayName: String)
data class ChatMessage(val id: Long, val senderId: Long, val body: String, val createdAt: Long)

class OrbitDatabase(context: Context) : SQLiteOpenHelper(context, "orbit_core.db", null, 3) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE users(id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT NOT NULL UNIQUE COLLATE NOCASE, email TEXT NOT NULL UNIQUE COLLATE NOCASE, salt BLOB NOT NULL, password_hash BLOB NOT NULL, bio TEXT NOT NULL DEFAULT '', display_name TEXT NOT NULL DEFAULT '')")
        createSocialTables(db)
        seedCommunities(db)
    }

    private fun createSocialTables(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS posts(id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER NOT NULL, body TEXT NOT NULL, image_path TEXT, created_at INTEGER NOT NULL, FOREIGN KEY(user_id) REFERENCES users(id))")
        db.execSQL("CREATE TABLE IF NOT EXISTS communities(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL UNIQUE, description TEXT NOT NULL, members TEXT NOT NULL DEFAULT '')")
        db.execSQL("CREATE TABLE IF NOT EXISTS community_members(community_id INTEGER NOT NULL, user_id INTEGER NOT NULL, joined_at INTEGER NOT NULL, PRIMARY KEY(community_id,user_id), FOREIGN KEY(community_id) REFERENCES communities(id), FOREIGN KEY(user_id) REFERENCES users(id))")
        db.execSQL("CREATE TABLE IF NOT EXISTS friend_requests(id INTEGER PRIMARY KEY AUTOINCREMENT, from_user INTEGER NOT NULL, to_user INTEGER NOT NULL, status TEXT NOT NULL DEFAULT 'pending', created_at INTEGER NOT NULL, UNIQUE(from_user,to_user))")
        db.execSQL("CREATE TABLE IF NOT EXISTS messages(id INTEGER PRIMARY KEY AUTOINCREMENT, sender_id INTEGER NOT NULL, receiver_id INTEGER NOT NULL, body TEXT NOT NULL, created_at INTEGER NOT NULL)")
    }

    private fun seedCommunities(db: SQLiteDatabase) {
        val rows = listOf(
            "المطورون" to "مجتمع البرمجة والتقنية وتبادل الخبرات",
            "الألعاب" to "نقاشات الألعاب وصناعة تجارب جديدة",
            "التصميم" to "التصميم والإبداع وصناعة المحتوى",
            "التعلم" to "شارك ما تتعلمه وتعلم من الآخرين"
        )
        rows.forEach { (name, desc) ->
            val v = ContentValues().apply { put("name", name); put("description", desc); put("members", "") }
            db.insertWithOnConflict("communities", null, v, SQLiteDatabase.CONFLICT_IGNORE)
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE users ADD COLUMN display_name TEXT NOT NULL DEFAULT ''")
            db.execSQL("UPDATE users SET display_name=username WHERE display_name='' ")
            createSocialTables(db)
            seedCommunities(db)
        }
        if (oldVersion == 2) db.execSQL("ALTER TABLE posts ADD COLUMN image_path TEXT")
    }

    fun register(displayName: String, username: String, email: String, password: String): Result<User> = runCatching {
        val cleanName = displayName.trim()
        val cleanUsername = username.trim().removePrefix("@").lowercase()
        val cleanEmail = email.trim().lowercase()
        require(cleanName.length >= 2) { "اكتب اسماً واضحاً (حرفان على الأقل)" }
        require(cleanUsername.matches(Regex("[a-z0-9_]{3,20}"))) { "اسم المستخدم من 3 إلى 20 حرفاً إنجليزياً أو رقماً أو _" }
        require(cleanEmail.contains("@") && cleanEmail.substringAfter("@", "").contains(".")) { "أدخل بريداً إلكترونياً صحيحاً" }
        require(password.length >= 8) { "كلمة المرور يجب أن تكون 8 أحرف على الأقل" }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = hashPassword(password, salt)
        val values = ContentValues().apply { put("display_name", cleanName); put("username", cleanUsername); put("email", cleanEmail); put("salt", salt); put("password_hash", hash) }
        val id = writableDatabase.insertOrThrow("users", null, values)
        User(id, cleanUsername, cleanEmail, "", cleanName)
    }

    fun login(email: String, password: String): Result<User> = runCatching {
        val cursor = readableDatabase.rawQuery("SELECT id, username, email, salt, password_hash, bio, display_name FROM users WHERE email=? COLLATE NOCASE", arrayOf(email.trim()))
        cursor.use {
            if (!it.moveToFirst()) error("الحساب غير موجود")
            val expected = it.getBlob(4)
            val actual = hashPassword(password, it.getBlob(3))
            if (!constantTimeEquals(expected, actual)) error("كلمة المرور غير صحيحة")
            User(it.getLong(0), it.getString(1), it.getString(2), it.getString(5), it.getString(6).ifBlank { it.getString(1) })
        }
    }

    fun updateProfile(userId: Long, displayName: String, username: String, bio: String): Result<User> = runCatching {
        val name = displayName.trim()
        val handle = username.trim().removePrefix("@").lowercase()
        require(name.length >= 2) { "الاسم قصير جداً" }
        require(handle.matches(Regex("[a-z0-9_]{3,20}"))) { "اليوزرنيم يجب أن يكون 3-20 حرفاً أو رقماً أو _" }
        val v = ContentValues().apply { put("display_name", name); put("username", handle); put("bio", bio.trim().take(160)) }
        val changed = writableDatabase.update("users", v, "id=?", arrayOf(userId.toString()))
        check(changed == 1) { "تعذر تحديث الحساب" }
        getUser(userId) ?: error("الحساب غير موجود")
    }

    fun getUser(userId: Long): User? {
        val c = readableDatabase.rawQuery("SELECT id,username,email,bio,display_name FROM users WHERE id=?", arrayOf(userId.toString()))
        c.use { if (!it.moveToFirst()) return null; return User(it.getLong(0), it.getString(1), it.getString(2), it.getString(3), it.getString(4)) }
    }

    fun searchUsers(query: String, currentUserId: Long): List<Friend> {
        val out = mutableListOf<Friend>()
        val c = readableDatabase.rawQuery("SELECT id,username,display_name FROM users WHERE id<>? AND (username LIKE ? OR display_name LIKE ?) ORDER BY username LIMIT 50", arrayOf(currentUserId.toString(), "%${query.trim()}%", "%${query.trim()}%"))
        c.use { while (it.moveToNext()) out += Friend(it.getLong(0), it.getString(1), it.getString(2)) }
        return out
    }

    fun sendFriendRequest(from: Long, to: Long): Result<Unit> = runCatching {
        require(from != to) { "لا يمكنك إضافة نفسك" }
        val v = ContentValues().apply { put("from_user", from); put("to_user", to); put("status", "pending"); put("created_at", System.currentTimeMillis()) }
        writableDatabase.insertOrThrow("friend_requests", null, v)
    }

    fun getIncomingRequests(userId: Long): List<Friend> {
        val out = mutableListOf<Friend>()
        val c = readableDatabase.rawQuery("SELECT u.id,u.username,u.display_name FROM friend_requests r JOIN users u ON u.id=r.from_user WHERE r.to_user=? AND r.status='pending'", arrayOf(userId.toString()))
        c.use { while (it.moveToNext()) out += Friend(it.getLong(0), it.getString(1), it.getString(2)) }
        return out
    }

    fun acceptFriend(userId: Long, friendId: Long) {
        writableDatabase.execSQL("UPDATE friend_requests SET status='accepted' WHERE from_user=? AND to_user=? AND status='pending'", arrayOf(friendId, userId))
    }

    fun getFriends(userId: Long): List<Friend> {
        val out = mutableListOf<Friend>()
        val c = readableDatabase.rawQuery("SELECT DISTINCT u.id,u.username,u.display_name FROM friend_requests r JOIN users u ON u.id=CASE WHEN r.from_user=? THEN r.to_user ELSE r.from_user END WHERE (r.from_user=? OR r.to_user=?) AND r.status='accepted' ORDER BY u.username", arrayOf(userId.toString(), userId.toString(), userId.toString()))
        c.use { while (it.moveToNext()) out += Friend(it.getLong(0), it.getString(1), it.getString(2)) }
        return out
    }

    fun sendMessage(from: Long, to: Long, body: String): Result<Unit> = runCatching {
        require(body.isNotBlank() && body.length <= 2000) { "الرسالة فارغة أو طويلة" }
        val areFriends = readableDatabase.rawQuery("SELECT 1 FROM friend_requests WHERE status='accepted' AND ((from_user=? AND to_user=?) OR (from_user=? AND to_user=?)) LIMIT 1", arrayOf(from.toString(), to.toString(), to.toString(), from.toString())).use { it.moveToFirst() }
        require(areFriends) { "المراسلة متاحة للأصدقاء فقط" }
        val v = ContentValues().apply { put("sender_id", from); put("receiver_id", to); put("body", body.trim()); put("created_at", System.currentTimeMillis()) }
        writableDatabase.insertOrThrow("messages", null, v)
    }

    fun getMessages(userId: Long, friendId: Long): List<ChatMessage> {
        val out = mutableListOf<ChatMessage>()
        val c = readableDatabase.rawQuery("SELECT id,sender_id,body,created_at FROM messages WHERE (sender_id=? AND receiver_id=?) OR (sender_id=? AND receiver_id=?) ORDER BY created_at", arrayOf(userId.toString(), friendId.toString(), friendId.toString(), userId.toString()))
        c.use { while (it.moveToNext()) out += ChatMessage(it.getLong(0), it.getLong(1), it.getString(2), it.getLong(3)) }
        return out
    }

    fun createPost(userId: Long, body: String, imagePath: String? = null) {
        require(body.isNotBlank() || !imagePath.isNullOrBlank()) { "اكتب خبراً أو أرفق صورة" }
        require(body.length <= 1000) { "المنشور طويل جداً (الحد 1000 حرف)" }
        val v = ContentValues().apply { put("user_id", userId); put("body", body.trim()); put("image_path", imagePath); put("created_at", System.currentTimeMillis()) }
        writableDatabase.insertOrThrow("posts", null, v)
    }

    fun getPosts(userId: Long? = null): List<Post> {
        val result = mutableListOf<Post>()
        val sql = "SELECT posts.id, users.username, posts.body, posts.created_at, posts.image_path FROM posts JOIN users ON users.id=posts.user_id" + (if (userId == null) "" else " WHERE posts.user_id=?") + " ORDER BY posts.created_at DESC"
        readableDatabase.rawQuery(sql, if (userId == null) null else arrayOf(userId.toString())).use { c ->
            while (c.moveToNext()) result += Post(c.getLong(0), c.getString(1), c.getString(2), c.getLong(3), c.getString(4))
        }
        return result
    }

    fun getCommunities(userId: Long? = null): List<Community> {
        val result = mutableListOf<Community>()
        val sql = "SELECT c.id,c.name,c.description,COUNT(cm.user_id),MAX(CASE WHEN cm.user_id=? THEN 1 ELSE 0 END) FROM communities c LEFT JOIN community_members cm ON cm.community_id=c.id GROUP BY c.id ORDER BY c.name"
        readableDatabase.rawQuery(sql, arrayOf((userId ?: -1L).toString())).use { while (it.moveToNext()) result += Community(it.getLong(0), it.getString(1), it.getString(2), it.getInt(3), it.getInt(4) == 1) }
        return result
    }

    fun joinCommunity(communityId: Long, userId: Long) {
        val v = ContentValues().apply { put("community_id", communityId); put("user_id", userId); put("joined_at", System.currentTimeMillis()) }
        writableDatabase.insertWithOnConflict("community_members", null, v, SQLiteDatabase.CONFLICT_IGNORE)
    }

    private fun hashPassword(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded } finally { spec.clearPassword() }
    }
    private fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean {
        if (a.size != b.size) return false
        var diff = 0
        for (i in a.indices) diff = diff or (a[i].toInt() xor b[i].toInt())
        return diff == 0
    }
}
