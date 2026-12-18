package com.example.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

object SchoolNotificationHelper {
  private const val CHANNEL_ID = "baravala_school_updates_v2"
  private const val CHANNEL_NAME = "Announcements & Shared Photos"
  private val nextNotificationId = AtomicInteger(2000)

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
          )
          .apply {
            description = "Mobile notifications for BARAVALA BAVAL PRI SCHOOL announcements and shared photos"
            enableVibration(true)
            enableLights(true)
          }
      manager?.createNotificationChannel(channel)
    }
  }

  fun areNotificationsEnabled(context: Context): Boolean {
    val systemEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      systemEnabled &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
    } else {
      systemEnabled
    }
  }

  fun showUpdateNotification(context: Context, title: String, message: String): Boolean {
    if (!areNotificationsEnabled(context)) return false
    ensureChannel(context)

    val notificationId = nextNotificationId.incrementAndGet()
    val intent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        notificationId,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val largeIcon = runCatching {
      BitmapFactory.decodeResource(context.resources, R.drawable.ic_school_emblem)
    }.getOrNull()

    val builder =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification_school)
        .setContentTitle(title)
        .setContentText(message)
        .setStyle(NotificationCompat.BigTextStyle().bigText(message))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_MESSAGE)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setContentIntent(pendingIntent)
        .setAutoCancel(true)

    if (largeIcon != null) {
      builder.setLargeIcon(largeIcon)
    }

    return runCatching {
      NotificationManagerCompat.from(context).notify(notificationId, builder.build())
      true
    }.getOrDefault(false)
  }

  fun showPhotoNotification(
    context: Context,
    title: String,
    message: String,
    filePath: String?,
    photoBase64: String? = null,
  ): Boolean {
    if (!areNotificationsEnabled(context)) return false
    ensureChannel(context)

    val notificationId = nextNotificationId.incrementAndGet()
    val intent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        notificationId,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val photoBitmap =
      filePath?.takeIf { it.isNotBlank() }?.let { path ->
        runCatching {
          val file = File(path)
          if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        }.getOrNull()
      } ?: ProfilePhotoStore.decodeBase64ToAndroidBitmap(photoBase64)

    val builder =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification_school)
        .setContentTitle(title)
        .setContentText(message)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_MESSAGE)
        .setDefaults(NotificationCompat.DEFAULT_ALL)
        .setContentIntent(pendingIntent)
        .setAutoCancel(true)

    if (photoBitmap != null) {
      builder
        .setLargeIcon(photoBitmap)
        .setStyle(
          NotificationCompat.BigPictureStyle()
            .bigPicture(photoBitmap)
            .bigLargeIcon(null as android.graphics.Bitmap?)
            .setSummaryText(message)
        )
    } else {
      builder.setStyle(NotificationCompat.BigTextStyle().bigText(message))
    }

    return runCatching {
      NotificationManagerCompat.from(context).notify(notificationId, builder.build())
      true
    }.getOrDefault(false)
  }
}
