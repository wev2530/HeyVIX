package com.vix.heyvix

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.google.firebase.messaging.FirebaseMessaging

object VixPush {

    fun initialize(context: Context) {
        VixMessagingService.createChannel(context)

        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { token ->
                if (token.isNotBlank()) {
                    VixMessagingService.registerToken(context, token)
                }
            }
    }

    fun requestPermission(activity: Activity) {
        if (Build.VERSION.SDK_INT >= 33) {
            val permission = Manifest.permission.POST_NOTIFICATIONS

            if (
                activity.checkSelfPermission(permission) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                activity.requestPermissions(
                    arrayOf(permission),
                    7001
                )
            }
        }
    }
}