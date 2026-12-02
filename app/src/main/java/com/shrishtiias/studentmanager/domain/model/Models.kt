package com.shrishtiias.studentmanager.domain.model

data class Section(
    val id: String = "",
    val name: String = "",
    val details: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val assignedFacultyEmail: String = "",
    val assignedFacultyName: String = "",
    val assignedFacultyId: String = "",
    val createdByAdminId: String = "",
    val isArchived: Boolean = false,
    val archivedAt: Long = 0L
)

data class Student(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val details: String = "",
    val address: String = "",
    val phone: String = "",
    val sectionId: String = "",
    val monthlyFeeAmount: Double = 0.0,
    var amountPaidThisMonth: Double = 0.0,
    var lastPaymentMonth: Int = -1,
    var lastPaymentYear: Int = -1,
    val entryDate: Long = System.currentTimeMillis(),
    val exitDate: Long? = null,
    val isActive: Boolean = true
)

data class FeePayment(
    val id: String = "",
    val studentId: String = "",
    val amountPaid: Double = 0.0,
    val paymentDate: Long = System.currentTimeMillis(),
    val forMonth: Int = 1, // 1 for Jan, 12 for Dec
    val forYear: Int = 2026
)

data class EnrolledBatch(
    val sectionId: String = "",
    val sectionName: String = "",
    val facultyId: String = "",
    val studentProfileId: String = "",
    val assignedFacultyName: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val assignedFacultyEmail: String = ""
)

data class AppUser(
    val uid: String = "",
    val email: String = "",
    val name: String = "",
    val adminId: String = "",
    val role: String = "Faculty", // "Faculty" or "Student"
    val isSuperAdmin: Boolean = false,
    val enrolledFacultyId: String = "",
    val enrolledSectionId: String = "",
    val enrolledSectionName: String = "",
    val studentProfileId: String = "",
    val enrolledBatches: List<EnrolledBatch> = emptyList()
)
