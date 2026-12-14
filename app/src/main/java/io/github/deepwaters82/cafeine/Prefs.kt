package io.github.deepwaters82.cafeine

import android.content.Context
import android.content.SharedPreferences

/** Réglages et état de Caféine (préférences « cafeine »). */
object Prefs {
  private lateinit var sp: SharedPreferences

  fun init(c: Context) {
    if (!::sp.isInitialized) sp = c.applicationContext.getSharedPreferences("cafeine", Context.MODE_PRIVATE)
  }

  /** Durées proposées (tuile, écran principal), en minutes ; 0 = sans limite. */
  val DURATIONS = intArrayOf(2, 5, 10, 0)

  /** Seuil de l'arrêt « batterie faible », en pourcentage (hors charge). */
  const val LOW_BATTERY = 20

  /** Durée lancée par un appui sur la tuile et par le bouton principal. */
  var defaultMinutes: Int
    get() = sp.getInt("default_minutes", 5).takeIf { it in DURATIONS } ?: 5
    set(v) = sp.edit().putInt("default_minutes", v).apply()

  /** Faux : écran tamisé pendant le maintien (verrou « dim »). */
  var keepBright: Boolean
    get() = sp.getBoolean("keep_bright", true)
    set(v) = sp.edit().putBoolean("keep_bright", v).apply()

  /** Arrêt quand l'écran s'éteint (bouton Marche/Arrêt). */
  var stopOnScreenOff: Boolean
    get() = sp.getBoolean("stop_screen_off", true)
    set(v) = sp.edit().putBoolean("stop_screen_off", v).apply()

  /** Arrêt quand la batterie passe sous [LOW_BATTERY] hors charge (idée de « Keep Screen On »). */
  var stopOnLowBattery: Boolean
    get() = sp.getBoolean("stop_low_battery", true)
    set(v) = sp.edit().putBoolean("stop_low_battery", v).apply()

  /** Icône dans la barre d'état ; sinon notification discrète (Android l'exige pour le service). */
  var statusIcon: Boolean
    get() = sp.getBoolean("status_icon", true)
    set(v) = sp.edit().putBoolean("status_icon", v).apply()

  /** Notification balayable : Caféine continue ; Android retire la tasse de la barre d'état avec elle. */
  var dismissible: Boolean
    get() = sp.getBoolean("dismissible", false)
    set(v) = sp.edit().putBoolean("dismissible", v).apply()

  /** Autorisation des notifications déjà demandée une fois. */
  var askedNotifications: Boolean
    get() = sp.getBoolean("asked_notifications", false)
    set(v) = sp.edit().putBoolean("asked_notifications", v).apply()

  /** Durée choisie au dernier démarrage (puce marquée sur l'écran principal). */
  var lastMinutes: Int
    get() = sp.getInt("last_minutes", -1)
    set(v) = sp.edit().putInt("last_minutes", v).apply()

  /** État : −1 = inactif, 0 = sans limite, sinon heure de fin (ms depuis 1970). */
  var until: Long
    get() = sp.getLong("until", -1L)
    // Écrit tout de suite : le service, la tuile et l'écran le relisent aussitôt.
    set(v) { sp.edit().putLong("until", v).commit() }
}

/** « 2 min », « 5 min », « Sans limite ». */
fun durationLabel(minutes: Int): String = if (minutes == 0) "Sans limite" else "$minutes min"

/** Version courte pour les puces (quatre sur une ligne, coche comprise) : « Infini ». */
fun chipLabel(minutes: Int): String = if (minutes == 0) "Infini" else "$minutes min"

/** Temps restant lisible : « 4:32 » sous l'heure, « 1 h 05 » au-delà. */
fun remainingLabel(ms: Long): String {
  val s = (ms + 999) / 1000
  val h = s / 3600
  val m = (s % 3600) / 60
  val sec = s % 60
  return if (h > 0) "$h h %02d".format(m) else "$m:%02d".format(sec)
}
