package com.japanesewalking.wear.datalayer

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.wear.ongoing.OngoingActivity
import androidx.wear.ongoing.Status
import com.japanesewalking.wear.R
import com.japanesewalking.wear.presentation.MainActivity

/**
 * Publishes and updates a Wear OS Ongoing Activity notification so the watch face
 * indicator, recent-apps launcher chip, and active workout surface stay compliant
 * with Wear App Quality Guidelines.
 */
object WearOngoingActivityHelper {
    private const val TAG = "WearOngoingActivity"
    const val NOTIFICATION_ID = 1001
    private const val CHANNEL_ID = "wear_workout_channel"

    fun update(context: Context, state: WearWorkoutState) {
        if (state.status != "RUNNING" && state.status != "PAUSED") {
            dismiss(context)
            return
        }

        try {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Japanese Walking",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Active Japanese walking workout tracker"
                    enableVibration(false)
                    setSound(null, null)
                }
                notificationManager.createNotificationChannel(channel)
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val isFast = state.intervalType == "FAST"
            val isPaused = state.status == "PAUSED"
            val remainingMin = state.remainingSeconds / 60
            val remainingSec = state.remainingSeconds % 60
            val timeFormatted = String.format("%d:%02d", remainingMin, remainingSec)

            val title = when {
                isPaused -> "Walk Paused"
                isFast -> "Brisk Walk"
                else -> "Recovery Walk"
            }
            val content = "$timeFormatted remaining • Set ${state.completedSets + 1}"

            val notificationBuilder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_walk_ongoing)
                .setContentTitle(title)
                .setContentText(content)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setCategory(NotificationCompat.CATEGORY_WORKOUT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(pendingIntent)

            val statusLabel = when {
                isPaused -> "Paused"
                isFast -> "Brisk"
                else -> "Slow"
            }

            val ongoingStatus = Status.Builder()
                .addTemplate("#phase# #time#")
                .addPart("phase", Status.TextPart(statusLabel))
                .addPart("time", Status.TextPart(timeFormatted))
                .build()

            val ongoingActivity = OngoingActivity.Builder(
                context,
                NOTIFICATION_ID,
                notificationBuilder
            )
                .setAnimatedIcon(R.drawable.ic_walk_ongoing)
                .setStaticIcon(R.drawable.ic_walk_ongoing)
                .setTouchIntent(pendingIntent)
                .setStatus(ongoingStatus)
                .setCategory(NotificationCompat.CATEGORY_WORKOUT)
                .build()

            ongoingActivity.apply(context)

            notificationManager.notify(NOTIFICATION_ID, notificationBuilder.build())
        } catch (e: Exception) {
            Log.e(TAG, "Failed updating Wear Ongoing Activity", e)
        }
    }

    fun dismiss(context: Context) {
        try {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.cancel(NOTIFICATION_ID)
        } catch (e: Exception) {
            Log.e(TAG, "Failed dismissing Wear Ongoing Activity", e)
        }
    }
}
