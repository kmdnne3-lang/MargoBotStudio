package com.example.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class RubikaBridgeLiveState(
    val isRubikaBridgeActive: Boolean = false,
    val isAutoBridgeRunning: Boolean = false,
    val activeAutoBridgeBotsCount: Int = 0,
    val manualBotId: String? = null,
    val rubikaBridgeBotId: String? = null,
    val rubikaBridgeBotName: String? = null,
    val rubikaBridgeStatus: String? = null,
    val rubikaBridgeForwardedCount: Int = 0,
    val rubikaBridgeOffsets: Map<String, String> = emptyMap()
)

object RubikaBridgeCoordinator {
    private val _state = MutableStateFlow(RubikaBridgeLiveState())
    val state: StateFlow<RubikaBridgeLiveState> = _state.asStateFlow()

    fun updateState(transform: (RubikaBridgeLiveState) -> RubikaBridgeLiveState) {
        _state.update(transform)
    }

    fun setManualBot(botId: String?, botName: String?) {
        _state.update {
            it.copy(
                manualBotId = botId,
                rubikaBridgeBotId = botId,
                rubikaBridgeBotName = botName
            )
        }
    }

    fun updateOffset(botId: String, nextOffset: String) {
        if (nextOffset.isBlank()) return
        _state.update {
            it.copy(rubikaBridgeOffsets = it.rubikaBridgeOffsets + (botId to nextOffset))
        }
    }

    fun recordPollStats(repliedCount: Int, statusText: String) {
        _state.update {
            it.copy(
                rubikaBridgeForwardedCount = it.rubikaBridgeForwardedCount + repliedCount,
                rubikaBridgeStatus = statusText
            )
        }
    }

    fun resetStopped(keepCountStatus: Boolean = true) {
        _state.update {
            it.copy(
                isRubikaBridgeActive = false,
                isAutoBridgeRunning = false,
                activeAutoBridgeBotsCount = 0,
                manualBotId = null,
                rubikaBridgeBotId = null,
                rubikaBridgeBotName = null,
                rubikaBridgeStatus = if (keepCountStatus && it.rubikaBridgeForwardedCount > 0) {
                    "پل زنده متوقف شد (مجموع پاسخ‌های ارسال‌شده: ${it.rubikaBridgeForwardedCount})"
                } else null
            )
        }
    }
}
