package com.shrishtiias.studentmanager.ui.student.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shrishtiias.studentmanager.domain.model.AppUser
import com.shrishtiias.studentmanager.domain.model.Assessment
import com.shrishtiias.studentmanager.domain.model.AssessmentResult
import com.shrishtiias.studentmanager.domain.model.AttendanceSession
import com.shrishtiias.studentmanager.domain.model.RecoveryPlan
import com.shrishtiias.studentmanager.domain.repository.AcademicRepository
import com.shrishtiias.studentmanager.domain.repository.AuthRepository
import com.shrishtiias.studentmanager.domain.repository.RecoveryRepository
import com.shrishtiias.studentmanager.domain.repository.StudentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StudentDashboardViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val studentRepository: StudentRepository,
    private val academicRepository: AcademicRepository,
    private val recoveryRepository: RecoveryRepository
) : ViewModel() {

    val currentUser = authRepository.currentUser
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    private val enrolledPair = currentUser.map { 
        Pair(it?.enrolledSectionId ?: "", it?.enrolledFacultyId ?: "") 
    }.stateIn(viewModelScope, SharingStarted.Lazily, Pair("", ""))

    val attendanceSessions: StateFlow<List<AttendanceSession>> = enrolledPair
        .flatMapLatest { (secId, facId) ->
            if (secId.isBlank()) flowOf(emptyList())
            else academicRepository.getAttendanceSessions(secId, facId)
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val assessments: StateFlow<List<Assessment>> = enrolledPair
        .flatMapLatest { (secId, facId) ->
            if (secId.isBlank()) flowOf(emptyList())
            else academicRepository.getAssessments(secId, facId)
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val assessmentResults: StateFlow<List<AssessmentResult>> = combine(enrolledPair, currentUser) { (secId, facId), user ->
        val studentId = user?.studentProfileId.orEmpty()
        Pair(studentId, facId)
    }.flatMapLatest { (studentId, facId) ->
        if (studentId.isBlank()) flowOf(emptyList())
        else academicRepository.getResultsForStudent(studentId, facId)
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val recoveryPlans: StateFlow<List<RecoveryPlan>> = enrolledPair
        .flatMapLatest { (secId, facId) ->
            if (secId.isBlank()) flowOf(emptyList())
            else recoveryRepository.getRecoveryPlansForSection(secId, facId)
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val currentSection: StateFlow<com.shrishtiias.studentmanager.domain.model.Section?> = enrolledPair
        .map { it.first }
        .distinctUntilChanged()
        .flatMapLatest { secId ->
            if (secId.isBlank()) flowOf(null)
            else studentRepository.getSection(secId)
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    val myStudentProfile: StateFlow<com.shrishtiias.studentmanager.domain.model.Student?> = currentUser.flatMapLatest { user ->
        val pId = user?.studentProfileId.orEmpty()
        if (pId.isBlank()) flowOf(null)
        else studentRepository.getStudent(pId)
    }.stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun getEffectiveAmountPaid(student: com.shrishtiias.studentmanager.domain.model.Student): Double {
        val calendar = java.util.Calendar.getInstance()
        val currentMonth = calendar.get(java.util.Calendar.MONTH) + 1
        val currentYear = calendar.get(java.util.Calendar.YEAR)
        
        if (student.lastPaymentMonth == -1) return 0.0
        
        val monthsPassed = (currentYear - student.lastPaymentYear) * 12 + (currentMonth - student.lastPaymentMonth)
        
        if (monthsPassed <= 0) {
            return student.amountPaidThisMonth
        }
        
        return student.amountPaidThisMonth - (student.monthlyFeeAmount * monthsPassed)
    }

    init {
        syncBatch()
    }

    fun syncBatch(onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val result = authRepository.syncBatchAllocationByEmail()
            result.onSuccess { pair ->
                onResult(true, "Allocated to batch: ${pair.second}!")
            }.onFailure { err ->
                onResult(false, err.localizedMessage ?: "No batch allocated yet")
            }
        }
    }

    fun switchBatch(sectionId: String) {
        viewModelScope.launch {
            authRepository.switchActiveBatch(sectionId)
        }
    }

    fun logout() {
        authRepository.logout()
    }
}
