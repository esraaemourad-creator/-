package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountRole
import com.example.data.AlTamayuzRepository
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.Classroom
import com.example.data.Flashcard
import com.example.data.FocusSession
import com.example.data.PointLog
import com.example.data.QuizQuestion
import com.example.data.Student
import com.example.data.StudentTask
import com.example.data.TaskPriority
import com.example.data.UserAccount
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

class MainViewModel(
  private val repository: AlTamayuzRepository,
  val currentUserId: String,
) : ViewModel() {

  private fun <T> Flow<T>.toSafeUiState(tag: String, fallbackMsg: String): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(tag, fallbackMsg, rootError)
        emit(UiState.Error(rootError.localizedMessage ?: fallbackMsg))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val classroomsState: StateFlow<UiState<List<Classroom>>> =
    repository.observeClassrooms(currentUserId)
      .toSafeUiState(TAG, "تعذر تحميل الفصول الدراسية")

  val studentsState: StateFlow<UiState<List<Student>>> =
    repository.observeStudents(currentUserId)
      .toSafeUiState(TAG, "تعذر تحميل الطلاب")

  val pointLogsState: StateFlow<UiState<List<PointLog>>> =
    repository.observePointLogs(currentUserId)
      .toSafeUiState(TAG, "تعذر تحميل سجل النقاط")

  val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
    repository.observeAttendanceRecords(currentUserId)
      .toSafeUiState(TAG, "تعذر تحميل سجل الحضور")

  val questionsState: StateFlow<UiState<List<QuizQuestion>>> =
    repository.observeQuestions(currentUserId)
      .toSafeUiState(TAG, "تعذر تحميل بنك الأسئلة")

  val userAccountState: StateFlow<UiState<UserAccount?>> =
    repository.observeUserAccount(currentUserId)
      .toSafeUiState(TAG, "تعذر تحميل بيانات الحساب")

  val userProfileState: StateFlow<UiState<UserProfile?>> =
    repository.observeUserProfile(currentUserId)
      .toSafeUiState(TAG, "تعذر تحميل نوع الحساب")

  val studentTasksState: StateFlow<UiState<List<StudentTask>>> =
    repository.observeStudentTasks(currentUserId)
      .toSafeUiState(TAG, "تعذر تحميل المهام الدراسية")

  val flashcardsState: StateFlow<UiState<List<Flashcard>>> =
    repository.observeFlashcards(currentUserId)
      .toSafeUiState(TAG, "تعذر تحميل بطاقات المراجعة")

  val focusSessionsState: StateFlow<UiState<List<FocusSession>>> =
    repository.observeFocusSessions(currentUserId)
      .toSafeUiState(TAG, "تعذر تحميل جلسات التركيز")

  private val _selectedClassroomId = MutableStateFlow<String?>(null)
  val selectedClassroomId: StateFlow<String?> = _selectedClassroomId.asStateFlow()

  private val _selectedDateKey = MutableStateFlow(todayKey())
  val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

  private val _feedback = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val feedback: SharedFlow<String> = _feedback.asSharedFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  fun selectClassroom(classroomId: String?) {
    _selectedClassroomId.value = classroomId
  }

  fun shiftDate(days: Int) {
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    try {
      cal.time = formatter.parse(_selectedDateKey.value) ?: Calendar.getInstance().time
    } catch (_: Exception) {
      // Keep today
    }
    cal.add(Calendar.DAY_OF_MONTH, days)
    _selectedDateKey.value = formatter.format(cal.time)
  }

  fun setToday() {
    _selectedDateKey.value = todayKey()
  }

  private fun notify(message: String) {
    _feedback.tryEmit(message)
  }

  fun createClassroom(
    name: String,
    subject: String,
    gradeLevel: String,
    colorKey: String,
    onDone: (String) -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      repository.createClassroom(name, subject, gradeLevel, colorKey)
        .onSuccess { newId ->
          _selectedClassroomId.value = newId
          notify("تم إنشاء الفصل بنجاح")
          onDone(newId)
        }
        .onFailure { notify(it.localizedMessage ?: "تعذر إنشاء الفصل") }
      _isBusy.value = false
    }
  }

  fun updateClassroom(
    classroomId: String,
    name: String,
    subject: String,
    gradeLevel: String,
    colorKey: String,
    onDone: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      repository.updateClassroom(classroomId, name, subject, gradeLevel, colorKey)
        .onSuccess {
          notify("تم تحديث بيانات الفصل")
          onDone()
        }
        .onFailure { notify(it.localizedMessage ?: "تعذر تحديث الفصل") }
      _isBusy.value = false
    }
  }

  fun deleteClassroom(classroomId: String, studentIds: List<String>, onDone: () -> Unit = {}) {
    viewModelScope.launch {
      _isBusy.value = true
      repository.deleteClassroom(classroomId, studentIds)
        .onSuccess {
          if (_selectedClassroomId.value == classroomId) {
            _selectedClassroomId.value = null
          }
          notify("تم حذف الفصل")
          onDone()
        }
        .onFailure { notify(it.localizedMessage ?: "تعذر حذف الفصل") }
      _isBusy.value = false
    }
  }

  fun addStudents(
    classroomId: String,
    rawNames: List<String>,
    currentCount: Long,
    onDone: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      repository.addStudentsBatch(classroomId, rawNames, currentCount)
        .onSuccess { added ->
          notify("تمت إضافة $added من الطلاب بنجاح")
          onDone()
        }
        .onFailure { notify(it.localizedMessage ?: "تعذر إضافة الطلاب") }
      _isBusy.value = false
    }
  }

  fun updateStudentName(studentId: String, name: String, onDone: () -> Unit = {}) {
    viewModelScope.launch {
      repository.updateStudentName(studentId, name)
        .onSuccess {
          notify("تم تعديل اسم الطالب")
          onDone()
        }
        .onFailure { notify(it.localizedMessage ?: "تعذر تعديل الاسم") }
    }
  }

  fun deleteStudent(student: Student, currentClassCount: Long, onDone: () -> Unit = {}) {
    viewModelScope.launch {
      repository.deleteStudent(student, currentClassCount)
        .onSuccess {
          notify("تم حذف الطالب")
          onDone()
        }
        .onFailure { notify(it.localizedMessage ?: "تعذر حذف الطالب") }
    }
  }

  fun adjustPoints(
    student: Student,
    delta: Int,
    reason: String,
    awardStar: Boolean = delta > 0,
  ) {
    viewModelScope.launch {
      repository.adjustStudentPoints(student, delta, reason, awardStar)
        .onSuccess {
          val sign = if (delta > 0) "+$delta" else "$delta"
          notify("${student.name}: $sign نقطة")
        }
        .onFailure { notify(it.localizedMessage ?: "تعذر تحديث النقاط") }
    }
  }

  fun resetClassroomPoints(students: List<Student>) {
    if (students.isEmpty()) return
    viewModelScope.launch {
      _isBusy.value = true
      repository.resetClassroomPoints(students)
        .onSuccess { notify("تم تصفير نقاط طلاب الفصل") }
        .onFailure { notify(it.localizedMessage ?: "تعذر تصفير النقاط") }
      _isBusy.value = false
    }
  }

  fun updateAttendanceStatus(
    classroomId: String,
    dateKey: String,
    studentId: String,
    status: AttendanceStatus,
    existingRecord: AttendanceRecord?,
    allStudentsInClass: List<Student>,
  ) {
    val updatedMap = mutableMapOf<String, String>()
    allStudentsInClass.forEach { stu ->
      updatedMap[stu.id] = existingRecord?.statuses?.get(stu.id) ?: AttendanceStatus.PRESENT.key
    }
    updatedMap[studentId] = status.key
    viewModelScope.launch {
      repository.saveAttendance(
        classroomId = classroomId,
        dateKey = dateKey,
        statuses = updatedMap,
        existsAlready = existingRecord != null,
      ).onFailure { notify(it.localizedMessage ?: "تعذر حفظ الحضور") }
    }
  }

  fun markAllPresent(
    classroomId: String,
    dateKey: String,
    existingRecord: AttendanceRecord?,
    allStudentsInClass: List<Student>,
  ) {
    if (allStudentsInClass.isEmpty()) return
    val updatedMap = allStudentsInClass.associate { it.id to AttendanceStatus.PRESENT.key }
    viewModelScope.launch {
      repository.saveAttendance(
        classroomId = classroomId,
        dateKey = dateKey,
        statuses = updatedMap,
        existsAlready = existingRecord != null,
      )
        .onSuccess { notify("تم تسجيل جميع الطلاب حاضرين ✓") }
        .onFailure { notify(it.localizedMessage ?: "تعذر حفظ الحضور") }
    }
  }

  fun createQuestion(
    prompt: String,
    subject: String,
    options: List<String>,
    correctIndex: Int,
    points: Int,
    onDone: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      repository.createQuestion(prompt, subject, options, correctIndex, points)
        .onSuccess {
          notify("تمت إضافة السؤال إلى البنك")
          onDone()
        }
        .onFailure { notify(it.localizedMessage ?: "تعذر إضافة السؤال") }
      _isBusy.value = false
    }
  }

  fun deleteQuestion(questionId: String) {
    viewModelScope.launch {
      repository.deleteQuestion(questionId)
        .onSuccess { notify("تم حذف السؤال") }
        .onFailure { notify(it.localizedMessage ?: "تعذر حذف السؤال") }
    }
  }

  // --- Role Selection & Student Actions ---

  private var userInitRequested = false

  fun ensureUserAccountInitialized() {
    if (userInitRequested) return
    userInitRequested = true
    viewModelScope.launch {
      repository.ensureUserAccountExists(currentUserId)
        .onFailure { error ->
          userInitRequested = false
          Log.w(TAG, "Failed to initialize /users/$currentUserId", error)
          notify(error.localizedMessage ?: "تعذر حفظ بيانات الحساب في السحابة")
        }
    }
  }

  fun selectRole(role: AccountRole, displayName: String, profileExists: Boolean, onDone: () -> Unit = {}) {
    viewModelScope.launch {
      _isBusy.value = true
      repository.saveUserRole(role, displayName, profileExists)
        .onSuccess {
          val msg = if (role == AccountRole.TEACHER) "مرحباً بك في واجهة المعلم" else "مرحباً بك في واجهة الطالب"
          notify(msg)
          onDone()
        }
        .onFailure { notify(it.localizedMessage ?: "تعذر حفظ نوع الحساب") }
      _isBusy.value = false
    }
  }

  fun createStudentTask(title: String, subject: String, dueDate: String, priority: TaskPriority) {
    viewModelScope.launch {
      repository.createStudentTask(title, subject, dueDate, priority)
        .onSuccess { notify("تمت إضافة المهمة بنجاح") }
        .onFailure { notify(it.localizedMessage ?: "تعذر إضافة المهمة") }
    }
  }

  fun toggleStudentTask(task: StudentTask) {
    viewModelScope.launch {
      repository.toggleStudentTask(task)
        .onSuccess {
          notify(if (!task.completed) "أحسنت! تم إنجاز المهمة (+10 نقاط)" else "تمت إعادة المهمة لقيد التنفيذ")
        }
        .onFailure { notify(it.localizedMessage ?: "تعذر تحديث المهمة") }
    }
  }

  fun deleteStudentTask(taskId: String) {
    viewModelScope.launch {
      repository.deleteStudentTask(taskId)
        .onSuccess { notify("تم حذف المهمة") }
        .onFailure { notify(it.localizedMessage ?: "تعذر حذف المهمة") }
    }
  }

  fun createFlashcard(front: String, back: String, subject: String) {
    viewModelScope.launch {
      repository.createFlashcard(front, back, subject)
        .onSuccess { notify("تمت إضافة البطاقة للمراجعة") }
        .onFailure { notify(it.localizedMessage ?: "تعذر إضافة البطاقة") }
    }
  }

  fun toggleFlashcardMastered(card: Flashcard) {
    viewModelScope.launch {
      repository.toggleFlashcardMastered(card)
        .onSuccess {
          notify(if (!card.mastered) "ممتاز! أتقنت البطاقة (+5 نقاط)" else "تمت إعادتها للمراجعة")
        }
        .onFailure { notify(it.localizedMessage ?: "تعذر تحديث البطاقة") }
    }
  }

  fun deleteFlashcard(cardId: String) {
    viewModelScope.launch {
      repository.deleteFlashcard(cardId)
        .onSuccess { notify("تم حذف البطاقة") }
        .onFailure { notify(it.localizedMessage ?: "تعذر حذف البطاقة") }
    }
  }

  fun logFocusSession(minutes: Int, subject: String) {
    viewModelScope.launch {
      repository.logFocusSession(minutes, subject)
        .onSuccess { notify("رائع! تم تسجيل جلسة تركيز ($minutes دقيقة)") }
        .onFailure { notify(it.localizedMessage ?: "تعذر تسجيل الجلسة") }
    }
  }

  companion object {
    private const val TAG = "MainViewModel"
    private const val STOP_TIMEOUT_MILLIS = 5000L

    fun todayKey(): String =
      SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
  }
}
