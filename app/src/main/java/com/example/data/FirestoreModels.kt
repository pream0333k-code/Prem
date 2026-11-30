package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserDeviceProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val wallpaperId: String = "aurora",
    val country: String = "Australia",
    val locale: String = "Sydney - AUS",
    val language: String = "English (United States)",
    val timeZoneId: String = "Australia/Sydney",
    val dateFormat: String = "MM/DD/YYYY",
    val use24Hour: Boolean = false,
    val currencyCode: String = "USD",
    val tempUnit: String = "Fahrenheit",
    val measurementSystem: String = "AUS customary units",
    val numberFormat: String = "1,234.56",
    val soundEnabled: Boolean = true,
    val darkMode: Boolean = true,
    val frameMode: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NoteItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = "General",
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContactItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val company: String = "",
    val favorite: Boolean = false,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookmarkItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val url: String = "",
    val folder: String = "Bookmarks",
    val pinnedToHome: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CalcHistoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val expression: String = "",
    val result: String = "",
    val mode: String = "STANDARD",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CalendarEventItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val dateIso: String = "",
    val timeLabel: String = "09:00 AM",
    val description: String = "",
    val reminderMinutes: Long = 15L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AlarmItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val hour: Long = 7L,
    val minute: Long = 0L,
    val label: String = "",
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VirtualFileItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val folderPath: String = "/Documents",
    val entryType: String = "FILE",
    val mimeType: String = "text/plain",
    val sizeBytes: Long = 0L,
    val contentText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallLogItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val contactName: String = "",
    val phoneNumber: String = "",
    val direction: String = "OUTGOING",
    val durationSec: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MessageItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val threadKey: String = "",
    val recipientName: String = "",
    val recipientAddress: String = "",
    val subject: String = "",
    val body: String = "",
    val channel: String = "SMS_SIM",
    val outgoing: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)
