package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.preferences.AppLanguage

class BudgetAlertNotifier(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "mintvault_budget_alerts"
        const val EXPENSE_CHANNEL_ID = "mintvault_expense_activity"
    }

    init {
        ensureChannels(context)
    }

    private fun ensureChannels(locCtx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val alertChannel = NotificationChannel(
                CHANNEL_ID,
                locCtx.getString(R.string.alert_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = locCtx.getString(R.string.alert_channel_desc)
            }
            val expenseChannel = NotificationChannel(
                EXPENSE_CHANNEL_ID,
                locCtx.getString(R.string.expense_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = locCtx.getString(R.string.expense_channel_desc)
            }
            manager.createNotificationChannel(alertChannel)
            manager.createNotificationChannel(expenseChannel)
        }
    }

    fun hasPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notifyExpenseAdded(
        expenseId: Long,
        categoryName: String,
        merchantOrNote: String,
        amountFormatted: String,
        remainingFormatted: String?,
        isRecurring: Boolean,
        language: AppLanguage = AppLanguage.SYSTEM,
        privateMode: Boolean = false
    ) {
        if (!hasPermission()) return
        val locCtx = language.createLocalizedContext(context)
        ensureChannels(locCtx)

        val title = if (privateMode) {
            locCtx.getString(R.string.notif_private_title)
        } else if (isRecurring) {
            locCtx.getString(R.string.notif_recurring_logged, amountFormatted)
        } else {
            locCtx.getString(R.string.notif_expense_added, amountFormatted)
        }
        val body = if (privateMode) {
            locCtx.getString(R.string.notif_private_activity_body)
        } else {
            val label = merchantOrNote.ifBlank { categoryName }
            buildString {
                append("$label · $categoryName")
                if (remainingFormatted != null) {
                    append(" (${locCtx.getString(R.string.amount_left, remainingFormatted)})")
                }
            }
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            (20000 + (expenseId % 10000)).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, EXPENSE_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .setContentTitle(title)
            .setContentText(body)
            .setVisibility(if (privateMode) NotificationCompat.VISIBILITY_SECRET else NotificationCompat.VISIBILITY_PRIVATE)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(
                (20000 + (expenseId % 10000)).toInt(),
                notification
            )
        } catch (_: SecurityException) {
            // Permission not granted; in-app snackbar still confirms the added expense.
        }
    }

    fun notifyThresholdCrossed(
        categoryId: Long,
        categoryName: String,
        percentUsed: Int,
        thresholdPercent: Int,
        spentFormatted: String,
        limitFormatted: String,
        language: AppLanguage = AppLanguage.SYSTEM,
        privateMode: Boolean = false
    ) {
        if (!hasPermission()) return
        val locCtx = language.createLocalizedContext(context)
        ensureChannels(locCtx)

        val isOverLimit = percentUsed >= 100
        val title = if (privateMode) {
            locCtx.getString(R.string.notif_private_title)
        } else if (isOverLimit) {
            locCtx.getString(R.string.notif_budget_exceeded, categoryName, percentUsed)
        } else {
            locCtx.getString(R.string.notif_budget_threshold, categoryName, percentUsed, thresholdPercent)
        }
        val body = if (privateMode) {
            locCtx.getString(R.string.notif_private_budget_body)
        } else {
            locCtx.getString(R.string.notif_spent_of_limit, spentFormatted, limitFormatted)
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            categoryId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(body)
            .setVisibility(if (privateMode) NotificationCompat.VISIBILITY_SECRET else NotificationCompat.VISIBILITY_PRIVATE)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(
                (1000 + categoryId).toInt(),
                notification
            )
        } catch (_: SecurityException) {
            // Permission revoked mid-session; in-app banner still alerts the user.
        }
    }
}
