package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object AlarmHelper {
    private const val CHANNEL_ID = "ruznegar_reminders"

    fun playAlarmBeep() {
        CoroutineScope(Dispatchers.Default).launch {
            runCatching {
                val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
                try {
                    repeat(3) { idx ->
                        toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 140)
                        if (idx < 2) delay(220)
                    }
                    delay(180)
                } finally {
                    toneGen.release()
                }
            }
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "یادآوری وظایف روزنگار",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "هشدار موعد وظایف و برنامه‌های زمان‌بندی‌شده"
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun postReminderNotification(context: Context, title: String, dueTime: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        ensureChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("روزنگار")
            .setContentText("یادآوری: $title ($dueTime)")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context)
                .notify((System.currentTimeMillis() and 0x7FFFFFFF).toInt(), notification)
        }
    }
}
