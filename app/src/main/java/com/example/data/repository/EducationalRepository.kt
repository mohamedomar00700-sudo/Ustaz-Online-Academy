package com.example.data.repository

import android.util.Log
import com.example.BuildConfig
import com.example.data.local.EducationalDao
import com.example.data.api.RetrofitClient
import com.example.data.api.GenerateContentRequest
import com.example.data.api.Content
import com.example.data.api.Part
import com.example.data.api.GenerationConfig
import com.example.data.api.AILessonResponse
import com.example.data.api.AIQuizResponse
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class EducationalRepository(private val dao: EducationalDao) {

    val allQuizScores: Flow<List<QuizScore>> = dao.getAllQuizScores()
    val allSavedLessons: Flow<List<SavedLesson>> = dao.getAllSavedLessons()
    val allStudyNotes: Flow<List<StudyNote>> = dao.getAllStudyNotes()

    // --- Users Table operations ---
    val allUsers: Flow<List<AcademyUser>> = dao.getAllUsers()

    suspend fun getUserByEmail(email: String): AcademyUser? = withContext(Dispatchers.IO) {
        dao.getUserByEmail(email)
    }

    suspend fun getUsersCount(): Int = withContext(Dispatchers.IO) {
        dao.getUsersCount()
    }

    suspend fun insertUser(user: AcademyUser) = withContext(Dispatchers.IO) {
        dao.insertUser(user)
    }

    suspend fun updateUserRole(id: Int, role: String) = withContext(Dispatchers.IO) {
        dao.updateUserRole(id, role)
    }

    suspend fun updateUserAssociation(id: Int, associatedEmail: String) = withContext(Dispatchers.IO) {
        dao.updateUserAssociation(id, associatedEmail)
    }

    suspend fun deleteUser(id: Int) = withContext(Dispatchers.IO) {
        dao.deleteUser(id)
    }

    // --- Zoom Sessions ---
    val allZoomSessions: Flow<List<ZoomSession>> = dao.getAllZoomSessions()

    suspend fun insertZoomSession(session: ZoomSession) = withContext(Dispatchers.IO) {
        dao.insertZoomSession(session)
    }

    suspend fun updateZoomStatus(id: Int, status: String) = withContext(Dispatchers.IO) {
        dao.updateZoomStatus(id, status)
    }

    suspend fun deleteZoomSession(id: Int) = withContext(Dispatchers.IO) {
        dao.deleteZoomSession(id)
    }

    // --- Academy Message System ---
    val allMessages: Flow<List<AcademyMessage>> = dao.getAllMessages()

    fun getMessagesBetween(email1: String, email2: String): Flow<List<AcademyMessage>> {
        return dao.getMessagesBetween(email1, email2)
    }

    suspend fun insertMessage(message: AcademyMessage) = withContext(Dispatchers.IO) {
        // Enforce the Anti-Cheating and Anti-Communication Leak Filter!
        val filterResult = ChatFilter.filterAndCheck(message.messageText)
        val filteredMsg = message.copy(
            messageText = filterResult.filteredText,
            isBlocked = filterResult.isBlocked
        )
        dao.insertMessage(filteredMsg)
    }

    // --- Core Educational methods ---
    suspend fun insertQuizScore(score: QuizScore) = withContext(Dispatchers.IO) {
        dao.insertQuizScore(score)
    }

    suspend fun insertSavedLesson(lesson: SavedLesson) = withContext(Dispatchers.IO) {
        dao.insertSavedLesson(lesson)
    }

    suspend fun deleteSavedLesson(id: Int) = withContext(Dispatchers.IO) {
        dao.deleteSavedLesson(id)
    }

    suspend fun insertStudyNote(note: StudyNote) = withContext(Dispatchers.IO) {
        dao.insertStudyNote(note)
    }

    suspend fun deleteStudyNote(id: Int) = withContext(Dispatchers.IO) {
        dao.deleteStudyNote(id)
    }

    suspend fun fetchLessonFromAI(grade: String, subject: String, topic: String): AILessonResponse = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            // Local fallback
            return@withContext com.example.data.local.LocalCurriculumData.getLocalLesson(subject, topic)
                ?: throw Exception("لم نتمكن من العثور على الدرس محلياً، يرجى كتابة اسم موضوع حقيقي أو تفعيل الإنترنت ومفتاح غيميني.")
        }

        val prompt = """
            قم بإنشاء شرح تفصيلي وعميق جداً لدرس تعليمي باللغة العربية الفصحى المناسبة للطلاب مخصص لـ:
            المرحلة/الصف الدراسي: $grade
            المادة التعليمية: $subject
            الموضوع أو الدرس: $topic
            
            أريد الشرح منسقاً ومنظماً بصيغة JSON متوافقة تماماً مع هذا الهيكل:
            {
              "title": "عنوان الدرس المناسب والواضح وبليغ",
              "introduction": "مقدمة شيقة تجذب انتباه الطالب للدرس وتشرح أهمية الموضوع في الحياة العملية",
              "sections": [
                {
                  "heading": "العنوان الجانبي للقسم الأول (مثلاً الشرح الأساسي)",
                  "body": "التفصيل الكامل والدقيق بأسلوب تعليمي شيق وممتع ومفهوم مدعم بأمثلة شارحة"
                },
                {
                  "heading": "العنوان الجانبي للقسم الثاني (مثلاً تفاصيل أخرى أو تطبيق عملي)",
                  "body": "تفاصيل إضافية هامة لفهم واستيعاب الدرس مع الربط بالواقع أو قوانين للمادة"
                }
              ],
              "summary": "ملخص الدرس في نقاط واضحة ومباشرة تساعد على الحفظ والفهم السريع",
              "studyTips": [
                "نصيحة ذهبية لاستذكار هذا الدرس بذكاء",
                "علاقة هذا الدرس بدروس أخرى أو تلميحة للامتحان"
              ]
            }
            تأكد من أن النتيجة تكون عبارة عن JSON صالح فقط دون أي تعليقات خارجية أو نصوص خارج أقواس الـ JSON.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.7f
            ),
            systemInstruction = Content(parts = listOf(Part(text = "أنت أستاذ مصري وعربي خبير فذ، تشرح الدروس التعليمية بتبسيط عميق وأسلوب شيق وجذاب للغاية وتحرص على دقة البيانات وجودتها التامة.")))
        )

        val response = RetrofitClient.service.generateContent(apiKey, request)
        val textResponse = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            ?: throw Exception("لم نتمكن من الحصول على رد من الأستاذ الذكي")

        Log.d("EducationalRepository", "AI Lesson Response: $textResponse")

        val adapter = RetrofitClient.moshiInstance.adapter(AILessonResponse::class.java)
        adapter.fromJson(textResponse) ?: throw Exception("فشل في تفكيك معلومات الدرس من الذكاء الاصطناعي")
    }

    suspend fun fetchQuizFromAI(grade: String, subject: String, topic: String): AIQuizResponse = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            // Local fallback
            return@withContext com.example.data.local.LocalCurriculumData.getLocalQuiz(subject, topic)
        }

        val prompt = """
            قم بإنشاء اختبار تحديد مستوى تفاعلي ذكي مكون من 4 إلى 5 أسئلة اختيار من متعدد (MCQ) باللغة العربية مخصص لـ:
            المرحلة/الصف الدراسي: $grade
            المادة التعليمية: $subject
            الموضوع أو الدرس: $topic
            
            أريد الاختبار منسقاً ومنظماً بصيغة JSON متوافقة تماماً مع هذا الهيكل:
            {
              "questions": [
                {
                  "questionText": "نص السؤال التعليمي العالي الجودة الذي يقيس الفهم العميق وليس البصم فقط",
                  "options": ["الخيار الأول", "الخيار الثاني", "الخيار الثالث", "الخيار الرابع"],
                  "correctIndex": 0,
                  "explanation": "شرح تعليمي وافٍ ومبسط وممتاز يشرح بالتفصيل للمخطئ والمصيب لماذا الخيار المختار هو الصحيح لتعم الفائدة العلمية."
                }
              ]
            }
            تأكد من أن correctIndex يعبر عن الترتيب الصحيح للخيار الصحيح في قائمة الخيارات (0 تعني الخيار الأول، 1 تعني الثاني، وهكذا).
            تأكد من أن النتيجة تكون عبارة عن JSON صالح فقط دون أي نصوص خارجية تسبق أو تلي كود الـ JSON.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.8f
            ),
            systemInstruction = Content(parts = listOf(Part(text = "أنت معد اختبارات تعليمية محترف للوزارة والمدارس، تضع الأسئلة بذكاء لقياس الفهم الحقيقي وتكتب تفسيرات تدريسية رائعة وواضحة.")))
        )

        val response = RetrofitClient.service.generateContent(apiKey, request)
        val textResponse = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            ?: throw Exception("لم نتمكن من الحصول على رد من الأستاذ الذكي")

        Log.d("EducationalRepository", "AI Quiz Response: $textResponse")

        val adapter = RetrofitClient.moshiInstance.adapter(AIQuizResponse::class.java)
        adapter.fromJson(textResponse) ?: throw Exception("فشل في تفكيك الأسئلة من الذكاء الاصطناعي")
    }

    // --- Billing and Booking Repositories ---
    val allBillingConfigs: Flow<List<BillingConfig>> = dao.getAllBillingConfigs()
    val allSessionBookings: Flow<List<SessionBooking>> = dao.getAllSessionBookings()

    suspend fun getBillingConfigByCountry(countryKey: String): BillingConfig? = withContext(Dispatchers.IO) {
        dao.getBillingConfigByCountry(countryKey)
    }

    suspend fun getBillingConfigsCount(): Int = withContext(Dispatchers.IO) {
        dao.getBillingConfigsCount()
    }

    suspend fun insertBillingConfig(config: BillingConfig) = withContext(Dispatchers.IO) {
        dao.insertBillingConfig(config)
    }

    suspend fun insertSessionBooking(booking: SessionBooking) = withContext(Dispatchers.IO) {
        dao.insertSessionBooking(booking)
    }

    suspend fun updateBookingPayoutStatus(id: Int, isPaid: Boolean) = withContext(Dispatchers.IO) {
        dao.updateBookingPayoutStatus(id, isPaid)
    }

    suspend fun deleteBooking(id: Int) = withContext(Dispatchers.IO) {
        dao.deleteBooking(id)
    }

    // --- In-App Notifications ---
    fun getNotificationsForUser(email: String): Flow<List<InAppNotification>> {
        return dao.getNotificationsForUser(email)
    }

    suspend fun insertNotification(notification: InAppNotification) = withContext(Dispatchers.IO) {
        dao.insertNotification(notification)
    }

    suspend fun markNotificationAsRead(id: Int) = withContext(Dispatchers.IO) {
        dao.markNotificationAsRead(id)
    }

    suspend fun clearNotificationsForUser(email: String) = withContext(Dispatchers.IO) {
        dao.clearNotificationsForUser(email)
    }

    // --- Users Gamification ---
    suspend fun updateUserGamification(id: Int, xp: Int, level: Int, streakDays: Int, league: String) = withContext(Dispatchers.IO) {
        dao.updateUserGamification(id, xp, level, streakDays, league)
    }

    suspend fun updateUserAvatar(id: Int, avatarId: String) = withContext(Dispatchers.IO) {
        dao.updateUserAvatar(id, avatarId)
    }
}
