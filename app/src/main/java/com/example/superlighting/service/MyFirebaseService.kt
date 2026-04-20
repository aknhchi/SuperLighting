package com.example.superlighting.service

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import timber.log.Timber

class MyFirebaseService : FirebaseMessagingService() {
    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        Timber.d("FCM message notification body: %s", remoteMessage.notification?.body)
    }

    override fun onNewToken(token: String) {
        Timber.d("FCM refreshed token: %s", token)
        sendRegistrationToServer(token)
    }

    private fun sendRegistrationToServer(token: String) {
        Timber.d("FCM token ready to sync: %s", token)
    }
}
