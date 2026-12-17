package io.github.deepwaters82.cafeine

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

fun Context.dp(v: Float): Float = v * resources.displayMetrics.density
fun Context.dpi(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()
fun View.dp(v: Float): Float = context.dp(v)
fun View.dpi(v: Int): Int = context.dpi(v)

/**
 * Rôles de couleur Material 3 : couleurs dynamiques du système (Material You) sur Android 12+
 * (res/values-v31, -v34), palette café avant.
 */
class Pal(c: Context) {
  private val res = c
  private fun col(dyn: Int, @Suppress("UNUSED_PARAMETER") cafe: Int) = res.getColor(dyn)
  val primary = col(R.color.primary, R.color.cafe_primary)
  val onPrimary = col(R.color.on_primary, R.color.cafe_on_primary)
  val primaryContainer = col(R.color.primary_container, R.color.cafe_primary_container)
  val onPrimaryContainer = col(R.color.on_primary_container, R.color.cafe_on_primary_container)
  val secondaryContainer = col(R.color.secondary_container, R.color.cafe_secondary_container)
  val onSecondaryContainer = col(R.color.on_secondary_container, R.color.cafe_on_secondary_container)
  val tertiaryContainer = col(R.color.tertiary_container, R.color.cafe_tertiary_container)
  val onTertiaryContainer = col(R.color.on_tertiary_container, R.color.cafe_on_tertiary_container)
  val surface = col(R.color.surface, R.color.cafe_surface)
  val container = col(R.color.surface_container, R.color.cafe_surface_container)
  val containerHigh = col(R.color.surface_container_high, R.color.cafe_surface_container_high)
  val containerHighest = col(R.color.surface_container_highest, R.color.cafe_surface_container_highest)
  val onSurface = col(R.color.on_surface, R.color.cafe_on_surface)
  val onSurfaceVariant = col(R.color.on_surface_variant, R.color.cafe_on_surface_variant)
  val outline = col(R.color.outline, R.color.cafe_outline)
  val outlineVariant = col(R.color.outline_variant, R.color.cafe_outline_variant)
  val night = (c.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
  val error = if (night) 0xFFFFB4AB.toInt() else 0xFFBA1A1A.toInt()
}

/** Courbes de mouvement Material 3. */
object Motion {
  val emphasizedDecel = PathInterpolator(0.05f, 0.7f, 0.1f, 1f)
  val emphasizedAccel = PathInterpolator(0.3f, 0f, 0.8f, 0.15f)
  val standard = PathInterpolator(0.2f, 0f, 0f, 1f)
}

fun withAlpha(color: Int, a: Float): Int = Color.argb((Color.alpha(color) * a).toInt(), Color.red(color), Color.green(color), Color.blue(color))

fun rounded(color: Int, radius: Float): GradientDrawable =
  GradientDrawable().apply { setColor(color); cornerRadius = radius }

fun roundedTop(color: Int, radius: Float): GradientDrawable =
  GradientDrawable().apply { setColor(color); cornerRadii = floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f) }

/** Effet d'ondulation borné à une forme arrondie, sur un fond éventuel. */
fun ripple(ink: Int, radius: Float, background: Int? = null): RippleDrawable =
  RippleDrawable(
    ColorStateList.valueOf(withAlpha(ink, 0.12f)),
    background?.let { rounded(it, radius) },
    rounded(Color.WHITE, radius),
  )

fun View.clipRound(radius: Float) {
  outlineProvider = object : ViewOutlineProvider() {
    override fun getOutline(view: View, outline: Outline) = outline.setRoundRect(0, 0, view.width, view.height, radius)
  }
  clipToOutline = true
}

/** Petit enfoncement au toucher, puis retour en douceur (façon Material You). */
fun View.pressScale(scale: Float = 0.92f) {
  setOnTouchListener { v, e ->
    when (e.actionMasked) {
      MotionEvent.ACTION_DOWN -> v.animate().scaleX(scale).scaleY(scale).setDuration(140).setInterpolator(Motion.standard).start()
      MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
        v.animate().scaleX(1f).scaleY(1f).setDuration(420).setInterpolator(Motion.emphasizedDecel).start()
    }
    false
  }
}

object Type {
  val regular: Typeface = Typeface.create("sans-serif", Typeface.NORMAL)
  val medium: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
  val display: Typeface = Typeface.create(Typeface.create("sans-serif", Typeface.NORMAL), 500, false)
}

fun Context.text(size: Float, color: Int, face: Typeface = Type.regular, lines: Int = 1): TextView = TextView(this).apply {
  setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
  setTextColor(color)
  typeface = face
  includeFontPadding = false
  if (lines > 0) { maxLines = lines; ellipsize = TextUtils.TruncateAt.END }
}

fun Context.icon(res: Int, tint: Int, sizeDp: Int = 24): ImageView = ImageView(this).apply {
  setImageResource(res)
  imageTintList = ColorStateList.valueOf(tint)
  layoutParams = LinearLayout.LayoutParams(dpi(sizeDp), dpi(sizeDp))
}

/** Bouton icône rond 48 dp avec ondulation. */
fun Context.iconButton(res: Int, tint: Int, desc: String, click: (View) -> Unit): ImageView = ImageView(this).apply {
  setImageResource(res)
  imageTintList = ColorStateList.valueOf(tint)
  scaleType = ImageView.ScaleType.CENTER
  contentDescription = desc
  background = ripple(tint, dp(24f))
  layoutParams = LinearLayout.LayoutParams(dpi(48), dpi(48))
  setOnClickListener(click)
  tooltipText = desc
}

/** Bouton Material 3 : plein (filled), tonal ou texte. */
fun Context.button(label: String, kind: Int, p: Pal, click: (View) -> Unit): TextView = text(14f, 0, Type.medium).apply {
  text = label
  gravity = Gravity.CENTER
  minHeight = dpi(40)
  setPadding(dpi(if (kind == BTN_TEXT) 12 else 24), 0, dpi(if (kind == BTN_TEXT) 12 else 24), 0)
  val (bg, fg) = when (kind) {
    BTN_FILLED -> p.primary to p.onPrimary
    BTN_TONAL -> p.secondaryContainer to p.onSecondaryContainer
    else -> null to p.primary
  }
  setTextColor(fg)
  background = ripple(fg, dp(20f), bg)
  setOnClickListener(click)
}

const val BTN_FILLED = 0
const val BTN_TONAL = 1
const val BTN_TEXT = 2

fun lp(w: Int, h: Int, weight: Float = 0f) = LinearLayout.LayoutParams(w, h, weight)
const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

fun LinearLayout.LayoutParams.margins(l: Int = 0, t: Int = 0, r: Int = 0, b: Int = 0) = apply { setMargins(l, t, r, b) }

fun frame(w: Int, h: Int, gravity: Int = Gravity.NO_GRAVITY) = FrameLayout.LayoutParams(w, h, gravity)

/** Interrupteur Material 3 dessiné (le même partout, quel que soit le constructeur). */
class M3Switch(context: Context, private val p: Pal) : View(context) {
  var checked = false
    private set
  private var pos = 0f
  private var anim: android.animation.ValueAnimator? = null
  private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
  private val r = RectF()
  var onChange: ((Boolean) -> Unit)? = null

  init {
    isClickable = true
    setOnClickListener { set(!checked, true); onChange?.invoke(checked) }
  }

  fun set(v: Boolean, animate: Boolean) {
    checked = v
    anim?.cancel()
    val target = if (v) 1f else 0f
    if (!animate || !isAttachedToWindow) { pos = target; invalidate(); return }
    anim = android.animation.ValueAnimator.ofFloat(pos, target).apply {
      duration = 300; interpolator = Motion.standard
      addUpdateListener { pos = it.animatedValue as Float; invalidate() }
      start()
    }
  }

  override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(dpi(52), dpi(32))

  override fun onDraw(c: Canvas) {
    val w = width.toFloat(); val h = height.toFloat()
    val track = blend(p.containerHighest, p.primary, pos)
    r.set(dp(1f), dp(1f), w - dp(1f), h - dp(1f))
    paint.style = Paint.Style.FILL; paint.color = track
    c.drawRoundRect(r, h / 2, h / 2, paint)
    if (pos < 1f) {
      paint.style = Paint.Style.STROKE; paint.strokeWidth = dp(2f); paint.color = withAlpha(p.outline, 1f - pos)
      c.drawRoundRect(r, h / 2, h / 2, paint)
    }
    val radius = dp(8f) + dp(4f) * pos
    val cx = dp(16f) + (w - dp(32f)) * pos
    paint.style = Paint.Style.FILL; paint.color = blend(p.outline, p.onPrimary, pos)
    c.drawCircle(cx, h / 2, radius, paint)
  }
}

fun blend(a: Int, b: Int, t: Float): Int {
  val u = t.coerceIn(0f, 1f)
  return Color.argb(
    (Color.alpha(a) + (Color.alpha(b) - Color.alpha(a)) * u).toInt(),
    (Color.red(a) + (Color.red(b) - Color.red(a)) * u).toInt(),
    (Color.green(a) + (Color.green(b) - Color.green(a)) * u).toInt(),
    (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * u).toInt(),
  )
}

/** Carte Material 3 arrondie (24 dp) : colonne avec marges intérieures. */
fun Context.card(color: Int, pad: Int = 20): LinearLayout = LinearLayout(this).apply {
  orientation = LinearLayout.VERTICAL
  background = rounded(color, dp(24f))
  setPadding(dpi(pad), dpi(pad), dpi(pad), dpi(pad))
}

/**
 * Puce de choix Material 3 : choisie = fond « secondary container » et coche ; sinon contour.
 * Elle s'étire dans sa rangée (poids 1) pour que les quatre durées tiennent sur une ligne.
 */
fun Context.chip(label: String, selected: Boolean, p: Pal, click: (View) -> Unit): TextView = text(14f, 0, Type.medium).apply {
  text = if (selected) "✓ $label" else label
  gravity = Gravity.CENTER
  minHeight = dpi(40)
  maxLines = 1
  setPadding(dpi(4), 0, dpi(4), 0)
  // Texte réduit au besoin (grande taille de police du système) plutôt que coupé en « 10 … ».
  setAutoSizeTextTypeUniformWithConfiguration(9, 14, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
  val fg = if (selected) p.onSecondaryContainer else p.onSurfaceVariant
  setTextColor(fg)
  background = if (selected) ripple(fg, dp(12f), p.secondaryContainer)
  else android.graphics.drawable.LayerDrawable(arrayOf(
    GradientDrawable().apply { cornerRadius = dp(12f); setStroke(dpi(1), p.outline) },
    ripple(fg, dp(12f)),
  ))
  setOnClickListener(click)
}
