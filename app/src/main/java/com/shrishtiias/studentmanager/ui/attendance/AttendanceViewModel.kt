package com.shrishtiias.studentmanager.ui.attendance

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shrishtiias.studentmanager.domain.model.AttendanceSession
import com.shrishtiias.studentmanager.domain.model.AttendanceStatus
import com.shrishtiias.studentmanager.domain.model.Student
import com.shrishtiias.studentmanager.domain.repository.AcademicRepository
import com.shrishtiias.studentmanager.domain.repository.StudentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

data class StudentAttendanceStat(
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    val totalEligibleSessions: Int = 0,
    val percentage: Double = 0.0
)

sealed interface AttendanceSaveState {
    data object Idle : AttendanceSaveState
    data object Saving : AttendanceSaveState
    data class Success(val message: String) : AttendanceSaveState
    data class Error(val message: String) : AttendanceSaveState
}

@HiltViewModel
class AttendanceViewModel @Inject constructor(
    private val academicRepository: AcademicRepository,
    private val studentRepository: StudentRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val sectionId: String = savedStateHandle.get<String>("sectionId") ?: ""

    // Normalize date to start of day (midnight) in millis
    private fun normalizeToMidnight(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private val _selectedDate = MutableStateFlow(normalizeToMidnight(System.currentTimeMillis()))
    val selectedDate: StateFlow<Long> = _selectedDate.asStateFlow()

    val students: StateFlow<List<Student>> = studentRepository.getStudentsBySection(sectionId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val sessions: StateFlow<List<AttendanceSession>> = academicRepository.getAttendanceSessions(sectionId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Current editing records: studentId -> AttendanceStatus
    private val _currentRecords = MutableStateFlow<Map<String, AttendanceStatus>>(emptyMap())
    val currentRecords: StateFlow<Map<String, AttendanceStatus>> = _currentRecords.asStateFlow()

    private val _saveState = MutableStateFlow<AttendanceSaveState>(AttendanceSaveState.Idle)
    val saveState: StateFlow<AttendanceSaveState> = _saveState.asStateFlow()

    // Current session ID if an entry already exists for selectedDate
    private val _currentSessionId = MutableStateFlow("")

    private val _isSessionSaved = MutableStateFlow(false)
    val isSessionSaved: StateFlow<Boolean> = _isSessionSaved.asStateFlow()

    init {
        // Whenever selectedDate or sessions change, pre-populate records if already marked
        viewModelScope.launch {
            combine(_selectedDate, sessions, students) { date, sessionList, studentList ->
                Triple(date, sessionList, studentList)
            }.collect { (date, sessionList, studentList) ->
                val existingSession = sessionList.find { session ->
                    normalizeToMidnight(session.date) == date
                }

                if (existingSession != null) {
                    _currentSessionId.value = existingSession.id
                    _isSessionSaved.value = true
                    val mapped = existingSession.records.mapValues { (_, value) ->
                        AttendanceStatus.fromValue(value)
                    }
                    _currentRecords.value = mapped
                } else {
                    _currentSessionId.value = ""
                    _isSessionSaved.value = false
                    // Unmarked by default when no attendance recorded for this date
                    val defaultMap = studentList.associate { it.id to AttendanceStatus.UNMARKED }
                    _currentRecords.value = defaultMap
                }
            }
        }
    }

    // Historical attendance statistics for each student
    val studentStats: StateFlow<Map<String, StudentAttendanceStat>> = sessions.map { sessionList ->
        val statMap = mutableMapOf<String, MutableStat>()

        for (session in sessionList) {
            for ((studentId, statusStr) in session.records) {
                val stat = statMap.getOrPut(studentId) { MutableStat() }
                when (AttendanceStatus.fromValue(statusStr)) {
                    AttendanceStatus.PRESENT -> {
                        stat.present++
                        stat.eligible++
                    }
                    AttendanceStatus.ABSENT, AttendanceStatus.LATE -> {
                        stat.absent++
                        stat.eligible++
                    }
                    AttendanceStatus.EXCUSED, AttendanceStatus.UNMARKED -> {
                        // Omitted from calculations
                    }
                }
            }
        }

        statMap.mapValues { (_, mutableStat) ->
            val pct = if (mutableStat.eligible > 0) {
                (mutableStat.present.toDouble() / mutableStat.eligible) * 100.0
            } else {
                0.0
            }
            StudentAttendanceStat(
                presentCount = mutableStat.present,
                absentCount = mutableStat.absent,
                totalEligibleSessions = mutableStat.eligible,
                percentage = Math.round(pct * 10.0) / 10.0
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyMap())

    fun setDate(dateMillis: Long) {
        val normalized = normalizeToMidnight(dateMillis)
        val today = normalizeToMidnight(System.currentTimeMillis())
        if (normalized > today) {
            _saveState.value = AttendanceSaveState.Error("Cannot mark attendance for a future date.")
            return
        }
        _selectedDate.value = normalized
    }

    fun stepDate(days: Int) {
        val cal = Calendar.getInstance().apply {
            timeInMillis = _selectedDate.value
            add(Calendar.DAY_OF_YEAR, days)
        }
        val newDate = normalizeToMidnight(cal.timeInMillis)
        val today = normalizeToMidnight(System.currentTimeMillis())
        if (newDate > today) {
            _saveState.value = AttendanceSaveState.Error("Cannot mark attendance for a future date.")
            return
        }
        _selectedDate.value = newDate
    }

    fun setStudentStatus(studentId: String, status: AttendanceStatus) {
        _currentRecords.update { current ->
            current.toMutableMap().apply { put(studentId, status) }
        }
    }

    fun markAll(status: AttendanceStatus) {
        val studentList = students.value
        _currentRecords.value = studentList.associate { it.id to status }
    }

    fun resetAll() {
        val studentList = students.value
        _currentRecords.value = studentList.associate { it.id to AttendanceStatus.UNMARKED }
    }

    fun saveAttendance() {
        val recordsToSave = _currentRecords.value
            .filter { it.value != AttendanceStatus.UNMARKED }
            .mapValues { it.value.value }

        if (recordsToSave.isEmpty()) {
            _saveState.value = AttendanceSaveState.Error("Please mark attendance for at least one student before saving.")
            return
        }

        viewModelScope.launch {
            _saveState.value = AttendanceSaveState.Saving
            val session = AttendanceSession(
                id = _currentSessionId.value,
                sectionId = sectionId,
                date = _selectedDate.value,
                createdAt = System.currentTimeMillis(),
                status = "completed",
                records = recordsToSave
            )

            val result = academicRepository.saveAttendanceSession(session)
            if (result.isSuccess) {
                _isSessionSaved.value = true
                _saveState.value = AttendanceSaveState.Success("Attendance saved successfully!")
            } else {
                _saveState.value = AttendanceSaveState.Error(result.exceptionOrNull()?.localizedMessage ?: "Failed to save attendance")
            }
        }
    }

    fun resetSaveState() {
        _saveState.value = AttendanceSaveState.Idle
    }

    private class MutableStat {
        var present = 0
        var absent = 0
        var eligible = 0
    }
}
