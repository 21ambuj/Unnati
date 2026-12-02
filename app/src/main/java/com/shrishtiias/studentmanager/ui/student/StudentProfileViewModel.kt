package com.shrishtiias.studentmanager.ui.student

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shrishtiias.studentmanager.domain.model.FeePayment
import com.shrishtiias.studentmanager.domain.repository.StudentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StudentProfileViewModel @Inject constructor(
    private val repository: StudentRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val studentId: String = savedStateHandle.get<String>("studentId") ?: ""

    val student = repository.getStudent(studentId)
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    val feePayments = repository.getFeePaymentsForStudent(studentId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun getEffectiveAmountPaid(student: com.shrishtiias.studentmanager.domain.model.Student): Double {
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH) + 1
        val currentYear = calendar.get(Calendar.YEAR)
        
        if (student.lastPaymentMonth == -1) return 0.0
        
        val monthsPassed = (currentYear - student.lastPaymentYear) * 12 + (currentMonth - student.lastPaymentMonth)
        
        if (monthsPassed <= 0) {
            return student.amountPaidThisMonth
        }
        
        // Subtract one monthly fee for every month passed to correctly carry over Extras AND Dues
        return student.amountPaidThisMonth - (student.monthlyFeeAmount * monthsPassed)
    }

    fun addPayment(amount: Double) {
        val currentStudent = student.value ?: return
        viewModelScope.launch {
            val calendar = Calendar.getInstance()
            val currentMonth = calendar.get(Calendar.MONTH) + 1
            val currentYear = calendar.get(Calendar.YEAR)
            
            val currentPaid = getEffectiveAmountPaid(currentStudent)
            val updatedStudent = currentStudent.copy(
                amountPaidThisMonth = currentPaid + amount,
                lastPaymentMonth = currentMonth,
                lastPaymentYear = currentYear
            )
            
            // Launch concurrently so UI updates instantly without waiting for network
            launch { repository.updateStudent(updatedStudent) }
            
            launch { 
                repository.addFeePayment(
                    FeePayment(
                        studentId = studentId,
                        amountPaid = amount,
                        forMonth = currentMonth,
                        forYear = currentYear
                    )
                )
            }
        }
    }



    fun deleteSpecificPayment(paymentId: String, amount: Double) {
        val currentStudent = student.value ?: return
        viewModelScope.launch {
            // Launch both operations concurrently so the UI updates instantly from local cache
            launch { repository.deleteFeePayment(paymentId) }
            
            val updatedStudent = currentStudent.copy(
                amountPaidThisMonth = currentStudent.amountPaidThisMonth - amount
            )
            launch { repository.updateStudent(updatedStudent) }
        }
    }

    fun deleteMonthHistoryLogs(month: Int, year: Int) {
        viewModelScope.launch {
            val payments = feePayments.value
            payments.filter { it.forMonth == month && it.forYear == year }.forEach { payment ->
                launch { repository.deleteFeePayment(payment.id) }
            }
            // Deliberately NOT updating the student's balance!
        }
    }

    fun updateStudentDetails(name: String, details: String, joiningDate: Long, fee: Double) {
        val currentStudent = student.value ?: return
        viewModelScope.launch {
            val updatedStudent = currentStudent.copy(
                name = name,
                details = details,
                entryDate = joiningDate,
                monthlyFeeAmount = fee
            )
            repository.updateStudent(updatedStudent)
        }
    }
}
