package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "quiz_scores")
data class QuizScore(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val grade: String,
    val subject: String,
    val topic: String,
    val score: Int,
    val total: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_lessons")
data class SavedLesson(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val grade: String,
    val subject: String,
    val title: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_notes")
data class StudyNote(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val topic: String,
    val noteText: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "academy_users")
data class AcademyUser(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val email: String,
    val role: String, // owner, supervisor, teacher, student, parent
    val associatedEmail: String = "", // parent links to student email, student/teacher assignment links
    val grade: String = "", // for student/parent
    val country: String = "مصر", // مصر، السعودية، الإمارات، الكويت، قطر، عمان، البحرين
    val xp: Int = 120, // default starter XP
    val level: Int = 1,
    val streakDays: Int = 1,
    val league: String = "البرونزية", // البرونزية، الفضية، الذهبية، الماس الخارق
    val avatarId: String = "avatar_1", // avatar representation
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "in_app_notifications")
data class InAppNotification(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val body: String,
    val type: String, // "zoom", "chat", "gamification", "billing"
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val associatedEmail: String // Whomever is receiving it (empty means all)
)

@Entity(tableName = "billing_configs")
data class BillingConfig(
    @PrimaryKey val countryKey: String, // "مصر", "المملكة العربية السعودية", "الإمارات العربية المتحدة", "الكويت", "قطر", "سلطنة عمان", "البحرين"
    val studentPrice: Double,
    val currencyCode: String, // "EGP", "SAR", "AED", "KWD", "QAR", "OMR", "BHD"
    val teacherPayoutEGP: Double
)

@Entity(tableName = "session_bookings")
data class SessionBooking(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val studentEmail: String,
    val studentName: String,
    val studentCountry: String,
    val teacherName: String,
    val subject: String,
    val date: String,
    val priceCharged: Double,
    val currency: String,
    val teacherPayoutEGP: Double,
    val isPaidToTeacher: Boolean = false,
    val paymentStatus: String = "completed", // "pending", "completed"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "zoom_sessions")
data class ZoomSession(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val topic: String,
    val grade: String,
    val subject: String,
    val meetingId: String,
    val passcode: String,
    val joinUrl: String,
    val teacherName: String,
    val startTime: String,
    val status: String = "scheduled" // "scheduled", "live", "ended"
)

@Entity(tableName = "academy_messages")
data class AcademyMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val senderEmail: String,
    val senderName: String,
    val senderRole: String,
    val receiverEmail: String,
    val messageText: String,
    val attachmentUrl: String = "", // file picker URI or path
    val attachmentName: String = "", // display name
    val attachmentType: String = "", // "image", "document", "voice"
    val timestamp: Long = System.currentTimeMillis(),
    val isBlocked: Boolean = false,
    val reactions: String = "" // format: "user1:👍|user2:❤️"
)
