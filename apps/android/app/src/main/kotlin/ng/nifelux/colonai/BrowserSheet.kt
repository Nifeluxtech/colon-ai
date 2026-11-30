package ng.nifelux.colonai

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.widget.NestedScrollView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton

/**
 * 0.40.1: the premium navy bottom sheet every Colon Browser list and menu opens in (tabs, bookmarks, history,
 * downloads, the menu): a grab handle, a bold title with a subtitle and a round close button, a scrolling body of
 * rounded cards, and full-width action buttons at the bottom. Views are built in code from colors_browser.xml.
 */
class BrowserSheet(val activity: Activity, title: String, subtitle: String? = null) {
    val dialog = BottomSheetDialog(activity, R.style.Colon_Sheet)
    /** The scrolling part: rows and cards go here. */
    val body = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
    private val footer = LinearLayout(activity).apply {
        orientation = LinearLayout.HORIZONTAL
        visibility = View.GONE
    }

    init {
        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(10), dp(18), dp(18))
        }
        root.addView(View(activity).apply { background = round(R.color.cb_line, 2f) },
            LinearLayout.LayoutParams(dp(40), dp(4)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                bottomMargin = dp(14)
            })
        root.addView(header(title, subtitle))
        val scroll = NestedScrollView(activity).apply { isFillViewport = false; addView(body) }
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { topMargin = dp(14) })
        root.addView(footer, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) })
        dialog.setContentView(root)
        dialog.behavior.skipCollapsed = true
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
    }

    private fun header(title: String, subtitle: String?): View {
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val texts = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(TextView(activity).apply {
            text = title
            textSize = 21f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(color(R.color.cb_text))
        })
        if (!subtitle.isNullOrBlank()) texts.addView(TextView(activity).apply {
            text = subtitle
            textSize = 13f
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.MIDDLE
            setTextColor(color(R.color.cb_muted))
        })
        row.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(ImageButton(activity).apply {
            setImageResource(R.drawable.ic_close)
            imageTintList = ColorStateList.valueOf(color(R.color.cb_text))
            background = ripple(round(R.color.cb_card, 20f))
            contentDescription = activity.getString(R.string.close)
            setOnClickListener { dialog.dismiss() }
        }, LinearLayout.LayoutParams(dp(40), dp(40)))
        return row
    }

    /** A full-width button at the bottom: filled blue when [primary], outlined navy otherwise. */
    fun action(label: String, icon: Int?, primary: Boolean, run: () -> Unit): MaterialButton {
        val b = MaterialButton(activity).apply {
            text = label
            isAllCaps = false
            textSize = 14f
            insetTop = 0
            insetBottom = 0
            cornerRadius = dp(18)
            backgroundTintList = ColorStateList.valueOf(color(if (primary) R.color.cb_accent else R.color.cb_card))
            setTextColor(color(R.color.cb_text))
            if (!primary) {
                strokeColor = ColorStateList.valueOf(color(R.color.cb_line))
                strokeWidth = dp(1)
            }
            icon?.let {
                setIconResource(it)
                iconTint = ColorStateList.valueOf(color(R.color.cb_text))
                iconGravity = MaterialButton.ICON_GRAVITY_TEXT_START
                iconPadding = dp(8)
            }
            setOnClickListener { dialog.dismiss(); run() }
        }
        footer.visibility = View.VISIBLE
        footer.addView(b, LinearLayout.LayoutParams(0, dp(52), 1f).apply {
            if (footer.childCount > 0) marginStart = dp(10)
        })
        return b
    }

    /** A centered icon and line for an empty list. */
    fun emptyView(text: String, icon: Int): View {
        val box = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(16), dp(28), dp(16), dp(28))
        }
        box.addView(iconBadge(icon, R.color.cb_card, R.color.cb_accent_soft, 56, 28f),
            LinearLayout.LayoutParams(dp(56), dp(56)))
        box.addView(TextView(activity).apply {
            this.text = text
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(color(R.color.cb_muted))
            setPadding(0, dp(12), 0, 0)
        })
        return box
    }

    /** An icon on a rounded square ([sizeDp] wide, corner [radiusDp]). */
    fun iconBadge(icon: Int, bg: Int, tint: Int, sizeDp: Int, radiusDp: Float): View =
        FrameLayout(activity).apply {
            background = round(bg, radiusDp)
            addView(ImageView(activity).apply {
                setImageResource(icon)
                imageTintList = ColorStateList.valueOf(color(tint))
                scaleType = ImageView.ScaleType.CENTER
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, FrameLayout.LayoutParams(dp(sizeDp), dp(sizeDp)))
        }

    fun show() = dialog.show()

    fun dp(v: Int): Int = (v * activity.resources.displayMetrics.density + .5f).toInt()

    fun color(res: Int): Int = ContextCompat.getColor(activity, res)

    /** A rounded rectangle in a color resource ([radiusDp] corners, optional [stroke] color resource). */
    fun round(res: Int, radiusDp: Float, stroke: Int? = null): GradientDrawable = GradientDrawable().apply {
        setColor(color(res))
        cornerRadius = radiusDp * activity.resources.displayMetrics.density
        stroke?.let { setStroke(dp(1), color(it)) }
    }

    /** [content] with a light touch ripple, clipped to its own shape. */
    fun ripple(content: GradientDrawable): RippleDrawable =
        RippleDrawable(ColorStateList.valueOf(Color.argb(48, 127, 162, 255)), content, null)
}
