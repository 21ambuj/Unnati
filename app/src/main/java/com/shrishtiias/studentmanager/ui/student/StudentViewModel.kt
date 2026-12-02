package com.shrishtiias.studentmanager.ui.student

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shrishtiias.studentmanager.domain.model.Student
import com.shrishtiias.studentmanager.domain.model.FeePayment
import com.shrishtiias.studentmanager.domain.repository.StudentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StudentViewModel @Inject constructor(
    private val repository: StudentRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    enum class StudentFilter {
        ALL, PAID, UNPAID
    }

    private val sectionId: String = savedStateHandle.get<String>("sectionId") ?: ""

    private val _currentFilter = MutableStateFlow(StudentFilter.ALL)
    val currentFilter: StateFlow<StudentFilter> = _currentFilter.asStateFlow()

    private val _rawStudents = repository.getStudentsBySection(sectionId)

    val students = combine(_rawStudents, _currentFilter) { studentList, filter ->
        when (filter) {
            StudentFilter.ALL -> studentList
            StudentFilter.PAID -> studentList.filter { 
                val due = it.monthlyFeeAmount - getEffectiveAmountPaid(it)
                due <= 0.01 // Paid or extra
            }
            StudentFilter.UNPAID -> studentList.filter { 
                val due = it.monthlyFeeAmount - getEffectiveAmountPaid(it)
                due > 0.01 // Has dues
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun setFilter(filter: StudentFilter) {
        _currentFilter.value = filter
    }

    fun addStudent(
        name: String,
        email: String = "",
        details: String,
        joiningDate: Long,
        fee: Double,
        isPaid: Boolean,
        onComplete: (Result<Unit>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val calendar = java.util.Calendar.getInstance()
            val currentMonth = calendar.get(java.util.Calendar.MONTH) + 1
            val currentYear = calendar.get(java.util.Calendar.YEAR)
            
            val result = repository.addStudent(
                Student(
                    name = name,
                    email = email.trim().lowercase(),
                    details = details,
                    entryDate = joiningDate,
                    sectionId = sectionId,
                    monthlyFeeAmount = fee,
                    amountPaidThisMonth = if (isPaid) fee else 0.0,
                    lastPaymentMonth = currentMonth,
                    lastPaymentYear = currentYear,
                    isActive = true
                )
            )
            onComplete(result)
        }
    }

    fun importStudents(students: List<Student>, onComplete: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            val calendar = java.util.Calendar.getInstance()
            val currentMonth = calendar.get(java.util.Calendar.MONTH) + 1
            val currentYear = calendar.get(java.util.Calendar.YEAR)

            val preparedStudents = students.map { student ->
                student.copy(
                    sectionId = sectionId,
                    entryDate = if (student.entryDate > 0) student.entryDate else System.currentTimeMillis(),
                    lastPaymentMonth = currentMonth,
                    lastPaymentYear = currentYear,
                    isActive = true
                )
            }
            val result = repository.addStudents(preparedStudents)
            onComplete(result)
        }
    }

    fun getEffectiveAmountPaid(student: Student): Double {
        val calendar = java.util.Calendar.getInstance()
        val currentMonth = calendar.get(java.util.Calendar.MONTH) + 1
        val currentYear = calendar.get(java.util.Calendar.YEAR)
        
        if (student.lastPaymentMonth == -1) return 0.0
        
        val monthsPassed = (currentYear - student.lastPaymentYear) * 12 + (currentMonth - student.lastPaymentMonth)
        
        if (monthsPassed <= 0) {
            return student.amountPaidThisMonth
        }
        
        // Subtract one monthly fee for every month passed to correctly carry over Extras AND Dues
        return student.amountPaidThisMonth - (student.monthlyFeeAmount * monthsPassed)
    }

    fun addPayment(student: Student, amount: Double) {
        viewModelScope.launch {
            val calendar = java.util.Calendar.getInstance()
            val currentMonth = calendar.get(java.util.Calendar.MONTH) + 1
            val currentYear = calendar.get(java.util.Calendar.YEAR)
            
            val currentPaid = getEffectiveAmountPaid(student)
            val updatedStudent = student.copy(
                amountPaidThisMonth = currentPaid + amount,
                lastPaymentMonth = currentMonth,
                lastPaymentYear = currentYear
            )
            
            // Launch concurrently so UI updates instantly without waiting for network
            launch { repository.updateStudent(updatedStudent) }
            
            launch {
                repository.addFeePayment(
                    FeePayment(
                        studentId = student.id,
                        amountPaid = amount,
                        forMonth = currentMonth,
                        forYear = currentYear
                    )
                )
            }
        }
    }

    fun deleteStudent(studentId: String) {
        viewModelScope.launch {
            repository.deleteStudent(studentId)
        }
    }
}
