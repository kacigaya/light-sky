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
import app.lightsky.data.alerts.pendingNotification
import app.lightsky.domain.alertKind
import app.lightsky.mainActivity

private const val RainChannel = "rain"
private const val SevereChannel = "severe"
private const val SummaryChannel = "summary"

@SuppressLint("MissingPermission")
fun PostAlert(context: Context, notification: pendingNotification) {
    if (!CanNotify(context)) return
    EnsureChannels(context)
    val open = PendingIntent.getActivity(
        context,
        notification.id,
        Intent(context, mainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE,
    )
    val built = NotificationCompat.Builder(context, ChannelOf(notification.kind))
        .setSmallIcon(IconOf(notification.kind))
        .setContentTitle(notification.title)
        .setContentText(notification.text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(notification.text))
        .setContentIntent(open)
        .setAutoCancel(true)
        .build()
    runCatching { NotificationManagerCompat.from(context).notify(notification.id, built) }
}

private fun CanNotify(context: Context): Boolean {
    val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    return permitted && NotificationManagerCompat.from(context).areNotificationsEnabled()
}

private fun EnsureChannels(context: Context) {
    context.getSystemService(NotificationManager::class.java).createNotificationChannels(
        listOf(
            NotificationChannel(RainChannel, "Rain", NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(SevereChannel, "Severe weather", NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(SummaryChannel, "Daily summary", NotificationManager.IMPORTANCE_DEFAULT),
        ),
    )
}

private fun ChannelOf(kind: alertKind) = when (kind) {
    alertKind.RainStarting, alertKind.RainStopping -> RainChannel
    alertKind.Severe -> SevereChannel
    alertKind.DailySummary -> SummaryChannel
}

private fun IconOf(kind: alertKind) = when (kind) {
    alertKind.RainStarting, alertKind.RainStopping -> R.drawable.ic_umbrella
    alertKind.Severe -> R.drawable.ic_warning
    alertKind.DailySummary -> R.drawable.ic_sun
}
