package org.fossify.phone.helpers

import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.OutcomeReceiver
import android.telecom.Call
import android.telecom.CallEndpoint
import android.telecom.CallEndpointException
import android.telecom.InCallService
import android.telecom.TelecomManager
import android.telecom.VideoProfile
import androidx.annotation.RequiresApi

/** Prototype restricted to Android 14+. Never places calls or logs phone numbers. */
class AutoAnswerController(private val service: InCallService) {
    private val preferences = AutoAnswerSettings(service)
    private val handler = Handler(Looper.getMainLooper())
    private val attempted = mutableSetOf<Call>()
    private val suppressed = mutableSetOf<Call>()
    private var autoAnswered: Call? = null
    private var endpoints: List<CallEndpoint> = emptyList()
    private var routeRequested = false
    private val routeTimeout = Runnable {
        if (autoAnswered != null && !routeRequested) preferences.lastResult = "failed"
        // No delayed endpoint may override the user's subsequent routing choice.
        routeRequested = true
    }

    @Suppress("DEPRECATION")
    fun onAdded(call: Call) {
        if (service.calls.any { it != call && it.state != Call.STATE_DISCONNECTED }) suppressed.add(call)
        onChanged(call)
    }

    @Suppress("DEPRECATION")
    fun onChanged(call: Call) {
        if (Build.VERSION.SDK_INT < 34) return
        val details = call.details ?: return
        if (AutoAnswerPolicy.shouldAnswer(
                enabled = preferences.enabled,
                savedNumber = preferences.number,
                incomingNumber = details.handle?.takeIf { it.scheme == "tel" }?.schemeSpecificPart,
                incoming = details.callDirection == Call.Details.DIRECTION_INCOMING &&
                    !details.hasProperty(Call.Details.PROPERTY_IS_EXTERNAL_CALL) &&
                    !details.hasProperty(Call.Details.PROPERTY_CONFERENCE),
                ringing = call.state == Call.STATE_RINGING,
                numberPresented = details.handlePresentation == TelecomManager.PRESENTATION_ALLOWED,
                otherCallPresent = call in suppressed || service.calls.any { it != call && it.state != Call.STATE_DISCONNECTED },
                alreadyAttempted = call in attempted
            )) {
            attempted.add(call)
            autoAnswered = call
            routeRequested = false
            try {
                call.answer(VideoProfile.STATE_AUDIO_ONLY)
                preferences.lastResult = "answered"
            } catch (_: RuntimeException) {
                preferences.lastResult = "failed"
                autoAnswered = null
            }
        }
        if (call === autoAnswered && call.state == Call.STATE_ACTIVE) {
            if (!routeRequested) {
                handler.removeCallbacks(routeTimeout)
                handler.postDelayed(routeTimeout, 5000)
                requestSpeaker()
            }
        }
        if (call === autoAnswered && (call.state == Call.STATE_DISCONNECTED || call.state == Call.STATE_DISCONNECTING)) {
            clearRoute()
        }
    }

    @RequiresApi(34)
    fun onEndpointsChanged(available: List<CallEndpoint>) {
        endpoints = available.toList()
        requestSpeaker()
    }

    @RequiresApi(34)
    @Suppress("DEPRECATION")
    private fun requestSpeaker() {
        val call = autoAnswered ?: return
        if (!preferences.enabled || routeRequested || call.state != Call.STATE_ACTIVE) return
        if (service.calls.any { it != call && it.state != Call.STATE_DISCONNECTED }) return
        val speaker = endpoints.firstOrNull { it.endpointType == CallEndpoint.TYPE_SPEAKER } ?: return
        routeRequested = true
        handler.removeCallbacks(routeTimeout)
        try {
            service.setMuted(false)
            service.requestCallEndpointChange(speaker, service.mainExecutor,
                object : OutcomeReceiver<Void, CallEndpointException> {
                    override fun onResult(result: Void?) {
                        if (autoAnswered === call) preferences.lastResult = "speaker"
                    }
                    override fun onError(error: CallEndpointException) {
                        if (autoAnswered === call) preferences.lastResult = "failed"
                    }
                })
        } catch (_: RuntimeException) {
            preferences.lastResult = "failed"
        }
    }

    fun onRemoved(call: Call) {
        attempted.remove(call)
        suppressed.remove(call)
        if (autoAnswered === call) clearRoute()
    }

    private fun clearRoute() {
        handler.removeCallbacks(routeTimeout)
        autoAnswered = null
        routeRequested = false
    }

    fun close() {
        clearRoute()
        endpoints = emptyList()
        attempted.clear()
        suppressed.clear()
    }
}
