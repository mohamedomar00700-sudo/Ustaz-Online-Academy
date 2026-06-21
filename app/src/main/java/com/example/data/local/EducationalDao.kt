package com.example.data.local

import androidx.room.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface EducationalDao {
    @Query("SELECT * FROM quiz_scores ORDER BY timestamp DESC")
    fun getAllQuizScores(): Flow<List<QuizScore>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizScore(score: QuizScore)

    @Query("SELECT * FROM saved_lessons ORDER BY timestamp DESC")
    fun getAllSavedLessons(): Flow<List<SavedLesson>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedLesson(lesson: SavedLesson)

    @Query("DELETE FROM saved_lessons WHERE id = :id")
    suspend fun deleteSavedLesson(id: Int)

    @Query("SELECT * FROM study_notes ORDER BY timestamp DESC")
    fun getAllStudyNotes(): Flow<List<StudyNote>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyNote(note: StudyNote)

    @Query("DELETE FROM study_notes WHERE id = :id")
    suspend fun deleteStudyNote(id: Int)

    // --- Users Table operations ---
    @Query("SELECT * FROM academy_users ORDER BY createdAt DESC")
    fun getAllUsers(): Flow<List<AcademyUser>>

    @Query("SELECT * FROM academy_users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): AcademyUser?

    @Query("SELECT COUNT(*) FROM academy_users")
    suspend fun getUsersCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: AcademyUser)

    @Query("UPDATE academy_users SET role = :role WHERE id = :id")
    suspend fun updateUserRole(id: Int, role: String)

    @Query("UPDATE academy_users SET associatedEmail = :associatedEmail WHERE id = :id")
    suspend fun updateUserAssociation(id: Int, associatedEmail: String)

    @Query("DELETE FROM academy_users WHERE id = :id")
    suspend fun deleteUser(id: Int)

    // --- Zoom Sessions operations ---
    @Query("SELECT * FROM zoom_sessions ORDER BY id DESC")
    fun getAllZoomSessions(): Flow<List<ZoomSession>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertZoomSession(session: ZoomSession)

    @Query("UPDATE zoom_sessions SET status = :status WHERE id = :id")
    suspend fun updateZoomStatus(id: Int, status: String)

    @Query("DELETE FROM zoom_sessions WHERE id = :id")
    suspend fun deleteZoomSession(id: Int)

    // --- Real-time Academy Chat operations ---
    @Query("SELECT * FROM academy_messages WHERE (senderEmail = :email1 AND receiverEmail = :email2) OR (senderEmail = :email2 AND receiverEmail = :email1) ORDER BY timestamp ASC")
    fun getMessagesBetween(email1: String, email2: String): Flow<List<AcademyMessage>>

    @Query("SELECT * FROM academy_messages ORDER BY timestamp ASC")
    fun getAllMessages(): Flow<List<AcademyMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: AcademyMessage)

    // --- Billing Config operations ---
    @Query("SELECT * FROM billing_configs")
    fun getAllBillingConfigs(): Flow<List<BillingConfig>>

    @Query("SELECT * FROM billing_configs WHERE countryKey = :countryKey LIMIT 1")
    suspend fun getBillingConfigByCountry(countryKey: String): BillingConfig?

    @Query("SELECT COUNT(*) FROM billing_configs")
    suspend fun getBillingConfigsCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBillingConfig(config: BillingConfig)

    // --- Session Booking operations ---
    @Query("SELECT * FROM session_bookings ORDER BY timestamp DESC")
    fun getAllSessionBookings(): Flow<List<SessionBooking>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessionBooking(booking: SessionBooking)

    @Query("UPDATE session_bookings SET isPaidToTeacher = :isPaid WHERE id = :id")
    suspend fun updateBookingPayoutStatus(id: Int, isPaid: Boolean)

    @Query("DELETE FROM session_bookings WHERE id = :id")
    suspend fun deleteBooking(id: Int)

    // --- In-App Notifications ---
    @Query("SELECT * FROM in_app_notifications WHERE associatedEmail = :email OR associatedEmail = '' ORDER BY timestamp DESC")
    fun getNotificationsForUser(email: String): Flow<List<InAppNotification>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: InAppNotification)

    @Query("UPDATE in_app_notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationAsRead(id: Int)

    @Query("DELETE FROM in_app_notifications WHERE associatedEmail = :email")
    suspend fun clearNotificationsForUser(email: String)

    // --- User Gamification Updates ---
    @Query("UPDATE academy_users SET xp = :xp, level = :level, streakDays = :streakDays, league = :league WHERE id = :id")
    suspend fun updateUserGamification(id: Int, xp: Int, level: Int, streakDays: Int, league: String)

    @Query("UPDATE academy_users SET avatarId = :avatarId WHERE id = :id")
    suspend fun updateUserAvatar(id: Int, avatarId: String)
}
