package io.github.baynobu.salahlite.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import io.github.baynobu.salahlite.MainActivity
import io.github.baynobu.salahlite.core.SalahCoreBridge
import io.github.baynobu.salahlite.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

object PrayerNotificationChannels {
    const val CHANNEL_ID = "salah_lite_prayer_alerts"

    fun ensureCreated(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Pengingat Waktu Sholat",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Notifikasi teks 15 menit sebelum dan saat masuk waktu sholat"
        }
        manager.createNotificationChannel(channel)
    }
}

object PrayerAlarmScheduler {
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_MESSAGE = "extra_message"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    private const val REQUEST_CODE_AT_TIME = 1001
    private const val REQUEST_CODE_REMINDER = 1002

    fun cancelAll(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        listOf(REQUEST_CODE_AT_TIME, REQUEST_CODE_REMINDER).forEach { code ->
            val intent = Intent(context, PrayerAlarmReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                code,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            alarmManager.cancel(pi)
        }
    }

    fun scheduleNext(context: Context, scope: CoroutineScope = CoroutineScope(Dispatchers.IO)) {
        scope.launch {
            val prefs = PreferencesRepository(context).preferences.first()
            cancelAll(context)
            if (!prefs.notificationsEnabled) return@launch

            PrayerNotificationChannels.ensureCreated(context)

            val today = LocalDate.now()
            val now = LocalTime.now()
            val currentMinutes = now.hour * 60 + now.minute

            val next = SalahCoreBridge.nextPrayer(
                latitude = prefs.latitude,
                longitude = prefs.longitude,
                year = today.year,
                month = today.monthValue,
                day = today.dayOfMonth,
                timezoneHours = prefs.timezoneHours,
                currentMinutesOfDay = currentMinutes,
            ).getOrNull() ?: return@launch

            val targetDate = if (next.isTomorrow) today.plusDays(1) else today
            val prayerHour = next.prayerMinutesOfDay / 60
            val prayerMinute = next.prayerMinutesOfDay % 60
            val prayerTime = ZonedDateTime.of(
                targetDate,
                LocalTime.of(prayerHour, prayerMinute),
                ZoneId.systemDefault(),
            )

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                ?: return@launch

            scheduleSingleAlarm(
                context = context,
                alarmManager = alarmManager,
                triggerAtMillis = prayerTime.toInstant().toEpochMilli(),
                requestCode = REQUEST_CODE_AT_TIME,
                title = "Waktu ${next.name} Telah Masuk",
                message = "${next.timeHhmm} • ${prefs.locationName}",
            )

            if (prefs.reminder15MinEnabled) {
                val reminderMillis = prayerTime
                    .minusMinutes(next.reminderLeadMinutes.toLong())
                    .toInstant()
                    .toEpochMilli()
                if (reminderMillis > System.currentTimeMillis() + 10_000L) {
                    scheduleSingleAlarm(
                        context = context,
                        alarmManager = alarmManager,
                        triggerAtMillis = reminderMillis,
                        requestCode = REQUEST_CODE_REMINDER,
                        title = "${next.reminderLeadMinutes} Menit Menuju ${next.name}",
                        message = "Jadwal ${next.name} pukul ${next.timeHhmm} • ${prefs.locationName}",
                    )
                }
            }
        }
    }

    private fun scheduleSingleAlarm(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        requestCode: Int,
        title: String,
        message: String,
    ) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_MESSAGE, message)
            putExtra(EXTRA_NOTIFICATION_ID, requestCode)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        PrayerNotificationChannels.ensureCreated(context)

        val title = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_TITLE) ?: "Pengingat Sholat"
        val message = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_MESSAGE) ?: "Periksa jadwal sholat hari ini"
        val notifId = intent.getIntExtra(PrayerAlarmScheduler.EXTRA_NOTIFICATION_ID, 1001)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, PrayerNotificationChannels.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(notifId, notification)

        PrayerAlarmScheduler.scheduleNext(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            PrayerAlarmScheduler.scheduleNext(context)
        }
    }
}
