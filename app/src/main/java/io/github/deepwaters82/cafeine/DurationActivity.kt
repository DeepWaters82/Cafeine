package io.github.deepwaters82.cafeine

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Appui long sur la tuile : petite carte Material You avec les durées (2 min, 5 min, 10 min,
 * sans limite). Un choix démarre Caféine et ferme la carte. La durée par défaut est marquée.
 */
class DurationActivity : Activity() {

  private lateinit var p: Pal
  private lateinit var status: TextView
  private lateinit var stopButton: View
  private val listener: () -> Unit = { refresh() }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    Prefs.init(this)
    p = Pal(this)

    val root = card(p.containerHigh, 24).apply {
      minimumWidth = dpi(300)
    }
    root.addView(icon(R.drawable.ic_steam1, p.primary, 32).apply {
      (layoutParams as LinearLayout.LayoutParams).gravity = Gravity.CENTER_HORIZONTAL
    })
    root.addView(text(22f, p.onSurface, Type.display).apply {
      text = "Garder l'écran allumé"
      gravity = Gravity.CENTER
    }, lp(MATCH, WRAP).margins(t = dpi(12)))
    status = text(14f, p.onSurfaceVariant, lines = 2).apply { gravity = Gravity.CENTER }
    root.addView(status, lp(MATCH, WRAP).margins(t = dpi(6), b = dpi(16)))

    // Deux rangées de deux grands boutons.
    val d = Prefs.DURATIONS
    for (row in 0 until 2) {
      val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
      for (col in 0 until 2) {
        val minutes = d[row * 2 + col]
        line.addView(durationButton(minutes), lp(0, dpi(72), 1f).margins(
          l = if (col == 1) dpi(6) else 0, r = if (col == 0) dpi(6) else 0
        ))
      }
      root.addView(line, lp(MATCH, WRAP).margins(t = if (row == 1) dpi(12) else 0))
    }

    val footer = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
    }
    footer.addView(button("Réglages", BTN_TEXT, p) {
      startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      finish()
    })
    footer.addView(View(this), lp(0, 1, 1f))
    stopButton = button("Arrêter", BTN_TONAL, p) { Awake.stop(this); finish() }
    footer.addView(stopButton)
    root.addView(footer, lp(MATCH, WRAP).margins(t = dpi(16)))

    setContentView(root)
    window.setLayout(
      (resources.displayMetrics.widthPixels - dpi(48)).coerceAtMost(dpi(420)),
      android.view.WindowManager.LayoutParams.WRAP_CONTENT
    )
    refresh()
  }

  private fun durationButton(minutes: Int): View {
    val isDefault = minutes == Prefs.defaultMinutes
    val box = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      gravity = Gravity.CENTER
      val bg = if (isDefault) p.primary else p.secondaryContainer
      val fg = if (isDefault) p.onPrimary else p.onSecondaryContainer
      background = ripple(fg, dp(20f), bg)
      isClickable = true
      contentDescription = durationLabel(minutes)
      setOnClickListener {
        Awake.start(this@DurationActivity, minutes)
        finish()
      }
      pressScale(0.95f)
      addView(text(18f, fg, Type.medium).apply { text = durationLabel(minutes); gravity = Gravity.CENTER })
      if (isDefault) addView(text(12f, withAlpha(fg, 0.8f)).apply { text = "par défaut"; gravity = Gravity.CENTER },
        lp(WRAP, WRAP).margins(t = dpi(2)))
    }
    return box
  }

  private fun refresh() {
    val active = Awake.isActive(this)
    val rest = Awake.remainingMs(this)
    status.text = when {
      !active -> "Choisissez une durée. Un appui simple sur la tuile lance ${durationLabel(Prefs.defaultMinutes)}."
      rest == null -> "En cours, sans limite. Une nouvelle durée remplace celle-ci."
      else -> "En cours, encore ${remainingLabel(rest)}. Une nouvelle durée remplace celle-ci."
    }
    stopButton.visibility = if (active) View.VISIBLE else View.GONE
  }

  override fun onStart() {
    super.onStart()
    Awake.listeners += listener
    refresh()
  }

  override fun onStop() {
    Awake.listeners -= listener
    super.onStop()
  }
}
