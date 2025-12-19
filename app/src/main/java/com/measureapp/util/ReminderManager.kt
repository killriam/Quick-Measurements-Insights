package com.measureapp.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.*
import com.measureapp.MainActivity
import com.measureapp.R
import java.util.concurrent.TimeUnit

class ReminderManager(private val context: Context) {
    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Measurement Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminders for follow-up measurements"
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun scheduleReminder(measureId: Long, measureName: String) {
        val workRequest = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(10, TimeUnit.MINUTES)
            .setInputData(
                workDataOf(
                    "measureId" to measureId,
                    "measureName" to measureName
                )
            )
            .build()

        WorkManager.getInstance(context).enqueue(workRequest)
    }

    fun showReminderNotification(measureId: Long, measureName: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("measureId", measureId)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            measureId.toInt(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Follow-up Measurement")
            .setContentText("Time to take follow-up photo for: $measureName")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(measureId.toInt(), notification)
    }

    companion object {
        private const val CHANNEL_ID = "measurement_reminders"
    }
}

class ReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val measureId = inputData.getLong("measureId", -1)
        val measureName = inputData.getString("measureName") ?: "Measurement"
        
        if (measureId != -1L) {
            ReminderManager(applicationContext).showReminderNotification(measureId, measureName)
        }
        
        return Result.success()
    }
}


