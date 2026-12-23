package com.hisabkhata.app.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.hisabkhata.app.R
import java.util.concurrent.TimeUnit

/**
 * Reminder delivery uses WorkManager one-time work. Delivery is inexact by
 * design (Android may defer background work to save battery); the app never
 * promises exact-alarm timing.
 */
class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val title = inputData.getString(KEY_TITLE) ?: "মনে করিয়ে দেওয়া"
        val body = inputData.getString(KEY_BODY) ?: ""
        val notifId = inputData.getInt(KEY_ID, 1001)
        showNotification(applicationContext, title, body, notifId)
        return Result.success()
    }

    companion object {
        const val KEY_TITLE = "title"
        const val KEY_BODY = "body"
        const val KEY_ID = "notif_id"
        const val CHANNEL_ID = "hisabkhata_reminders"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java)
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    manager.createNotificationChannel(
                        NotificationChannel(
                            CHANNEL_ID,
                            "মনে করিয়ে দেওয়া",
                            NotificationManager.IMPORTANCE_DEFAULT
                        ).apply {
                            description = "পরিশোধ ও পাওনা আদায়ের মনে করিয়ে দেওয়া"
                        }
                    )
                }
            }
        }

        fun showNotification(context: Context, title: String, body: String, notifId: Int) {
            ensureChannel(context)
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return // user has not granted notification permission; stay silent
            }
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .build()
            try {
                NotificationManagerCompat.from(context).notify(notifId, notification)
            } catch (_: SecurityException) {
                // Permission revoked between check and notify; nothing else to do.
            }
        }
    }
}

object ReminderScheduler {

    private fun workName(reminder: Reminder) = "reminder_${reminder.uuid}"

    fun schedule(context: Context, reminder: Reminder) {
        ReminderWorker.ensureChannel(context)
        val fireAt = reminder.triggerAtMillis -
            TimeUnit.DAYS.toMillis(reminder.advanceDays.toLong())
        val delay = fireAt - System.currentTimeMillis()
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(maxOf(delay, 0L), TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    ReminderWorker.KEY_TITLE to "হিসাবখাতা — মনে করিয়ে দেওয়া",
                    ReminderWorker.KEY_BODY to reminder.title +
                        if (reminder.note.isNotBlank()) "\n${reminder.note}" else "",
                    ReminderWorker.KEY_ID to (1000 + (reminder.id % 100000).toInt())
                )
            )
            .addTag("hisabkhata_reminder")
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            workName(reminder), ExistingWorkPolicy.REPLACE, request
        )
    }

    fun cancel(context: Context, reminder: Reminder) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(reminder))
    }
}
