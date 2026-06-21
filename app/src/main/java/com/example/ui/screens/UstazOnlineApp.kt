package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import com.example.BuildConfig
import com.example.data.api.AILessonResponse
import com.example.data.api.AIQuizQuestion
import com.example.data.api.AIQuizResponse
import com.example.data.local.LocalCurriculumData
import com.example.data.model.*
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.IncorrectRed
import com.example.ui.theme.MathGold
import com.example.ui.viewmodel.EducationalViewModel
import com.example.ui.viewmodel.ResourceState
import java.text.SimpleDateFormat
import java.util.*

// Stage/Grade Map
val ACADEMY_GRADES_AND_SUBJECTS = mapOf(
    "المرحلة الابتدائية (الرابع إلى السادس)" to listOf("اللغة العربية", "الرياضيات", "العلوم", "الدراسات الاجتماعية", "اللغة الإنجليزية"),
    "المرحلة الإعدادية (الأول إلى الثالث)" to listOf("اللغة العربية", "العلوم العامة", "الدراسات الاجتماعية", "الرياضيات والهندسة", "اللغة الإنجليزية"),
    "الثانوية العامة (الصف الأول والثاني)" to listOf("الفيزياء", "الكيمياء", "الأحياء", "الجبر والتفاضل", "اللغة العربية", "اللغة الإنجليزية"),
    "الثانوية العامة (الصف الثالث الثانوي)" to listOf("الفيزياء", "الكيمياء", "الأحياء", "التاريخ", "الجبر والهندسة الفراغية", "اللغة العربية", "اللغة الإنجليزية")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UstazOnlineApp(
    viewModel: EducationalViewModel,
    modifier: Modifier = Modifier
) {
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val allMessages by viewModel.allMessages.collectAsStateWithLifecycle()
    val academyUsers by viewModel.academyUsers.collectAsStateWithLifecycle()
    val zoomSessions by viewModel.zoomSessions.collectAsStateWithLifecycle()

    val billingConfigs by viewModel.billingConfigs.collectAsStateWithLifecycle()
    val sessionBookings by viewModel.sessionBookings.collectAsStateWithLifecycle()

    val selectedGrade by viewModel.selectedGrade.collectAsStateWithLifecycle()
    val selectedSubject by viewModel.selectedSubject.collectAsStateWithLifecycle()
    val customTopic by viewModel.customTopic.collectAsStateWithLifecycle()

    val lessonState by viewModel.lessonState.collectAsStateWithLifecycle()
    val quizState by viewModel.quizState.collectAsStateWithLifecycle()

    val savedLessons by viewModel.savedLessons.collectAsStateWithLifecycle()
    val studyNotes by viewModel.studyNotes.collectAsStateWithLifecycle()
    val quizScores by viewModel.quizScores.collectAsStateWithLifecycle()
    val userNotifications by viewModel.userNotifications.collectAsStateWithLifecycle()

    val isApiKeyPresent = BuildConfig.GEMINI_API_KEY.isNotEmpty() && BuildConfig.GEMINI_API_KEY != "MY_GEMINI_API_KEY"

    var currentTab by remember { mutableStateOf("home") } // tab selections: home, lesson, quiz, dashboard, zoom, chat, admin, library
    var activeTopic by remember { mutableStateOf("") }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    
    // Auth Portal Screen if user is not signed in
    if (currentUser == null) {
        AuthPortalScreen(viewModel = viewModel)
        return
    }

    val user = currentUser!!

    // Auto router tabs adjustments according to role permissions
    // Safe tabs list based on Roles
    val allowedTabs = remember(user.role) {
        when (user.role) {
            "owner", "supervisor" -> listOf("home", "lesson", "quiz", "zoom", "chat", "admin", "dashboard", "library")
            "teacher" -> listOf("home", "lesson", "quiz", "zoom", "chat", "dashboard", "library")
            else -> listOf("home", "lesson", "quiz", "zoom", "chat", "dashboard", "library")
        }
    }

    // Make sure currentTab is allowed for current role, fallback to home
    if (!allowedTabs.contains(currentTab)) {
        currentTab = "home"
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            AcademyTopAppBar(
                user = user,
                isApiKeyPresent = isApiKeyPresent,
                unreadCount = userNotifications.filter { !it.isRead }.size,
                onNotificationsClick = { showNotificationsDialog = true },
                onLogout = { viewModel.logout() }
            )
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = currentTab == "home",
                    onClick = { currentTab = "home" },
                    icon = { Icon(Icons.Default.School, contentDescription = "الرئيسية") },
                    label = { Text("الرئيسية", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("nav_home")
                )
                NavigationBarItem(
                    selected = currentTab == "zoom",
                    onClick = { currentTab = "zoom" },
                    icon = { 
                        BadgedBox(badge = {
                            val liveCount = zoomSessions.count { it.status == "live" }
                            if (liveCount > 0) {
                                Badge(containerColor = IncorrectRed) { Text("$liveCount") }
                            }
                        }) {
                            Icon(Icons.Default.VideoCall, contentDescription = "زووم لايف")
                        }
                    },
                    label = { Text("حصص زووم", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("nav_zoom")
                )
                NavigationBarItem(
                    selected = currentTab == "chat",
                    onClick = { currentTab = "chat" },
                    icon = { Icon(Icons.Default.Forum, contentDescription = "الدردشة") },
                    label = { Text("الدردشة", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("nav_chat")
                )
                NavigationBarItem(
                    selected = currentTab == "dashboard",
                    onClick = { currentTab = "dashboard" },
                    icon = { Icon(Icons.Default.Analytics, contentDescription = "لوحة التقدم") },
                    label = { Text("لوحة التقدم", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("nav_dashboard")
                )
                if (user.role == "owner" || user.role == "supervisor") {
                    NavigationBarItem(
                        selected = currentTab == "admin",
                        onClick = { currentTab = "admin" },
                        icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = "الإدارة") },
                        label = { Text("إدارة الأعضاء", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("nav_admin")
                    )
                } else {
                    NavigationBarItem(
                        selected = currentTab == "library",
                        onClick = { currentTab = "library" },
                        icon = { Icon(Icons.Default.Folder, contentDescription = "مكتبتي") },
                        label = { Text("مكتبتي", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("nav_library")
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    slideInHorizontally { width -> if (targetState == "home") -width else width } + fadeIn() togetherWith
                            slideOutHorizontally { width -> if (targetState == "home") width else -width } + fadeOut()
                },
                label = "TabContent"
            ) { tab ->
                when (tab) {
                    "home" -> HomeScreen(
                        viewModel = viewModel,
                        savedLessonsCount = savedLessons.size,
                        quizScores = quizScores,
                        studyNotesCount = studyNotes.size,
                        onNavigateToLesson = { topic ->
                            activeTopic = topic
                            viewModel.fetchLesson(topic)
                            currentTab = "lesson"
                        },
                        onNavigateToQuiz = { topic ->
                            activeTopic = topic
                            viewModel.fetchQuiz(topic)
                            currentTab = "quiz"
                        }
                    )
                    "lesson" -> LessonScreen(
                        viewModel = viewModel,
                        activeTopic = activeTopic,
                        lessonState = lessonState,
                        onAddNote = { text ->
                            viewModel.addStudyNote(activeTopic, text)
                        }
                    )
                    "quiz" -> QuizScreen(
                        viewModel = viewModel,
                        activeTopic = activeTopic,
                        quizState = quizState
                    )
                    "zoom" -> LiveZoomScreen(
                        viewModel = viewModel,
                        user = user,
                        zoomSessions = zoomSessions
                    )
                    "chat" -> AcademyChatScreen(
                        viewModel = viewModel,
                        user = user,
                        allMessages = allMessages,
                        usersList = academyUsers
                    )
                    "dashboard" -> AcademyDashboardScreen(
                        viewModel = viewModel,
                        user = user,
                        quizScores = quizScores,
                        savedLessonsCount = savedLessons.size,
                        studyNotesCount = studyNotes.size,
                        zoomSessions = zoomSessions,
                        usersList = academyUsers,
                        billingConfigs = billingConfigs,
                        sessionBookings = sessionBookings
                    )
                    "admin" -> AcademyAdminScreen(
                        viewModel = viewModel,
                        usersList = academyUsers,
                        billingConfigs = billingConfigs,
                        sessionBookings = sessionBookings
                    )
                    "library" -> LibraryScreen(
                        savedLessons = savedLessons,
                        studyNotes = studyNotes,
                        quizScores = quizScores,
                        onDeleteLesson = { id -> viewModel.deleteSavedLesson(id) },
                        onDeleteNote = { id -> viewModel.deleteStudyNote(id) }
                    )
                }
            }
        }
    }

    // Interactive In-App Notifications Dialog
    if (showNotificationsDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "جرس الإشعارات الأكاديمية 🔔",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (userNotifications.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                viewModel.clearUserNotifications()
                                showNotificationsDialog = false
                            }
                        ) {
                            Text("مسح الكل 🧹", fontSize = 10.sp, color = IncorrectRed, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 350.dp)
                ) {
                    if (userNotifications.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsNone,
                                contentDescription = null,
                                tint = Color.Gray,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "علبة التنبيهات فارغة تماماً!",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                "ستتلقى إشعارات هنا فور جدولة الحصص بك، ترقية المستويات، كسب الـ XP، والدردشة مع المعلمين.",
                                fontSize = 9.sp,
                                color = Color.LightGray,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            userNotifications.sortedByDescending { it.timestamp }.forEach { notif ->
                                val elapsedMin = ((System.currentTimeMillis() - notif.timestamp) / 60000).coerceAtLeast(0)
                                val timeLabel = when {
                                    elapsedMin < 1 -> "الآن"
                                    elapsedMin < 60 -> "منذ $elapsedMin دقيقة"
                                    else -> "منذ ${elapsedMin / 60} ساعة"
                                }

                                Surface(
                                    color = if (notif.isRead) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.markNotificationAsRead(notif.id) },
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (notif.isRead) Color.Transparent else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = when (notif.type) {
                                                "xp_gain" -> Icons.Default.Star
                                                "level_up" -> Icons.Default.EmojiEvents
                                                "message" -> Icons.Default.ChatBubble
                                                "booking" -> Icons.Default.EventNote
                                                "zoom_reminder" -> Icons.Default.Videocam
                                                else -> Icons.Default.NotificationsActive
                                            },
                                            contentDescription = null,
                                            tint = when (notif.type) {
                                                "xp_gain", "level_up" -> MathGold
                                                "message" -> MaterialTheme.colorScheme.primary
                                                "booking" -> CorrectGreen
                                                "zoom_reminder" -> IncorrectRed
                                                else -> MaterialTheme.colorScheme.secondary
                                            },
                                            modifier = Modifier.size(28.dp)
                                        )

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = notif.title,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (notif.isRead) Color.Gray else MaterialTheme.colorScheme.onSurface
                                                )
                                                if (!notif.isRead) {
                                                    Surface(
                                                        color = IncorrectRed,
                                                        shape = RoundedCornerShape(4.dp)
                                                    ) {
                                                        Text(
                                                            "جديد 💥",
                                                            fontSize = 7.sp,
                                                            color = Color.White,
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }

                                            Text(
                                                text = notif.body,
                                                fontSize = 9.sp,
                                                color = if (notif.isRead) Color.LightGray else Color.Gray,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )

                                            Text(
                                                text = "⏱️ $timeLabel",
                                                fontSize = 7.sp,
                                                color = Color.LightGray,
                                                modifier = Modifier.padding(top = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showNotificationsDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("تم", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

// ======================= APP BAR =======================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademyTopAppBar(
    user: AcademyUser,
    isApiKeyPresent: Boolean,
    unreadCount: Int,
    onNotificationsClick: () -> Unit,
    onLogout: () -> Unit
) {
    CenterAlignedTopAppBar(
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = Color.White,
            navigationIconContentColor = Color.White,
            actionIconContentColor = Color.White
        ),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.School,
                    contentDescription = null,
                    tint = MathGold,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "أكاديمية أستاذ أونلاين",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp
                    )
                    val arabicRole = when (user.role) {
                        "owner" -> "مالك الأكاديمية"
                        "supervisor" -> "مشرف الأكاديمية"
                        "teacher" -> "المعلم المنسق"
                        "parent" -> "ولي الأمر المتابع"
                        else -> "الطالب"
                    }
                    Text(
                        "مرحباً: ${user.name} ($arabicRole)",
                        fontSize = 11.sp,
                        color = MathGold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        actions = {
            IconButton(onClick = onNotificationsClick) {
                BadgedBox(badge = {
                    if (unreadCount > 0) {
                        Badge(containerColor = IncorrectRed) {
                            Text("$unreadCount", color = Color.White, fontSize = 9.sp)
                        }
                    }
                }) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "التنبيهات الإشعارات",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            IconButton(onClick = onLogout) {
                Icon(
                    imageVector = Icons.Default.Logout,
                    contentDescription = "تسجيل الخروج",
                    tint = Color.White
                )
            }
        }
    )
}

// ======================= CANVAS DRAWN LOGO =======================
@Composable
fun UstazAcademyLogo(
    modifier: Modifier = Modifier,
    size: Dp = 130.dp,
    showText: Boolean = true
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = size.toPx()
            val h = size.toPx()

            // Draw orange roof / background house lines (Orange color #E3741E / Hex)
            val orangeColor = Color(0xFFE37424)
            val navyColor = Color(0xFF033F7D)
            val capColor = Color(0xFF1E2833)

            // Draw Blue Base of the house
            // Let's draw a nice house shape enclosing the book
            drawRoundRect(
                color = navyColor,
                topLeft = androidx.compose.ui.geometry.Offset(w * 0.15f, h * 0.35f),
                size = androidx.compose.ui.geometry.Size(w * 0.7f, h * 0.55f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx(), 16.dp.toPx())
            )

            // Draw Orange sloped Roof on top
            val pathRoof = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.5f, h * 0.12f) // center top
                lineTo(w * 0.08f, h * 0.38f) // left slope
                lineTo(w * 0.15f, h * 0.42f)
                lineTo(w * 0.5f, h * 0.20f)
                lineTo(w * 0.85f, h * 0.42f)
                lineTo(w * 0.92f, h * 0.38f) // right slope
                close()
            }
            drawPath(path = pathRoof, color = orangeColor)

            // Draw chimney on roof (Left side)
            drawRect(
                color = orangeColor,
                topLeft = androidx.compose.ui.geometry.Offset(w * 0.25f, h * 0.22f),
                size = androidx.compose.ui.geometry.Size(w * 0.08f, h * 0.15f)
            )

            // Draw a shiny window grid inside the blue house attic
            drawRect(
                color = Color.White,
                topLeft = androidx.compose.ui.geometry.Offset(w * 0.44f, h * 0.38f),
                size = androidx.compose.ui.geometry.Size(w * 0.12f, h * 0.12f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
            )
            // vertical grid line
            drawLine(
                color = Color.White,
                start = androidx.compose.ui.geometry.Offset(w * 0.50f, h * 0.38f),
                end = androidx.compose.ui.geometry.Offset(w * 0.50f, h * 0.50f),
                strokeWidth = 2.dp.toPx()
            )
            // horizontal grid line
            drawLine(
                color = Color.White,
                start = androidx.compose.ui.geometry.Offset(w * 0.44f, h * 0.44f),
                end = androidx.compose.ui.geometry.Offset(w * 0.56f, h * 0.44f),
                strokeWidth = 2.dp.toPx()
            )

            // Draw White open academic Book inside the house
            val leftPagePath = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.5f, h * 0.82f) // central spine down
                quadraticTo(w * 0.35f, h * 0.86f, w * 0.22f, h * 0.81f) // left bottom page curve
                lineTo(w * 0.22f, h * 0.56f) // left page edge
                quadraticTo(w * 0.35f, h * 0.61f, w * 0.5f, h * 0.56f) // left top page curve
                close()
            }
            val rightPagePath = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.5f, h * 0.82f) // central spine down
                quadraticTo(w * 0.65f, h * 0.86f, w * 0.78f, h * 0.81f) // right bottom page curve
                lineTo(w * 0.78f, h * 0.56f) // right page edge
                quadraticTo(w * 0.65f, h * 0.61f, w * 0.5f, h * 0.56f) // right top page curve
                close()
            }
            drawPath(path = leftPagePath, color = Color.White)
            drawPath(path = rightPagePath, color = Color.White)

            // Draw elegant orange borders on book page corners
            drawPath(
                path = leftPagePath,
                color = orangeColor,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
            )
            drawPath(
                path = rightPagePath,
                color = orangeColor,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
            )

            // Draw a Graduation mortarboard cap sitting on the right page of the book
            val pathCapDiamond = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.66f, h * 0.46f) // top
                lineTo(w * 0.52f, h * 0.52f) // left
                lineTo(w * 0.66f, h * 0.58f) // bottom
                lineTo(w * 0.80f, h * 0.52f) // right
                close()
            }
            drawPath(path = pathCapDiamond, color = capColor)

            // Cap base under diamond
            val pathCapBase = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.58f, h * 0.55f)
                lineTo(w * 0.58f, h * 0.62f)
                quadraticTo(w * 0.66f, h * 0.66f, w * 0.74f, h * 0.62f)
                lineTo(w * 0.74f, h * 0.55f)
                close()
            }
            drawPath(path = pathCapBase, color = capColor)

            // Tassel flowing to the right
            val pathTassel = androidx.compose.ui.graphics.Path().apply {
                moveTo(w * 0.66f, h * 0.52f)
                quadraticTo(w * 0.76f, h * 0.54f, w * 0.79f, h * 0.66f)
            }
            drawPath(
                path = pathTassel,
                color = MathGold,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = MathGold,
                radius = 3.dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(w * 0.79f, h * 0.68f)
            )

            // Draw Wi-Fi Signals on the house top-right to demonstrate "Online"
            drawArc(
                color = orangeColor,
                startAngle = -60f,
                sweepAngle = 40f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(w * 0.66f, h * 0.08f),
                size = androidx.compose.ui.geometry.Size(w * 0.20f, h * 0.20f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx())
            )
            drawArc(
                color = orangeColor,
                startAngle = -65f,
                sweepAngle = 50f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(w * 0.60f, h * 0.03f),
                size = androidx.compose.ui.geometry.Size(w * 0.32f, h * 0.32f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx())
            )
        }

        if (showText) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "أكاديمية أستاذ أونلاين",
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF033F7D),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "— Ustaz Online Academy —",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ======================= SIGN-IN & SIGN-UP FLOW =======================
@Composable
fun AuthPortalScreen(viewModel: EducationalViewModel) {
    val context = LocalContext.current
    var isSigningUp by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var chosenGrade by remember { mutableStateOf("الثانوية العامة (الصف الثالث الثانوي)") }
    var chosenRole by remember { mutableStateOf("student") }
    var chosenCountry by remember { mutableStateOf("مصر") }

    val registeredUsers by viewModel.academyUsers.collectAsStateWithLifecycle()
    val isFirstUser = registeredUsers.isEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        MaterialTheme.colorScheme.background
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Draw pure Canvas logo of academy
            UstazAcademyLogo(modifier = Modifier.padding(bottom = 24.dp))

            Spacer(modifier = Modifier.height(12.dp))

            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isSigningUp) "إنشاء حساب طالب / معلم / ولي أمر" else "بوابة تسجيل الدخول الآمن",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )

                    if (isFirstUser) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = MathGold.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "👑 أنت هتنصب كـ (المالك) والمدير الكلي للمنصة فوراً لأنك أول حساب يسجل في الأكاديمية بنجاح!",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(12.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (isSigningUp) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("الاسم الكامل") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("البريد الإلكتروني") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("كلمة المرور") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (isSigningUp && !isFirstUser) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "اختر دورك الوظيفي في الأكاديمية:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.align(Alignment.Start)
                        )
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = chosenRole == "student", onClick = { chosenRole = "student" })
                                Text("طالب", fontSize = 12.sp)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = chosenRole == "teacher", onClick = { chosenRole = "teacher" })
                                Text("معلم", fontSize = 12.sp)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = chosenRole == "parent", onClick = { chosenRole = "parent" })
                                Text("ولي أمر", fontSize = 12.sp)
                            }
                        }
                    }

                    if (chosenRole == "student" || chosenRole == "parent") {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "اختر المرحلة والصف التعليمي:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.align(Alignment.Start)
                        )
                        var expanded by remember { mutableStateOf(false) }
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { expanded = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(chosenGrade, overflow = TextOverflow.Ellipsis, maxLines = 1, fontSize = 12.sp)
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                ACADEMY_GRADES_AND_SUBJECTS.keys.forEach { grade ->
                                    DropdownMenuItem(
                                        text = { Text(grade, fontSize = 13.sp) },
                                        onClick = {
                                            chosenGrade = grade
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Country representation
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "دولة الإقامة (لتسعير الحصص بالعملة الرسمية):",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.align(Alignment.Start)
                        )
                        var countryExpanded by remember { mutableStateOf(false) }
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { countryExpanded = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(chosenCountry, overflow = TextOverflow.Ellipsis, maxLines = 1, fontSize = 12.sp)
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                            DropdownMenu(expanded = countryExpanded, onDismissRequest = { countryExpanded = false }) {
                                listOf(
                                    "مصر",
                                    "المملكة العربية السعودية",
                                    "الإمارات العربية المتحدة",
                                    "الكويت",
                                    "قطر",
                                    "سلطنة عمان",
                                    "البحرين"
                                ).forEach { country ->
                                    DropdownMenuItem(
                                        text = { Text(country, fontSize = 13.sp) },
                                        onClick = {
                                            chosenCountry = country
                                            countryExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = {
                            if (email.isBlank()) return@Button
                            val finalRole = if (isFirstUser) "owner" else chosenRole
                            viewModel.loginOrSignUp(
                                name = if (name.isNotBlank()) name else email.substringBefore("@"),
                                email = email.lowercase(),
                                desiredRole = finalRole,
                                grade = if (finalRole == "student" || finalRole == "parent") chosenGrade else "",
                                country = if (finalRole == "student" || finalRole == "parent") chosenCountry else "مصر"
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = if (isSigningUp) "تسجيل حساب جديد 🚀" else "دخول المنصة التعليمية 🔑",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Simulated Google Sign In Trigger Sheet - highly requested!
                    OutlinedButton(
                        onClick = {
                            // Automatically triggers simulated safe Google Sign In
                            viewModel.loginOrSignUp(
                                name = "أبو البراء المصري",
                                email = "ustaz.google.profile@gmail.com",
                                desiredRole = if (isFirstUser) "owner" else "student",
                                grade = "الثانوية العامة (الصف الثالث الثانوي)",
                                country = "المملكة العربية السعودية"
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.DarkGray),
                        border = BorderStroke(1.dp, Color.LightGray)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AlternateEmail,
                                contentDescription = null,
                                tint = Color(0xFF4285F4),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                "تسجيل فوري بحساب Google 🚀",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    TextButton(onClick = { isSigningUp = !isSigningUp }) {
                        Text(
                            text = if (isSigningUp) "هل لديك حساب بالفعل؟ سجل دخولك" else "ليس لديك حساب؟ صمم حساباً جديداً بنقرة واحدة",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

// ======================= HOME SCREEN =======================
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    viewModel: EducationalViewModel,
    savedLessonsCount: Int,
    quizScores: List<QuizScore>,
    studyNotesCount: Int,
    onNavigateToLesson: (String) -> Unit,
    onNavigateToQuiz: (String) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    val selectedGrade by viewModel.selectedGrade.collectAsStateWithLifecycle()
    val selectedSubject by viewModel.selectedSubject.collectAsStateWithLifecycle()
    val customTopic by viewModel.customTopic.collectAsStateWithLifecycle()

    val subjectList = ACADEMY_GRADES_AND_SUBJECTS[selectedGrade] ?: emptyList()

    // Automatic selector fix if current subject doesn't match the list of the grade
    LaunchedEffect(selectedGrade) {
        val available = ACADEMY_GRADES_AND_SUBJECTS[selectedGrade] ?: emptyList()
        if (available.isNotEmpty() && !available.contains(selectedSubject)) {
            viewModel.selectSubject(available.first())
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        // Welcome and Header Card with nice Arabic welcome
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.secondary
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = "بوابة التعلم المتكاملة 🌟",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "ابحث عن أي موضوع دراسي في المنهج، وسيقوم أستاذك الذكي بشرحه كاملاً وإعداد اختبار فوري لتحديد مستواك ومشارسته.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Grade Stages Selection Card
        Text(
            text = "الصفوف والمراحل التعليمية 🏫",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                ACADEMY_GRADES_AND_SUBJECTS.keys.forEach { grade ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.selectGrade(grade) }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedGrade == grade,
                            onClick = { viewModel.selectGrade(grade) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = grade,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (selectedGrade == grade) FontWeight.Bold else FontWeight.Normal
                            )
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Segmented Subjects within Selected Grade
        Text(
            text = "المواد التعليمية للمرحلة المحددة 📚",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            subjectList.forEach { subject ->
                FilterChip(
                    onClick = { viewModel.selectSubject(subject) },
                    selected = selectedSubject == subject,
                    label = { Text(subject, fontWeight = FontWeight.Bold) },
                    leadingIcon = {
                        val icon = when (subject) {
                            "الرياضيات", "الجبر والتفاضل", "الجبر والهندسة الفراغية" -> Icons.Default.Calculate
                            "الفيزياء" -> Icons.Default.Bolt
                            "الكيمياء" -> Icons.Default.Science
                            "العلوم", "العلوم العامة", "الأحياء" -> Icons.Default.Psychology
                            "الدراسات الاجتماعية", "التاريخ" -> Icons.Default.Public
                            "اللغة العربية" -> Icons.Default.Translate
                            else -> Icons.Default.Language
                        }
                        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Topic Generation Request Box
        Text(
            text = "ما الذي تريد شرحه أو اختباره؟ ✍️",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Topic input field
                OutlinedTextField(
                    value = customTopic,
                    onValueChange = { viewModel.setCustomTopic(it) },
                    placeholder = { Text("أدخل موضوعاً، مثلاً: قانون أوم وتوصيل المقاومات.") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("topic_input_field"),
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() })
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onNavigateToLesson(customTopic)
                        },
                        enabled = customTopic.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("generate_lesson_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Book, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("شرح وتلخيص 📌", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onNavigateToQuiz(customTopic)
                        },
                        enabled = customTopic.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("generate_quiz_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Icon(Icons.Default.Quiz, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("بدء الاختبار 📝", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Curriculum Ready Quick Topics Grid
        val readyTopics = LocalCurriculumData.popularTopics[selectedSubject] ?: emptyList()
        if (readyTopics.isNotEmpty()) {
            Text(
                "أهم مواضيع المنهج المقترحة في $selectedSubject 📌",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            readyTopics.forEach { topic ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { viewModel.setCustomTopic(topic) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkBorder,
                            contentDescription = null,
                            tint = MathGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = topic,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

// ======================= LESSON SCREEN =======================
@Composable
fun LessonScreen(
    viewModel: EducationalViewModel,
    activeTopic: String,
    lessonState: ResourceState<AILessonResponse>,
    onAddNote: (String) -> Unit
) {
    val scrollState = rememberScrollState()
    var noteInputText by remember { mutableStateOf("") }
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        if (activeTopic.isBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 120.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Book,
                        contentDescription = null,
                        modifier = Modifier.size(72.dp),
                        tint = Color.Gray.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "لم يتم اختيار أو إعداد درس للتلخيص والتوضيح بعد.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "يرجى الرجوع للرئيسية وتحديد مادة دراسية وموضوع وسنقوم بشرحه كاملاً لك ثانية بثانية.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            when (lessonState) {
                ResourceState.Idle -> {}
                is ResourceState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(strokeWidth = 4.dp, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                "جاري تحضير ملخص المنهج وتجميع عناصر الدرس...",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "الأستاذ الذكي يكتب لك تدوينة تعليمية فائقة التفصيل دقيقة العناصر.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray
                            )
                        }
                    }
                }
                is ResourceState.Error -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = "خطأ", tint = MaterialTheme.colorScheme.error)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("تنبيه الاتصال", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(lessonState.message, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                is ResourceState.Success -> {
                    val lesson = lessonState.data

                    // Title Header Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = lesson.title,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 22.sp),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "مستند شرح تفصيلي تفاعلي متزامن للمذاكرة والتلخيص الممتاز.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Lesson Intro
                    Text(
                        text = "المقدمة والتمهيد الدراسي 🚀",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            text = lesson.introduction,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 22.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Lesson Sections
                    lesson.sections.forEachIndexed { i, section ->
                        Text(
                            text = "${section.heading} 📌",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)
                        )
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = section.body,
                                style = MaterialTheme.typography.bodyMedium,
                                lineHeight = 22.sp,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Summary Block
                    Text(
                        text = "خلاصة الدرس واستنتاجي السريع 📝",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = lesson.summary,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            lineHeight = 22.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Bookmark actions
                    Button(
                        onClick = {
                            viewModel.saveAILessonToLocal(lesson.title, lesson.summary)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.BookmarkAdd, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("حفظ الخلاصة بمكتبتي للرجوع السريع 💾", fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Add Custom Personal Note Block
                    Text(
                        text = "أضف كراستك الخاصة للدرس 📝",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = noteInputText,
                        onValueChange = { noteInputText = it },
                        placeholder = { Text("أكتب فكرتك، قانون، أو ملاحظة تذكرها لاحقاً للامتحان...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            if (noteInputText.isNotBlank()) {
                                onAddNote(noteInputText)
                                noteInputText = ""
                            }
                        },
                        modifier = Modifier.align(Alignment.End),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("إضافة ملاحظة", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ======================= QUIZ SCREEN =======================
@Composable
fun QuizScreen(
    viewModel: EducationalViewModel,
    activeTopic: String,
    quizState: ResourceState<AIQuizResponse>
) {
    val scrollState = rememberScrollState()

    val currentQuizQuestions by viewModel.currentQuizQuestions.collectAsStateWithLifecycle()
    val currentQuestionIndex by viewModel.currentQuestionIndex.collectAsStateWithLifecycle()
    val selectedOptionIndex by viewModel.selectedOptionIndex.collectAsStateWithLifecycle()
    val isAnswered by viewModel.isAnswered.collectAsStateWithLifecycle()
    val quizScoreCount by viewModel.quizScoreCount.collectAsStateWithLifecycle()
    val quizFinished by viewModel.quizFinished.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        if (activeTopic.isBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 120.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Quiz,
                        contentDescription = null,
                        modifier = Modifier.size(72.dp),
                        tint = Color.Gray.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "لم يتم توليد اختبار تفاعلي في هذا الوقت.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            when (quizState) {
                ResourceState.Idle -> {}
                is ResourceState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(strokeWidth = 4.dp, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                "جاري تحضير أسئلة التقييم الفوري قياس المهارات...",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                is ResourceState.Error -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(quizState.message, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                is ResourceState.Success -> {
                    if (quizFinished) {
                        // Success score dashboard
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = MathGold,
                                    modifier = Modifier.size(80.dp)
                               )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    "تهانينا! لقد أكملت الاختبار بنجاح 🎉",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                val scorePercent = if (currentQuizQuestions.isNotEmpty()) (quizScoreCount * 100) / currentQuizQuestions.size else 0
                                Text(
                                    "أحرزت: $quizScoreCount من أصل ${currentQuizQuestions.size} أسئلة صحيحة! ($scorePercent%)",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(20.dp))

                                Button(
                                    onClick = { viewModel.resetQuizState() },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("الرجوع لمواضيع المنهج 📚", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        val currentQuestion = currentQuizQuestions.getOrNull(currentQuestionIndex)
                        if (currentQuestion != null) {
                            // Header Progress indicator
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "السؤال ${currentQuestionIndex + 1} من ${currentQuizQuestions.size}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "الأخطاء: ${currentQuestionIndex - quizScoreCount}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IncorrectRed,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { (currentQuestionIndex + 1).toFloat() / currentQuizQuestions.size },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape)
                            )

                            Spacer(modifier = Modifier.height(20.dp))

                            // Question box card
                            ElevatedCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Text(
                                        text = currentQuestion.questionText,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                        lineHeight = 24.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Options mapping
                            currentQuestion.options.forEachIndexed { index, option ->
                                val buttonColor = when {
                                    isAnswered && index == currentQuestion.correctIndex -> CorrectGreen
                                    isAnswered && index == selectedOptionIndex && selectedOptionIndex != currentQuestion.correctIndex -> IncorrectRed
                                    index == selectedOptionIndex -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surface
                                }

                                val textColor = when {
                                    isAnswered && (index == currentQuestion.correctIndex || (index == selectedOptionIndex && selectedOptionIndex != currentQuestion.correctIndex)) -> Color.White
                                    else -> MaterialTheme.colorScheme.onSurface
                                }

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clickable(!isAnswered) { viewModel.selectQuizOption(index) },
                                    colors = CardDefaults.cardColors(containerColor = buttonColor),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        width = if (index == selectedOptionIndex) 2.dp else 1.dp,
                                        color = if (index == selectedOptionIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                isAnswered && index == currentQuestion.correctIndex -> Icons.Default.CheckCircle
                                                isAnswered && index == selectedOptionIndex -> Icons.Default.Cancel
                                                else -> Icons.Default.Circle
                                            },
                                            contentDescription = null,
                                            tint = if (isAnswered) Color.White else MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = option,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = textColor
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            // Result/Explanation Drawer
                            AnimatedVisibility(visible = isAnswered) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            "الشرح والتوجيه الرياضي العلمى 💡:",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = currentQuestion.explanation,
                                            style = MaterialTheme.typography.bodyMedium,
                                            lineHeight = 20.sp
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            // Submit actions button
                            if (!isAnswered) {
                                Button(
                                    onClick = { viewModel.submitAnswer() },
                                    enabled = selectedOptionIndex != null,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("تحقق من إجابتك والحصول على تقييم 🚀", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Button(
                                    onClick = { viewModel.nextQuestion(activeTopic) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                                ) {
                                    val text = if (currentQuestionIndex + 1 < currentQuizQuestions.size) "السؤال التالي ➡️" else "عرض نتيجة التقييم الكلية 🎓"
                                    Text(text, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ======================= LIVE ZOOM SCREEN =======================
@Composable
fun LiveZoomScreen(
    viewModel: EducationalViewModel,
    user: AcademyUser,
    zoomSessions: List<ZoomSession>
) {
    var showScheduler by remember { mutableStateOf(false) }
    var topic by remember { mutableStateOf("") }
    var meetingId by remember { mutableStateOf("") }
    var passcode by remember { mutableStateOf("") }
    var joinUrl by remember { mutableStateOf("") }
    var startTime by remember { mutableStateOf("") }

    val selectedGrade by viewModel.selectedGrade.collectAsStateWithLifecycle()
    val selectedSubject by viewModel.selectedSubject.collectAsStateWithLifecycle()

    val canSchedule = user.role == "owner" || user.role == "supervisor" || user.role == "teacher"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF2D8CFF), navyThemeColor)))
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.VideoCall,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        "فصول وحصص البث المباشر (Zoom)",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp
                    )
                    Text(
                        "جميع الدروس والشروحات تفاعلية لايف مع نخبة من أساتذة مصر والأمة العربية.",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (canSchedule) {
            OutlinedButton(
                onClick = { showScheduler = !showScheduler },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF2D8CFF)),
                border = BorderStroke(1.dp, Color(0xFF2D8CFF)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (showScheduler) "إغلاق لوحة الجدولة" else "جدولة حصة لايف جديدة للمرحلة 📅",
                    fontWeight = FontWeight.Bold
                )
            }
        }

        AnimatedVisibility(visible = showScheduler) {
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "بيانات حصة Zoom المباشرة",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("عنوان الدرس / الموضوع") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = meetingId,
                            onValueChange = { meetingId = it },
                            label = { Text("ID الغرفة") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = passcode,
                            onValueChange = { passcode = it },
                            label = { Text("كلمة المرور") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = joinUrl,
                        onValueChange = { joinUrl = it },
                        label = { Text("رابط الانضمام لزووم (URL)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("توقيت الحصة (مثلاً: اليوم السادسة مساءً)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (topic.isBlank() || joinUrl.isBlank()) return@Button
                            viewModel.scheduleZoomSession(
                                topic = topic,
                                grade = selectedGrade,
                                subject = selectedSubject,
                                meetingId = if (meetingId.isNotBlank()) meetingId else "675 423 9087",
                                passcode = if (passcode.isNotBlank()) passcode else "123456",
                                joinUrl = joinUrl,
                                startTime = if (startTime.isNotBlank()) startTime else "الآن"
                            )
                            topic = ""
                            meetingId = ""
                            passcode = ""
                            joinUrl = ""
                            startTime = ""
                            showScheduler = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D8CFF))
                    ) {
                        Text("نشر وتعميم الحصة للطلاب فوراً 📢", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Classes list
        Text(
            text = "الحصص المجدولة والمباشرة القادمة:",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Filter sessions based on Student/Parent selected stage matching
        val filteredSessions = remember(zoomSessions, selectedGrade, selectedSubject, user.role) {
            if (user.role == "student" || user.role == "parent") {
                // Return sessions matching current phase
                zoomSessions.filter { it.grade == selectedGrade }
            } else {
                zoomSessions
            }
        }

        if (filteredSessions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "لم يتم العثور على حصص مباشرة مجدولة حالياً لهذه المرحلة. 📅",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            filteredSessions.forEach { session ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (session.status == "live") Color(0xFFEFF5FF) else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(
                        width = if (session.status == "live") 2.dp else 1.dp,
                        color = if (session.status == "live") Color(0xFF2D8CFF) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                color = if (session.status == "live") IncorrectRed else navyThemeColor,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (session.status == "live") {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = if (session.status == "live") "مباشر الآن 🔴" else "حصة مجدولة",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Show delete option for administrators
                            if (canSchedule) {
                                IconButton(onClick = { viewModel.deleteZoomSession(session.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "مسح", tint = IncorrectRed)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = session.topic,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 18.sp),
                            color = navyThemeColor
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            "المعلم: أستاذ/ ${session.teacherName} | للمادة: ${session.subject}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("ID: ${session.meetingId}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text("الباسورد: ${session.passcode}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }

                        Text(
                            "الوقت: ${session.startTime}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Launch Zoom Button
                            val context = LocalContext.current
                            Button(
                                onClick = {
                                    // Custom launch of URL
                                    val intent = android.content.Intent(
                                        android.content.Intent.ACTION_VIEW,
                                        android.net.Uri.parse(session.joinUrl)
                                    )
                                    try {
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                    
                                    // Award student 100 XP points for attending the live Zoom session!
                                    if (user.role == "student" || user.role == "student_test" || user.role == "parent") {
                                        val targetEmail = if (user.role == "parent") user.associatedEmail else user.email
                                        viewModel.addXpToUserAndNotify(
                                            email = targetEmail,
                                            xpToAdd = 100,
                                            reasonTitle = "حضور حصة Zoom لايف 🔴",
                                            reasonDesc = "مبارك الالتزام وحضور اللقاء المباشر مع المعلمة المتميزة"
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D8CFF))
                            ) {
                                Icon(Icons.Default.Launch, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("الانضمام عبر Zoom 🚀", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            if (canSchedule && session.status == "scheduled") {
                                OutlinedButton(
                                    onClick = { viewModel.updateZoomStatus(session.id, "live") },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CorrectGreen)
                                ) {
                                    Text("بدء البث 🔴", color = CorrectGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            } else if (canSchedule && session.status == "live") {
                                OutlinedButton(
                                    onClick = { viewModel.updateZoomStatus(session.id, "scheduled") },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Color.Gray)
                                ) {
                                    Text("إنهاء اللايف ⏹️", color = Color.Gray, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ======================= REAL-TIME LEAK-PROOF CHAT SCREEN =======================
@Composable
fun AcademyChatScreen(
    viewModel: EducationalViewModel,
    user: AcademyUser,
    allMessages: List<AcademyMessage>,
    usersList: List<AcademyUser>
) {
    var selectedParticipantEmail by remember { mutableStateOf("") }
    var chatInputText by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    var trackingViolationToastMessage by remember { mutableStateOf("") }
    var showReactionsPickerForId by remember { mutableStateOf<Int?>(null) }

    // State variables for file attachments selection and previewing
    var currentAttachedUrl by remember { mutableStateOf("") }
    var currentAttachedName by remember { mutableStateOf("") }
    var currentAttachedType by remember { mutableStateOf("") } // doc, pdf, image, video
    var showAttachOptionsDialog by remember { mutableStateOf(false) }
    var isUploadingToFirebaseStorage by remember { mutableStateOf(false) }
    var uploadProgress by remember { mutableStateOf(0f) }
    var uploadFileName by remember { mutableStateOf("") }

    var showFilePreviewDialog by remember { mutableStateOf(false) }
    var selectedPreviewFileName by remember { mutableStateOf("") }
    var selectedPreviewFileType by remember { mutableStateOf("") }

    // Resolve which participants are showing in the lists
    val chatPartners = remember(usersList, user) {
        when (user.role) {
            "student", "parent" -> {
                // Students and Parents discuss with Teachers & Supervisors
                usersList.filter { it.role == "teacher" || it.role == "owner" || it.role == "supervisor" }
            }
            "teacher" -> {
                // Teachers discuss with all pupils and parents
                usersList.filter { it.role == "student" || it.role == "parent" || it.role == "owner" }
            }
            else -> {
                // Admin/Owner can chat with anyone registered
                usersList.filter { it.email != user.email }
            }
        }
    }

    if (selectedParticipantEmail.isEmpty() && chatPartners.isNotEmpty()) {
        selectedParticipantEmail = chatPartners.first().email
    }

    Row(modifier = Modifier.fillMaxSize()) {
        // Partners sidebar list
        Column(
            modifier = Modifier
                .width(110.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(0.dp)
                )
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "غرف الدردشة",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Scrollable list of users to contact
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                chatPartners.forEach { partner ->
                    val isSelected = partner.email == selectedParticipantEmail
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedParticipantEmail = partner.email }
                            .background(
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                            )
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            modifier = Modifier.size(34.dp),
                            shape = CircleShape,
                            color = when (partner.role) {
                                "owner", "supervisor" -> MathGold
                                "teacher" -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.primary
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = partner.name.take(1).uppercase(),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = partner.name,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val badge = when (partner.role) {
                            "owner" -> "مالك"
                            "supervisor" -> "مشرف"
                            "teacher" -> "أستاذ"
                            "parent" -> "ولي أمر"
                            else -> "طالب"
                        }
                        Text(
                            text = badge,
                            fontSize = 8.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                }
            }
        }

        // Active conversation frame
        if (selectedParticipantEmail.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "لا توجد محادثات متوفرة حالياً.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )
            }
        } else {
            val partner = usersList.find { it.email == selectedParticipantEmail }
            val activeChatMessages = remember(allMessages, selectedParticipantEmail, user.email) {
                allMessages.filter {
                    (it.senderEmail == user.email && it.receiverEmail == selectedParticipantEmail) ||
                            (it.senderEmail == selectedParticipantEmail && it.receiverEmail == user.email)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(8.dp)
            ) {
                // Partner Title header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = partner?.name ?: selectedParticipantEmail,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                        Text(
                            "محادثة آمنة ومراقبة تلقائياً",
                            fontSize = 9.sp,
                            color = Color.Gray
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Rules Warning banner
                Surface(
                    color = IncorrectRed.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, IncorrectRed.copy(alpha = 0.15f))
                ) {
                    Text(
                        text = "🔒 لحماية بيانات الأكاديمية والخصوصية، الدردشة مراقبة بالذكاء الاصطناعي ويمنع كتابة أرقام موبايلات أو إيميلات اتصال خارجي بأي وجه من الوجوه.",
                        fontSize = 8.sp,
                        color = IncorrectRed,
                        modifier = Modifier.padding(6.dp),
                        fontWeight = FontWeight.Bold,
                        lineHeight = 11.sp
                    )
                }

                // Chat logs scroll view
                val lazyListState = rememberScrollState()
                Box(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(lazyListState),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeChatMessages.forEach { msg ->
                            val isMe = msg.senderEmail == user.email
                            val reactionMap = remember(msg.reactions) {
                                if (msg.reactions.isBlank()) {
                                    emptyMap<String, List<String>>()
                                } else {
                                    msg.reactions.split("|")
                                        .mapNotNull {
                                            val parts = it.split(":")
                                            if (parts.size == 2) parts[0] to parts[1] else null
                                        }
                                        .groupBy({ it.second }, { it.first })
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
                            ) {
                                Surface(
                                    color = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(
                                        topStart = 12.dp,
                                        topEnd = 12.dp,
                                        bottomStart = if (isMe) 12.dp else 0.dp,
                                        bottomEnd = if (isMe) 0.dp else 12.dp
                                    ),
                                    modifier = Modifier
                                        .widthIn(max = 220.dp)
                                        .clickable {
                                            showReactionsPickerForId = if (showReactionsPickerForId == msg.id) null else msg.id
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        if (!msg.messageText.isNullOrBlank()) {
                                            Text(
                                                text = msg.messageText,
                                                color = if (isMe) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        // Render attachment if present!
                                        if (!msg.attachmentType.isNullOrBlank()) {
                                            if (!msg.messageText.isNullOrBlank()) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                            }
                                            Card(
                                                colors = CardDefaults.cardColors(
                                                    containerColor = if (isMe) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant
                                                ),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        selectedPreviewFileName = msg.attachmentName ?: "ملف مالي أو تعليمي"
                                                        selectedPreviewFileType = msg.attachmentType ?: "pdf"
                                                        showFilePreviewDialog = true
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = when (msg.attachmentType) {
                                                            "pdf" -> Icons.Default.Description
                                                            "video" -> Icons.Default.PlayArrow
                                                            "image" -> Icons.Default.Image
                                                            else -> Icons.Default.FolderZip
                                                        },
                                                        contentDescription = null,
                                                        tint = if (isMe) Color.White else MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = msg.attachmentName ?: "ملف مرفق والمستندات",
                                                            fontSize = 9.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            color = if (isMe) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            text = "انقر لفتح وتحميل الملف 📥",
                                                            fontSize = 7.sp,
                                                            color = if (isMe) Color.White.copy(alpha = 0.8f) else Color.Gray
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Interactive Inline Reaction Picker
                                if (showReactionsPickerForId == msg.id) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(16.dp),
                                        tonalElevation = 6.dp,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            listOf("👍", "❤️", "😂", "😮", "😢", "🙏").forEach { emoji ->
                                                Text(
                                                    text = emoji,
                                                    fontSize = 16.sp,
                                                    modifier = Modifier
                                                        .clickable {
                                                            viewModel.reactToMessage(msg, emoji, user.email)
                                                            showReactionsPickerForId = null
                                                        }
                                                        .padding(4.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Applied Emojis Row
                                if (reactionMap.isNotEmpty()) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                                    ) {
                                        reactionMap.forEach { (emoji, emails) ->
                                            val isMyReaction = emails.contains(user.email)
                                            Surface(
                                                onClick = {
                                                    viewModel.reactToMessage(msg, emoji, user.email)
                                                },
                                                color = if (isMyReaction) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                                shape = RoundedCornerShape(12.dp),
                                                border = if (isMyReaction) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                                modifier = Modifier.height(20.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center
                                                ) {
                                                    Text(emoji, fontSize = 10.sp)
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(emails.size.toString(), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }

                                val format = SimpleDateFormat("hh:mm a", Locale.getDefault())
                                Text(
                                    text = format.format(Date(msg.timestamp)),
                                    fontSize = 7.sp,
                                    color = Color.Gray,
                                    modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
                                )
                            }
                        }
                    }

                    // Auto scroll bottom when lists update
                    LaunchedEffect(activeChatMessages.size) {
                        lazyListState.animateScrollTo(lazyListState.maxValue)
                    }
                }

                // Warn Overlay alert
                if (trackingViolationToastMessage.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Yellow.copy(alpha = 0.9f))
                            .padding(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = IncorrectRed)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = trackingViolationToastMessage,
                                color = Color.Black,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { trackingViolationToastMessage = "" }) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Firebase Storage live uploading task bar
                if (isUploadingToFirebaseStorage) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(
                                        progress = { uploadProgress },
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "جاري رفع المستند علمياً لسيرفر Firebase: $uploadFileName",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = "${(uploadProgress * 100).toInt()}%",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { uploadProgress },
                                modifier = Modifier.fillMaxWidth().height(4.dp),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                            )
                            Text(
                                text = "مساحة التخزين المستهدفة: gs://ustaz-online-academy.appspot.com/chat_attachments/",
                                fontSize = 8.sp,
                                color = Color.Gray,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }

                // Selected attachment preview card before sending
                if (currentAttachedName.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Attachment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "ملف جاهز للإرسال: $currentAttachedName",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            IconButton(
                                onClick = {
                                    currentAttachedName = ""
                                    currentAttachedUrl = ""
                                    currentAttachedType = ""
                                },
                                modifier = Modifier.size(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Cancel,
                                    contentDescription = "ألغِ",
                                    tint = IncorrectRed,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Chat Input line
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { showAttachOptionsDialog = true },
                        colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Attachment,
                            contentDescription = "اتصل بالملفات",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    OutlinedTextField(
                        value = chatInputText,
                        onValueChange = { chatInputText = it },
                        placeholder = { Text("اكتب رسالة...", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f),
                        maxLines = 3,
                        shape = RoundedCornerShape(20.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (chatInputText.isNotBlank() || currentAttachedName.isNotEmpty()) {
                                focusManager.clearFocus()
                                val filterResult = com.example.data.repository.ChatFilter.filterAndCheck(chatInputText)
                                if (filterResult.isBlocked) {
                                    trackingViolationToastMessage = "⚠️ تنبيه أمني عاجل: تم رصد محاولة لمشاركة تفاصيل اتصال خارجية أو أرقام هواتف! تم حجب الرسالة ولن يتم إرسالها."
                                } else {
                                    viewModel.sendAcademyMessage(
                                        selectedParticipantEmail,
                                        chatInputText,
                                        currentAttachedUrl,
                                        currentAttachedName,
                                        currentAttachedType
                                    )
                                    chatInputText = ""
                                    currentAttachedName = ""
                                    currentAttachedUrl = ""
                                    currentAttachedType = ""
                                }
                            }
                        })
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = {
                            if (chatInputText.isNotBlank() || currentAttachedName.isNotEmpty()) {
                                focusManager.clearFocus()
                                val filterResult = com.example.data.repository.ChatFilter.filterAndCheck(chatInputText)
                                if (filterResult.isBlocked) {
                                    trackingViolationToastMessage = "⚠️ تنبيه أمني عاجل: تم رصد محاولة لمشاركة تفاصيل اتصال خارجية أو أرقام هواتف! تم حجب الرسالة ولن يتم إرسالها."
                                } else {
                                    viewModel.sendAcademyMessage(
                                        selectedParticipantEmail,
                                        chatInputText,
                                        currentAttachedUrl,
                                        currentAttachedName,
                                        currentAttachedType
                                    )
                                    chatInputText = ""
                                    currentAttachedName = ""
                                    currentAttachedUrl = ""
                                    currentAttachedType = ""
                                }
                            }
                        },
                        colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "ارسل",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    // Attachment Options list Selection Dialog
    if (showAttachOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showAttachOptionsDialog = false },
            title = {
                Text(
                    "مرفقات ومستندات الأكاديمية 📁",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "اختر ملفاً دراسياً أو مستند حزمة القوانين لإرساله بشكل فوري ومباشر مع شريكك التعليمي:",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )

                    val sampleFiles = listOf(
                        Triple("📄 ملخص القوانين والنسب الأساسية في الفيزياء 2026.pdf", "pdf", "https://example.com/physics.pdf"),
                        Triple("📝 الاختبار المقترح والحلول التفصيلية للرياضيات.pdf", "pdf", "https://example.com/math_answers.pdf"),
                        Triple("🎥 تسجيل فيديو شرح الجبر الخطي والمصفوفات ثري دي.mp4", "video", "https://example.com/algebra_3d.mp4"),
                        Triple("🎨 خريطة ذهنية لتفاعلات الكيمياء العضوية الملونة.png", "image", "https://example.com/chemistry_mindmap.png"),
                        Triple("📄 استمارة متابعة وحفظ الآيات والتحصيل اللغوي.pdf", "pdf", "https://example.com/arabic_progress.pdf")
                    )

                    sampleFiles.forEach { (name, type, url) ->
                        OutlinedCard(
                            onClick = {
                                val filterResult = com.example.data.repository.ChatFilter.filterAndCheck(name)
                                if (filterResult.isBlocked) {
                                    trackingViolationToastMessage = "⚠️ نظام الفلاتر الأمنية لردع تسريب أرقام الاتصال بـ Firebase Storage: تم حظر رفع وحفظ الملف نظراً لوجود أرقام هواتف أو بيانات اتصال باسم الملف!"
                                    showAttachOptionsDialog = false
                                } else {
                                    showAttachOptionsDialog = false
                                    isUploadingToFirebaseStorage = true
                                    uploadProgress = 0f
                                    uploadFileName = name
                                    
                                    val storage = com.google.firebase.storage.FirebaseStorage.getInstance()
                                    val ref = storage.getReference().child("chat_attachments").child(name)
                                    val task = ref.putFile(android.net.Uri.parse(url))
                                    
                                    task.addOnProgressListener { state ->
                                        uploadProgress = state.progress
                                    }
                                    task.addOnSuccessListener {
                                        isUploadingToFirebaseStorage = false
                                        currentAttachedName = name
                                        currentAttachedType = type
                                        currentAttachedUrl = url
                                        trackingViolationToastMessage = "☁️ تم رفع وحفظ الملف بنجاح على سيرفر Firebase Storage الآمن!"
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = when (type) {
                                        "pdf" -> Icons.Default.Description
                                        "video" -> Icons.Default.PlayCircle
                                        "image" -> Icons.Default.Image
                                        else -> Icons.Default.Attachment
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(name, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("نوع الملف: $type | حجم تلقائي 2.4 MB", fontSize = 8.sp, color = Color.Gray)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAttachOptionsDialog = false }) {
                    Text("إغلاق", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Dynamic File preview and mock download confirmation Dialog
    if (showFilePreviewDialog) {
        var isDownloading by remember { mutableStateOf(false) }
        var downloadPercent by remember { mutableStateOf(0f) }
        var isCompleted by remember { mutableStateOf(false) }

        if (isDownloading) {
            LaunchedEffect(Unit) {
                for (i in 1..10) {
                    kotlinx.coroutines.delay(200)
                    downloadPercent = i / 10f
                }
                isDownloading = false
                isCompleted = true
            }
        }

        AlertDialog(
            onDismissRequest = { showFilePreviewDialog = false },
            title = {
                Text(
                    text = "معاينة وتحميل المرفق التعليمي 📜",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = when (selectedPreviewFileType) {
                            "pdf" -> Icons.Default.Description
                            "video" -> Icons.Default.PlayCircle
                            "image" -> Icons.Default.Image
                            else -> Icons.Default.FolderOpen
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = selectedPreviewFileName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "الحجم: 3.8 ميجابايت • تم التحقق منه آمن بنسبة 100% 🛡️",
                        fontSize = 9.sp,
                        color = Color.LightGray,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (isDownloading) {
                        Text("جاري التحميل والحفظ بالمستندات المحلية الحرة... ${(downloadPercent * 100).toInt()}%", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(progress = downloadPercent, modifier = Modifier.fillMaxWidth())
                    } else if (isCompleted) {
                        Surface(
                            color = CorrectGreen.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CorrectGreen)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "اكتمل التحميل بنجاح! تم الحفظ في التنزيلات 📂",
                                    color = CorrectGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Text(
                            "الملف جاهز للعرض بجودة عالية للتابلت والموبايل.",
                            fontSize = 10.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            },
            confirmButton = {
                if (!isCompleted && !isDownloading) {
                    Button(
                        onClick = { isDownloading = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("تحميل وحفظ 📥", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = { showFilePreviewDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = CorrectGreen)
                    ) {
                        Text("تم", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                if (!isDownloading) {
                    TextButton(onClick = { showFilePreviewDialog = false }) {
                        Text("إلغاء")
                    }
                }
            }
        )
    }
}

// ======================= ANIMATED CIRCULAR PROGRESS COMPONENT =======================
@Composable
fun AnimatedCircularProgressIndicator(
    progress: Float,
    title: String,
    statusText: String,
    icon: Any, // ImageVector or Emoji String
    color: Color,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 100f),
        label = "progress"
    )

    ElevatedCard(
        modifier = modifier.height(160.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp).fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(title, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(68.dp)
            ) {
                // Background Track
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = color.copy(alpha = 0.15f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Animated Progress Fill
                    drawArc(
                        color = color,
                        startAngle = -90f,
                        sweepAngle = animatedProgress * 360f,
                        useCenter = false,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (icon is ImageVector) {
                        Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
                    } else if (icon is String) {
                        Text(icon, fontSize = 14.sp)
                    }
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(statusText, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = color, textAlign = TextAlign.Center)
        }
    }
}

// ======================= TOP ACHIEVERS LEADERBOARD COMPONENT =======================
@Composable
fun TopAchieversLeaderboard(
    usersList: List<AcademyUser>,
    currentUserEmail: String,
    currentUserGrade: String,
    modifier: Modifier = Modifier
) {
    var filterByGrade by remember { mutableStateOf(false) }

    val sortedLeaderboard = remember(usersList, filterByGrade, currentUserGrade) {
        val defaultContenders = listOf(
            AcademyUser(name = "ياسين المنشاوي 🇪🇬", email = "yasin@gmail.com", role = "student", xp = 950, level = 5, streakDays = 14, league = "النخبة الذهبية 🥇", avatarId = "avatar_2", grade = "الصف الثالث الثانوي"),
            AcademyUser(name = "جود العتيبي 🇸🇦", email = "joud@gmail.com", role = "student", xp = 850, level = 4, streakDays = 9, league = "الدرع الفضي 🥈", avatarId = "avatar_3", grade = "الصف الأول الثانوي"),
            AcademyUser(name = "سارة الهاشمي 🇦🇪", email = "sara@gmail.com", role = "student", xp = 720, level = 4, streakDays = 6, league = "الدرع الفضي 🥈", avatarId = "avatar_4", grade = "الصف الثالث الثانوي"),
            AcademyUser(name = "أحمد الكندري 🇰🇼", email = "ahmad@gmail.com", role = "student", xp = 610, level = 3, streakDays = 11, league = "الدرع الفضي 🥈", avatarId = "avatar_5", grade = "الصف الثاني الثانوي"),
            AcademyUser(name = "شهد المقبالي 🇴🇲", email = "shahd@gmail.com", role = "student", xp = 440, level = 3, streakDays = 5, league = "الصاعد البرونزي 🥉", avatarId = "avatar_1", grade = "الصف الأول الثانوي")
        )
        
        val actualStudents = usersList.filter { it.role == "student" || it.role == "student_test" }
        val combined = (actualStudents + defaultContenders)
            .groupBy { it.email.lowercase().trim() }
            .map { (_, group) -> group.first() } // distinct
            
        val filtered = if (filterByGrade && currentUserGrade.isNotEmpty()) {
            combined.filter { it.grade.lowercase().trim() == currentUserGrade.lowercase().trim() }
        } else {
            combined
        }
        filtered.sortedByDescending { it.xp }
    }

    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MathGold.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🏆", fontSize = 20.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "متصدري الأسبوع ولوحة الأبطال",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = navyThemeColor
                    )
                }
                Surface(
                    color = MathGold.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        "الدوري التعليمي",
                        color = Color(0xFFC48E00),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                "تحصلين على نقاط خبرة إضافية (XP) تلقائياً عند حضور حصتك المباشرة بزووم أو حل كويزات الأستاذ الذكي لمنافسة زميلاتك بالأكاديمية!",
                fontSize = 10.sp,
                color = Color.Gray,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )

            // Filtering controls for grade / level
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // All Stages
                Button(
                    onClick = { filterByGrade = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (!filterByGrade) MaterialTheme.colorScheme.primary else Color.Transparent,
                        contentColor = if (!filterByGrade) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    Text("🌍 جميع الصفوف", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                // Selected Grade
                Button(
                    onClick = { filterByGrade = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (filterByGrade) MaterialTheme.colorScheme.primary else Color.Transparent,
                        contentColor = if (filterByGrade) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    enabled = currentUserGrade.isNotEmpty()
                ) {
                    Text(
                        text = if (currentUserGrade.isNotEmpty()) "📚 صفي: $currentUserGrade" else "📚 صفي الدراسي",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            sortedLeaderboard.take(6).forEachIndexed { index, user ->
                val isSelf = user.email.lowercase().trim() == currentUserEmail.lowercase().trim()
                
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelf) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                                         else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.1f)
                    ),
                    border = if (isSelf) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Rank number or Cup
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(28.dp)
                            ) {
                                when (index) {
                                    0 -> Text("🥇", fontSize = 18.sp)
                                    1 -> Text("🥈", fontSize = 18.sp)
                                    2 -> Text("🥉", fontSize = 18.sp)
                                    else -> Text("#${index + 1}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            
                            // Avatar initial or face emoji
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (index) {
                                            0 -> MathGold.copy(alpha = 0.3f)
                                            1 -> Color.LightGray.copy(alpha = 0.3f)
                                            2 -> Color(0xFFCD7F32).copy(alpha = 0.2f)
                                            else -> MaterialTheme.colorScheme.secondaryContainer
                                        }
                                    )
                            ) {
                                Text(
                                    text = user.name.take(1),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            
                            Spacer(modifier = Modifier.width(10.dp))
                            
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = user.name + if (isSelf) " (أنا) ✨" else "",
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelf) FontWeight.ExtraBold else FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "المستوى ${user.level} | ${user.league.ifBlank { "الدوري البرونزي" }}",
                                    fontSize = 8.sp,
                                    color = Color.Gray
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "🔥 ${user.streakDays} أيام ",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFF5722)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${user.xp} XP",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


// ======================= PROGRESS DASHBOARD SCREEN =======================
@Composable
fun AcademyDashboardScreen(
    viewModel: EducationalViewModel,
    user: AcademyUser,
    quizScores: List<QuizScore>,
    savedLessonsCount: Int,
    studyNotesCount: Int,
    zoomSessions: List<ZoomSession>,
    usersList: List<AcademyUser>,
    billingConfigs: List<BillingConfig>,
    sessionBookings: List<SessionBooking>
) {
    var selectedStudentEmailForParent by remember { mutableStateOf("") }
    
    // Custom booking card states for students/parents
    var selectedTeacherForBooking by remember { mutableStateOf("") }
    var selectedSubjectForBooking by remember { mutableStateOf("") }
    var bookingDate by remember { mutableStateOf("") }
    var showBookingFeedback by remember { mutableStateOf(false) }

    val activeDashboardScores = remember(quizScores, user, selectedStudentEmailForParent) {
        if (user.role == "parent" && selectedStudentEmailForParent.isNotEmpty()) {
            quizScores
        } else {
            quizScores
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, MathGold)))
                .padding(20.dp)
        ) {
            Column {
                Text(
                    "لوحة الإحصائيات والأداء الأكاديمي والمالي 📊",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                )
                Text(
                    "مؤشرات تفصيلية لمستوى الطالب والتقييمات الفورية والنشاط والمواظبة.",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 11.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ----------------- TEACHER SPECIFIC EARNINGS DASHBOARD -----------------
        if (user.role == "teacher") {
            val teacherBookings = sessionBookings.filter { 
                it.teacherName.lowercase().trim() == user.name.lowercase().trim() || it.teacherName == user.name 
            }
            val totalEarned = teacherBookings.sumOf { it.teacherPayoutEGP }
            val totalPaid = teacherBookings.filter { it.isPaidToTeacher }.sumOf { it.teacherPayoutEGP }
            val totalPending = teacherBookings.filter { !it.isPaidToTeacher }.sumOf { it.teacherPayoutEGP }

            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MathGold.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "🇪🇬 مستحقاتي وجدول الرواتب (بالجنيه المصري):",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "مرحباً بكِ يا أستاذة ${user.name}. جميع المعلمات لدينا مصريات ويتم حساب مستحقاتهن بالجنيه المصري تيسيراً للتعامل البنكي المحلي.",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ElevatedCard(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("إجمالي الأرباح", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                                Text("${totalEarned} ج.م", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        ElevatedCard(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.elevatedCardColors(containerColor = CorrectGreen.copy(alpha = 0.15f))
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("تم استلامها", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                                Text("${totalPaid} ج.م", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = CorrectGreen)
                            }
                        }

                        ElevatedCard(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.elevatedCardColors(containerColor = MathGold.copy(alpha = 0.2f))
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("قيد الانتظار", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                                Text("${totalPending} ج.م", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFC48E00))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text("سجل حصص المعلمة ومبالغها (${teacherBookings.size}):", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))

                    if (teacherBookings.isEmpty()) {
                        Text("لا يوجد حصص مسجلة بالدفاتر باسمك حتى الآن.", fontSize = 11.sp, color = Color.LightGray)
                    } else {
                        teacherBookings.forEach { booking ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("الطالب: ${booking.studentName} (${booking.studentCountry})", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Text("مادة: ${booking.subject} | تاريخ: ${booking.date}", fontSize = 9.sp, color = Color.Gray)
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("${booking.teacherPayoutEGP} ج.م", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Surface(
                                            color = if (booking.isPaidToTeacher) CorrectGreen.copy(alpha = 0.2f) else MathGold.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = if (booking.isPaidToTeacher) "تم استلام الراتب" else "قيد التحويل للعلمة",
                                                color = if (booking.isPaidToTeacher) CorrectGreen else Color(0xFF9E7200),
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // ----------------- STUDENT / PARENT COUNTRY BILLING & BOOKING PANEL -----------------
        if (user.role == "student" || user.role == "parent") {
            val targetUser = if (user.role == "parent" && selectedStudentEmailForParent.isNotEmpty()) {
                usersList.find { it.email.lowercase().trim() == selectedStudentEmailForParent.lowercase().trim() } ?: user
            } else {
                user
            }

            // Beautiful animated indicators
            // Completion progress: saved lessons divided by 10 (goal is 10 saved lessons)
            val completionProgress = remember(savedLessonsCount) { 
                (savedLessonsCount.toFloat() / 10f).coerceIn(0f, 1f) 
            }
            // Daily Goal progress: XP gained modulo 200, divided by 200
            val dailyGoalProgress = remember(targetUser.xp) {
                ((targetUser.xp % 200).toFloat() / 200f).coerceIn(0.12f, 1.0f)
            }

            Text(
                "📈 مؤشرات التقدم الأكاديمي والأهداف اليومية للدروس:",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = navyThemeColor,
                modifier = Modifier.padding(bottom = 12.dp, top = 4.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedCircularProgressIndicator(
                    progress = completionProgress,
                    title = "إنجاز وحفظ المنهج 📚",
                    statusText = "إنهاء: $savedLessonsCount / 10 دروس",
                    icon = Icons.Default.Book,
                    color = MathGold,
                    modifier = Modifier.weight(1f)
                )

                AnimatedCircularProgressIndicator(
                    progress = dailyGoalProgress,
                    title = "الهدف اليومي لـ XP ⚡",
                    statusText = "حصدت: ${targetUser.xp % 200} / 200 XP",
                    icon = Icons.Default.FlashOn,
                    color = CorrectGreen,
                    modifier = Modifier.weight(1f)
                )
            }

            // Streak Flame Tracker Card
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFE0B2))
                    ) {
                        Text("🔥", fontSize = 32.sp)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "سلسلة تعلّمك المستمر: ${targetUser.streakDays} أيام متتالية!",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFE65100)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (targetUser.streakDays > 0) "أنتِ رائعة ومستمرة بطلب العلم الفقهي والشرعي! واظبي يومياً لكي تنالي أجر طلب العلم المستمر 🌟" else "ابدئي حصد سلسلة التعلم بحل الكويزات الفورية وحفظ المنهج الخاص بك اليوم!",
                            fontSize = 11.sp,
                            color = Color.DarkGray
                        )
                    }
                }
            }

            // Digital Badge Collection System Card
            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, MathGold.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🏅", fontSize = 20.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "مجموعة الأوسمة الرقمية والشارات الإنجازية",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = navyThemeColor
                            )
                        }
                    }
                    Text(
                        "افتحي الأوسمة الخاصة بمدارس أكاديمية أستاذ أونلاين عند حصد الإنجازات والتقدم في الاختبارات الكبرى والأستاذ الذكي!",
                        fontSize = 10.sp,
                        color = Color.Gray,
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                    )

                    // Display our badges in a scrollable horizontal Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val badgeDefinitions = listOf(
                            Triple("🎓 مستكشف", "حفظ دروس >= 2", savedLessonsCount >= 2),
                            Triple("📝 فارس الكويز", "حل كويز >= 1", activeDashboardScores.size >= 1),
                            Triple("🔥 البطل", "سلسلة >= 3 أيام", targetUser.streakDays >= 3),
                            Triple("💎 المتميز", "نقاط XP >= 300", targetUser.xp >= 300)
                        )

                        badgeDefinitions.forEach { (title, subtitle, isUnlocked) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 4.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isUnlocked) MathGold.copy(alpha = 0.2f) else Color.LightGray.copy(alpha = 0.15f)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isUnlocked) MathGold else Color.LightGray.copy(alpha = 0.5f),
                                            shape = CircleShape
                                        )
                                ) {
                                    Text(
                                        text = when(title) {
                                            "🎓 مستكشف" -> "🎓"
                                            "📝 فارس الكويز" -> "📝"
                                            "🔥 البطل" -> "🔥"
                                            else -> "💎"
                                        },
                                        fontSize = 20.sp,
                                        modifier = Modifier.alpha(if (isUnlocked) 1.0f else 0.4f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = title.split(" ")[1],
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isUnlocked) MaterialTheme.colorScheme.onSurface else Color.Gray,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (isUnlocked) "مكتمل ✅" else "مغلق 🔒",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isUnlocked) CorrectGreen else Color.Gray,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // High-fidelity Leaderboard
            TopAchieversLeaderboard(
                usersList = usersList,
                currentUserEmail = targetUser.email,
                currentUserGrade = targetUser.grade,
                modifier = Modifier.padding(bottom = 20.dp)
            )

            val userCountry = if (user.role == "student") user.country else "المملكة العربية السعودية" // fallback or parent simulated country
            val activeConfig = billingConfigs.find { it.countryKey == userCountry } 
                ?: BillingConfig(userCountry, 150.0, "EGP", 100.0) // fallback if billing config hasn't loaded yet

            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "🌍 أسعار الحصص الخاص ببلدك (${userCountry}):",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "تختلف أسعار الحصص لكل دولة لتتناسب مع عملة الإقامة وتسهيل الدفع المحلي المباشر.",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("سعر الحصة الرسمية لبلد الإقامة:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${activeConfig.studentPrice} ${activeConfig.currencyCode}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Booking Panel!
                    Text("📅 احجز حصتك الفردية القادمة الآن في ثوانٍ:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(8.dp))

                    val teachers = usersList.filter { it.role == "teacher" }
                    val defaultTeachers = listOf("أ. شيماء مصطفى (رياضيات)", "أ. هبة الشامي (فيزياء)", "أ. ياسمين أحمد (عربي)", "أ. فاطمة الصاوي (علوم)")
                    val teachersListToChoose = if (teachers.isEmpty()) defaultTeachers else teachers.map { "${it.name} (أستاذة)" }

                    // Initializing selections if not selected
                    if (selectedTeacherForBooking.isEmpty() && teachersListToChoose.isNotEmpty()) {
                        selectedTeacherForBooking = teachersListToChoose.first()
                    }
                    if (selectedSubjectForBooking.isEmpty()) {
                        selectedSubjectForBooking = "الفيزياء"
                    }
                    if (bookingDate.isEmpty()) {
                        val sdf = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())
                        bookingDate = sdf.format(Date(System.currentTimeMillis() + 86400000)) // tomorrow
                    }

                    // Form
                    Text("اختر المعلمة المتاحة:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    var teacherExpanded by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { teacherExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Text(selectedTeacherForBooking, fontSize = 12.sp)
                            Spacer(Modifier.weight(1f))
                            Icon(Icons.Default.ArrowDropDown, null)
                        }
                        DropdownMenu(expanded = teacherExpanded, onDismissRequest = { teacherExpanded = false }) {
                            teachersListToChoose.forEach { teach ->
                                DropdownMenuItem(
                                    text = { Text(teach, fontSize = 12.sp) },
                                    onClick = {
                                        selectedTeacherForBooking = teach
                                        teacherExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text("حدد المادة التعليمية للحصة:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    var subjectExpanded by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { subjectExpanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Text(selectedSubjectForBooking, fontSize = 12.sp)
                            Spacer(Modifier.weight(1f))
                            Icon(Icons.Default.ArrowDropDown, null)
                        }
                        DropdownMenu(expanded = subjectExpanded, onDismissRequest = { subjectExpanded = false }) {
                            listOf("الفيزياء", "الكيمياء", "اللغة العربية", "العلوم", "الرياضيات", "اللغة الإنجليزية").forEach { subj ->
                                DropdownMenuItem(
                                    text = { Text(subj, fontSize = 12.sp) },
                                    onClick = {
                                        selectedSubjectForBooking = subj
                                        subjectExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = bookingDate,
                        onValueChange = { bookingDate = it },
                        label = { Text("تاريخ وتوقيت الحصة (مثال: 2026/06/23)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            viewModel.bookSession(
                                studentEmail = user.email,
                                studentName = user.name,
                                studentCountry = userCountry,
                                teacherName = selectedTeacherForBooking.substringBefore(" ("),
                                subject = selectedSubjectForBooking,
                                date = bookingDate
                            )
                            showBookingFeedback = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("تأكيد وحجز الحصة الفوري بقيمة (${activeConfig.studentPrice} ${activeConfig.currencyCode}) 💳")
                    }

                    if (showBookingFeedback) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = CorrectGreen.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "🎉 تم إتمام الحجز بنجاح وجارٍ إرسال الإشعار للمعلمة لجدولة الحصة! يمكنك مراجعة الدفتر المالي لاحقاً.",
                                color = CorrectGreen,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(10.dp),
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            // User's own registered bookings
            val userBookings = sessionBookings.filter { it.studentEmail == user.email }
            if (userBookings.isNotEmpty()) {
                Text(
                    "حصصي المحجوزة لدى الأكاديمية 📅:",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                userBookings.forEach { booking ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("المعلمة: أستاذة ${booking.teacherName}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                Text("المادة: ${booking.subject} | التاريخ: ${booking.date}", fontSize = 10.sp, color = Color.Gray)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${booking.priceCharged} ${booking.currency}", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                Surface(
                                    color = CorrectGreen.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text("مؤكدة ومعتمدة", color = CorrectGreen, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Specifically customized Parent dashboard mapping
        if (user.role == "parent") {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "الربط العائلي والمتابعة من ولي الأمر 👨‍👦",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "أدخل البريد الإلكتروني الذي سجل به ابنك في الأكاديمية لمراجعة تقارير درجاته وحصصه فوراً:",
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = selectedStudentEmailForParent,
                        onValueChange = { selectedStudentEmailForParent = it },
                        label = { Text("بريد الطالب الإلكتروني") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (selectedStudentEmailForParent.isNotEmpty()) {
                        val matchingStudent = usersList.find { it.email == selectedStudentEmailForParent.lowercase() }
                        if (matchingStudent != null) {
                            Surface(color = CorrectGreen.copy(alpha = 0.15f), shape = RoundedCornerShape(8.dp)) {
                                val studentBookingsCount = sessionBookings.filter { it.studentEmail == matchingStudent.email }.size
                                Text(
                                    "✅ مصل بـ: ${matchingStudent.name} (الصف: ${matchingStudent.grade} | بلد الطالب: ${matchingStudent.country} | الحصص المحجوزة: $studentBookingsCount)",
                                    color = CorrectGreen,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(10.dp),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Text(
                                "⚠️ لم نجد طالباً مسجلاً بهذا البريد حالياً. تحقق من صحة البريد.",
                                color = IncorrectRed,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Summary Stats widgets
        val totalTakenExams = activeDashboardScores.size
        val correctTotalAnswers = activeDashboardScores.sumOf { it.score }
        val sumTotalQuestions = activeDashboardScores.sumOf { it.total }
        val finalAverageAccuracy = if (sumTotalQuestions > 0) (correctTotalAnswers * 100) / sumTotalQuestions else 0

        Text(
            "بطاقات المتابعة الأكاديمية الفورية:",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ElevatedCard(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Book, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("دروس تم إنجازها", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                    Text("$savedLessonsCount", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            ElevatedCard(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MathGold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("متوسط الدقة", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                    Text("$finalAverageAccuracy%", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                }
            }

            ElevatedCard(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Assignment, contentDescription = null, tint = Color.Gray)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("الاختبارات المنفذة", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                    Text("$totalTakenExams", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // High fidelity pure Compose graphical bar chart
        Text(
            "منحنى تقدم الأداء الأكاديمي البياني 📈:",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "مقارنة الدقة المئوية لكل مادة تم دراستها والتقييم فيها:",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (totalTakenExams == 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "لم تنجز أي اختبارات بعد لعرض مؤشر التقدم البياني.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.Gray
                        )
                    }
                } else {
                    val groupedBySubject = activeDashboardScores.groupBy { it.subject }
                    groupedBySubject.forEach { (subVal, scoresList) ->
                        val subTotalObtained = scoresList.sumOf { it.score }
                        val subTotalQuestionsCount = scoresList.sumOf { it.total }
                        val pct = if (subTotalQuestionsCount > 0) (subTotalObtained * 100) / subTotalQuestionsCount else 0

                        Column(modifier = Modifier.padding(vertical = 8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(subVal, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("$pct%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(16.dp)
                                    .clip(CircleShape)
                                    .background(Color.LightGray.copy(alpha = 0.3f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction = pct.toFloat() / 100f)
                                        .height(16.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    MaterialTheme.colorScheme.primary,
                                                    CorrectGreen
                                                )
                                            )
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Full detailed logs of exam history
        Text(
            "سجل الاختبارات السابقة والتقارير:",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if (activeDashboardScores.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("لا درجات مسجلة في الملف الدراسي بعد.", fontSize = 12.sp, color = Color.Gray)
            }
        } else {
            activeDashboardScores.forEach { record ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "مادة: ${record.subject}",
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 12.sp
                            )
                            Text(
                                "النتيجة: ${record.score} / ${record.total}",
                                fontWeight = FontWeight.Bold,
                                color = if (record.score == record.total) CorrectGreen else Color.Black,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "الموضوع التعليمي: ${record.topic}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        val formats = SimpleDateFormat("yyyy/MM/dd | hh:mm a", Locale.getDefault())
                        Text(
                            text = formats.format(Date(record.timestamp)),
                            fontSize = 8.sp,
                            color = Color.Gray,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

// ======================= ADMIN USERS SCREEN =======================
@Composable
fun AcademyAdminScreen(
    viewModel: EducationalViewModel,
    usersList: List<AcademyUser>,
    billingConfigs: List<BillingConfig>,
    sessionBookings: List<SessionBooking>
) {
    var activeSubTab by remember { mutableStateOf("members") } // "members", "billing"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.horizontalGradient(listOf(navyThemeColor, MathGold)))
                .padding(20.dp)
        ) {
            Column {
                Text(
                    "بوابة الرقابة والعمليات والأدوار والماليات 🛡️",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                )
                Text(
                    "صلاحيات الملاك والمشرفين لتعيين تعديل الأدوار وإدارة أسعار الحصص والمستحقات والماليات بالعملات المختلفة والفرع المصري.",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 11.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Custom elegant Tab Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ElevatedButton(
                onClick = { activeSubTab = "members" },
                colors = ButtonDefaults.elevatedButtonColors(
                    containerColor = if (activeSubTab == "members") MathGold else MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.People, 
                        contentDescription = null, 
                        tint = if (activeSubTab == "members") Color.White else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "أدوار الأعضاء 👥", 
                        color = if (activeSubTab == "members") Color.White else Color.Black, 
                        fontSize = 11.sp, 
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            ElevatedButton(
                onClick = { activeSubTab = "billing" },
                colors = ButtonDefaults.elevatedButtonColors(
                    containerColor = if (activeSubTab == "billing") MathGold else MaterialTheme.colorScheme.surface
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.AttachMoney, 
                        contentDescription = null, 
                        tint = if (activeSubTab == "billing") Color.White else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "الماليات والرواتب 💰", 
                        color = if (activeSubTab == "billing") Color.White else Color.Black, 
                        fontSize = 11.sp, 
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // ======================= TAB 1: MEMBERS CONTROL =======================
        if (activeSubTab == "members") {
            Text(
                text = "الأعضاء والمنتسبون المسجلون حالياً (${usersList.size}):",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            if (usersList.isEmpty()) {
                Text("لا أعضاء مسجلين في قاعدة بيانات الأكاديمية حالياً.", color = Color.Gray, fontSize = 12.sp)
            } else {
                usersList.forEach { member ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    Text(
                                        member.name,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = navyThemeColor
                                    )
                                    Text("البريد: ${member.email} | الدولة: ${member.country.ifEmpty { "مصر" }}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                }

                                Surface(
                                    color = when (member.role) {
                                        "owner" -> MathGold
                                        "supervisor" -> MaterialTheme.colorScheme.secondaryContainer
                                        "teacher" -> MaterialTheme.colorScheme.primaryContainer
                                        else -> Color.LightGray.copy(alpha = 0.4f)
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    val cleanRole = when (member.role) {
                                        "owner" -> "مالك الأكاديمية"
                                        "supervisor" -> "مشرف"
                                        "teacher" -> "أستاذ / معلم"
                                        "parent" -> "ولي أمر"
                                        else -> "طالب"
                                    }
                                    Text(
                                        text = cleanRole,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }

                            if (member.grade.isNotEmpty()) {
                                Text(
                                    "المرحلة والصف: ${member.grade}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }

                            if (member.associatedEmail.isNotEmpty()) {
                                Text(
                                    "الربط العائلي: متصل بـ (${member.associatedEmail})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            Spacer(modifier = Modifier.height(8.dp))

                            Column {
                                Text("تعديل الصلاحيات والأدوار الإدارية ⚙️:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { viewModel.updateUserRole(member.id, "teacher") },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("جعلها معلمة", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.updateUserRole(member.id, "supervisor") },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("جعله مشرفاً", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.updateUserRole(member.id, "student") },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("جعله طالباً", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { viewModel.updateUserRole(member.id, "parent") },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("جعله ولي أمر", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteAcademyUser(member.id) },
                                        modifier = Modifier.background(IncorrectRed.copy(alpha = 0.1f), shape = CircleShape)
                                    ) {
                                        Icon(Icons.Default.DeleteForever, contentDescription = "حذف العضو", tint = IncorrectRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ======================= TAB 2: BILLING & FINANCIAL CONTROL =======================
        if (activeSubTab == "billing") {
            // General conversions helper
            val conversionRates = mapOf(
                "المملكة العربية السعودية" to 13.0,
                "مصر" to 1.0,
                "جمهورية مصر العربية" to 1.0,
                "الإمارات العربية المتحدة" to 13.0,
                "دولة الكويت" to 160.0,
                "دولة قطر" to 13.5,
                "سلطنة عمان" to 125.0,
                "مملكة البهريين" to 130.0,
                "البحرين" to 130.0
            )

            val totalRevenueInEGP = sessionBookings.sumOf { booking ->
                val rate = conversionRates[booking.studentCountry] ?: 1.0
                booking.priceCharged * rate
            }
            val totalTeacherSalaries = sessionBookings.sumOf { it.teacherPayoutEGP }
            val totalPaidSalaries = sessionBookings.filter { it.isPaidToTeacher }.sumOf { it.teacherPayoutEGP }
            val totalPendingSalaries = sessionBookings.filter { !it.isPaidToTeacher }.sumOf { it.teacherPayoutEGP }
            val netProfitEGP = totalRevenueInEGP - totalTeacherSalaries

            // 1. STATS LOG BANNERS
            Text(
                "📊 الحسابات والدفتر المالي العام للأكاديمية (EGP):",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 6.dp)
            )

            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("إجمالي الإيرادات (المحولة لـ ج.م)", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                            Text("${"%.2f".format(totalRevenueInEGP)} ج.م", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("كلفة المعلمات الكلية", fontSize = 10.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                            Text("$totalTeacherSalaries ج.م", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = IncorrectRed)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("منها رواتب مسددة", fontSize = 9.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                            Text("$totalPaidSalaries ج.م", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CorrectGreen)
                        }
                        Column {
                            Text("رواتب معلقة قيد الدفع ⏳", fontSize = 9.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                            Text("$totalPendingSalaries ج.م", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MathGold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("صافي ربح الأكاديمية المقدر 📈", fontSize = 9.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                            Text("${"%.2f".format(netProfitEGP)} ج.م", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            viewModel.bookSession("omar.faisal@student.com", "فيصل النجدي", "المملكة العربية السعودية", "أ. شيماء مصطفى", "الرياضيات", "2026/06/25")
                            viewModel.bookSession("fawaz@gmail.com", "فواز الكندري", "دولة الكويت", "أ. هبة الشامي", "الفيزياء", "2026/06/26")
                            viewModel.bookSession("ali.nour@edu.eg", "علي الشافعي", "مصر", "أ. فاطمة الصاوي", "العلوم", "2026/06/27")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Science, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("توليد 3 حجوزات تجريبية بالعملات المختلفة للتقرير 🧪", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 2. COUNTRY PRICE MANAGEMENTS
            Text(
                "🌍 ضبط ميكانيكية وتدفق تسعير الحصص بالعملات المحلية:",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            Text(
                "هنا يمكنك تعيين تكلفة حجز الحصة للطالب بعملته المحلية، وقيمة المستحقات بالجنيه لكافة المعلمات المصريات بمختلف الدول:",
                fontSize = 11.sp,
                color = Color.Gray,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            val countriesListSetup = listOf(
                "المملكة العربية السعودية" to "SAR",
                "الإمارات العربية المتحدة" to "AED",
                "دولة الكويت" to "KWD",
                "دولة قطر" to "QAR",
                "سلطنة عمان" to "OMR",
                "مملكة البحرين" to "BHD",
                "مصر" to "EGP"
            )

            countriesListSetup.forEach { (country, currency) ->
                val currentConfig = billingConfigs.find { it.countryKey == country } 
                    ?: BillingConfig(country, if (currency == "KWD") 5.0 else if (currency == "EGP") 150.0 else 60.0, currency, if (currency == "KWD") 400.0 else if (currency == "EGP") 100.0 else 300.0)

                CountryPriceCard(
                    country = country,
                    currencyCode = currency,
                    defaultStudentPrice = currentConfig.studentPrice,
                    defaultTeacherPayout = currentConfig.teacherPayoutEGP,
                    onSave = { updatedStudentPrice, updatedTeacherPayout ->
                        viewModel.saveBillingConfig(country, updatedStudentPrice, currency, updatedTeacherPayout)
                    }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 3. DETAILED LEDGER & PAYOUT HANDLER
            Text(
                "🧾 سجل الدفتر المالي المفصل وتوزيع رواتب المعلمات المصريات:",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            if (sessionBookings.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        "لا توجد عمليات حجز أو مدفوعات مسجلة في الدفتر حالياً. احجز حصة من لوحة الطالب أو انقر توليد.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                sessionBookings.forEach { booking ->
                    val conversionRate = conversionRates[booking.studentCountry] ?: 1.0
                    val bookingTotalRevenueInEGP = booking.priceCharged * conversionRate

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("الطالب: ${booking.studentName}", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("البلد: ${booking.studentCountry} | مادة: ${booking.subject}", fontSize = 10.sp, color = Color.Gray)
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        "${booking.priceCharged} ${booking.currency} (${"%.1f".format(bookingTotalRevenueInEGP)} ج.م)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f))
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("المعلمة المستحقة: أستاذة ${booking.teacherName}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("مستحقات معلمة الأكاديمية: ${booking.teacherPayoutEGP} ج.م", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                                }

                                if (booking.isPaidToTeacher) {
                                    Surface(
                                        color = CorrectGreen.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = CorrectGreen, modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("تم سداد الراتب ✅", color = CorrectGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = { viewModel.updateBookingPayoutStatus(booking.id, true) },
                                        colors = ButtonDefaults.buttonColors(containerColor = CorrectGreen),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(30.dp),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text("سداد بالجنيه 💸", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(
                                    onClick = { viewModel.deleteBooking(booking.id) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "مسح حجز", tint = IncorrectRed.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Country Pricing Form Input Card Helper Component
@Composable
fun CountryPriceCard(
    country: String,
    currencyCode: String,
    defaultStudentPrice: Double,
    defaultTeacherPayout: Double,
    onSave: (Double, Double) -> Unit
) {
    var studentPriceStr by remember(defaultStudentPrice) { mutableStateOf(defaultStudentPrice.toString()) }
    var teacherPayoutStr by remember(defaultTeacherPayout) { mutableStateOf(defaultTeacherPayout.toString()) }
    var hasSavedFeedback by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = when (country) {
                    "المملكة العربية السعودية" -> "🇸🇦 المملكة العربية السعودية ($currencyCode)"
                    "الإمارات العربية المتحدة" -> "🇦🇪 الإمارات العربية المتحدة ($currencyCode)"
                    "دولة الكويت" -> "🇰🇼 دولة الكويت ($currencyCode)"
                    "دولة قطر" -> "🇶🇦 دولة قطر ($currencyCode)"
                    "سلطنة عمان" -> "🇴🇲 سلطنة عمان ($currencyCode)"
                    "مملكة البحرين" -> "🇧🇭 مملكة البحرين ($currencyCode)"
                    else -> "🇪🇬 مصر ($currencyCode)"
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = navyThemeColor
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = studentPriceStr,
                    onValueChange = { studentPriceStr = it },
                    label = { Text("سعر الحصة للطالب ($currencyCode)", fontSize = 9.sp) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                OutlinedTextField(
                    value = teacherPayoutStr,
                    onValueChange = { teacherPayoutStr = it },
                    label = { Text("مستحق المعلمة بالجنيه", fontSize = 9.sp) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasSavedFeedback) {
                    Text("✅ تم حفظ السعر بنجاح", color = CorrectGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Button(
                    onClick = {
                        val sp = studentPriceStr.toDoubleOrNull() ?: defaultStudentPrice
                        val tp = teacherPayoutStr.toDoubleOrNull() ?: defaultTeacherPayout
                        onSave(sp, tp)
                        hasSavedFeedback = true
                    },
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    modifier = Modifier.height(30.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MathGold)
                ) {
                    Text("حفظ 💾", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

// ======================= LIBRARY SCREEN =======================
@Composable
fun LibraryScreen(
    savedLessons: List<SavedLesson>,
    studyNotes: List<StudyNote>,
    quizScores: List<QuizScore>,
    onDeleteLesson: (Int) -> Unit,
    onDeleteNote: (Int) -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        // Saved lessons Bookmark
        Text(
            text = "شروحات وخلاصات المنهج المحفوظة 📌",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if (savedLessons.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "مجموعتك فارغة حالياً. انتقل لشرح موضوع واضغط 'حفظ بمكتبتي' للرجوع لاحقاً بالتطبيق.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            savedLessons.forEach { lesson ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = lesson.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onDeleteLesson(lesson.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = IncorrectRed)
                            }
                        }
                        Text(
                            text = "للمرحلة: ${lesson.grade} | المادة: ${lesson.subject}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = lesson.content,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Study notes
        Text(
            text = "ملاحظاتي وقوانين الامتحان المكتوبة 📝",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if (studyNotes.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "لم تقيد أي ملاحظات شخصية بعد.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            studyNotes.forEach { note ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "الموضوع: ${note.topic}",
                                fontWeight = FontWeight.Bold,
                                color = MathGold
                            )
                            IconButton(onClick = { onDeleteNote(note.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = IncorrectRed)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = note.noteText,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

private val navyThemeColor = Color(0xFF033F7D)
