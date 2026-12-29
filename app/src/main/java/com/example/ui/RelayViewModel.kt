package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.db.ForwardLogEntity
import com.example.data.model.DiscoveredChat
import com.example.data.model.ForwardStatus
import com.example.data.model.MatchMode
import com.example.data.model.RelaySettings
import com.example.data.model.TelegramBotInfo
import com.example.data.model.TelegramResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RelayDestination {
    RELAY,
    LOGS,
    SETUP
}

enum class LogFilter(val label: String) {
    ALL("All"),
    SENT("Sent"),
    FAILED("Failed"),
    PENDING("Pending")
}

data class SetupDraft(
    val sourceNumber: String = "",
    val sourceLabel: String = "",
    val matchMode: MatchMode = MatchMode.SMART_PHONE,
    val keywordFilter: String = "",
    val botToken: String = "",
    val telegramChatId: String = "",
    val telegramThreadId: String = "",
    val includeSender: Boolean = true,
    val includeTimestamp: Boolean = true,
    val includeLabel: Boolean = true,
    val notifyOnSuccess: Boolean = false,
    val notifyOnFailure: Boolean = true,
    val isDirty: Boolean = false
)

data class DashboardUiState(
    val settings: RelaySettings = RelaySettings(),
    val recentLogs: List<ForwardLogEntity> = emptyList(),
    val totalCount: Int = 0,
    val sentCount: Int = 0,
    val failedCount: Int = 0
)

data class SetupFeedback(
    val verifiedBot: TelegramBotInfo? = null,
    val botVerifyError: String? = null,
    val isVerifyingBot: Boolean = false,
    val isDiscoveringChats: Boolean = false,
    val discoveredChats: List<DiscoveredChat> = emptyList(),
    val discoverError: String? = null,
    val showChatPicker: Boolean = false,
    val isSendingTest: Boolean = false,
    val isSaving: Boolean = false
)

class RelayViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val settingsRepo = container.settingsRepository
    private val logRepo = container.logRepository
    private val telegramApi = container.telegramApiClient
    private val smsForwarder = container.smsForwarder

    private val _currentDestination = MutableStateFlow(RelayDestination.RELAY)
    val currentDestination: StateFlow<RelayDestination> = _currentDestination.asStateFlow()

    private val _logFilter = MutableStateFlow(LogFilter.ALL)
    val logFilter: StateFlow<LogFilter> = _logFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _setupDraft = MutableStateFlow(SetupDraft())
    val setupDraft: StateFlow<SetupDraft> = _setupDraft.asStateFlow()

    private val _setupFeedback = MutableStateFlow(SetupFeedback())
    val setupFeedback: StateFlow<SetupFeedback> = _setupFeedback.asStateFlow()

    private val _retryingLogIds = MutableStateFlow<Set<Long>>(emptySet())
    val retryingLogIds: StateFlow<Set<Long>> = _retryingLogIds.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    val dashboardState: StateFlow<DashboardUiState> = combine(
        settingsRepo.settingsFlow,
        logRepo.recentLogs,
        logRepo.totalCount,
        logRepo.sentCount,
        logRepo.failedCount
    ) { settings, recent, total, sent, failed ->
        DashboardUiState(
            settings = settings,
            recentLogs = recent,
            totalCount = total,
            sentCount = sent,
            failedCount = failed
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState()
    )

    val filteredLogs: StateFlow<List<ForwardLogEntity>> = combine(
        logRepo.allLogs,
        _logFilter,
        _searchQuery
    ) { logs, filter, query ->
        val trimmedQuery = query.trim()
        logs.filter { log ->
            val matchesFilter = when (filter) {
                LogFilter.ALL -> true
                LogFilter.SENT -> log.status == ForwardStatus.SENT.name
                LogFilter.FAILED -> log.status == ForwardStatus.FAILED.name
                LogFilter.PENDING -> log.status == ForwardStatus.PENDING.name
            }
            val matchesQuery = if (trimmedQuery.isEmpty()) {
                true
            } else {
                log.sender.contains(trimmedQuery, ignoreCase = true) ||
                    log.body.contains(trimmedQuery, ignoreCase = true) ||
                    log.senderLabel.contains(trimmedQuery, ignoreCase = true) ||
                    (log.errorMessage?.contains(trimmedQuery, ignoreCase = true) == true)
            }
            matchesFilter && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val totalLogsCount: StateFlow<Int> = combine(logRepo.allLogs) { arr ->
        arr.first().size
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = 0
    )

    init {
        viewModelScope.launch {
            val initial = settingsRepo.settingsFlow.first()
            _setupDraft.value = initial.toDraft()
        }
    }

    private fun RelaySettings.toDraft() = SetupDraft(
        sourceNumber = sourceNumber,
        sourceLabel = sourceLabel,
        matchMode = matchMode,
        keywordFilter = keywordFilter,
        botToken = botToken,
        telegramChatId = telegramChatId,
        telegramThreadId = telegramThreadId,
        includeSender = includeSender,
        includeTimestamp = includeTimestamp,
        includeLabel = includeLabel,
        notifyOnSuccess = notifyOnSuccess,
        notifyOnFailure = notifyOnFailure,
        isDirty = false
    )

    fun navigateTo(destination: RelayDestination) {
        _currentDestination.value = destination
    }

    fun updateLogFilter(filter: LogFilter) {
        _logFilter.value = filter
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateDraft(transform: (SetupDraft) -> SetupDraft) {
        _setupDraft.update { current -> transform(current).copy(isDirty = true) }
    }

    fun discardDraftChanges() {
        _setupDraft.value = dashboardState.value.settings.toDraft()
        _setupFeedback.update { it.copy(botVerifyError = null, discoverError = null) }
    }

    fun toggleForwarding(enabled: Boolean) {
        viewModelScope.launch {
            val current = settingsRepo.getSettings()
            if (enabled && !current.isConfigured) {
                _snackbarMessages.tryEmit("Finish Setup (source number, bot token, and group ID) first.")
                _currentDestination.value = RelayDestination.SETUP
                return@launch
            }
            settingsRepo.setForwardingEnabled(enabled)
            _snackbarMessages.tryEmit(
                if (enabled) "SMS forwarding is now active." else "SMS forwarding paused."
            )
        }
    }

    fun saveSetup(enableAfterSave: Boolean = false) {
        val draft = _setupDraft.value
        val source = draft.sourceNumber.trim()
        val token = draft.botToken.trim()
        val chatId = draft.telegramChatId.trim()

        if (token.isNotEmpty() && !com.example.data.telegram.TelegramApiClient.isValidBotToken(token)) {
            _snackbarMessages.tryEmit("Bot token format looks invalid. Copy it directly from @BotFather.")
            return
        }
        if (chatId.isNotEmpty() && !com.example.data.telegram.TelegramApiClient.isValidChatId(chatId)) {
            _snackbarMessages.tryEmit("Group Chat ID should look like -1001234567890 or @groupname.")
            return
        }

        viewModelScope.launch {
            _setupFeedback.update { it.copy(isSaving = true) }
            try {
                val current = settingsRepo.getSettings()
                val newEnabled = when {
                    enableAfterSave && source.isNotBlank() && token.isNotBlank() && chatId.isNotBlank() -> true
                    source.isBlank() || token.isBlank() || chatId.isBlank() -> false
                    else -> current.isForwardingEnabled
                }
                val updated = RelaySettings(
                    isForwardingEnabled = newEnabled,
                    sourceNumber = source,
                    sourceLabel = draft.sourceLabel.trim(),
                    matchMode = draft.matchMode,
                    keywordFilter = draft.keywordFilter.trim(),
                    botToken = token,
                    telegramChatId = chatId,
                    telegramThreadId = draft.telegramThreadId.trim(),
                    includeSender = draft.includeSender,
                    includeTimestamp = draft.includeTimestamp,
                    includeLabel = draft.includeLabel,
                    notifyOnSuccess = draft.notifyOnSuccess,
                    notifyOnFailure = draft.notifyOnFailure
                )
                settingsRepo.saveSettings(updated)
                _setupDraft.value = updated.toDraft()
                _snackbarMessages.tryEmit(
                    if (enableAfterSave && newEnabled) "Settings saved and forwarding enabled."
                    else "Settings saved securely on this device."
                )
            } catch (e: Exception) {
                _snackbarMessages.tryEmit("Could not save settings: ${e.message ?: "unknown error"}")
            } finally {
                _setupFeedback.update { it.copy(isSaving = false) }
            }
        }
    }

    fun verifyBot() {
        val token = _setupDraft.value.botToken.trim()
        viewModelScope.launch {
            _setupFeedback.update {
                it.copy(isVerifyingBot = true, botVerifyError = null, verifiedBot = null)
            }
            when (val result = telegramApi.verifyBot(token)) {
                is TelegramResult.Success -> {
                    _setupFeedback.update {
                        it.copy(isVerifyingBot = false, verifiedBot = result.data)
                    }
                    _snackbarMessages.tryEmit("Connected to @${result.data.username.ifBlank { result.data.firstName }}")
                }

                is TelegramResult.Error -> {
                    _setupFeedback.update {
                        it.copy(isVerifyingBot = false, botVerifyError = result.message)
                    }
                }
            }
        }
    }

    fun discoverGroups() {
        val token = _setupDraft.value.botToken.trim()
        viewModelScope.launch {
            _setupFeedback.update {
                it.copy(isDiscoveringChats = true, discoverError = null, discoveredChats = emptyList())
            }
            when (val result = telegramApi.discoverGroupChats(token)) {
                is TelegramResult.Success -> {
                    if (result.data.isEmpty()) {
                        _setupFeedback.update {
                            it.copy(
                                isDiscoveringChats = false,
                                discoverError = "No recent chats found. Add your bot to the Telegram group, send a message in the group, then tap Find Group ID again."
                            )
                        }
                    } else {
                        _setupFeedback.update {
                            it.copy(
                                isDiscoveringChats = false,
                                discoveredChats = result.data,
                                showChatPicker = true
                            )
                        }
                    }
                }

                is TelegramResult.Error -> {
                    _setupFeedback.update {
                        it.copy(isDiscoveringChats = false, discoverError = result.message)
                    }
                }
            }
        }
    }

    fun dismissChatPicker() {
        _setupFeedback.update { it.copy(showChatPicker = false) }
    }

    fun selectDiscoveredChat(chat: DiscoveredChat) {
        updateDraft { it.copy(telegramChatId = chat.chatId) }
        _setupFeedback.update { it.copy(showChatPicker = false, discoverError = null) }
        _snackbarMessages.tryEmit("Selected ${chat.title} (${chat.chatId})")
    }

    fun sendTestMessage(useDraft: Boolean) {
        viewModelScope.launch {
            _setupFeedback.update { it.copy(isSendingTest = true) }
            val override = if (useDraft) {
                val draft = _setupDraft.value
                RelaySettings(
                    isForwardingEnabled = true,
                    sourceNumber = draft.sourceNumber.trim(),
                    sourceLabel = draft.sourceLabel.trim(),
                    matchMode = draft.matchMode,
                    keywordFilter = draft.keywordFilter.trim(),
                    botToken = draft.botToken.trim(),
                    telegramChatId = draft.telegramChatId.trim(),
                    telegramThreadId = draft.telegramThreadId.trim(),
                    includeSender = draft.includeSender,
                    includeTimestamp = draft.includeTimestamp,
                    includeLabel = draft.includeLabel,
                    notifyOnSuccess = draft.notifyOnSuccess,
                    notifyOnFailure = draft.notifyOnFailure
                )
            } else {
                null
            }
            when (val result = smsForwarder.sendTestMessage(override)) {
                is TelegramResult.Success -> {
                    _snackbarMessages.tryEmit("Test message delivered to Telegram!")
                }

                is TelegramResult.Error -> {
                    _snackbarMessages.tryEmit("Test failed: ${result.message}")
                }
            }
            _setupFeedback.update { it.copy(isSendingTest = false) }
        }
    }

    fun retryLog(logId: Long) {
        viewModelScope.launch {
            _retryingLogIds.update { it + logId }
            when (val result = smsForwarder.retryLog(logId)) {
                is TelegramResult.Success -> {
                    _snackbarMessages.tryEmit("Message resent to Telegram.")
                }

                is TelegramResult.Error -> {
                    _snackbarMessages.tryEmit("Retry failed: ${result.message}")
                }
            }
            _retryingLogIds.update { it - logId }
        }
    }

    fun deleteLog(logId: Long) {
        viewModelScope.launch {
            logRepo.deleteById(logId)
            _snackbarMessages.tryEmit("Log deleted.")
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            logRepo.clearAll()
            _snackbarMessages.tryEmit("Forwarding history cleared.")
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return RelayViewModel(container) as T
                }
            }
    }
}
