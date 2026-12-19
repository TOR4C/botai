package com.companionai.app.input

import com.companionai.app.core.interfaces.MessageSource
import com.companionai.app.core.model.IncomingMessage
import com.companionai.app.core.model.MessageType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.UUID

class SimulatorMessageSource : MessageSource {
    private val _messages = MutableSharedFlow<IncomingMessage>(extraBufferCapacity = 32)
    override val messages: Flow<IncomingMessage> = _messages.asSharedFlow()

    override suspend fun start() = Unit
    override suspend fun stop() = Unit

    fun triggerJoin(viewerName: String) {
        val name = viewerName.ifBlank { "PenontonBaru" }
        _messages.tryEmit(
            IncomingMessage(
                id = UUID.randomUUID().toString(),
                senderName = name,
                content = "$name baru saja bergabung ke ruangan.",
                type = MessageType.SIMULATED_JOIN,
                priority = 2,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    fun triggerTapTap(viewerName: String) {
        val name = viewerName.ifBlank { "PenontonSetia" }
        _messages.tryEmit(
            IncomingMessage(
                id = UUID.randomUUID().toString(),
                senderName = name,
                content = "$name mengirim dukungan tap-tap layar!",
                type = MessageType.TEXT,
                priority = 2,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    fun triggerGift(viewerName: String, giftLabel: String, isBigGift: Boolean) {
        val name = viewerName.ifBlank { "SultanRandom" }
        _messages.tryEmit(
            IncomingMessage(
                id = UUID.randomUUID().toString(),
                senderName = name,
                content = "$name mengirim gift $giftLabel!",
                type = MessageType.SIMULATED_GIFT,
                priority = if (isBigGift) 10 else 6,
                timestamp = System.currentTimeMillis()
            )
        )
    }
}
