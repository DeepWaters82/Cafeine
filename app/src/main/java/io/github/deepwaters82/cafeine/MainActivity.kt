package io.github.deepwaters82.cafeine

import android.Manifest
import android.app.Activity
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.drawable.AnimationDrawable
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.DateFormat
import java.util.Date

/**
 * Écran principal : état (carte qui passe en couleur d'accent quand l'écran est maintenu),
 * compte à rebours, démarrage pour une durée, réglages et tuile des réglages rapides.
 */
class MainActivity : Activity() {

  private lateinit var p: Pal
  private val handler = Handler(Looper.getMainLooper())

  private lateinit var hero: LinearLayout
  private lateinit var cupBox: FrameLayout
  private lateinit var cup: ImageView
  private lateinit var stateTitle: TextView
  private lateinit var stateDetail: TextView
  private lateinit var mainButton: TextView
  private lateinit var moreButton: TextView
  private lateinit var startRow: LinearLayout
  private lateinit var defaultRow: LinearLayout
  private var shownActive: Boolean? = null
  private lateinit var statusScrim: View

  private val listener: () -> Unit = { handler.post { render() } }
  private val tick = object : Runnable {
    override fun run() {
      render()
      if (Awake.isActive(this@MainActivity)) handler.postDelayed(this, 1000)
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    Prefs.init(this)
    p = Pal(this)
    window.setDecorFitsSystemWindows(false)

    val column = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setPadding(dpi(16), 0, dpi(16), 0)
    }
    val scroll = ScrollView(this).apply {
      isFillViewport = true
      clipToPadding = false
      addView(column)
      setOnApplyWindowInsetsListener { v, insets ->
        val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        v.setPadding(bars.left, bars.top + dpi(16), bars.right, bars.bottom + dpi(24))
        statusScrim.layoutParams = frame(MATCH, bars.top)
        insets
      }
    }

    column.addView(text(34f, p.onSurface, Type.display).apply { text = getString(R.string.app_name) },
      lp(MATCH, WRAP).margins(l = dpi(8), t = dpi(8)))
    column.addView(text(15f, p.onSurfaceVariant).apply { text = "Garde l'écran allumé, le temps qu'il faut" },
      lp(MATCH, WRAP).margins(l = dpi(8), t = dpi(4), b = dpi(20)))

    column.addView(buildHero(), lp(MATCH, WRAP))

    // Démarrer pour une durée précise.
    column.addView(sectionTitle("Démarrer pour"), lp(MATCH, WRAP).margins(l = dpi(8), t = dpi(24), b = dpi(10)))
    startRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    column.addView(startRow, lp(MATCH, WRAP))

    column.addView(sectionTitle("Réglages"), lp(MATCH, WRAP).margins(l = dpi(8), t = dpi(28), b = dpi(10)))
    column.addView(buildSettings(), lp(MATCH, WRAP))

    column.addView(sectionTitle("Réglages rapides"), lp(MATCH, WRAP).margins(l = dpi(8), t = dpi(28), b = dpi(10)))
    column.addView(buildTileCard(), lp(MATCH, WRAP))

    // Bande opaque derrière la barre d'état : le texte qui défile ne passe pas sous l'heure et les icônes.
    statusScrim = View(this).apply { setBackgroundColor(p.surface) }
    setContentView(FrameLayout(this).apply {
      addView(scroll, frame(MATCH, MATCH))
      addView(statusScrim, frame(MATCH, 0))
    })
    askNotificationsOnce()
  }

  private fun sectionTitle(t: String) = text(14f, p.primary, Type.medium).apply { text = t }

  // ---- État ----

  private fun buildHero(): View {
    hero = card(p.containerHigh, 24).apply { gravity = Gravity.CENTER_HORIZONTAL }
    cupBox = FrameLayout(this).apply { background = rounded(p.surface, dp(48f)) }
    cup = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
    cupBox.addView(cup, frame(dpi(52), dpi(52), Gravity.CENTER))
    hero.addView(cupBox, lp(dpi(96), dpi(96)).margins(t = dpi(8)))
    stateTitle = text(24f, p.onSurface, Type.display).apply { gravity = Gravity.CENTER }
    hero.addView(stateTitle, lp(MATCH, WRAP).margins(t = dpi(16)))
    stateDetail = text(15f, p.onSurfaceVariant, lines = 3).apply { gravity = Gravity.CENTER }
    hero.addView(stateDetail, lp(MATCH, WRAP).margins(t = dpi(6)))
    mainButton = button("", BTN_FILLED, p) { toggleMain() }.apply { minHeight = dpi(56); textSize = 16f }
    mainButton.pressScale(0.96f)
    hero.addView(mainButton, lp(MATCH, WRAP).margins(t = dpi(20)))
    moreButton = button("+5 min", BTN_TONAL, p) { Awake.extend(this, 5) }
    hero.addView(moreButton, lp(MATCH, WRAP).margins(t = dpi(8)))
    return hero
  }

  private fun toggleMain() {
    if (Awake.isActive(this)) Awake.stop(this) else start(Prefs.defaultMinutes)
  }

  private fun start(minutes: Int) {
    if (!Awake.start(this, minutes)) Toast.makeText(this, "Android a refusé le démarrage", Toast.LENGTH_SHORT).show()
    handler.removeCallbacks(tick)
    handler.postDelayed(tick, 150)
  }

  private fun render() {
    val active = Awake.isActive(this)
    val rest = Awake.remainingMs(this)
    if (shownActive != active) {
      shownActive = active
      val bg = if (active) p.primaryContainer else p.containerHigh
      val fg = if (active) p.onPrimaryContainer else p.onSurface
      hero.background = rounded(bg, dp(24f))
      stateTitle.setTextColor(fg)
      stateDetail.setTextColor(if (active) withAlpha(fg, 0.85f) else p.onSurfaceVariant)
      cupBox.background = rounded(if (active) p.primary else p.surface, dp(48f))
      // Le dessin (24 unités) n'est pas centré : tasse seule de x 3 à 20, y 10 à 21 ; avec la vapeur, y 3 à 21.
      // On décale l'image pour centrer ce qui est visible dans le rond (52 dp = 24 unités).
      val unit = dp(52f) / 24f
      cup.translationX = 0.5f * unit
      cup.animate().translationY(if (active) 0f else -3.5f * unit).setDuration(400).setInterpolator(Motion.standard).start()
      if (active) {
        // La vapeur monte en continu tant que l'écran est maintenu.
        cup.setImageResource(R.drawable.ic_steam_anim)
        cup.imageTintList = ColorStateList.valueOf(p.onPrimary)
        (cup.drawable as? AnimationDrawable)?.start()
      } else {
        cup.setImageResource(R.drawable.ic_cup)
        cup.imageTintList = ColorStateList.valueOf(p.primary)
      }
      mainButton.background = ripple(if (active) p.onPrimary else p.onPrimary, dp(28f), if (active) p.onPrimaryContainer else p.primary)
      mainButton.setTextColor(if (active) p.primaryContainer else p.onPrimary)
      hero.animate().cancel()
      hero.scaleX = 0.97f; hero.scaleY = 0.97f
      hero.animate().scaleX(1f).scaleY(1f).setDuration(450).setInterpolator(Motion.emphasizedDecel).start()
    }
    stateTitle.text = if (active) "Écran maintenu allumé" else "Veille normale"
    stateDetail.text = when {
      !active -> "Mise en veille habituelle du téléphone"
      rest == null -> "Sans limite" + if (Prefs.stopOnScreenOff) " · jusqu'à un appui sur Marche/Arrêt" else ""
      else -> "Encore ${remainingLabel(rest)} · jusqu'à " +
        DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(Prefs.until))
    }
    mainButton.text = if (active) "Arrêter" else "Maintenir allumé · ${durationLabel(Prefs.defaultMinutes)}"
    moreButton.visibility = if (active && rest != null) View.VISIBLE else View.GONE
    renderStartRow(active)
    renderDefaultRow()
  }

  /** Quatre puces : un appui démarre (ou remplace) avec cette durée. */
  private fun renderStartRow(active: Boolean) {
    startRow.removeAllViews()
    Prefs.DURATIONS.forEachIndexed { i, m ->
      val running = active && m == Prefs.lastMinutes
      startRow.addView(chip(chipLabel(m), running, p) { start(m) },
        lp(0, dpi(40), 1f).margins(l = if (i > 0) dpi(4) else 0, r = if (i < 3) dpi(4) else 0))
    }
  }

  // ---- Réglages ----

  private fun buildSettings(): View {
    val box = card(p.container, 0).apply { setPadding(0, dpi(8), 0, dpi(8)) }
    box.addView(LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setPadding(dpi(20), dpi(12), dpi(20), dpi(12))
      addView(text(17f, p.onSurface).apply { text = "Durée par défaut" })
      addView(text(13f, p.onSurfaceVariant, lines = 2).apply {
        text = "Appui sur la tuile et bouton principal"
      }, lp(MATCH, WRAP).margins(t = dpi(2), b = dpi(12)))
      defaultRow = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
      addView(defaultRow, lp(MATCH, WRAP))
    })
    box.addView(switchRow("Luminosité normale", "Sinon, écran tamisé", Prefs.keepBright) {
      Prefs.keepBright = it; Awake.refresh(this)
    })
    box.addView(switchRow("Arrêter avec Marche/Arrêt", "Arrêt à l'extinction de l'écran", Prefs.stopOnScreenOff) {
      Prefs.stopOnScreenOff = it; Awake.refresh(this)
    })
    box.addView(switchRow("Arrêter si la batterie est faible", "À ${Prefs.LOW_BATTERY} % ou moins, hors charge", Prefs.stopOnLowBattery) {
      Prefs.stopOnLowBattery = it
    })
    box.addView(switchRow("Tasse dans la barre d'état", "Sinon, notification discrète", Prefs.statusIcon) {
      Prefs.statusIcon = it; Awake.refresh(this)
    })
    box.addView(switchRow("Notification à balayer", "Caféine continue, sans la tasse", Prefs.dismissible) {
      Prefs.dismissible = it; Awake.refresh(this)
    })
    return box
  }

  private fun renderDefaultRow() {
    defaultRow.removeAllViews()
    Prefs.DURATIONS.forEachIndexed { i, m ->
      defaultRow.addView(chip(chipLabel(m), m == Prefs.defaultMinutes, p) {
        Prefs.defaultMinutes = m
        Awake.syncTile(this)
        render()
      }, lp(0, dpi(40), 1f).margins(l = if (i > 0) dpi(4) else 0, r = if (i < 3) dpi(4) else 0))
    }
  }

  private fun switchRow(title: String, sub: String, value: Boolean, change: (Boolean) -> Unit): View {
    val sw = M3Switch(this, p).apply { set(value, false); onChange = change }
    return LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
      setPadding(dpi(20), dpi(12), dpi(16), dpi(12))
      background = ripple(p.onSurface, 0f)
      setOnClickListener { sw.performClick() }
      addView(LinearLayout(this@MainActivity).apply {
        orientation = LinearLayout.VERTICAL
        addView(text(17f, p.onSurface, lines = 2).apply { text = title })
        addView(text(13f, p.onSurfaceVariant, lines = 2).apply { text = sub }, lp(MATCH, WRAP).margins(t = dpi(2)))
      }, lp(0, WRAP, 1f).margins(r = dpi(16)))
      addView(sw)
    }
  }

  // ---- Tuile ----

  private fun buildTileCard(): View {
    val box = card(p.container)
    box.addView(LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
      addView(icon(R.drawable.ic_cup, p.primary, 28))
      addView(text(17f, p.onSurface).apply { text = "Tuile « Caféine »" }, lp(0, WRAP, 1f).margins(l = dpi(14)))
    })
    box.addView(text(13f, p.onSurfaceVariant, lines = 2).apply {
      text = "Appui : durée par défaut. Appui long : autres durées."
    }, lp(MATCH, WRAP).margins(t = dpi(10), b = dpi(14)))
    box.addView(button("Ajouter la tuile", BTN_TONAL, p) { addTile() }, lp(WRAP, WRAP))
    return box
  }

  private fun addTile() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
      Toast.makeText(this, "Ajoutez « Caféine » avec le crayon des réglages rapides.", Toast.LENGTH_LONG).show()
      return
    }
    val sbm = getSystemService(StatusBarManager::class.java) ?: return
    sbm.requestAddTileService(
      ComponentName(this, CafeineTile::class.java),
      getString(R.string.tile_label),
      Icon.createWithResource(this, R.drawable.ic_tile_cup),
      mainExecutor
    ) { result ->
      val msg = when (result) {
        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "Tuile ajoutée"
        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "La tuile est déjà là"
        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> null
        else -> "Ajoutez-la avec le crayon des réglages rapides"
      }
      msg?.let { Toast.makeText(this, it, Toast.LENGTH_SHORT).show() }
    }
  }

  /** Android 13+ : la notification du maintien (et la tasse) demande l'autorisation, une fois. */
  private fun askNotificationsOnce() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || Prefs.askedNotifications) return
    if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
    Prefs.askedNotifications = true
    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
  }

  override fun onStart() {
    super.onStart()
    Awake.listeners += listener
    shownActive = null
    handler.removeCallbacks(tick)
    tick.run()
  }

  override fun onStop() {
    Awake.listeners -= listener
    handler.removeCallbacks(tick)
    super.onStop()
  }
}
