package com.companionai.app.input

import com.companionai.app.core.interfaces.MessageSource
import com.companionai.app.core.model.IncomingMessage
import com.companionai.app.core.model.MessageType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.UUID

class ManualTextMessageSource : MessageSource {
    private val _messages = MutableSharedFlow<IncomingMessage>(extraBufferCapacity = 32)
    override val messages: Flow<IncomingMessage> = _messages.asSharedFlow()

    override suspend fun start() = Unit
    override suspend fun stop() = Unit

    fun submit(content: String, senderName: String = "Host") {
        val cleaned = content.trim()
        if (cleaned.isEmpty()) return
        _messages.tryEmit(
            IncomingMessage(
                id = UUID.randomUUID().toString(),
                senderName = senderName.ifBlank { "Host" },
                content = cleaned,
                type = MessageType.TEXT,
                priority = 1,
                timestamp = System.currentTimeMillis()
            )
        )
    }
}
