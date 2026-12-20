package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Class
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.auth.performSignOut
import com.example.data.AccountRole
import com.example.data.AlTamayuzRepository
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ClassDetailScreen
import com.example.ui.screens.ClassesScreen
import com.example.ui.screens.GeminiAssistantScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.RoleSelectionScreen
import com.example.ui.screens.StudentHomeTab
import com.example.ui.screens.StudentProgressTab
import com.example.ui.screens.StudentStudyTab
import com.example.ui.screens.StudentTasksTab
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.AlTamayuzTheme
import com.example.ui.theme.AzureBright
import com.example.ui.theme.BrightGold
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDark
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    // Must run before setContent, ViewModels, or any Firebase operation.
    configureAppCheck(this, intent)
    enableEdgeToEdge()
    setContent {
      AlTamayuzTheme {
        AppRoot()
      }
    }
  }
}

private data class NavTab(
  val titleRes: Int,
  val activeIcon: ImageVector,
  val inactiveIcon: ImageVector,
)

private val teacherTabs = listOf(
  NavTab(R.string.tab_classes, Icons.Rounded.Class, Icons.Outlined.Class),
  NavTab(R.string.tab_tools, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
  NavTab(R.string.tab_attendance, Icons.Rounded.FactCheck, Icons.Outlined.FactCheck),
  NavTab(R.string.tab_leaderboard, Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents),
)

private val studentTabs = listOf(
  NavTab(R.string.student_tab_home, Icons.Rounded.Home, Icons.Outlined.Home),
  NavTab(R.string.student_tab_tasks, Icons.Rounded.TaskAlt, Icons.Outlined.TaskAlt),
  NavTab(R.string.student_tab_study, Icons.Rounded.AutoStories, Icons.Outlined.AutoStories),
  NavTab(R.string.student_tab_progress, Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents),
)

@Composable
private fun AppRoot() {
  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth ->
      currentUser = auth.currentUser
    }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
  } else {
    val uid = user.uid
    val displayName = user.displayName?.trim().orEmpty()
    key(uid) {
      AlTamayuzAuthenticatedApp(
        currentUserId = uid,
        displayName = displayName,
      )
    }
  }
}

@Composable
private fun AlTamayuzAuthenticatedApp(
  currentUserId: String,
  displayName: String,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val vm: MainViewModel = viewModel(
    key = currentUserId,
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) {
          "APPLICATION_KEY missing from CreationExtras"
        }
        val databaseId = app.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        MainViewModel(AlTamayuzRepository(db), currentUserId)
      }
    },
  )

  val userAccountState by vm.userAccountState.collectAsStateWithLifecycle()
  val userProfileState by vm.userProfileState.collectAsStateWithLifecycle()
  val isBusy by vm.isBusy.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(vm) {
    vm.ensureUserAccountInitialized()
  }

  LaunchedEffect(vm) {
    vm.feedback.collect { message ->
      snackbarHostState.showSnackbar(message)
    }
  }

  var showRoleChooser by remember { mutableStateOf(false) }

  val accountData = (userAccountState as? UiState.Success)?.data
  val profileData = (userProfileState as? UiState.Success)?.data
  val resolvedRole = AccountRole.fromKey(accountData?.role) ?: AccountRole.fromKey(profileData?.role)
  val stillLoading = resolvedRole == null &&
    (userAccountState is UiState.Loading || userProfileState is UiState.Loading)

  if (stillLoading) {
    RoleLoadingSplash()
  } else if (resolvedRole == null || showRoleChooser) {
    RoleSelectionScreen(
      userName = accountData?.name?.takeIf { it.isNotBlank() } ?: displayName,
      currentRole = resolvedRole,
      isBusy = isBusy,
      canNavigateBack = resolvedRole != null,
      onSelectRole = { role ->
        vm.selectRole(role, displayName, profileExists = profileData != null) {
          showRoleChooser = false
        }
      },
      onBack = { showRoleChooser = false },
      onSignOut = { performSignOut(credentialManager, scope) },
    )
  } else {
    val activeName = accountData?.name?.takeIf { it.isNotBlank() } ?: displayName
    when (resolvedRole) {
      AccountRole.TEACHER -> TeacherDashboardHost(
        vm = vm,
        teacherName = activeName,
        snackbarHostState = snackbarHostState,
        onSwitchRole = { showRoleChooser = true },
        onSignOut = { performSignOut(credentialManager, scope) },
      )
      AccountRole.STUDENT -> StudentDashboardHost(
        vm = vm,
        studentName = activeName,
        snackbarHostState = snackbarHostState,
        onSwitchRole = { showRoleChooser = true },
        onSignOut = { performSignOut(credentialManager, scope) },
      )
    }
  }
}

@Composable
private fun RoleLoadingSplash() {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Brush.verticalGradient(listOf(RoyalBlueDark, RoyalBlue, AzureBright))),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Surface(
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(2.5.dp, BrightGold),
        modifier = Modifier.size(104.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_altamayuz_logo),
          contentDescription = stringResource(R.string.cd_app_logo),
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      Spacer(Modifier.height(20.dp))
      CircularProgressIndicator(color = BrightGold, strokeWidth = 3.dp)
      Spacer(Modifier.height(12.dp))
      Text(
        text = "جارٍ تجهيز حسابك...",
        style = MaterialTheme.typography.titleMedium,
        color = Color.White,
      )
    }
  }
}

@Composable
private fun TeacherDashboardHost(
  vm: MainViewModel,
  teacherName: String,
  snackbarHostState: SnackbarHostState,
  onSwitchRole: () -> Unit,
  onSignOut: () -> Unit,
) {
  val classroomsState by vm.classroomsState.collectAsStateWithLifecycle()
  val studentsState by vm.studentsState.collectAsStateWithLifecycle()
  val pointLogsState by vm.pointLogsState.collectAsStateWithLifecycle()
  val attendanceState by vm.attendanceState.collectAsStateWithLifecycle()
  val questionsState by vm.questionsState.collectAsStateWithLifecycle()
  val selectedClassroomId by vm.selectedClassroomId.collectAsStateWithLifecycle()
  val selectedDateKey by vm.selectedDateKey.collectAsStateWithLifecycle()

  val classrooms = (classroomsState as? UiState.Success)?.data.orEmpty()
  val allStudents = (studentsState as? UiState.Success)?.data.orEmpty()
  val pointLogs = (pointLogsState as? UiState.Success)?.data.orEmpty()
  val attendanceRecords = (attendanceState as? UiState.Success)?.data.orEmpty()
  val questions = (questionsState as? UiState.Success)?.data.orEmpty()

  var currentTab by remember { mutableIntStateOf(0) }
  var openedClassroomId by remember { mutableStateOf<String?>(null) }
  var initialToolIndex by remember { mutableIntStateOf(0) }
  var showAiAssistant by remember { mutableStateOf(false) }

  AdaptiveDashboardScaffold(
    tabs = teacherTabs,
    currentTab = currentTab,
    hideNavigation = openedClassroomId != null || showAiAssistant,
    snackbarHostState = snackbarHostState,
    onSelectTab = { currentTab = it },
  ) {
    val openClass = openedClassroomId?.let { id -> classrooms.firstOrNull { it.id == id } }
    if (showAiAssistant) {
      GeminiAssistantScreen(
        role = AccountRole.TEACHER,
        onBack = { showAiAssistant = false },
        onSaveQuizQuestion = { draft ->
          vm.createQuestion(
            prompt = draft.prompt,
            subject = draft.subject,
            options = draft.options,
            correctIndex = draft.correctIndex,
            points = draft.points,
          )
        },
      )
    } else if (openClass != null) {
      val classStudents = allStudents.filter { it.classroomId == openClass.id }
      ClassDetailScreen(
        classroom = openClass,
        students = classStudents,
        pointLogs = pointLogs,
        onBack = { openedClassroomId = null },
        onAddStudents = { names ->
          vm.addStudents(openClass.id, names, classStudents.size.toLong())
        },
        onAdjustPoints = { stu, delta, reason, star ->
          vm.adjustPoints(stu, delta, reason, star)
        },
        onUpdateStudentName = { stu, newName ->
          vm.updateStudentName(stu.id, newName)
        },
        onDeleteStudent = { stu ->
          vm.deleteStudent(stu, classStudents.size.toLong())
        },
        onResetPoints = { list ->
          vm.resetClassroomPoints(list)
        },
      )
    } else {
      when (currentTab) {
        0 -> ClassesScreen(
          teacherName = teacherName,
          classroomsState = classroomsState,
          studentsState = studentsState,
          onOpenClassroom = { id ->
            vm.selectClassroom(id)
            openedClassroomId = id
          },
          onCreateClassroom = { name, subject, grade, colorKey ->
            vm.createClassroom(name, subject, grade, colorKey)
          },
          onUpdateClassroom = { id, name, subject, grade, colorKey ->
            vm.updateClassroom(id, name, subject, grade, colorKey)
          },
          onDeleteClassroom = { cls, stuIds ->
            vm.deleteClassroom(cls.id, stuIds)
          },
          onQuickOpenTool = { toolIdx ->
            initialToolIndex = toolIdx
            currentTab = 1
          },
          onOpenAiAssistant = { showAiAssistant = true },
          onSwitchRole = onSwitchRole,
          onSignOut = onSignOut,
        )
        1 -> ToolsScreen(
          initialToolIndex = initialToolIndex,
          classrooms = classrooms,
          allStudents = allStudents,
          selectedClassroomId = selectedClassroomId,
          questions = questions,
          onSelectClassroom = vm::selectClassroom,
          onAwardPoints = { stu, delta, reason, star ->
            vm.adjustPoints(stu, delta, reason, star)
          },
          onCreateQuestion = { prompt, subject, opts, correctIdx, pts ->
            vm.createQuestion(prompt, subject, opts, correctIdx, pts)
          },
          onDeleteQuestion = vm::deleteQuestion,
        )
        2 -> AttendanceScreen(
          classrooms = classrooms,
          allStudents = allStudents,
          attendanceRecords = attendanceRecords,
          selectedClassroomId = selectedClassroomId,
          selectedDateKey = selectedDateKey,
          onSelectClassroom = vm::selectClassroom,
          onShiftDate = vm::shiftDate,
          onSetToday = vm::setToday,
          onUpdateStatus = { clsId, date, stuId, status, rec, list ->
            vm.updateAttendanceStatus(clsId, date, stuId, status, rec, list)
          },
          onMarkAllPresent = { clsId, date, rec, list ->
            vm.markAllPresent(clsId, date, rec, list)
          },
        )
        3 -> LeaderboardScreen(
          teacherName = teacherName,
          classrooms = classrooms,
          allStudents = allStudents,
          onAwardQuickPoint = { stu ->
            vm.adjustPoints(stu, 1, "نقطة تشجيع من لوحة الشرف", true)
          },
        )
      }
    }
  }
}

@Composable
private fun StudentDashboardHost(
  vm: MainViewModel,
  studentName: String,
  snackbarHostState: SnackbarHostState,
  onSwitchRole: () -> Unit,
  onSignOut: () -> Unit,
) {
  val tasksState by vm.studentTasksState.collectAsStateWithLifecycle()
  val cardsState by vm.flashcardsState.collectAsStateWithLifecycle()
  val sessionsState by vm.focusSessionsState.collectAsStateWithLifecycle()

  val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
  val cards = (cardsState as? UiState.Success)?.data.orEmpty()
  val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()

  var currentTab by remember { mutableIntStateOf(0) }
  var showAiAssistant by remember { mutableStateOf(false) }

  AdaptiveDashboardScaffold(
    tabs = studentTabs,
    currentTab = currentTab,
    hideNavigation = showAiAssistant,
    snackbarHostState = snackbarHostState,
    onSelectTab = { currentTab = it },
  ) {
    if (showAiAssistant) {
      GeminiAssistantScreen(
        role = AccountRole.STUDENT,
        onBack = { showAiAssistant = false },
        onSaveFlashcard = { draft ->
          vm.createFlashcard(
            front = draft.front,
            back = draft.back,
            subject = draft.subject,
          )
        },
      )
    } else when (currentTab) {
      0 -> StudentHomeTab(
        studentName = studentName,
        tasksState = tasksState,
        cardsState = cardsState,
        sessionsState = sessionsState,
        onToggleTask = vm::toggleStudentTask,
        onOpenTab = { currentTab = it },
        onOpenAiAssistant = { showAiAssistant = true },
        onSwitchRole = onSwitchRole,
        onSignOut = onSignOut,
      )
      1 -> StudentTasksTab(
        tasksState = tasksState,
        onCreateTask = vm::createStudentTask,
        onToggleTask = vm::toggleStudentTask,
        onDeleteTask = vm::deleteStudentTask,
      )
      2 -> StudentStudyTab(
        cardsState = cardsState,
        sessionsState = sessionsState,
        onCreateCard = vm::createFlashcard,
        onToggleCardMastered = vm::toggleFlashcardMastered,
        onDeleteCard = vm::deleteFlashcard,
        onLogFocusSession = vm::logFocusSession,
      )
      3 -> StudentProgressTab(
        studentName = studentName,
        tasks = tasks,
        cards = cards,
        sessions = sessions,
        onSwitchRole = onSwitchRole,
      )
    }
  }
}

@Composable
private fun AdaptiveDashboardScaffold(
  tabs: List<NavTab>,
  currentTab: Int,
  hideNavigation: Boolean,
  snackbarHostState: SnackbarHostState,
  onSelectTab: (Int) -> Unit,
  content: @Composable () -> Unit,
) {
  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 700.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      bottomBar = {
        if (!useRail && !hideNavigation) {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
          ) {
            tabs.forEachIndexed { index, tab ->
              val selected = currentTab == index
              NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(index) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                    contentDescription = stringResource(tab.titleRes),
                  )
                },
                label = { Text(stringResource(tab.titleRes)) },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = MaterialTheme.colorScheme.primary,
                  selectedTextColor = MaterialTheme.colorScheme.primary,
                  indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                ),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      if (useRail && !hideNavigation) {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
            tabs.forEachIndexed { index, tab ->
              val selected = currentTab == index
              NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(index) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                    contentDescription = stringResource(tab.titleRes),
                  )
                },
                label = { Text(stringResource(tab.titleRes)) },
              )
            }
          }
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
          ) {
            Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
              content()
            }
          }
        }
      } else {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
          contentAlignment = Alignment.TopCenter,
        ) {
          Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
            content()
          }
        }
      }
    }
  }
}
