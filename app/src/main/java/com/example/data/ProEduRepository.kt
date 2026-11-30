package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class ProEduRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> observeSubcollection(
        uid: String,
        subcollection: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid) { "Authenticated user mismatch" }
        val path = "users/$uid/$subcollection"
        emitAll(
            userDoc(uid).collection(subcollection)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- Profile & Regional Settings ---
    fun observeUserProfile(uid: String): Flow<UserDeviceProfile?> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid)
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            UserDeviceProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfileExists(displayName: String?, email: String?): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName?.take(120),
                    "email" to email?.take(160),
                    "wallpaperId" to "aurora",
                    "country" to "Australia",
                    "locale" to "Sydney - AUS",
                    "language" to "English (United States)",
                    "timeZoneId" to "Australia/Sydney",
                    "dateFormat" to "MM/DD/YYYY",
                    "use24Hour" to false,
                    "currencyCode" to "USD",
                    "tempUnit" to "Fahrenheit",
                    "measurementSystem" to "AUS customary units",
                    "numberFormat" to "1,234.56",
                    "soundEnabled" to true,
                    "darkMode" to true,
                    "frameMode" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(fields: Map<String, Any>): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val sanitized = fields.toMutableMap().apply {
                remove("userId")
                remove("id")
                remove("createdAt")
                this["updatedAt"] = FieldValue.serverTimestamp()
            }
            ref.update(sanitized).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Notes ---
    fun observeNotes(uid: String): Flow<List<NoteItem>> =
        observeSubcollection(uid, "notes", NoteItem::class.java)

    suspend fun saveNote(
        noteId: String?,
        title: String,
        content: String,
        category: String,
        pinned: Boolean
    ): Result<String> {
        var path = "users/notes"
        return try {
            val uid = requireUserId()
            val safeTitle = title.trim().take(200)
            val safeContent = content.take(20000)
            val safeCategory = category.trim().ifBlank { "General" }.take(40)
            val col = userDoc(uid).collection("notes")
            if (noteId.isNullOrBlank()) {
                val docRef = col.document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to safeTitle,
                        "content" to safeContent,
                        "category" to safeCategory,
                        "pinned" to pinned,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(docRef.id)
            } else {
                val docRef = col.document(noteId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "title" to safeTitle,
                        "content" to safeContent,
                        "category" to safeCategory,
                        "pinned" to pinned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(noteId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (noteId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> = deleteSubDoc("notes", noteId)

    // --- Contacts ---
    fun observeContacts(uid: String): Flow<List<ContactItem>> =
        observeSubcollection(uid, "contacts", ContactItem::class.java)

    suspend fun saveContact(
        contactId: String?,
        name: String,
        phone: String,
        email: String,
        company: String,
        favorite: Boolean,
        notes: String
    ): Result<Unit> {
        var path = "users/contacts"
        return try {
            val uid = requireUserId()
            val safeName = name.trim().take(120)
            val safePhone = phone.trim().take(40)
            require(safeName.isNotBlank()) { "Contact name is required" }
            require(safePhone.isNotBlank()) { "Phone number is required" }
            val col = userDoc(uid).collection("contacts")
            if (contactId.isNullOrBlank()) {
                val docRef = col.document()
                path = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "name" to safeName,
                    "phone" to safePhone,
                    "email" to email.trim().take(160),
                    "company" to company.trim().take(120),
                    "favorite" to favorite,
                    "notes" to notes.trim().take(1000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val docRef = col.document(contactId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "name" to safeName,
                        "phone" to safePhone,
                        "email" to email.trim().take(160),
                        "company" to company.trim().take(120),
                        "favorite" to favorite,
                        "notes" to notes.trim().take(1000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (contactId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleContactFavorite(contactId: String, favorite: Boolean): Result<Unit> {
        var path = "users/contacts/$contactId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("contacts").document(contactId)
            path = ref.path
            ref.update(mapOf("favorite" to favorite, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteContact(contactId: String): Result<Unit> = deleteSubDoc("contacts", contactId)

    // --- Bookmarks & Installed Web Apps ---
    fun observeBookmarks(uid: String): Flow<List<BookmarkItem>> =
        observeSubcollection(uid, "bookmarks", BookmarkItem::class.java)

    suspend fun addBookmark(
        title: String,
        url: String,
        folder: String = "Bookmarks",
        pinnedToHome: Boolean = false
    ): Result<Unit> {
        var path = "users/bookmarks"
        return try {
            val uid = requireUserId()
            val safeTitle = title.trim().ifBlank { url.trim() }.take(200)
            val safeUrl = url.trim().take(1000)
            require(safeUrl.isNotBlank()) { "URL cannot be empty" }
            val ref = userDoc(uid).collection("bookmarks").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "url" to safeUrl,
                    "folder" to folder.trim().ifBlank { "Bookmarks" }.take(60),
                    "pinnedToHome" to pinnedToHome,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBookmark(bookmarkId: String): Result<Unit> = deleteSubDoc("bookmarks", bookmarkId)

    // --- Calculator History ---
    fun observeCalcHistory(uid: String): Flow<List<CalcHistoryItem>> =
        observeSubcollection(uid, "calc_history", CalcHistoryItem::class.java)

    suspend fun addCalcHistory(expression: String, result: String, scientific: Boolean): Result<Unit> {
        var path = "users/calc_history"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("calc_history").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "expression" to expression.trim().take(400),
                    "result" to result.trim().take(120),
                    "mode" to if (scientific) "SCIENTIFIC" else "STANDARD",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCalcHistory(entryId: String): Result<Unit> = deleteSubDoc("calc_history", entryId)

    // --- Calendar Events ---
    fun observeEvents(uid: String): Flow<List<CalendarEventItem>> =
        observeSubcollection(uid, "events", CalendarEventItem::class.java)

    suspend fun addCalendarEvent(
        title: String,
        dateIso: String,
        timeLabel: String,
        description: String,
        reminderMinutes: Int
    ): Result<Unit> {
        var path = "users/events"
        return try {
            val uid = requireUserId()
            require(title.isNotBlank()) { "Event title is required" }
            require(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateIso)) { "Invalid date ISO" }
            val ref = userDoc(uid).collection("events").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().take(200),
                    "dateIso" to dateIso,
                    "timeLabel" to timeLabel.trim().ifBlank { "09:00 AM" }.take(30),
                    "description" to description.trim().take(2000),
                    "reminderMinutes" to reminderMinutes.coerceIn(0, 10080),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCalendarEvent(eventId: String): Result<Unit> = deleteSubDoc("events", eventId)

    // --- Clock Alarms ---
    fun observeAlarms(uid: String): Flow<List<AlarmItem>> =
        observeSubcollection(uid, "alarms", AlarmItem::class.java)

    suspend fun addAlarm(hour: Int, minute: Int, label: String): Result<Unit> {
        var path = "users/alarms"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("alarms").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "hour" to hour.coerceIn(0, 23),
                    "minute" to minute.coerceIn(0, 59),
                    "label" to label.trim().take(100),
                    "enabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleAlarm(alarmId: String, enabled: Boolean): Result<Unit> {
        var path = "users/alarms/$alarmId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("alarms").document(alarmId)
            path = ref.path
            ref.update(mapOf("enabled" to enabled, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAlarm(alarmId: String): Result<Unit> = deleteSubDoc("alarms", alarmId)

    // --- Virtual Files ---
    fun observeFiles(uid: String): Flow<List<VirtualFileItem>> =
        observeSubcollection(uid, "files", VirtualFileItem::class.java)

    suspend fun createVirtualFile(
        name: String,
        folderPath: String,
        isFolder: Boolean,
        mimeType: String,
        contentText: String
    ): Result<Unit> {
        var path = "users/files"
        return try {
            val uid = requireUserId()
            val safeName = name.trim().take(180)
            require(safeName.isNotBlank()) { "Name cannot be empty" }
            val safeFolder = folderPath.ifBlank { "/" }.take(400)
            val safeContent = contentText.take(50000)
            val ref = userDoc(uid).collection("files").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to safeName,
                    "folderPath" to safeFolder,
                    "entryType" to if (isFolder) "FOLDER" else "FILE",
                    "mimeType" to mimeType.ifBlank { "text/plain" }.take(120),
                    "sizeBytes" to if (isFolder) 0 else safeContent.toByteArray().size,
                    "contentText" to safeContent,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun renameVirtualFile(fileId: String, newName: String): Result<Unit> {
        var path = "users/files/$fileId"
        return try {
            val uid = requireUserId()
            val safeName = newName.trim().take(180)
            require(safeName.isNotBlank()) { "File name required" }
            val ref = userDoc(uid).collection("files").document(fileId)
            path = ref.path
            ref.update(mapOf("name" to safeName, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVirtualFile(fileId: String): Result<Unit> = deleteSubDoc("files", fileId)

    // --- Call Logs & Messages ---
    fun observeCallLogs(uid: String): Flow<List<CallLogItem>> =
        observeSubcollection(uid, "call_logs", CallLogItem::class.java)

    suspend fun addCallLog(contactName: String, phoneNumber: String, durationSec: Int = 0): Result<Unit> {
        var path = "users/call_logs"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("call_logs").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "contactName" to contactName.trim().ifBlank { phoneNumber.trim() }.take(120),
                    "phoneNumber" to phoneNumber.trim().take(40),
                    "direction" to "OUTGOING",
                    "durationSec" to durationSec.coerceIn(0, 86400),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeMessages(uid: String): Flow<List<MessageItem>> =
        observeSubcollection(uid, "messages", MessageItem::class.java)

    suspend fun sendMessage(
        recipientName: String,
        recipientAddress: String,
        body: String,
        channel: String = "SMS_SIM",
        subject: String = ""
    ): Result<Unit> {
        var path = "users/messages"
        return try {
            val uid = requireUserId()
            val cleanAddr = recipientAddress.trim().take(160)
            val cleanBody = body.trim().take(10000)
            require(cleanAddr.isNotBlank() && cleanBody.isNotBlank()) { "Recipient and message body are required" }
            val threadKey = "${channel.lowercase()}_${cleanAddr.lowercase().replace(Regex("[^a-z0-9]"), "")}".take(160)
            val ref = userDoc(uid).collection("messages").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "threadKey" to threadKey,
                "recipientName" to recipientName.trim().ifBlank { cleanAddr }.take(120),
                "recipientAddress" to cleanAddr,
                "subject" to subject.trim().take(200),
                "body" to cleanBody,
                "channel" to if (channel == "APP_MAIL") "APP_MAIL" else "SMS_SIM",
                "outgoing" to true,
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(messageId: String): Result<Unit> = deleteSubDoc("messages", messageId)

    // --- Backup Export ---
    suspend fun exportBackupJson(
        profile: UserDeviceProfile,
        notes: List<NoteItem>,
        contacts: List<ContactItem>,
        bookmarks: List<BookmarkItem>,
        events: List<CalendarEventItem>
    ): String {
        val root = JSONObject()
        root.put("exportedAt", System.currentTimeMillis())
        root.put("developer", "Pro Edu")
        root.put("profile", JSONObject().apply {
            put("country", profile.country)
            put("locale", profile.locale)
            put("timeZoneId", profile.timeZoneId)
            put("wallpaperId", profile.wallpaperId)
            put("currencyCode", profile.currencyCode)
        })
        root.put("notesCount", notes.size)
        root.put("contactsCount", contacts.size)
        root.put("bookmarksCount", bookmarks.size)
        root.put("eventsCount", events.size)
        root.put("notes", JSONArray(notes.map { n ->
            JSONObject().apply {
                put("title", n.title)
                put("content", n.content)
                put("category", n.category)
            }
        }))
        root.put("contacts", JSONArray(contacts.map { c ->
            JSONObject().apply {
                put("name", c.name)
                put("phone", c.phone)
                put("email", c.email)
            }
        }))
        return root.toString(2)
    }

    private suspend fun deleteSubDoc(subcollection: String, docId: String): Result<Unit> {
        var path = "users/$subcollection/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank())
            val ref = userDoc(uid).collection(subcollection).document(docId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
