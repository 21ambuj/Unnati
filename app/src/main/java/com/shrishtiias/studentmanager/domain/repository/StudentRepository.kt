package com.shrishtiias.studentmanager.domain.repository

import com.shrishtiias.studentmanager.domain.model.FeePayment
import com.shrishtiias.studentmanager.domain.model.Section
import com.shrishtiias.studentmanager.domain.model.Student
import kotlinx.coroutines.flow.Flow

interface StudentRepository {
    // Sections
    fun getSections(): Flow<List<Section>>
    fun getSection(sectionId: String): Flow<Section?>
    suspend fun addSection(section: Section): Result<Unit>
    suspend fun updateSection(section: Section): Result<Unit>
    suspend fun deleteSection(sectionId: String): Result<Unit>
    suspend fun restoreSection(sectionId: String): Result<Unit>

    // Students
    fun getStudents(): Flow<List<Student>>
    fun getStudent(studentId: String): Flow<Student?>
    fun getStudentsBySection(sectionId: String): Flow<List<Student>>
    suspend fun addStudent(student: Student): Result<Unit>
    suspend fun addStudents(students: List<Student>): Result<Int>
    suspend fun updateStudent(student: Student): Result<Unit>
    suspend fun deleteStudent(studentId: String): Result<Unit>

    // Fees
    fun getFeePayments(): Flow<List<FeePayment>>
    fun getFeePaymentsForStudent(studentId: String): Flow<List<FeePayment>>
    suspend fun addFeePayment(payment: FeePayment): Result<Unit>
    suspend fun deleteFeePayment(paymentId: String): Result<Unit>
}
