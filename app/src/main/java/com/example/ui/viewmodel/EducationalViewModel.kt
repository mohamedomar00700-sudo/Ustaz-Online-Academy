package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.api.AILessonResponse
import com.example.data.api.AIQuizResponse
import com.example.data.api.AIQuizQuestion
import com.example.data.model.*
import com.example.data.repository.EducationalRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ResourceState<out T> {
    object Idle : ResourceState<Nothing>
    object Loading : ResourceState<Nothing>
    data class Success<out T>(val data: T) : ResourceState<T>
    data class Error(val message: String) : ResourceState<Nothing>
}

class EducationalViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: EducationalRepository

    // --- Modern Academy Identity and User Role Management ---
    private val _currentUser = MutableStateFlow<AcademyUser?>(null)
    val currentUser: StateFlow<AcademyUser?> = _currentUser.asStateFlow()

    val billingConfigs: StateFlow<List<BillingConfig>>
    val sessionBookings: StateFlow<List<SessionBooking>>

    private val _userNotifications = MutableStateFlow<List<InAppNotification>>(emptyList())
    val userNotifications: StateFlow<List<InAppNotification>> = _userNotifications.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = EducationalRepository(database.educationalDao())
        
        billingConfigs = repository.allBillingConfigs
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        sessionBookings = repository.allSessionBookings
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        seedDefaultBillingConfigs()

        // Start listening to live notifications when user changes
        viewModelScope.launch {
            currentUser.collect { user ->
                if (user != null) {
                    repository.getNotificationsForUser(user.email).collect { list ->
                        _userNotifications.value = list
                    }
                } else {
                    _userNotifications.value = emptyList()
                }
            }
        }
    }

    private fun seedDefaultBillingConfigs() {
        viewModelScope.launch {
            if (repository.getBillingConfigsCount() == 0) {
                repository.insertBillingConfig(BillingConfig("مصر", 150.0, "EGP", 100.0))
                repository.insertBillingConfig(BillingConfig("المملكة العربية السعودية", 60.0, "SAR", 350.0))
                repository.insertBillingConfig(BillingConfig("الإمارات العربية المتحدة", 60.0, "AED", 350.0))
                repository.insertBillingConfig(BillingConfig("الكويت", 5.0, "KWD", 400.0))
                repository.insertBillingConfig(BillingConfig("قطر", 60.0, "QAR", 350.0))
                repository.insertBillingConfig(BillingConfig("سلطنة عمان", 6.0, "OMR", 350.0))
                repository.insertBillingConfig(BillingConfig("البحرين", 6.0, "BHD", 350.0))
            }
        }
    }

    // Local data observation from Room database
    val quizScores: StateFlow<List<QuizScore>> = repository.allQuizScores
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedLessons: StateFlow<List<SavedLesson>> = repository.allSavedLessons
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studyNotes: StateFlow<List<StudyNote>> = repository.allStudyNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val academyUsers: StateFlow<List<AcademyUser>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Live Zoom Sessions list ---
    val zoomSessions: StateFlow<List<ZoomSession>> = repository.allZoomSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Message Box list ---
    val allMessages: StateFlow<List<AcademyMessage>> = repository.allMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Selection states
    private val _selectedGrade = MutableStateFlow("الثانوية العامة (الصف الثالث الثانوي)")
    val selectedGrade: StateFlow<String> = _selectedGrade.asStateFlow()

    private val _selectedSubject = MutableStateFlow("الفيزياء")
    val selectedSubject: StateFlow<String> = _selectedSubject.asStateFlow()

    private val _customTopic = MutableStateFlow("")
    val customTopic: StateFlow<String> = _customTopic.asStateFlow()

    // AI Generation states
    private val _lessonState = MutableStateFlow<ResourceState<AILessonResponse>>(ResourceState.Idle)
    val lessonState: StateFlow<ResourceState<AILessonResponse>> = _lessonState.asStateFlow()

    private val _quizState = MutableStateFlow<ResourceState<AIQuizResponse>>(ResourceState.Idle)
    val quizState: StateFlow<ResourceState<AIQuizResponse>> = _quizState.asStateFlow()

    // Active Quiz Play State
    private val _currentQuizQuestions = MutableStateFlow<List<AIQuizQuestion>>(emptyList())
    val currentQuizQuestions = _currentQuizQuestions.asStateFlow()

    private val _currentQuestionIndex = MutableStateFlow(0)
    val currentQuestionIndex: StateFlow<Int> = _currentQuestionIndex.asStateFlow()

    private val _selectedOptionIndex = MutableStateFlow<Int?>(null)
    val selectedOptionIndex: StateFlow<Int?> = _selectedOptionIndex.asStateFlow()

    private val _isAnswered = MutableStateFlow(false)
    val isAnswered: StateFlow<Boolean> = _isAnswered.asStateFlow()

    private val _quizScoreCount = MutableStateFlow(0)
    val quizScoreCount: StateFlow<Int> = _quizScoreCount.asStateFlow()

    private val _quizFinished = MutableStateFlow(false)
    val quizFinished: StateFlow<Boolean> = _quizFinished.asStateFlow()

    // Authentication Actions
    fun loginOrSignUp(name: String, email: String, desiredRole: String, grade: String, country: String = "مصر") {
        viewModelScope.launch {
            val existingUser = repository.getUserByEmail(email)
            if (existingUser != null) {
                _currentUser.value = existingUser
                // Sync UI subject grade selection with current user's profile
                if (existingUser.grade.isNotEmpty()) {
                    _selectedGrade.value = existingUser.grade
                }
            } else {
                // Determine if first user in academy - gets owner role
                val userCount = repository.getUsersCount()
                val finalRole = if (userCount == 0) "owner" else desiredRole

                val newUser = AcademyUser(
                    name = name,
                    email = email,
                    role = finalRole,
                    grade = grade,
                    country = country
                )
                repository.insertUser(newUser)
                _currentUser.value = repository.getUserByEmail(email)
                if (grade.isNotEmpty()) {
                    _selectedGrade.value = grade
                }
            }
        }
    }

    fun logout() {
        _currentUser.value = null
    }

    fun deleteAcademyUser(userId: Int) {
        viewModelScope.launch {
            repository.deleteUser(userId)
        }
    }

    fun updateUserRole(userId: Int, role: String) {
        viewModelScope.launch {
            repository.updateUserRole(userId, role)
            // Refresh current active user details if changed
            val currentMail = _currentUser.value?.email
            if (currentMail != null) {
                val updated = repository.getUserByEmail(currentMail)
                _currentUser.value = updated
            }
        }
    }

    fun updateUserAssociation(userId: Int, associatedEmail: String) {
        viewModelScope.launch {
            repository.updateUserAssociation(userId, associatedEmail)
            val currentMail = _currentUser.value?.email
            if (currentMail != null) {
                val updated = repository.getUserByEmail(currentMail)
                _currentUser.value = updated
            }
        }
    }

    // Live Zoom sessions actions
    fun scheduleZoomSession(
        topic: String,
        grade: String,
        subject: String,
        meetingId: String,
        passcode: String,
        joinUrl: String,
        startTime: String
    ) {
        viewModelScope.launch {
            val teacherName = _currentUser.value?.name ?: "الأستاذ"
            val session = ZoomSession(
                topic = topic,
                grade = grade,
                subject = subject,
                meetingId = meetingId,
                passcode = passcode,
                joinUrl = joinUrl,
                teacherName = teacherName,
                startTime = startTime,
                status = "scheduled"
            )
            repository.insertZoomSession(session)
        }
    }

    fun updateZoomStatus(id: Int, status: String) {
        viewModelScope.launch {
            repository.updateZoomStatus(id, status)
        }
    }

    fun deleteZoomSession(id: Int) {
        viewModelScope.launch {
            repository.deleteZoomSession(id)
        }
    }

    // Chat Message Transmission Action
    fun sendAcademyMessage(
        receiverEmail: String,
        messageText: String,
        attachmentUrl: String = "",
        attachmentName: String = "",
        attachmentType: String = ""
    ) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val newMessage = AcademyMessage(
                senderEmail = user.email,
                senderName = user.name,
                senderRole = user.role,
                receiverEmail = receiverEmail,
                messageText = messageText,
                attachmentUrl = attachmentUrl,
                attachmentName = attachmentName,
                attachmentType = attachmentType
            )
            repository.insertMessage(newMessage)

            // Insert system notification for the receiver
            val msgHint = if (messageText.isBlank() && attachmentType.isNotEmpty()) {
                "أرسل ملفاً مرفقاً: $attachmentName"
            } else {
                "${messageText.take(30)}${if (messageText.length > 30) "..." else ""}"
            }
            insertNotificationAndTriggerPush(
                InAppNotification(
                    title = "💬 رسالة جديدة من ${user.name}",
                    body = msgHint,
                    type = "chat",
                    associatedEmail = receiverEmail
                )
            )

            // Reward active conversation participant with 5 XP
            addXpToUserAndNotify(user.email, 5, "💬 نشاط وتفاعل", "لمشاركتك في شات الأكاديمية التفاعلي")
        }
    }

    // Selection controls
    fun selectGrade(grade: String) {
        _selectedGrade.value = grade
    }

    fun selectSubject(subject: String) {
        _selectedSubject.value = subject
    }

    fun setCustomTopic(topic: String) {
        _customTopic.value = topic
    }

    fun resetLessonState() {
        _lessonState.value = ResourceState.Idle
    }

    fun resetQuizState() {
        _quizState.value = ResourceState.Idle
        _currentQuizQuestions.value = emptyList()
        _currentQuestionIndex.value = 0
        _selectedOptionIndex.value = null
        _isAnswered.value = false
        _quizScoreCount.value = 0
        _quizFinished.value = false
    }

    fun fetchLesson(targetTopic: String) {
        if (targetTopic.isBlank()) return
        viewModelScope.launch {
            _lessonState.value = ResourceState.Loading
            try {
                val response = repository.fetchLessonFromAI(
                    grade = _selectedGrade.value,
                    subject = _selectedSubject.value,
                    topic = targetTopic
                )
                _lessonState.value = ResourceState.Success(response)
            } catch (e: Exception) {
                val errorMsg = when (e.message) {
                    "API_KEY_MISSING" -> "مفتاح الـ API الخاص بـ Gemini غير متوفر. يرجى إضافته في إعدادات التطبيق ليتم الاتصال بالأستاذ الذكي الحقيقي."
                    else -> e.localizedMessage ?: "حدث خطأ غير متوقع أثناء توليد الدرس"
                }
                _lessonState.value = ResourceState.Error(errorMsg)
            }
        }
    }

    fun fetchQuiz(targetTopic: String) {
        if (targetTopic.isBlank()) return
        viewModelScope.launch {
            _quizState.value = ResourceState.Loading
            try {
                val response = repository.fetchQuizFromAI(
                    grade = _selectedGrade.value,
                    subject = _selectedSubject.value,
                    topic = targetTopic
                )
                _quizState.value = ResourceState.Success(response)
                _currentQuizQuestions.value = response.questions
                _currentQuestionIndex.value = 0
                _selectedOptionIndex.value = null
                _isAnswered.value = false
                _quizScoreCount.value = 0
                _quizFinished.value = false
            } catch (e: Exception) {
                val errorMsg = when (e.message) {
                    "API_KEY_MISSING" -> "مفتاح الـ API الخاص بـ Gemini غير متوفر. يرجى إضافته في إعدادات التطبيق ليتم الاتصال بالأستاذ الذكي الحقيقي."
                    else -> e.localizedMessage ?: "حدث خطأ غير متوقع أثناء توليد الاختبار"
                }
                _quizState.value = ResourceState.Error(errorMsg)
            }
        }
    }

    // Active Quiz Engine actions
    fun selectQuizOption(optionIndex: Int) {
        if (_isAnswered.value) return // cannot change answer once submitted
        _selectedOptionIndex.value = optionIndex
    }

    fun submitAnswer() {
        val selected = _selectedOptionIndex.value ?: return
        if (_isAnswered.value) return
        
        _isAnswered.value = true
        val currentQuestion = _currentQuizQuestions.value.getOrNull(_currentQuestionIndex.value) ?: return
        if (selected == currentQuestion.correctIndex) {
            _quizScoreCount.value += 1
        }
    }

    fun nextQuestion(topic: String) {
        val nextIdx = _currentQuestionIndex.value + 1
        if (nextIdx < _currentQuizQuestions.value.size) {
            _currentQuestionIndex.value = nextIdx
            _selectedOptionIndex.value = null
            _isAnswered.value = false
        } else {
            // Quiz completed! Save score in local database
            _quizFinished.value = true
            viewModelScope.launch {
                val scoreCount = _quizScoreCount.value
                val totalQuestions = _currentQuizQuestions.value.size
                
                val finalScore = QuizScore(
                    grade = _selectedGrade.value,
                    subject = _selectedSubject.value,
                    topic = topic,
                    score = scoreCount,
                    total = totalQuestions
                )
                repository.insertQuizScore(finalScore)

                val user = _currentUser.value
                if (user != null) {
                    val gotAllCorrect = scoreCount == totalQuestions && totalQuestions > 0
                    val xpReward = if (gotAllCorrect) 80 else 50
                    
                    // Award XP and insert dynamic alert
                    addXpToUserAndNotify(
                        user.email,
                        xpReward,
                        "📝 اختبار موضوع: $topic",
                        "لقد أنهيت الاختبار وحصلت على $scoreCount من $totalQuestions إجابات صحيحة ($xpReward نقطة خبرة!)"
                    )
                    
                    // Increment Daily Streak
                    incrementStreak(user.email)
                }
            }
        }
    }

    // Save Summary/Lesson to Local DB Bookmarks
    fun saveAILessonToLocal(title: String, content: String) {
        viewModelScope.launch {
            repository.insertSavedLesson(
                SavedLesson(
                    grade = _selectedGrade.value,
                    subject = _selectedSubject.value,
                    title = title,
                    content = content
                )
            )
            val user = _currentUser.value
            if (user != null) {
                incrementStreak(user.email)
            }
        }
    }

    fun deleteSavedLesson(id: Int) {
        viewModelScope.launch {
            repository.deleteSavedLesson(id)
        }
    }

    // Custom notes management
    fun addStudyNote(topic: String, noteText: String) {
        if (topic.isBlank() || noteText.isBlank()) return
        viewModelScope.launch {
            repository.insertStudyNote(
                StudyNote(
                    topic = topic,
                    noteText = noteText
                )
            )
        }
    }

    fun deleteStudyNote(id: Int) {
        viewModelScope.launch {
            repository.deleteStudyNote(id)
        }
    }

    // --- Billing / Pricing Configuration Actions ---
    fun saveBillingConfig(countryKey: String, studentPrice: Double, currencyCode: String, teacherPayoutEGP: Double) {
        viewModelScope.launch {
            repository.insertBillingConfig(
                BillingConfig(
                    countryKey = countryKey,
                    studentPrice = studentPrice,
                    currencyCode = currencyCode,
                    teacherPayoutEGP = teacherPayoutEGP
                )
            )
        }
    }

    fun bookSession(
        studentEmail: String,
        studentName: String,
        studentCountry: String,
        teacherName: String,
        subject: String,
        date: String
    ) {
        viewModelScope.launch {
            val config = repository.getBillingConfigByCountry(studentCountry)
                ?: BillingConfig(studentCountry, 150.0, "EGP", 100.0) // fallback
            
            val booking = SessionBooking(
                studentEmail = studentEmail,
                studentName = studentName,
                studentCountry = studentCountry,
                teacherName = teacherName,
                subject = subject,
                date = date,
                priceCharged = config.studentPrice,
                currency = config.currencyCode,
                teacherPayoutEGP = config.teacherPayoutEGP,
                isPaidToTeacher = false,
                paymentStatus = "completed"
            )
            repository.insertSessionBooking(booking)

            // Notify Student / Parent
            insertNotificationAndTriggerPush(
                InAppNotification(
                    title = "📅 تم حجز وتأكيد حصتكِ بنجاح! 🎉",
                    body = "موعد الحصة: $date مع أستاذة $teacherName بمادة $subject. التكلفة: ${config.studentPrice} ${config.currencyCode}",
                    type = "billing",
                    associatedEmail = studentEmail
                )
            )

            // Find teacher email if possible, or broad notify
            val teacherUser = repository.allUsers.stateIn(viewModelScope).value.find { it.name == teacherName }
            val teacherEmail = teacherUser?.email ?: ""
            if (teacherEmail.isNotEmpty()) {
                insertNotificationAndTriggerPush(
                    InAppNotification(
                        title = "💰 حصة مخصصة جديدة محجوزة باسمكِ",
                        body = "حجزت الطالبة $studentName حصة لمادة: $subject بتاريخ: $date بمستحق قدره ${config.teacherPayoutEGP} ج.م",
                        type = "billing",
                        associatedEmail = teacherEmail
                    )
                )
                // Award teacher 15 XP for getting a new scheduled booking!
                addXpToUserAndNotify(teacherEmail, 15, "📅 حجز جديد", "مبروك! حجزت طالبة جديدة حصة معكِ.")
            }

            // Award student 30 XP for booking!
            addXpToUserAndNotify(studentEmail, 30, "📅 حجز حصة تعليمية", "لقد خطوتِ خطوة ممتازة للامتياز بحجز حصة رياضيات/فيزياء!")
        }
    }

    fun updateBookingPayoutStatus(id: Int, isPaid: Boolean) {
        viewModelScope.launch {
            repository.updateBookingPayoutStatus(id, isPaid)
        }
    }

    fun deleteBooking(id: Int) {
        viewModelScope.launch {
            repository.deleteBooking(id)
        }
    }

    fun addXpToUserAndNotify(email: String, xpToAdd: Int, reasonTitle: String, reasonDesc: String) {
        viewModelScope.launch {
            val user = repository.getUserByEmail(email) ?: return@launch
            val newXp = user.xp + xpToAdd
            
            // Level formula: Level = (XP / 200) + 1
            val newLevel = (newXp / 200) + 1
            val leveledUp = newLevel > user.level
            
            // Calculate League
            val newLeague = when {
                newXp >= 1200 -> "الماس الخارق 💎"
                newXp >= 600 -> "النخبة الذهبية 🥇"
                newXp >= 300 -> "المنافس الفضي 🥈"
                else -> "الصاعد البرونزي 🥉"
            }
            
            // Update user in DB
            repository.updateUserGamification(user.id, newXp, newLevel, user.streakDays, newLeague)
            
            // If logged-in user, refresh _currentUser StateFlow
            if (_currentUser.value?.email == email) {
                _currentUser.value = user.copy(
                    xp = newXp,
                    level = newLevel,
                    streakDays = user.streakDays,
                    league = newLeague
                )
            }
            
            // Insert notification about XP award!
            insertNotificationAndTriggerPush(
                InAppNotification(
                    title = "✨ حصلت على نقاط خبرة جديدة! ($reasonTitle)",
                    body = reasonDesc + " (+ $xpToAdd نقطة خبرة XP 🏆)",
                    type = "gamification",
                    associatedEmail = email
                )
            )
            
            // If leveled up, trigger double celebration alert!
            if (leveledUp) {
                insertNotificationAndTriggerPush(
                    InAppNotification(
                        title = "🎉 مبارك الارتقاء لـ المستوى الجديد ($newLevel)! 🎉",
                        body = "أنت مميز ومثابر وسريع التعلم في أكاديمية أستاذ أونلاين!",
                        type = "gamification",
                        associatedEmail = email
                    )
                )
            }
        }
    }

    fun updateUserAvatar(avatarId: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.updateUserAvatar(user.id, avatarId)
            _currentUser.value = _currentUser.value?.copy(avatarId = avatarId)
        }
    }

    fun markNotificationAsRead(id: Int) {
        viewModelScope.launch {
            repository.markNotificationAsRead(id)
        }
    }

    fun clearUserNotifications() {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            repository.clearNotificationsForUser(user.email)
        }
    }

    // Checking count down zoom reminders (simulate 10 minutes check)
    fun simulateZoomTenMinutesReminders() {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            insertNotificationAndTriggerPush(
                InAppNotification(
                    title = "🔔 تذكير مهم: حصتك المباشرة ستبدأ بعد 10 دقائق!",
                    body = "تأهب للانضمام إلى منصة زووم مع أستاذتك المتميزة لحضور الحصة المباشرة. بالتوفيق والنجاح مسبقاً! 📱💻",
                    type = "zoom",
                    associatedEmail = user.email
                )
            )
        }
    }

    fun incrementStreak(email: String) {
        viewModelScope.launch {
            val user = repository.getUserByEmail(email) ?: return@launch
            val newStreak = user.streakDays + 1
            repository.updateUserGamification(user.id, user.xp, user.level, newStreak, user.league)
            if (_currentUser.value?.email == email) {
                _currentUser.value = _currentUser.value?.copy(streakDays = newStreak)
            }
            // Also award a small bonus XP as motivation
            addXpToUserAndNotify(
                email = email,
                xpToAdd = 20,
                reasonTitle = "🔥 شعلة التعلم اليومي!",
                reasonDesc = "حافظت على استمرارية طلب العلم وزادت سلسلة نشاطك إلى $newStreak أيام متتالية!"
            )
        }
    }

    fun reactToMessage(message: AcademyMessage, emoji: String, userEmail: String) {
        viewModelScope.launch {
            val currentReactions = message.reactions
            val reactionList = if (currentReactions.isBlank()) {
                mutableListOf()
            } else {
                currentReactions.split("|").toMutableList()
            }
            
            // Remove previous reactions from this user
            reactionList.removeAll { it.startsWith("$userEmail:") }
            
            // Add new reaction
            reactionList.add("$userEmail:$emoji")
            
            val updatedReactions = reactionList.joinToString("|")
            val updatedMessage = message.copy(reactions = updatedReactions)
            repository.insertMessage(updatedMessage)
        }
    }

    fun insertNotificationAndTriggerPush(notification: InAppNotification) {
        viewModelScope.launch {
            repository.insertNotification(notification)
            try {
                com.example.util.NotificationHelper.showPushNotification(
                    getApplication(),
                    notification.title,
                    notification.body
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}

class EducationalViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(EducationalViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return EducationalViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
