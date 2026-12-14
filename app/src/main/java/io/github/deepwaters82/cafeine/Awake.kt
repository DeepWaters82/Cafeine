package io.github.deepwaters82.cafeine

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.service.quicksettings.TileService

/**
 * Commandes de Caféine : démarrer pour une durée, prolonger, arrêter. L'état est dans
 * [Prefs.until] ; c'est [AwakeService] qui garde réellement l'écran allumé.
 */
object Awake {

  /** Écrans ouverts (écran principal, choix de durée) à prévenir d'un changement. */
  val listeners = mutableSetOf<() -> Unit>()

  fun changed(c: Context) {
    listeners.toList().forEach { it() }
    syncTile(c)
  }

  /** Vrai si le service tourne et que la durée n'est pas écoulée. */
  fun isActive(c: Context): Boolean {
    Prefs.init(c)
    val u = Prefs.until
    return AwakeService.running && (u == 0L || u > System.currentTimeMillis())
  }

  /** Temps restant, null si sans limite ou inactif. */
  fun remainingMs(c: Context): Long? {
    if (!isActive(c)) return null
    val u = Prefs.until
    return if (u == 0L) null else (u - System.currentTimeMillis()).coerceAtLeast(0L)
  }

  /** Garde l'écran allumé [minutes] (0 = sans limite) ; remplace une durée en cours. */
  fun start(c: Context, minutes: Int): Boolean {
    Prefs.init(c)
    Prefs.until = if (minutes == 0) 0L else System.currentTimeMillis() + minutes * 60_000L
    Prefs.lastMinutes = minutes
    return send(c, AwakeService.ACTION_START)
  }

  /** Ajoute [minutes] à une durée en cours. */
  fun extend(c: Context, minutes: Int) {
    Prefs.init(c)
    val u = Prefs.until
    if (u <= 0L) return
    Prefs.until = maxOf(u, System.currentTimeMillis()) + minutes * 60_000L
    send(c, AwakeService.ACTION_START)
  }

  /** Réglage changé pendant le maintien (luminosité, icône) : le service l'applique aussitôt. */
  fun refresh(c: Context) {
    if (isActive(c)) send(c, AwakeService.ACTION_START)
  }

  fun stop(c: Context) {
    Prefs.init(c)
    Prefs.until = -1L
    if (AwakeService.running) send(c, AwakeService.ACTION_STOP) else changed(c)
  }

  private fun send(c: Context, action: String): Boolean {
    val intent = Intent(c, AwakeService::class.java).setAction(action)
    val ok = runCatching {
      if (action == AwakeService.ACTION_STOP) c.startService(intent) else c.startForegroundService(intent)
    }.isSuccess
    if (!ok && action != AwakeService.ACTION_STOP) Prefs.until = -1L
    changed(c)
    return ok
  }

  fun syncTile(c: Context) {
    runCatching {
      TileService.requestListeningState(c.applicationContext, ComponentName(c.applicationContext, CafeineTile::class.java))
    }
  }
}
