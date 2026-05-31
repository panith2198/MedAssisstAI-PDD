package com.medassist.ai.presentation.navigation

sealed class NavRoutes(val route: String) {
    object Splash : NavRoutes("splash")
    object Onboarding : NavRoutes("onboarding")
    object Login : NavRoutes("login")
    object Register : NavRoutes("register")
    object Home : NavRoutes("home")
    object SymptomInput : NavRoutes("symptom_input")
    object SymptomResult : NavRoutes("symptom_result/{checkId}") {
        fun createRoute(checkId: String) = "symptom_result/$checkId"
    }
    object LabUpload : NavRoutes("lab_upload")
    object LabResult : NavRoutes("lab_result/{reportId}") {
        fun createRoute(reportId: String) = "lab_result/$reportId"
    }
    object Chat : NavRoutes("chat?conversationId={conversationId}&contextType={contextType}&referenceId={referenceId}") {
        fun createRoute(
            conversationId: String? = null,
            contextType: String? = null,
            referenceId: String? = null
        ): String {
            val builder = StringBuilder("chat?")
            builder.append("conversationId=${conversationId ?: ""}")
            if (contextType != null) {
                builder.append("&contextType=$contextType")
            }
            if (referenceId != null) {
                builder.append("&referenceId=$referenceId")
            }
            return builder.toString()
        }
    }
    object History : NavRoutes("history")
    object Profile : NavRoutes("profile")
    object Settings : NavRoutes("settings")
    object Analytics : NavRoutes("analytics")
    object DietSuggestion : NavRoutes("diet_suggestion")
    object DietTracker : NavRoutes("diet_tracker")
    object MedicationReminder : NavRoutes("medication_reminder")
    object Notifications : NavRoutes("notifications")
}
