package com.example.edutrack.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/** A subject the student studies, e.g. "Mobile Development". */
@Entity(tableName = "subjects")
data class Subject(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Colour tag stored as "#RRGGBB". */
    val colorHex: String,
    /** Weekly study goal in hours. */
    val weeklyGoalHours: Double,
)

/**
 * One logged study session. Deleting a subject cascades to its sessions
 * (ForeignKey.CASCADE) so the database never holds orphaned rows.
 */
@Entity(
    tableName = "study_sessions",
    foreignKeys = [
        ForeignKey(
            entity = Subject::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("subjectId"), Index("dateEpochDay")],
)
data class StudySession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val durationMinutes: Int,
    /** Date as java.time.LocalDate.toEpochDay() - avoids type converters. */
    val dateEpochDay: Long,
    val notes: String = "",
)

/** Session joined with its subject (one-to-many relation resolved by Room). */
data class SessionWithSubject(
    @Embedded val session: StudySession,
    @Relation(parentColumn = "subjectId", entityColumn = "id")
    val subject: Subject,
)

/** Aggregate row returned by the "minutes per subject" query. */
data class SubjectMinutes(
    @ColumnInfo(name = "subjectId") val subjectId: Long,
    @ColumnInfo(name = "totalMinutes") val totalMinutes: Int,
)
