package com.medassist.ai.presentation.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.medassist.ai.MainActivity
import com.medassist.ai.R
import com.medassist.ai.data.remote.api.MedicationReminderDto

object NotificationHelper {
    private const val CHANNEL_ID = "lab_analysis_channel"
    private const val NOTIFICATION_ID = 1001

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Lab Analysis Complete"
            val descriptionText = "Notifications for completed lab report analysis"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun showAnalysisCompleteNotification(
        context: Context,
        fileName: String,
        completionTime: String,
        duration: String
    ) {
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Lab Analysis Complete")
            .setContentText("Report '$fileName' analyzed in $duration at $completionTime.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        try {
            with(NotificationManagerCompat.from(context)) {
                notify(NOTIFICATION_ID, builder.build())
            }
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    fun scheduleMedicationReminder(context: Context, reminder: MedicationReminderDto) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Parse time formats: "08:00 AM" or "08:00"
        val timeStr = reminder.reminder_time.trim()
        val timeParts = timeStr.split(":")
        if (timeParts.size < 2) return

        var hour = timeParts[0].trim().toIntOrNull() ?: 8
        val minParts = timeParts[1].trim().split(" ")
        val minute = minParts[0].toIntOrNull() ?: 0

        if (minParts.size > 1) {
            val meridian = minParts[1].lowercase()
            if (meridian.contains("pm") && hour < 12) {
                hour += 12
            } else if (meridian.contains("am") && hour == 12) {
                hour = 0
            }
        }

        val calendar = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, hour)
            set(java.util.Calendar.MINUTE, minute)
            set(java.util.Calendar.SECOND, 0)

            // Subtract 30 minutes for notification scheduling (30 minutes before time)
            add(java.util.Calendar.MINUTE, -30)

            // If it's already in the past, schedule it for tomorrow
            if (timeInMillis < System.currentTimeMillis()) {
                add(java.util.Calendar.DAY_OF_YEAR, 1)
            }
        }

        val intent = Intent(context, MedicationAlarmReceiver::class.java).apply {
            putExtra("med_name", reminder.medication_name)
            putExtra("dosage", reminder.dosage)
            putExtra("reminder_time", reminder.reminder_time)
            putExtra("med_uuid", reminder.uuid)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminder.uuid.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        }
    }
}
