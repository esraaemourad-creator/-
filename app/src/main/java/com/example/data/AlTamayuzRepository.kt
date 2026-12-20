package com.example.data

import android.content.Context
import com.example.R
import com.example.ui.theme.BrandColorKey
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AlTamayuzRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً.")

  private fun userDoc(uid: String) = db.collection("users").document(uid)

  private fun safeColorKey(raw: String): String = BrandColorKey.fromKey(raw).key

  private fun generateDocId(prefix: String): String =
    "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

  private fun <T> Flow<T>.logFirestoreStreamError(
    uid: String,
    operationType: OperationType,
    path: String,
  ): Flow<T> = catch { error ->
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val exceptionToLog = firestoreError ?: (error as? Exception)
    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
      handleFirestoreError(exceptionToLog, operationType, path)
    }
    throw error
  }

  // --- Real-time Observers ---

  fun observeClassrooms(expectedUid: String): Flow<List<Classroom>> = flow {
    val uid = requireUserId()
    check(uid == expectedUid) { "تغيّر الحساب النشط." }
    val path = "users/$uid/classrooms"
    emitAll(
      userDoc(uid).collection("classrooms")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            Classroom::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logFirestoreStreamError(uid, OperationType.LIST, path)
    )
  }

  fun observeStudents(expectedUid: String): Flow<List<Student>> = flow {
    val uid = requireUserId()
    check(uid == expectedUid) { "تغيّر الحساب النشط." }
    val path = "users/$uid/students"
    emitAll(
      userDoc(uid).collection("students")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            Student::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).sortedWith(compareByDescending<Student> { it.points }.thenBy { it.name })
        }
        .logFirestoreStreamError(uid, OperationType.LIST, path)
    )
  }

  fun observePointLogs(expectedUid: String): Flow<List<PointLog>> = flow {
    val uid = requireUserId()
    check(uid == expectedUid) { "تغيّر الحساب النشط." }
    val path = "users/$uid/point_logs"
    emitAll(
      userDoc(uid).collection("point_logs")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            PointLog::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            .take(100)
        }
        .logFirestoreStreamError(uid, OperationType.LIST, path)
    )
  }

  fun observeAttendanceRecords(expectedUid: String): Flow<List<AttendanceRecord>> = flow {
    val uid = requireUserId()
    check(uid == expectedUid) { "تغيّر الحساب النشط." }
    val path = "users/$uid/attendance"
    emitAll(
      userDoc(uid).collection("attendance")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            AttendanceRecord::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .logFirestoreStreamError(uid, OperationType.LIST, path)
    )
  }

  fun observeQuestions(expectedUid: String): Flow<List<QuizQuestion>> = flow {
    val uid = requireUserId()
    check(uid == expectedUid) { "تغيّر الحساب النشط." }
    val path = "users/$uid/questions"
    emitAll(
      userDoc(uid).collection("questions")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            QuizQuestion::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logFirestoreStreamError(uid, OperationType.LIST, path)
    )
  }

  // --- Classroom Mutations ---

  suspend fun createClassroom(
    name: String,
    subject: String,
    gradeLevel: String,
    colorKey: String,
  ): Result<String> {
    var path = "users/unauthenticated/classrooms"
    return try {
      val uid = requireUserId()
      val cleanName = name.trim()
      val cleanSubject = subject.trim()
      val cleanGrade = gradeLevel.trim()
      require(cleanName.length in 1..80) { "يرجى إدخال اسم فصل صحيح (1-80 حرفاً)" }
      require(cleanSubject.length in 1..60) { "يرجى إدخال اسم المادة (1-60 حرفاً)" }
      require(cleanGrade.length <= 40) { "المرحلة الدراسية يجب ألا تتجاوز 40 حرفاً" }

      val docId = generateDocId("cls")
      val ref = userDoc(uid).collection("classrooms").document(docId)
      path = ref.path
      val payload = mapOf(
        "userId" to uid,
        "name" to cleanName,
        "subject" to cleanSubject,
        "gradeLevel" to cleanGrade,
        "colorKey" to safeColorKey(colorKey),
        "studentCount" to 0L,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }
      ref.set(payload).await()
      Result.success(docId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateClassroom(
    classroomId: String,
    name: String,
    subject: String,
    gradeLevel: String,
    colorKey: String,
  ): Result<Unit> {
    var path = "users/unauthenticated/classrooms/$classroomId"
    return try {
      val uid = requireUserId()
      val cleanName = name.trim()
      val cleanSubject = subject.trim()
      val cleanGrade = gradeLevel.trim()
      require(classroomId.isNotBlank()) { "معرّف الفصل غير صالح" }
      require(cleanName.length in 1..80) { "يرجى إدخال اسم فصل صحيح (1-80 حرفاً)" }
      require(cleanSubject.length in 1..60) { "يرجى إدخال اسم المادة (1-60 حرفاً)" }
      require(cleanGrade.length <= 40) { "المرحلة الدراسية يجب ألا تتجاوز 40 حرفاً" }

      val ref = userDoc(uid).collection("classrooms").document(classroomId)
      path = ref.path
      ref.update(
        mapOf(
          "name" to cleanName,
          "subject" to cleanSubject,
          "gradeLevel" to cleanGrade,
          "colorKey" to safeColorKey(colorKey),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteClassroom(classroomId: String, studentIdsInClass: List<String>): Result<Unit> {
    var path = "users/unauthenticated/classrooms/$classroomId"
    return try {
      val uid = requireUserId()
      val classRef = userDoc(uid).collection("classrooms").document(classroomId)
      path = classRef.path
      val batch = db.batch()
      studentIdsInClass.forEach { stuId ->
        batch.delete(userDoc(uid).collection("students").document(stuId))
      }
      batch.delete(classRef)
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- Student Mutations ---

  suspend fun addStudentsBatch(
    classroomId: String,
    rawNames: List<String>,
    currentStudentCount: Long,
  ): Result<Int> {
    var path = "users/unauthenticated/students"
    return try {
      val uid = requireUserId()
      val cleanedNames = rawNames.map { it.trim() }.filter { it.isNotEmpty() }.take(60)
      require(classroomId.isNotBlank()) { "اختر فصلاً أولاً" }
      require(cleanedNames.isNotEmpty()) { "يرجى إدخال اسم طالب واحد على الأقل" }
      require(cleanedNames.all { it.length <= 80 }) { "طول اسم الطالب يجب ألا يتجاوز 80 حرفاً" }

      path = "users/$uid/students"
      val batch = db.batch()
      val colorKeys = BrandColorKey.entries.map { it.key }
      cleanedNames.forEachIndexed { index, studentName ->
        val docId = generateDocId("stu")
        val ref = userDoc(uid).collection("students").document(docId)
        val colorKey = colorKeys[((currentStudentCount + index) % colorKeys.size).toInt()]
        val payload = mapOf(
          "userId" to uid,
          "classroomId" to classroomId,
          "name" to studentName,
          "points" to 0L,
          "stars" to 0L,
          "avatarColorKey" to colorKey,
          "lastReason" to "",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        batch.set(ref, payload)
      }
      val newCount = (currentStudentCount + cleanedNames.size).coerceAtMost(500L)
      batch.update(
        userDoc(uid).collection("classrooms").document(classroomId),
        mapOf(
          "studentCount" to newCount,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(cleanedNames.size)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun updateStudentName(studentId: String, newName: String): Result<Unit> {
    var path = "users/unauthenticated/students/$studentId"
    return try {
      val uid = requireUserId()
      val cleanName = newName.trim()
      require(cleanName.length in 1..80) { "يرجى إدخال اسم طالب صحيح (1-80 حرفاً)" }
      val ref = userDoc(uid).collection("students").document(studentId)
      path = ref.path
      ref.update(
        mapOf(
          "name" to cleanName,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteStudent(
    student: Student,
    currentClassCount: Long,
  ): Result<Unit> {
    var path = "users/unauthenticated/students/${student.id}"
    return try {
      val uid = requireUserId()
      val stuRef = userDoc(uid).collection("students").document(student.id)
      path = stuRef.path
      val batch = db.batch()
      batch.delete(stuRef)
      val newCount = (currentClassCount - 1L).coerceAtLeast(0L)
      batch.update(
        userDoc(uid).collection("classrooms").document(student.classroomId),
        mapOf(
          "studentCount" to newCount,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun adjustStudentPoints(
    student: Student,
    delta: Int,
    reason: String,
    awardStar: Boolean,
  ): Result<Unit> {
    var path = "users/unauthenticated/students/${student.id}"
    return try {
      val uid = requireUserId()
      require(delta in -100..100 && delta != 0) { "قيمة النقاط يجب أن تكون بين -100 و 100" }
      val cleanReason = reason.trim().ifEmpty { if (delta > 0) "تميز ومشاركة" else "ملاحظة سلوكية" }.take(100)

      val stuRef = userDoc(uid).collection("students").document(student.id)
      path = stuRef.path
      val logRef = userDoc(uid).collection("point_logs").document(generateDocId("log"))

      val updatedPoints = (student.points + delta.toLong()).coerceIn(-1000L, 100000L)
      val updatedStars = if (awardStar && delta > 0) {
        (student.stars + 1L).coerceAtMost(10000L)
      } else {
        student.stars
      }

      val batch = db.batch()
      batch.update(
        stuRef,
        mapOf(
          "points" to updatedPoints,
          "stars" to updatedStars,
          "lastReason" to cleanReason,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        logRef,
        mapOf(
          "userId" to uid,
          "classroomId" to student.classroomId,
          "studentId" to student.id,
          "studentName" to student.name,
          "delta" to delta.toLong(),
          "reason" to cleanReason,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun resetClassroomPoints(students: List<Student>): Result<Unit> {
    var path = "users/unauthenticated/students"
    return try {
      val uid = requireUserId()
      path = "users/$uid/students"
      val batch = db.batch()
      students.forEach { stu ->
        batch.update(
          userDoc(uid).collection("students").document(stu.id),
          mapOf(
            "points" to 0L,
            "stars" to 0L,
            "lastReason" to "تصفير النقاط",
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  // --- Attendance Mutations ---

  suspend fun saveAttendance(
    classroomId: String,
    dateKey: String,
    statuses: Map<String, String>,
    existsAlready: Boolean,
  ): Result<Unit> {
    val recordId = "${classroomId}_${dateKey}"
    var path = "users/unauthenticated/attendance/$recordId"
    return try {
      val uid = requireUserId()
      require(classroomId.isNotBlank()) { "اختر فصلاً أولاً" }
      require(dateKey.matches(Regex("^[0-9\\-]{8,12}$"))) { "تاريخ غير صالح" }
      require(statuses.size <= 200) { "عدد الطلاب يتجاوز الحد المسموح" }

      val ref = userDoc(uid).collection("attendance").document(recordId)
      path = ref.path

      val presentCount = statuses.values.count { it == AttendanceStatus.PRESENT.key }.toLong()
      val absentCount = statuses.values.count { it == AttendanceStatus.ABSENT.key }.toLong()
      val lateCount = statuses.values.count { it == AttendanceStatus.LATE.key }.toLong()
      val excusedCount = statuses.values.count { it == AttendanceStatus.EXCUSED.key }.toLong()

      if (existsAlready) {
        ref.update(
          mapOf(
            "statuses" to statuses,
            "presentCount" to presentCount,
            "absentCount" to absentCount,
            "lateCount" to lateCount,
            "excusedCount" to excusedCount,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        ref.set(
          mapOf(
            "userId" to uid,
            "classroomId" to classroomId,
            "dateKey" to dateKey,
            "statuses" to statuses,
            "presentCount" to presentCount,
            "absentCount" to absentCount,
            "lateCount" to lateCount,
            "excusedCount" to excusedCount,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  // --- Quiz Questions Mutations ---

  suspend fun createQuestion(
    prompt: String,
    subject: String,
    options: List<String>,
    correctIndex: Int,
    points: Int,
  ): Result<Unit> {
    var path = "users/unauthenticated/questions"
    return try {
      val uid = requireUserId()
      val cleanPrompt = prompt.trim()
      val cleanSubject = subject.trim().ifEmpty { "عام" }.take(60)
      val cleanOptions = options.map { it.trim() }.filter { it.isNotEmpty() }.take(4)
      require(cleanPrompt.length in 1..300) { "يرجى إدخال نص السؤال (1-300 حرف)" }
      require(cleanOptions.size in 2..4) { "يرجى إدخال من خيارين إلى 4 خيارات" }
      require(cleanOptions.all { it.length <= 120 }) { "كل خيار يجب ألا يتجاوز 120 حرفاً" }
      require(correctIndex in cleanOptions.indices) { "يرجى تحديد الإجابة الصحيحة" }
      require(points in 1..20) { "النقاط يجب أن تكون بين 1 و 20" }

      val docId = generateDocId("q")
      val ref = userDoc(uid).collection("questions").document(docId)
      path = ref.path
      ref.set(
        mapOf(
          "userId" to uid,
          "prompt" to cleanPrompt,
          "subject" to cleanSubject,
          "options" to cleanOptions,
          "correctIndex" to correctIndex.toLong(),
          "points" to points.toLong(),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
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

  suspend fun deleteQuestion(questionId: String): Result<Unit> {
    var path = "users/unauthenticated/questions/$questionId"
    return try {
      val uid = requireUserId()
      val ref = userDoc(uid).collection("questions").document(questionId)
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

  // --- Primary User Account (/users/{uid}) & Role Profile ---

  fun observeUserAccount(expectedUid: String): Flow<UserAccount?> = flow {
    val uid = requireUserId()
    check(uid == expectedUid) { "تغيّر الحساب النشط." }
    val path = "users/$uid"
    emitAll(
      userDoc(uid)
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(
              UserAccount::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          } else {
            null
          }
        }
        .logFirestoreStreamError(uid, OperationType.GET, path)
    )
  }

  /**
   * Atomically creates `/users/{uid}` exactly once for a new user with
   * name, email, role, photoUrl, createdAt (server timestamp), and isActive = true.
   * Returns `true` if a new document was created, `false` if it already existed (untouched).
   */
  suspend fun ensureUserAccountExists(expectedUid: String): Result<Boolean> {
    val path = "users/$expectedUid"
    return try {
      val currentUser = auth.currentUser
        ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً.")
      val uid = currentUser.uid
      check(uid == expectedUid) { "تغيّر الحساب النشط." }

      val userRef = userDoc(uid)
      val legacyProfileRef = userRef.collection("profile").document("main")
      val created = db.runTransaction { tx ->
        val existingUser = tx.get(userRef)
        if (existingUser.exists()) {
          return@runTransaction false
        }
        // Read legacy profile before any write so pre-existing users keep their saved role
        val legacySnap = tx.get(legacyProfileRef)
        val migratedRole = AccountRole.fromKey(legacySnap.getString("role"))?.firestoreRole ?: ""
        val fallbackName = legacySnap.getString("displayName")?.trim().orEmpty()
        val resolvedName = currentUser.displayName?.trim().orEmpty()
          .ifBlank { fallbackName }
          .take(100)

        tx.set(
          userRef,
          mapOf(
            "name" to resolvedName,
            "email" to currentUser.email?.trim().orEmpty().take(160),
            "role" to migratedRole,
            "photoUrl" to currentUser.photoUrl?.toString().orEmpty().take(500),
            "createdAt" to FieldValue.serverTimestamp(),
            "isActive" to true,
          )
        )
        true
      }.await()
      Result.success(created)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  fun observeUserProfile(expectedUid: String): Flow<UserProfile?> = flow {
    val uid = requireUserId()
    check(uid == expectedUid) { "تغيّر الحساب النشط." }
    val path = "users/$uid/profile/main"
    emitAll(
      userDoc(uid).collection("profile").document("main")
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(
              UserProfile::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          } else {
            null
          }
        }
        .logFirestoreStreamError(uid, OperationType.GET, path)
    )
  }

  suspend fun saveUserRole(
    role: AccountRole,
    displayName: String,
    existsAlready: Boolean,
  ): Result<Unit> {
    var path = "users/unauthenticated"
    return try {
      val currentUser = auth.currentUser
        ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً.")
      val uid = currentUser.uid
      val cleanName = displayName.trim().ifBlank { currentUser.displayName?.trim().orEmpty() }.take(100)
      val cleanProfileName = cleanName.take(80)
      val userRef = userDoc(uid)
      val profileRef = userRef.collection("profile").document("main")
      path = userRef.path

      db.runTransaction { tx ->
        val userSnap = tx.get(userRef)
        val profileSnap = tx.get(profileRef)

        if (userSnap.exists()) {
          tx.update(userRef, mapOf("role" to role.firestoreRole))
        } else {
          tx.set(
            userRef,
            mapOf(
              "name" to cleanName,
              "email" to currentUser.email?.trim().orEmpty().take(160),
              "role" to role.firestoreRole,
              "photoUrl" to currentUser.photoUrl?.toString().orEmpty().take(500),
              "createdAt" to FieldValue.serverTimestamp(),
              "isActive" to true,
            )
          )
        }

        if (profileSnap.exists() || existsAlready) {
          if (profileSnap.exists()) {
            tx.update(
              profileRef,
              mapOf(
                "role" to role.key,
                "displayName" to cleanProfileName,
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            )
          } else {
            tx.set(
              profileRef,
              mapOf(
                "userId" to uid,
                "role" to role.key,
                "displayName" to cleanProfileName,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            )
          }
        } else {
          tx.set(
            profileRef,
            mapOf(
              "userId" to uid,
              "role" to role.key,
              "displayName" to cleanProfileName,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
        }
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  // --- Student Real-time Observers ---

  fun observeStudentTasks(expectedUid: String): Flow<List<StudentTask>> = flow {
    val uid = requireUserId()
    check(uid == expectedUid) { "تغيّر الحساب النشط." }
    val path = "users/$uid/student_tasks"
    emitAll(
      userDoc(uid).collection("student_tasks")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            StudentTask::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).sortedWith(
            compareBy<StudentTask> { it.completed }
              .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
          )
        }
        .logFirestoreStreamError(uid, OperationType.LIST, path)
    )
  }

  fun observeFlashcards(expectedUid: String): Flow<List<Flashcard>> = flow {
    val uid = requireUserId()
    check(uid == expectedUid) { "تغيّر الحساب النشط." }
    val path = "users/$uid/student_cards"
    emitAll(
      userDoc(uid).collection("student_cards")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            Flashcard::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logFirestoreStreamError(uid, OperationType.LIST, path)
    )
  }

  fun observeFocusSessions(expectedUid: String): Flow<List<FocusSession>> = flow {
    val uid = requireUserId()
    check(uid == expectedUid) { "تغيّر الحساب النشط." }
    val path = "users/$uid/student_focus_sessions"
    emitAll(
      userDoc(uid).collection("student_focus_sessions")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            FocusSession::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .logFirestoreStreamError(uid, OperationType.LIST, path)
    )
  }

  // --- Student Mutations ---

  suspend fun createStudentTask(
    title: String,
    subject: String,
    dueDate: String,
    priority: TaskPriority,
  ): Result<Unit> {
    var path = "users/unauthenticated/student_tasks"
    return try {
      val uid = requireUserId()
      val cleanTitle = title.trim()
      val cleanSubject = subject.trim().ifEmpty { "عام" }.take(60)
      val cleanDue = dueDate.trim().take(20)
      require(cleanTitle.length in 1..120) { "يرجى إدخال عنوان المهمة (1-120 حرفاً)" }

      val ref = userDoc(uid).collection("student_tasks").document(generateDocId("tsk"))
      path = ref.path
      ref.set(
        mapOf(
          "userId" to uid,
          "title" to cleanTitle,
          "subject" to cleanSubject,
          "dueDate" to cleanDue,
          "priority" to priority.key,
          "completed" to false,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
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

  suspend fun toggleStudentTask(task: StudentTask): Result<Unit> {
    var path = "users/unauthenticated/student_tasks/${task.id}"
    return try {
      val uid = requireUserId()
      val ref = userDoc(uid).collection("student_tasks").document(task.id)
      path = ref.path
      ref.update(
        mapOf(
          "completed" to !task.completed,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteStudentTask(taskId: String): Result<Unit> {
    var path = "users/unauthenticated/student_tasks/$taskId"
    return try {
      val uid = requireUserId()
      val ref = userDoc(uid).collection("student_tasks").document(taskId)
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

  suspend fun createFlashcard(
    front: String,
    back: String,
    subject: String,
  ): Result<Unit> {
    var path = "users/unauthenticated/student_cards"
    return try {
      val uid = requireUserId()
      val cleanFront = front.trim()
      val cleanBack = back.trim()
      val cleanSubject = subject.trim().ifEmpty { "عام" }.take(60)
      require(cleanFront.length in 1..200) { "يرجى كتابة السؤال (1-200 حرف)" }
      require(cleanBack.length in 1..300) { "يرجى كتابة الإجابة (1-300 حرف)" }

      val ref = userDoc(uid).collection("student_cards").document(generateDocId("crd"))
      path = ref.path
      ref.set(
        mapOf(
          "userId" to uid,
          "front" to cleanFront,
          "back" to cleanBack,
          "subject" to cleanSubject,
          "mastered" to false,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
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

  suspend fun toggleFlashcardMastered(card: Flashcard): Result<Unit> {
    var path = "users/unauthenticated/student_cards/${card.id}"
    return try {
      val uid = requireUserId()
      val ref = userDoc(uid).collection("student_cards").document(card.id)
      path = ref.path
      ref.update(
        mapOf(
          "mastered" to !card.mastered,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteFlashcard(cardId: String): Result<Unit> {
    var path = "users/unauthenticated/student_cards/$cardId"
    return try {
      val uid = requireUserId()
      val ref = userDoc(uid).collection("student_cards").document(cardId)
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

  suspend fun logFocusSession(minutes: Int, subject: String): Result<Unit> {
    var path = "users/unauthenticated/student_focus_sessions"
    return try {
      val uid = requireUserId()
      require(minutes in 1..180) { "مدة الجلسة غير صالحة" }
      val cleanSubject = subject.trim().ifEmpty { "مذاكرة مركزة" }.take(60)
      val ref = userDoc(uid).collection("student_focus_sessions").document(generateDocId("ses"))
      path = ref.path
      ref.set(
        mapOf(
          "userId" to uid,
          "minutes" to minutes.toLong(),
          "subject" to cleanSubject,
          "createdAt" to FieldValue.serverTimestamp(),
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
}
