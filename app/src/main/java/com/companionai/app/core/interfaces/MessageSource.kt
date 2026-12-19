package com.companionai.app.core.interfaces

import com.companionai.app.core.model.IncomingMessage
import kotlinx.coroutines.flow.Flow

interface MessageSource {
    val messages: Flow<IncomingMessage>
    suspend fun start()
    suspend fun stop()
}
