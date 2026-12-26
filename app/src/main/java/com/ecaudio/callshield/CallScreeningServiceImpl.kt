package com.ecaudio.callshield

import android.telecom.Call
import android.telecom.CallScreeningService

class CallScreeningServiceImpl : CallScreeningService() {
    override fun onScreenCall(details: Call.Details) {
        val handle = details.handle
        val number = if (handle?.schemeSpecificPart != null)
            ShieldStore.normalize(handle.schemeSpecificPart!!) else ""
        // All checks are local and synchronous so the service can respond promptly.
        val reason = if (ShieldStore.enabled(this)) ShieldStore.matchReason(this, number) else null
        val shouldBlock = reason != null
        if (number.isNotBlank()) ShieldStore.log(this, number, reason ?: "Permitida", shouldBlock)
        val response = CallResponse.Builder()
            .setDisallowCall(shouldBlock)
            .setRejectCall(shouldBlock)
            .setSkipCallLog(false)
            .setSkipNotification(false)
            .build()
        respondToCall(details, response)
    }
}
