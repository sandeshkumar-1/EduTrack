package com.example.edutrack.data

import kotlinx.coroutines.flow.Flow

/**
 * Single source of truth for the ViewModels. It hides Room behind a small API so the
 * UI layer never touches DAOs directly.
 */
class StudyRepository(
    private val subjectDao: SubjectDao,
    private val sessionDao: SessionDao,
) {
    // ---- Subjects ----
    val subjects: Flow<List<Subject>> = subjectDao.observeAll()
    suspend fun addSubject(subject: Subject) = subjectDao.insert(subject)
    suspend fun updateSubject(subject: Subject) = subjectDao.update(subject)
    suspend fun deleteSubject(subject: Subject) = subjectDao.delete(subject)
    suspend fun subjectNameTaken(name: String, excludeId: Long) =
        subjectDao.countByName(name.trim(), excludeId) > 0

    // ---- Sessions ----
    val sessions: Flow<List<SessionWithSubject>> = sessionDao.observeAllWithSubject()
    fun observeSession(id: Long): Flow<SessionWithSubject?> = sessionDao.observeById(id)
    suspend fun getSession(id: Long): StudySession? = sessionDao.getById(id)
    suspend fun addSession(session: StudySession) = sessionDao.insert(session)
    suspend fun updateSession(session: StudySession) = sessionDao.update(session)
    suspend fun deleteSession(session: StudySession) = sessionDao.delete(session)

    // ---- Aggregates ----
    fun minutesBetween(from: Long, to: Long) = sessionDao.observeMinutesBetween(from, to)
    fun minutesPerSubject(from: Long, to: Long) = sessionDao.observeMinutesPerSubject(from, to)
    val studyDays: Flow<List<Long>> = sessionDao.observeStudyDays()
}
