package com.shrishtiias.studentmanager.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.shrishtiias.studentmanager.ui.auth.LoginScreen
import com.shrishtiias.studentmanager.ui.dashboard.DashboardScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "splash") {
        composable("splash") {
            com.shrishtiias.studentmanager.ui.splash.SplashScreen(
                onSplashFinished = {
                    navController.navigate("login") {
                        popUpTo("splash") { inclusive = true }
                    }
                }
            )
        }
        composable("login") {
            LoginScreen(
                onNavigateToDashboard = { role ->
                    val dest = if (role == "Student") "student_dashboard" else "dashboard"
                    navController.navigate(dest) {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }
        composable("dashboard") {
            DashboardScreen(
                onLogout = {
                    navController.navigate("login") {
                        popUpTo("dashboard") { inclusive = true }
                    }
                },
                onNavigateToManageSections = { navController.navigate("sections") },
                onEditSection = { sectionId -> navController.navigate("sections?sectionId=$sectionId") },
                onNavigateToSectionDetails = { sectionId -> navController.navigate("section_details/$sectionId") },
                onNavigateToRecovery = { sectionId -> navController.navigate("recovery_plans/$sectionId") },
                onNavigateToQuestionGenerator = { sectionId -> navController.navigate("question_generator/$sectionId") }
            )
        }
        composable("student_dashboard") {
            com.shrishtiias.studentmanager.ui.student.dashboard.StudentDashboardScreen(
                onLogout = {
                    navController.navigate("login") {
                        popUpTo("student_dashboard") { inclusive = true }
                    }
                }
            )
        }
        composable(
            route = "sections?sectionId={sectionId}",
            arguments = listOf(androidx.navigation.navArgument("sectionId") { 
                type = androidx.navigation.NavType.StringType
                nullable = true 
            })
        ) { backStackEntry ->
            val sectionId = backStackEntry.arguments?.getString("sectionId")
            com.shrishtiias.studentmanager.ui.section.SectionScreen(
                sectionId = sectionId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("section_details/{sectionId}") { backStackEntry ->
            val sectionId = backStackEntry.arguments?.getString("sectionId") ?: ""
            com.shrishtiias.studentmanager.ui.student.StudentScreen(
                sectionId = sectionId,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToStudentDetails = { studentId ->
                    navController.navigate("student_profile/$studentId")
                },
                onNavigateToAttendance = { secId ->
                    navController.navigate("attendance/$secId")
                },
                onNavigateToAssessments = { secId ->
                    navController.navigate("assessments/$secId")
                },
                onNavigateToRecovery = { secId ->
                    navController.navigate("recovery_plans/$secId")
                }
            )
        }
        composable("recovery_plans/{sectionId}") { backStackEntry ->
            val sectionId = backStackEntry.arguments?.getString("sectionId") ?: ""
            com.shrishtiias.studentmanager.ui.recovery.RecoveryPlanListScreen(
                sectionId = sectionId,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToPlanDetail = { planId ->
                    navController.navigate("recovery_plan_detail/$planId/$sectionId")
                }
            )
        }
        composable("recovery_plan_detail/{planId}/{sectionId}") { backStackEntry ->
            val planId = backStackEntry.arguments?.getString("planId") ?: ""
            val sectionId = backStackEntry.arguments?.getString("sectionId") ?: ""
            com.shrishtiias.studentmanager.ui.recovery.RecoveryPlanDetailScreen(
                planId = planId,
                sectionId = sectionId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("attendance/{sectionId}") { backStackEntry ->
            val sectionId = backStackEntry.arguments?.getString("sectionId") ?: ""
            com.shrishtiias.studentmanager.ui.attendance.AttendanceScreen(
                sectionId = sectionId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("assessments/{sectionId}") { backStackEntry ->
            val sectionId = backStackEntry.arguments?.getString("sectionId") ?: ""
            com.shrishtiias.studentmanager.ui.assessment.AssessmentListScreen(
                sectionId = sectionId,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToMarksEntry = { assessmentId ->
                    navController.navigate("assessment_marks/$assessmentId/$sectionId")
                },
                onNavigateToQuestionGenerator = { secId ->
                    navController.navigate("question_generator/$secId")
                }
            )
        }
        composable("question_generator/{sectionId}") { backStackEntry ->
            val sectionId = backStackEntry.arguments?.getString("sectionId") ?: ""
            com.shrishtiias.studentmanager.ui.questions.QuestionGeneratorScreen(
                sectionId = sectionId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("assessment_marks/{assessmentId}/{sectionId}") { backStackEntry ->
            val assessmentId = backStackEntry.arguments?.getString("assessmentId") ?: ""
            val sectionId = backStackEntry.arguments?.getString("sectionId") ?: ""
            com.shrishtiias.studentmanager.ui.assessment.MarksEntryScreen(
                assessmentId = assessmentId,
                sectionId = sectionId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        
        composable("student_profile/{studentId}") { backStackEntry ->
            val studentId = backStackEntry.arguments?.getString("studentId") ?: ""
            com.shrishtiias.studentmanager.ui.student.StudentProfileScreen(
                studentId = studentId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
