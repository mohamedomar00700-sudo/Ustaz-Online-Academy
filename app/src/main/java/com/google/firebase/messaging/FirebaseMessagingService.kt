package com.google.firebase.messaging

import android.app.Service
import android.content.Intent
import android.os.IBinder

open class RemoteMessage(
    val data: Map<String, String> = emptyMap(),
    val notification: Notification? = null
) {
    class Notification(val title: String?, val body: String?)
}

open class FirebaseMessagingService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
    open fun onMessageReceived(message: RemoteMessage) {}
    open fun onNewToken(token: String) {}
}
