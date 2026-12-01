package com.example.util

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
import com.example.model.BookingRecord
import java.text.NumberFormat
import java.util.Locale

object BookingNotificationHelper {
    private const val CHANNEL_ID = "sonu_booking_alerts"
    private const val CHANNEL_NAME = "Booking Alerts"
    private const val CHANNEL_DESC = "Real-time notifications for new Sonu Photography bookings"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = CHANNEL_DESC
                enableVibration(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notifyNewBookingForAdmin(context: Context, booking: BookingRecord) {
        if (!hasNotificationPermission(context)) return
        ensureNotificationChannel(context)

        val datePart = if (booking.eventDate.isNotBlank()) " · ${booking.eventDate}" else ""
        val content = "${booking.customerName} (${booking.eventType} - ${booking.packageName})$datePart"
        postNotification(
            context = context,
            notificationId = booking.id.hashCode(),
            title = "New Booking · SONU PHOTOGRAPHY",
            message = content,
        )
    }

    fun notifyBookingSubmitted(
        context: Context,
        customerName: String,
        eventType: String,
        packageName: String,
    ) {
        if (!hasNotificationPermission(context)) return
        ensureNotificationChannel(context)

        val message = "$customerName — $eventType ($packageName) inquiry saved."
        postNotification(
            context = context,
            notificationId = (customerName + eventType + System.currentTimeMillis()).hashCode(),
            title = "Booking Received · SONU PHOTOGRAPHY",
            message = message,
        )
    }

    private fun postNotification(
        context: Context,
        notificationId: Int,
        title: String,
        message: String,
    ) {
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently; ignore cleanly
        }
    }
}

fun formatInr(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale("en", "IN"))
    return "₹${formatter.format(amount)}"
}
