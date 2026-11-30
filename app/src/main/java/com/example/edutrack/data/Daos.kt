package com.example.edutrack.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDao {
    @Insert
    suspend fun insert(subject: Subject): Long

    @Update
    suspend fun update(subject: Subject)

    @Delete
    suspend fun delete(subject: Subject)

    @Query("SELECT * FROM subjects ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Subject>>

    @Query("SELECT * FROM subjects WHERE id = :id")
    suspend fun getById(id: Long): Subject?

    /** Case-insensitive duplicate check (excludeId lets an edit keep its own name). */
    @Query("SELECT COUNT(*) FROM subjects WHERE LOWER(name) = LOWER(:name) AND id != :excludeId")
    suspend fun countByName(name: String, excludeId: Long): Int
}

@Dao
interface SessionDao {
    @Insert
    suspend fun insert(session: StudySession): Long

    @Update
    suspend fun update(session: StudySession)

    @Delete
    suspend fun delete(session: StudySession)

    @Transaction
    @Query("SELECT * FROM study_sessions ORDER BY dateEpochDay DESC, id DESC")
    fun observeAllWithSubject(): Flow<List<SessionWithSubject>>

    @Transaction
    @Query("SELECT * FROM study_sessions WHERE id = :id")
    fun observeById(id: Long): Flow<SessionWithSubject?>

    @Query("SELECT * FROM study_sessions WHERE id = :id")
    suspend fun getById(id: Long): StudySession?

    /** Total minutes studied in [fromDay, toDay] (inclusive). */
    @Query(
        "SELECT COALESCE(SUM(durationMinutes), 0) FROM study_sessions " +
            "WHERE dateEpochDay BETWEEN :fromDay AND :toDay"
    )
    fun observeMinutesBetween(fromDay: Long, toDay: Long): Flow<Int>

    /** Minutes per subject in a date range - drives progress bars and the stats chart. */
    @Query(
        "SELECT subjectId AS subjectId, SUM(durationMinutes) AS totalMinutes " +
            "FROM study_sessions WHERE dateEpochDay BETWEEN :fromDay AND :toDay " +
            "GROUP BY subjectId"
    )
    fun observeMinutesPerSubject(fromDay: Long, toDay: Long): Flow<List<SubjectMinutes>>

    /** Every distinct day with at least one session (newest first) - used for streaks. */
    @Query("SELECT DISTINCT dateEpochDay FROM study_sessions ORDER BY dateEpochDay DESC")
    fun observeStudyDays(): Flow<List<Long>>

    /** Most recent session date per subject, for "last studied" labels. */
    @Query("SELECT MAX(dateEpochDay) FROM study_sessions WHERE subjectId = :subjectId")
    suspend fun lastStudiedDay(subjectId: Long): Long?
}
