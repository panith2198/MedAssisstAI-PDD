package com.medassist.ai.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medassist.ai.domain.model.Conversation
import com.medassist.ai.domain.model.LabReport
import com.medassist.ai.domain.model.SymptomCheck
import com.medassist.ai.domain.repository.ChatRepository
import com.medassist.ai.domain.repository.LabReportRepository
import com.medassist.ai.domain.repository.SymptomRepository
import com.medassist.ai.data.local.db.dao.SymptomCheckDao
import com.medassist.ai.data.local.db.dao.LabReportDao
import com.medassist.ai.data.local.db.dao.ConversationDao
import com.medassist.ai.data.local.db.entity.toEntity
import com.medassist.ai.domain.model.UrgencyLevel
import com.medassist.ai.domain.usecase.symptom.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar
import java.util.TimeZone
import javax.inject.Inject

data class HistoryUiState(
    val selectedTab: Int = 0,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val symptoms: List<SymptomCheck> = emptyList(),
    val reports: List<LabReport> = emptyList(),
    val chats: List<Conversation> = emptyList(),
    val searchQuery: String = "",
    val startDate: Long? = null,
    val endDate: Long? = null,
    val selectedYear: Int? = null,
    val selectedMonth: Int? = null, // 1-12
    val selectedUrgency: UrgencyLevel? = null,
    val selectedStatus: String? = null,
    val error: String? = null
)

sealed interface HistoryEvent {
    data class TabChanged(val tab: Int) : HistoryEvent
    data class SearchQueryChanged(val query: String) : HistoryEvent
    data class DateRangeSelected(val start: Long?, val end: Long?) : HistoryEvent
    data class DeleteItem(val itemId: String, val type: String) : HistoryEvent
    data class UndoDelete(val itemId: String, val type: String) : HistoryEvent
    data class ClearAll(val type: String) : HistoryEvent
    data class FilterByYear(val year: Int?) : HistoryEvent
    data class FilterByMonth(val month: Int?) : HistoryEvent
    data class FilterByUrgency(val urgency: UrgencyLevel?) : HistoryEvent
    data class FilterByStatus(val status: String?) : HistoryEvent
    object ResetFilters : HistoryEvent
    object Refresh : HistoryEvent
}

sealed interface HistoryEffect {
    data class ShowUndoSnackbar(val itemId: String, val type: String, val message: String) : HistoryEffect
    data class ShowMessage(val message: String) : HistoryEffect
}

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val symptomRepository: SymptomRepository,
    private val labReportRepository: LabReportRepository,
    private val chatRepository: ChatRepository,
    private val symptomCheckDao: SymptomCheckDao,
    private val labReportDao: LabReportDao,
    private val conversationDao: ConversationDao
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(0)
    private val _searchQuery = MutableStateFlow("")
    private val _startDate = MutableStateFlow<Long?>(null)
    private val _endDate = MutableStateFlow<Long?>(null)
    private val _selectedYear = MutableStateFlow<Int?>(null)
    private val _selectedMonth = MutableStateFlow<Int?>(null)
    private val _selectedUrgency = MutableStateFlow<UrgencyLevel?>(null)
    private val _selectedStatus = MutableStateFlow<String?>(null)
    private val _isLoading = MutableStateFlow(false)
    private val _isRefreshing = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)

    private val _effects = Channel<HistoryEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val pendingDeletes = mutableMapOf<String, Job>()
    private val deletedItemsBackup = mutableMapOf<String, Any>()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val symptomChecksFlow = combine(_searchQuery, symptomRepository.getLocalHistory()) { query, list ->
        if (query.trim().isEmpty()) {
            list
        } else {
            val words = query.trim().lowercase().split("\\s+".toRegex())
            list.filter { check ->
                words.all { word ->
                    check.text.lowercase().contains(word) ||
                    check.symptomsIdentified.any { it.lowercase().contains(word) } ||
                    check.differentialDiagnoses.any { it.condition.lowercase().contains(word) }
                }
            }
        }
    }

    private val labReportsFlow = labReportRepository.getReportsFlow()
    private val conversationsFlow = chatRepository.getConversationsFlow()

    val uiState: StateFlow<HistoryUiState> = combine(
        _selectedTab,
        _searchQuery,
        _startDate,
        _endDate,
        _selectedYear,
        _selectedMonth,
        _selectedUrgency,
        _selectedStatus,
        _isLoading,
        _isRefreshing,
        _error,
        symptomChecksFlow,
        labReportsFlow,
        conversationsFlow
    ) { flowsArray ->
        val tab = flowsArray[0] as Int
        val query = flowsArray[1] as String
        val start = flowsArray[2] as Long?
        val end = flowsArray[3] as Long?
        val year = flowsArray[4] as Int?
        val month = flowsArray[5] as Int?
        val urgency = flowsArray[6] as UrgencyLevel?
        val status = flowsArray[7] as String?
        val loading = flowsArray[8] as Boolean
        val refreshing = flowsArray[9] as Boolean
        val err = flowsArray[10] as String?
        val symptoms = flowsArray[11] as List<SymptomCheck>
        val reports = flowsArray[12] as List<LabReport>
        val chats = flowsArray[13] as List<Conversation>

        val calendar = Calendar.getInstance()
        val matchesYearMonth: (Long) -> Boolean = { timestamp ->
            if (year == null && month == null) {
                true
            } else {
                calendar.timeInMillis = timestamp
                val y = calendar.get(Calendar.YEAR)
                val m = calendar.get(Calendar.MONTH) + 1
                (year == null || y == year) && (month == null || m == month)
            }
        }

        // filter symptoms by date range (search is handled by FTS4 searchHistoryFlow)
        val filteredSymptoms = symptoms.filter { check ->
            val matchDate = (start == null || check.timestamp >= start) && (end == null || check.timestamp <= end)
            val matchYearMonth = matchesYearMonth(check.timestamp)
            val matchUrgency = urgency == null || check.urgency == urgency
            matchDate && matchYearMonth && matchUrgency
        }

        // filter lab reports by query and date range
        val filteredReports = reports.filter { report ->
            val matchQuery = query.isEmpty() ||
                    report.fileName.contains(query, ignoreCase = true) ||
                    (report.labName?.contains(query, ignoreCase = true) == true)
            val matchDate = (start == null || report.timestamp >= start) &&
                    (end == null || report.timestamp <= end)
            val matchYearMonth = matchesYearMonth(report.timestamp)
            val matchStatus = status == null || report.status.equals(status, ignoreCase = true)
            matchQuery && matchDate && matchYearMonth && matchStatus
        }

        // filter chats by query and date range
        val filteredChats = chats.filter { chat ->
            val matchQuery = query.isEmpty() ||
                    (chat.title?.contains(query, ignoreCase = true) == true)
            val chatTime = parseChatTimestamp(chat.updatedAt)
            val matchDate = (start == null || chatTime >= start) &&
                    (end == null || chatTime <= end)
            val matchYearMonth = matchesYearMonth(chatTime)
            matchQuery && matchDate && matchYearMonth
        }

        HistoryUiState(
            selectedTab = tab,
            isLoading = loading,
            isRefreshing = refreshing,
            symptoms = filteredSymptoms,
            reports = filteredReports,
            chats = filteredChats,
            searchQuery = query,
            startDate = start,
            endDate = end,
            selectedYear = year,
            selectedMonth = month,
            selectedUrgency = urgency,
            selectedStatus = status,
            error = err
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HistoryUiState()
    )

    init {
        loadAllHistory(isRefresh = false)
    }

    fun loadAllHistory(isRefresh: Boolean = false) {
        viewModelScope.launch {
            if (isRefresh) {
                _isRefreshing.value = true
            } else {
                _isLoading.value = true
            }
            _error.value = null
            try {
                val refreshErrors = mutableListOf<String>()
                symptomRepository.refreshHistory(100)
                    .onFailure { refreshErrors.add("Symptoms: ${it.message ?: "request failed"}") }
                labReportRepository.refreshReports(100)
                    .onFailure { refreshErrors.add("Lab reports: ${it.message ?: "request failed"}") }
                chatRepository.getConversations(1, 100)
                    .onFailure { refreshErrors.add("Chats: ${it.message ?: "request failed"}") }
                if (refreshErrors.isNotEmpty()) {
                    _error.value = "Some history could not be refreshed. ${refreshErrors.joinToString("; ")}"
                }
            } catch (e: Exception) {
                _error.value = e.localizedMessage ?: "Failed to fetch history logs."
            } finally {
                _isLoading.value = false
                _isRefreshing.value = false
            }
        }
    }

    fun onEvent(event: HistoryEvent) {
        when (event) {
            is HistoryEvent.TabChanged -> {
                _selectedTab.value = event.tab
            }
            is HistoryEvent.SearchQueryChanged -> {
                _searchQuery.value = event.query
            }
            is HistoryEvent.DateRangeSelected -> {
                _startDate.value = event.start
                _endDate.value = event.end
            }
            is HistoryEvent.DeleteItem -> {
                deleteItemOptimistic(event.itemId, event.type)
            }
            is HistoryEvent.UndoDelete -> {
                undoDelete(event.itemId, event.type)
            }
            is HistoryEvent.Refresh -> {
                loadAllHistory(isRefresh = true)
            }
            is HistoryEvent.FilterByYear -> {
                _selectedYear.value = event.year
            }
            is HistoryEvent.FilterByMonth -> {
                _selectedMonth.value = event.month
            }
            is HistoryEvent.FilterByUrgency -> {
                _selectedUrgency.value = event.urgency
            }
            is HistoryEvent.FilterByStatus -> {
                _selectedStatus.value = event.status
            }
            is HistoryEvent.ResetFilters -> {
                _startDate.value = null
                _endDate.value = null
                _selectedYear.value = null
                _selectedMonth.value = null
                _selectedUrgency.value = null
                _selectedStatus.value = null
            }
            is HistoryEvent.ClearAll -> {
                clearAllHistory(event.type)
            }
        }
    }

    private fun clearAllHistory(type: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                var total = 0
                var failed = 0
                when (type) {
                    "symptom" -> {
                        val refresh = symptomRepository.refreshHistory(100)
                        if (refresh.isFailure) {
                            _effects.send(HistoryEffect.ShowMessage("Could not load symptom history; nothing was cleared."))
                            return@launch
                        }
                        refresh.getOrThrow().forEach { check ->
                            total++
                            if (symptomRepository.deleteCheck(check.checkId) is Resource.Error) failed++
                        }
                    }
                    "lab" -> {
                        val refresh = labReportRepository.refreshReports(100)
                        if (refresh.isFailure) {
                            _effects.send(HistoryEffect.ShowMessage("Could not load lab report history; nothing was cleared."))
                            return@launch
                        }
                        refresh.getOrThrow().forEach { report ->
                            total++
                            if (labReportRepository.deleteReport(report.reportId).isFailure) failed++
                        }
                    }
                    "chat" -> {
                        val refresh = chatRepository.getConversations(1, 100)
                        if (refresh.isFailure) {
                            _effects.send(HistoryEffect.ShowMessage("Could not load chat history; nothing was cleared."))
                            return@launch
                        }
                        refresh.getOrThrow().forEach { conversation ->
                            total++
                            if (chatRepository.deleteConversation(conversation.conversationId).isFailure) failed++
                        }
                    }
                    else -> {
                        _effects.send(HistoryEffect.ShowMessage("Unsupported history type: $type"))
                        return@launch
                    }
                }
                val deleted = total - failed
                val message = when {
                    total == 0 -> "There is no history to clear."
                    failed == 0 -> "Cleared $deleted records across your devices."
                    else -> "Cleared $deleted of $total records; $failed could not be deleted."
                }
                _effects.send(HistoryEffect.ShowMessage(message))
            } catch (e: Exception) {
                _effects.send(HistoryEffect.ShowMessage("Failed to clear history: ${e.localizedMessage}"))
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun parseChatTimestamp(dateStr: String): Long {
        dateStr.toLongOrNull()?.let { return it }
        return try {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("UTC")
            }.parse(dateStr.take(19))?.time ?: 0L
        } catch (_: ParseException) {
            0L
        }
    }

    private fun deleteItemOptimistic(itemId: String, type: String) {
        val currentUiState = uiState.value
        val backup: Any? = when (type) {
            "symptom" -> currentUiState.symptoms.find { it.checkId == itemId }
            "lab" -> currentUiState.reports.find { it.reportId == itemId }
            "chat" -> currentUiState.chats.find { it.conversationId == itemId }
            else -> null
        }
        if (backup == null) return
        deletedItemsBackup[itemId] = backup

        pendingDeletes[itemId]?.cancel()

        val job = viewModelScope.launch {
            try {
                when (type) {
                    "symptom" -> symptomCheckDao.deleteCheckById(itemId)
                    "lab" -> labReportDao.deleteReportById(itemId)
                    "chat" -> conversationDao.deleteConversationById(itemId)
                }
                delay(5000)
                performPermanentDelete(itemId, type)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                deletedItemsBackup.remove(itemId)
                when (type) {
                    "symptom" -> symptomCheckDao.insertCheck((backup as SymptomCheck).toEntity())
                    "lab" -> labReportRepository.restoreReport(backup as LabReport)
                    "chat" -> chatRepository.restoreConversation(backup as Conversation)
                }
                pendingDeletes.remove(itemId)
                _effects.trySend(HistoryEffect.ShowMessage("Failed to update local history: ${e.localizedMessage}"))
            }
        }
        pendingDeletes[itemId] = job

        val message = when (type) {
            "symptom" -> "Symptom check deleted"
            "lab" -> "Lab report deleted"
            else -> "Chat session deleted"
        }
        _effects.trySend(HistoryEffect.ShowUndoSnackbar(itemId, type, message))
    }

    private fun undoDelete(itemId: String, type: String) {
        val job = pendingDeletes.remove(itemId)
        job?.cancel()

        val backup = deletedItemsBackup.remove(itemId) ?: return
        viewModelScope.launch {
            val success = when (type) {
                "symptom" -> {
                    symptomCheckDao.insertCheck((backup as SymptomCheck).toEntity())
                    true
                }
                "lab" -> labReportRepository.restoreReport(backup as LabReport).isSuccess
                "chat" -> chatRepository.restoreConversation(backup as Conversation).isSuccess
                else -> false
            }
            if (success) {
                _effects.trySend(HistoryEffect.ShowMessage("Restored successfully."))
            } else {
                _effects.trySend(HistoryEffect.ShowMessage("Failed to restore item."))
            }
        }
    }

    private suspend fun performPermanentDelete(itemId: String, type: String) {
        pendingDeletes.remove(itemId)
        val backup = deletedItemsBackup.remove(itemId)

        val isFailure = when (type) {
            "symptom" -> symptomRepository.deleteCheck(itemId) is Resource.Error
            "lab" -> labReportRepository.deleteReportRemotely(itemId).isFailure
            "chat" -> chatRepository.deleteConversation(itemId).isFailure
            else -> true
        }
        if (isFailure) {
            if (backup != null) {
                when (type) {
                    "symptom" -> {
                        symptomCheckDao.insertCheck((backup as SymptomCheck).toEntity())
                    }
                    "lab" -> labReportRepository.restoreReport(backup as LabReport)
                    "chat" -> chatRepository.restoreConversation(backup as Conversation)
                    else -> {}
                }
            }
            _effects.trySend(HistoryEffect.ShowMessage("Failed to delete item from server. Restored."))
        }
    }

    override fun onCleared() {
        super.onCleared()
        pendingDeletes.forEach { (itemId, job) ->
            job.cancel()
            val backup = deletedItemsBackup[itemId] ?: return@forEach
            val type = when (backup) {
                is SymptomCheck -> "symptom"
                is LabReport -> "lab"
                is Conversation -> "chat"
                else -> return@forEach
            }
            @OptIn(kotlinx.coroutines.DelicateCoroutinesApi::class)
            kotlinx.coroutines.GlobalScope.launch {
                performPermanentDelete(itemId, type)
            }
        }
    }
}
