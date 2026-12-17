package io.github.deepwaters82.cafeine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import java.text.DateFormat
import java.util.Date

/**
 * Garde l'écran allumé : service de premier plan + verrou d'écran (clair ou tamisé), comme le
 * module Caféine d'Andromate. S'arrête à la fin de la durée, quand l'écran s'éteint (bouton
 * Marche/Arrêt) ou, hors charge, quand la batterie devient faible.
 */
class AwakeService : Service() {

  companion object {
    /** Vrai seulement si le service tourne dans ce processus. */
    @Volatile var running = false
      private set

    const val ACTION_START = "io.github.deepwaters82.cafeine.START"
    const val ACTION_STOP = "io.github.deepwaters82.cafeine.STOP"
    const val ACTION_EXTEND = "io.github.deepwaters82.cafeine.EXTEND"
    // Notification balayée : reposée si l'option « Notification à balayer » est décochée.
    const val ACTION_DISMISSED = "io.github.deepwaters82.cafeine.DISMISSED"
    private const val NOTIF_ID = 1
    private const val CH_VISIBLE = "active"
    private const val CH_QUIET = "quiet"
    private const val STEAM_MS = 4_000L
  }

  private val handler = Handler(Looper.getMainLooper())
  private var wakeLock: PowerManager.WakeLock? = null
  private var receiversOn = false
  private var lockBright: Boolean? = null

  private val endRunnable = Runnable { finishNow() }
  private val calmIcon = Runnable { if (running) notifyNow(animated = false) }

  private val receiver = object : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
      when (i.action) {
        Intent.ACTION_SCREEN_OFF -> if (Prefs.stopOnScreenOff) finishNow()
        Intent.ACTION_BATTERY_CHANGED -> {
          if (!Prefs.stopOnLowBattery) return
          val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
          val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
          val plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
          if (level >= 0 && !plugged && level * 100 / scale <= Prefs.LOW_BATTERY) {
            android.widget.Toast.makeText(c, "Caféine arrêtée : batterie faible", android.widget.Toast.LENGTH_SHORT).show()
            finishNow()
          }
        }
      }
    }
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    Prefs.init(this)
    createChannels()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP -> { finishNow(); return START_NOT_STICKY }
      ACTION_DISMISSED -> {
        if (!Prefs.dismissible && Awake.isActive(this)) notifyNow(false)
        return START_STICKY
      }
      ACTION_EXTEND -> {
        val u = Prefs.until
        if (u > 0L) Prefs.until = maxOf(u, System.currentTimeMillis()) + 5 * 60_000L
      }
    }
    // Relancé par Android (intent nul) ou durée écoulée entre-temps : on vérifie l'état enregistré.
    val until = Prefs.until
    if (until < 0L || (until > 0L && until <= System.currentTimeMillis())) {
      if (!running) startForegroundCompat(build(animated = false))
      finishNow()
      return START_NOT_STICKY
    }
    val firstStart = !running
    startForegroundCompat(build(animated = firstStart))
    running = true
    acquire()
    registerReceivers()
    handler.removeCallbacks(endRunnable)
    if (until > 0L) handler.postDelayed(endRunnable, until - System.currentTimeMillis())
    if (firstStart) {
      handler.removeCallbacks(calmIcon)
      handler.postDelayed(calmIcon, STEAM_MS)
    }
    Awake.changed(this)
    return START_STICKY
  }

  @Suppress("DEPRECATION")
  private fun acquire() {
    val bright = Prefs.keepBright
    if (wakeLock?.isHeld == true && lockBright == bright) return
    release()
    val pm = getSystemService(PowerManager::class.java)
    val level = if (bright) PowerManager.SCREEN_BRIGHT_WAKE_LOCK else PowerManager.SCREEN_DIM_WAKE_LOCK
    wakeLock = pm.newWakeLock(level or PowerManager.ON_AFTER_RELEASE, "Cafeine:ecran").apply {
      setReferenceCounted(false)
      acquire()
    }
    lockBright = bright
  }

  private fun release() {
    runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
    wakeLock = null
    lockBright = null
  }

  private fun registerReceivers() {
    if (receiversOn) return
    val filter = IntentFilter().apply {
      addAction(Intent.ACTION_SCREEN_OFF)
      addAction(Intent.ACTION_BATTERY_CHANGED)
    }
    registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
    receiversOn = true
  }

  private fun finishNow() {
    Prefs.until = -1L
    handler.removeCallbacks(endRunnable)
    handler.removeCallbacks(calmIcon)
    release()
    if (receiversOn) runCatching { unregisterReceiver(receiver) }
    receiversOn = false
    running = false
    stopForeground(STOP_FOREGROUND_REMOVE)
    stopSelf()
    Awake.changed(this)
  }

  override fun onDestroy() {
    if (running) {
      running = false
      Prefs.until = -1L
      Awake.changed(this)
    }
    handler.removeCallbacksAndMessages(null)
    release()
    if (receiversOn) runCatching { unregisterReceiver(receiver) }
    super.onDestroy()
  }

  // ---- Notification (obligatoire pour un service de premier plan) ----

  private fun createChannels() {
    val nm = getSystemService(NotificationManager::class.java)
    nm.createNotificationChannel(NotificationChannel(CH_VISIBLE, "Caféine active", NotificationManager.IMPORTANCE_DEFAULT).apply {
      description = "Tasse dans la barre d'état tant que l'écran est maintenu allumé."
      setSound(null, null); enableVibration(false); enableLights(false); setShowBadge(false)
    })
    nm.createNotificationChannel(NotificationChannel(CH_QUIET, "Caféine discrète", NotificationManager.IMPORTANCE_MIN).apply {
      description = "Sans icône dans la barre d'état ; la notification reste dans le volet."
      setSound(null, null); enableVibration(false); enableLights(false); setShowBadge(false)
    })
  }

  private fun startForegroundCompat(n: Notification) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
    } else {
      startForeground(NOTIF_ID, n)
    }
  }

  private fun notifyNow(animated: Boolean) {
    getSystemService(NotificationManager::class.java).notify(NOTIF_ID, build(animated))
  }

  private fun build(animated: Boolean): Notification {
    val until = Prefs.until
    val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
    val stop = PendingIntent.getService(this, 1, Intent(this, AwakeService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE)
    val text = when {
      until > 0L -> "Jusqu'à " + DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(until))
      else -> "Sans limite"
    } + if (Prefs.stopOnScreenOff) " · Marche/Arrêt pour arrêter" else ""
    val b = Notification.Builder(this, if (Prefs.statusIcon) CH_VISIBLE else CH_QUIET)
      // La vapeur monte quelques secondes au démarrage, puis la tasse se fige.
      .setSmallIcon(if (animated) R.drawable.ic_steam_anim else R.drawable.ic_steam1)
      .setContentTitle("L'écran reste allumé")
      .setContentText(text)
      // Balayable si choisi (Android 14+) : le service continue sans notification.
      .setOngoing(!Prefs.dismissible)
      // Android 14+ laisse balayer même une notification « ongoing » : on la repose si l'option est décochée.
      .setDeleteIntent(PendingIntent.getService(this, 3, Intent(this, AwakeService::class.java).setAction(ACTION_DISMISSED), PendingIntent.FLAG_IMMUTABLE))
      .setOnlyAlertOnce(true)
      .setCategory(Notification.CATEGORY_STATUS)
      .setContentIntent(open)
      .addAction(Notification.Action.Builder(Icon.createWithResource(this, R.drawable.ic_stop), "Arrêter", stop).build())
    if (until > 0L) {
      // Compte à rebours dans la notification.
      b.setWhen(until).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true)
      val more = PendingIntent.getService(this, 2, Intent(this, AwakeService::class.java).setAction(ACTION_EXTEND), PendingIntent.FLAG_IMMUTABLE)
      b.addAction(Notification.Action.Builder(Icon.createWithResource(this, R.drawable.ic_plus), "+5 min", more).build())
    } else {
      b.setShowWhen(false)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
    return b.build()
  }
}
