package com.medassist.ai.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medassist.ai.data.local.db.dao.ConversationDao
import com.medassist.ai.data.local.db.dao.LabReportDao
import com.medassist.ai.data.local.db.dao.SymptomCheckDao
import com.medassist.ai.data.local.db.entity.ConversationEntity
import com.medassist.ai.data.local.db.entity.LabReportEntity
import com.medassist.ai.data.local.db.entity.SymptomCheckEntity
import com.medassist.ai.domain.model.*
import com.medassist.ai.domain.repository.ChatRepository
import com.medassist.ai.domain.repository.LabReportRepository
import com.medassist.ai.domain.repository.SymptomRepository
import com.medassist.ai.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class HomeUiState(
    val userName: String = "",
    val recentSymptomChecks: List<SymptomCheck> = emptyList(),
    val recentLabReports: List<LabReport> = emptyList(),
    val recentChats: List<Conversation> = emptyList(),
    val isRefreshing: Boolean = false,
    val greetingText: String = "",
    val healthTip: String = ""
)

sealed interface HomeEvent {
    object Refresh : HomeEvent
    data class NavigateToSymptom(val checkId: String? = null) : HomeEvent
    data class NavigateToLab(val reportId: String? = null) : HomeEvent
    data class NavigateToChat(val conversationId: String? = null) : HomeEvent
}

sealed interface HomeEffect {
    data class NavigateToSymptom(val checkId: String?) : HomeEffect
    data class NavigateToLab(val reportId: String?) : HomeEffect
    data class NavigateToChat(val conversationId: String?) : HomeEffect
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val symptomRepository: SymptomRepository,
    private val labReportRepository: LabReportRepository,
    private val chatRepository: ChatRepository,
    private val symptomCheckDao: SymptomCheckDao,
    private val labReportDao: LabReportDao,
    private val conversationDao: ConversationDao
) : ViewModel() {

    private val _userFlow = MutableStateFlow<User?>(null)
    private val _symptomsFlow = MutableStateFlow<List<SymptomCheck>>(emptyList())
    private val _labsFlow = MutableStateFlow<List<LabReport>>(emptyList())
    private val _chatsFlow = MutableStateFlow<List<Conversation>>(emptyList())
    private val _isRefreshing = MutableStateFlow(false)

    private val _effect = Channel<HomeEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    val uiState: StateFlow<HomeUiState> = combine(
        _userFlow,
        _symptomsFlow,
        _labsFlow,
        _chatsFlow,
        _isRefreshing
    ) { user, symptoms, labs, chats, refreshing ->
        HomeUiState(
            userName = user?.fullName ?: "Guest",
            recentSymptomChecks = symptoms.take(3),
            recentLabReports = labs.take(3),
            recentChats = chats.take(3),
            isRefreshing = refreshing,
            greetingText = "${getGreeting()}, ${user?.fullName?.split(" ")?.firstOrNull() ?: "there"} 👋",
            healthTip = "Daily Tip: ${getDailyHealthTip()}"
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    init {
        // Reactively observe local cache changes so the dashboard updates instantly
        viewModelScope.launch {
            symptomCheckDao.getAllChecksFlow()
                .map { list -> list.map { it.toDomain() } }
                .catch { }
                .collect { checks ->
                    _symptomsFlow.value = checks
                }
        }
        viewModelScope.launch {
            labReportDao.getAllReportsFlow()
                .map { list -> list.map { it.toDomain() } }
                .catch { }
                .collect { reports ->
                    _labsFlow.value = reports
                }
        }
        viewModelScope.launch {
            conversationDao.getAllConversationsFlow()
                .map { list -> list.map { it.toDomain() } }
                .catch { }
                .collect { conversations ->
                    _chatsFlow.value = conversations
                }
        }
        viewModelScope.launch {
            refreshAllData()
        }
    }

    fun onEvent(event: HomeEvent) {
        when (event) {
            is HomeEvent.Refresh -> {
                refreshAllData()
            }
            is HomeEvent.NavigateToSymptom -> {
                viewModelScope.launch {
                    _effect.send(HomeEffect.NavigateToSymptom(event.checkId))
                }
            }
            is HomeEvent.NavigateToLab -> {
                viewModelScope.launch {
                    _effect.send(HomeEffect.NavigateToLab(event.reportId))
                }
            }
            is HomeEvent.NavigateToChat -> {
                viewModelScope.launch {
                    _effect.send(HomeEffect.NavigateToChat(event.conversationId))
                }
            }
        }
    }

    private fun refreshAllData() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                // Fetch profile
                val profileResult = userRepository.getProfile()
                profileResult.getOrNull()?.let { user ->
                    _userFlow.value = user
                }

                // Fetch recent symptoms
                symptomRepository.getLocalHistory().first()
                val freshSymptoms = symptomCheckDao.getAllChecks().map { it.toDomain() }
                _symptomsFlow.value = freshSymptoms

                // Fetch recent lab reports
                labReportRepository.getReports(page = 1, pageSize = 20)
                val freshLabs = labReportDao.getAllReports().map { it.toDomain() }
                _labsFlow.value = freshLabs

                // Fetch recent chats
                chatRepository.getConversations(page = 1, pageSize = 20)
                val freshChats = conversationDao.getAllConversations().map { it.toDomain() }
                _chatsFlow.value = freshChats
            } catch (e: Exception) {
                // Ignore background errors, rely on offline cache loaded first
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    private fun SymptomCheckEntity.toDomain(): SymptomCheck {
        return SymptomCheck(
            checkId = checkId,
            text = text,
            urgency = try { UrgencyLevel.valueOf(urgency.uppercase()) } catch (e: Exception) { UrgencyLevel.LOW },
            urgencyReason = urgencyReason,
            symptomsIdentified = symptomsIdentified,
            differentialDiagnoses = differentialDiagnoses,
            advice = advice,
            whenToSeekCare = whenToSeekCare,
            disclaimer = disclaimer,
            responseLanguage = responseLanguage,
            timestamp = timestamp
        )
    }

    private fun LabReportEntity.toDomain(): LabReport {
        return LabReport(
            reportId = reportId,
            fileName = fileName,
            fileSize = fileSize,
            status = status,
            reportDate = reportDate,
            labName = labName,
            summary = summary,
            biomarkers = biomarkers,
            keyFindings = keyFindings,
            recommendations = recommendations,
            anomalies = anomalies,
            timestamp = timestamp
        )
    }

    private fun ConversationEntity.toDomain(): Conversation {
        return Conversation(
            conversationId = conversationId,
            contextType = contextType,
            referenceId = referenceId,
            title = title,
            messageCount = messageCount,
            isArchived = isArchived,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    private val HealthTips = listOf(
        "Staying hydrated helps maintain optimal blood volume and support cognitive function. Try to drink water consistently throughout the day.",
        "Regular physical activity improves cardiovascular health and insulin sensitivity. Aim for at least 30 minutes of moderate movement today.",
        "Sleep plays a critical role in immune function, memory consolidation, and cellular repair. Prioritize 7 to 9 hours of quality rest tonight.",
        "Adding colorful vegetables to your plate supplies vital antioxidants and dietary fiber, fostering a healthy gut microbiome.",
        "To prevent digital eye strain, practice the 20-20-20 rule: every 20 minutes, look at something 20 feet away for at least 20 seconds.",
        "Stretching periodically boosts blood flow and helps relieve muscle tension. Take a brief stretch break if you have been sitting.",
        "Slowing down with deep, controlled breathing acts on your vagus nerve to reduce stress hormones and promote mental clarity."
    )

    private fun getDailyHealthTip(): String {
        val sdf = SimpleDateFormat("yyyyMMdd", Locale.US)
        val dateStr = sdf.format(Date())
        val hash = dateStr.hashCode()
        val index = kotlin.math.abs(hash) % HealthTips.size
        return HealthTips[index]
    }

    private fun getGreeting(): String {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }
}
