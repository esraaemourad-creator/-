package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class Classroom(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val subject: String = "",
  val gradeLevel: String = "",
  val colorKey: String = "ROYAL",
  val studentCount: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Student(
  @DocumentId val id: String = "",
  val userId: String = "",
  val classroomId: String = "",
  val name: String = "",
  val points: Long = 0L,
  val stars: Long = 0L,
  val avatarColorKey: String = "ROYAL",
  val lastReason: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PointLog(
  @DocumentId val id: String = "",
  val userId: String = "",
  val classroomId: String = "",
  val studentId: String = "",
  val studentName: String = "",
  val delta: Long = 0L,
  val reason: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val classroomId: String = "",
  val dateKey: String = "",
  val statuses: Map<String, String> = emptyMap(),
  val presentCount: Long = 0L,
  val absentCount: Long = 0L,
  val lateCount: Long = 0L,
  val excusedCount: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class QuizQuestion(
  @DocumentId val id: String = "",
  val userId: String = "",
  val prompt: String = "",
  val subject: String = "",
  val options: List<String> = emptyList(),
  val correctIndex: Long = 0L,
  val points: Long = 5L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class AttendanceStatus(val key: String, val labelAr: String) {
  PRESENT("PRESENT", "حاضر"),
  ABSENT("ABSENT", "غائب"),
  LATE("LATE", "متأخر"),
  EXCUSED("EXCUSED", "مستأذن");

  companion object {
    fun fromKey(raw: String?): AttendanceStatus =
      entries.firstOrNull { it.key == raw } ?: PRESENT
  }
}

data class RewardPreset(
  val reason: String,
  val delta: Int,
  val awardStar: Boolean = false,
)

object ClassroomPresets {
  val positiveRewards = listOf(
    RewardPreset("مشاركة متميزة", 2, true),
    RewardPreset("إجابة نموذجية", 3, true),
    RewardPreset("واجب متقن", 2, false),
    RewardPreset("تعاون ومساعدة", 2, true),
    RewardPreset("إبداع وتميز", 5, true),
    RewardPreset("انضباط والتزام", 1, false),
  )

  val encouragementReasons = listOf(
    RewardPreset("يحتاج تركيز", -1, false),
    RewardPreset("تأخر عن الواجب", -1, false),
    RewardPreset("عدم التزام بالقوانين", -2, false),
  )

  val teamNames = listOf(
    "فريق النسور",
    "فريق الرواد",
    "فريق الأبطال",
    "فريق النجوم",
  )
}

enum class AccountRole(val key: String, val firestoreRole: String) {
  TEACHER("TEACHER", "teacher"),
  STUDENT("STUDENT", "student");

  companion object {
    fun fromKey(raw: String?): AccountRole? =
      entries.firstOrNull {
        it.key.equals(raw, ignoreCase = true) ||
          it.firestoreRole.equals(raw, ignoreCase = true)
      }
  }
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
  @DocumentId val id: String = "",
  val name: String = "",
  val email: String = "",
  val role: String = "",
  val photoUrl: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @get:PropertyName("isActive")
  @PropertyName("isActive")
  val isActive: Boolean = true,
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val role: String = "",
  val displayName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class TaskPriority(val key: String, val labelAr: String) {
  HIGH("HIGH", "مهم"),
  MEDIUM("MEDIUM", "متوسط"),
  LOW("LOW", "عادي");

  companion object {
    fun fromKey(raw: String?): TaskPriority =
      entries.firstOrNull { it.key == raw } ?: MEDIUM
  }
}

@Keep
@IgnoreExtraProperties
data class StudentTask(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val subject: String = "",
  val dueDate: String = "",
  val priority: String = "MEDIUM",
  val completed: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Flashcard(
  @DocumentId val id: String = "",
  val userId: String = "",
  val front: String = "",
  val back: String = "",
  val subject: String = "",
  val mastered: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FocusSession(
  @DocumentId val id: String = "",
  val userId: String = "",
  val minutes: Long = 0L,
  val subject: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

