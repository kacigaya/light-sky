package app.lightsky.work

import android.Manifest
import android.annotation.SuppressLint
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
import app.lightsky.R
import android.text.format.DateFormat
import app.lightsky.data.alerts.notice
import app.lightsky.domain.alertKind
import app.lightsky.mainActivity
import app.lightsky.ui.ClockText
import app.lightsky.ui.NextHourText
import app.lightsky.ui.RainIntensityLabel
import java.time.ZoneId

private const val RainChannel = "rain"
private const val SevereChannel = "severe"
private const val SummaryChannel = "summary"
private const val ConditionChannel = "conditions"

fun NoticeText(context: Context, notice: notice, zone: ZoneId): Pair<String, String> {
    val res = context.resources
    return when (notice) {
        is notice.rainStarting -> res.getString(
            R.string.notification_rain_starting,
            RainIntensityLabel(res, notice.intensity),
            notice.minutes,
        ) to NextHourText(res, notice.summary)
        is notice.rainStopping -> res.getString(R.string.notification_rain_stopping, notice.minutes) to NextHourText(res, notice.summary)
        is notice.severe -> notice.title to (
            notice.until?.let {
                res.getString(R.string.notification_until, notice.text, ClockText(it, zone, DateFormat.is24HourFormat(context)))
            } ?: notice.text
        )
    }
}

@SuppressLint("MissingPermission")
fun PostAlert(context: Context, kind: alertKind, id: Int, title: String, text: String) {
    if (!CanNotify(context)) return
    EnsureChannels(context)
    val open = PendingIntent.getActivity(
        context,
        id,
        Intent(context, mainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE,
    )
    val built = NotificationCompat.Builder(context, ChannelOf(kind))
        .setSmallIcon(IconOf(kind))
        .setContentTitle(title)
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setContentIntent(open)
        .setAutoCancel(true)
        .build()
    runCatching { NotificationManagerCompat.from(context).notify(id, built) }
}

fun CanNotify(context: Context): Boolean {
    val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    return permitted && NotificationManagerCompat.from(context).areNotificationsEnabled()
}

private fun EnsureChannels(context: Context) {
    context.getSystemService(NotificationManager::class.java).createNotificationChannels(
        listOf(
            NotificationChannel(RainChannel, context.getString(R.string.channel_rain), NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(SevereChannel, context.getString(R.string.alert_severe), NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(SummaryChannel, context.getString(R.string.alert_daily), NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(ConditionChannel, context.getString(R.string.conditions), NotificationManager.IMPORTANCE_DEFAULT),
        ),
    )
}

private fun ChannelOf(kind: alertKind) = when (kind) {
    alertKind.RainStarting, alertKind.RainStopping -> RainChannel
    alertKind.Severe -> SevereChannel
    alertKind.DailySummary -> SummaryChannel
    alertKind.Condition -> ConditionChannel
}

private fun IconOf(kind: alertKind) = when (kind) {
    alertKind.RainStarting, alertKind.RainStopping -> R.drawable.ic_umbrella
    alertKind.Severe -> R.drawable.ic_warning
    alertKind.DailySummary -> R.drawable.ic_sun
    alertKind.Condition -> R.drawable.ic_thermometer
}
