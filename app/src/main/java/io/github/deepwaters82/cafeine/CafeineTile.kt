package io.github.deepwaters82.cafeine

import android.graphics.drawable.Icon
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/**
 * Tuile des réglages rapides. Appui : garde l'écran allumé pour la durée par défaut, ou arrête.
 * Appui long : [DurationActivity] (2 min, 5 min, 10 min, sans limite), déclarée dans le manifeste
 * avec l'action QS_TILE_PREFERENCES.
 */
class CafeineTile : TileService() {

  private val handler = Handler(Looper.getMainLooper())
  private var listening = false
  private var steamStep = -1

  /** Temps restant affiché sous le nom, rafraîchi tant que le volet est ouvert. */
  private val tick = object : Runnable {
    override fun run() {
      if (!listening) return
      update()
      handler.postDelayed(this, 1000)
    }
  }

  private val listener: () -> Unit = { update() }

  override fun onStartListening() {
    super.onStartListening()
    Prefs.init(this)
    listening = true
    Awake.listeners += listener
    handler.removeCallbacks(tick)
    tick.run()
  }

  override fun onStopListening() {
    listening = false
    Awake.listeners -= listener
    handler.removeCallbacks(tick)
    super.onStopListening()
  }

  override fun onClick() {
    super.onClick()
    if (Awake.isActive(this)) {
      Awake.stop(this)
    } else if (Awake.start(this, Prefs.defaultMinutes)) {
      steamStep = 0
    }
    update()
  }

  private fun update() {
    val tile = qsTile ?: return
    val active = Awake.isActive(this)
    tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
    tile.label = getString(R.string.tile_label)
    // La vapeur monte quelques secondes après l'activation (une image par seconde).
    val frame = if (active && steamStep in 0..5) {
      intArrayOf(R.drawable.ic_tile_steam2, R.drawable.ic_tile_steam3, R.drawable.ic_tile_steam1)[steamStep++ % 3]
    } else {
      steamStep = -1
      if (active) R.drawable.ic_tile_steam1 else R.drawable.ic_tile_cup
    }
    tile.icon = Icon.createWithResource(this, frame)
    val remaining = Awake.remainingMs(this)
    tile.subtitle = when {
      !active -> durationLabel(Prefs.defaultMinutes)
      remaining == null -> "Sans limite"
      else -> "Encore " + remainingLabel(remaining)
    }
    tile.contentDescription = if (active) "Caféine activée, appuyer pour arrêter"
    else "Caféine, appuyer pour garder l'écran allumé ${durationLabel(Prefs.defaultMinutes)}"
    tile.updateTile()
  }
}
