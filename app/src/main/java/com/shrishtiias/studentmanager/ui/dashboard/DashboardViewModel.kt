package com.shrishtiias.studentmanager.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shrishtiias.studentmanager.domain.model.AppUser
import com.shrishtiias.studentmanager.domain.repository.AuthRepository
import com.shrishtiias.studentmanager.domain.repository.StudentRepository
import com.shrishtiias.studentmanager.domain.repository.AcademicRepository
import com.shrishtiias.studentmanager.domain.repository.RecoveryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import java.util.Calendar

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val studentRepository: StudentRepository,
    private val academicRepository: AcademicRepository,
    private val recoveryRepository: RecoveryRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    val currentUser = authRepository.currentUser
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    val sections = studentRepository.getSections()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val allStudents = studentRepository.getStudents()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val totalStudents = studentRepository.getStudents()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val totalAssessments = sections.flatMapLatest { sectionList ->
        if (sectionList.isEmpty()) flowOf(0)
        else {
            val flows = sectionList.map { academicRepository.getAssessments(it.id) }
            combine(flows) { lists -> lists.sumOf { it.size } }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val totalRecoveryPlans = sections.flatMapLatest { sectionList ->
        if (sectionList.isEmpty()) flowOf(0)
        else {
            val flows = sectionList.map { recoveryRepository.getRecoveryPlansForSection(it.id) }
            combine(flows) { lists -> lists.sumOf { it.size } }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val totalIncome = studentRepository.getFeePayments()
        .map { payments -> payments.sumOf { it.amountPaid } }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0.0)

    val currentMonthIncome = studentRepository.getFeePayments()
        .map { payments -> 
            val calendar = Calendar.getInstance()
            val currentMonth = calendar.get(Calendar.MONTH) + 1
            val currentYear = calendar.get(Calendar.YEAR)
            payments.filter { it.forMonth == currentMonth && it.forYear == currentYear }
                .sumOf { it.amountPaid }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0.0)

    // Real Aggregated Fee Payment Analytics for Monthly Graphs
    val monthlyIncomeData = studentRepository.getFeePayments()
        .map { payments -> 
            val map = mutableMapOf<Int, Double>()
            // Initialize 12 months with 0
            for (i in 1..12) map[i] = 0.0
            
            payments.forEach {
                map[it.forMonth] = (map[it.forMonth] ?: 0.0) + it.amountPaid
            }
            map.entries.sortedBy { it.key }.map { it.value.toFloat() }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, List(12) { 0f })

    val yearlyIncomeData = studentRepository.getFeePayments()
        .map { payments ->
            val currentYear = Calendar.getInstance().get(Calendar.YEAR)
            val map = mutableMapOf<Int, Double>()
            // Initialize last 5 years
            for (i in currentYear - 4..currentYear) map[i] = 0.0

            payments.forEach {
                if (map.containsKey(it.forYear)) {
                    map[it.forYear] = (map[it.forYear] ?: 0.0) + it.amountPaid
                }
            }
            map.entries.sortedBy { it.key }.map { it.value.toFloat() }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, List(5) { 0f })

    fun logout() {
        authRepository.logout()
    }

    fun deleteSection(sectionId: String) {
        viewModelScope.launch {
            studentRepository.deleteSection(sectionId)
        }
    }

    fun restoreSection(sectionId: String) {
        viewModelScope.launch {
            studentRepository.restoreSection(sectionId)
        }
    }
}
