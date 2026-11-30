package ng.nifelux.colonai

import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * 0.40.1: the Colon Browser menu sheet's parts: a grid of shortcut tiles (four to a row, an icon on a rounded
 * square over its label; [tile] active = blue, such as Desktop site when on) and [Rows], one card of icon rows.
 * Every tap closes the sheet first.
 */
class MenuGrid(private val sheet: BrowserSheet) {
    private val columns = 4
    private var row: LinearLayout? = null

    fun tile(icon: Int, label: String, active: Boolean = false, run: () -> Unit) {
        val a = sheet.activity
        val current = row?.takeIf { it.childCount < columns } ?: newRow()
        val tile = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(sheet.dp(2), sheet.dp(10), sheet.dp(2), sheet.dp(8))
            background = sheet.ripple(sheet.round(R.color.cb_sheet, 16f))
            isClickable = true
            isFocusable = true
            contentDescription = label
            setOnClickListener { sheet.dialog.dismiss(); run() }
        }
        val badge = sheet.iconBadge(icon, if (active) R.color.cb_accent else R.color.cb_card,
            if (active) R.color.cb_text else R.color.cb_accent_soft, 52, 18f)
        if (!active) badge.background = sheet.round(R.color.cb_card, 18f, R.color.cb_line_soft)
        tile.addView(badge, LinearLayout.LayoutParams(sheet.dp(52), sheet.dp(52)))
        tile.addView(TextView(a).apply {
            text = label
            textSize = 12f
            gravity = Gravity.CENTER
            maxLines = 2
            setTextColor(sheet.color(if (active) R.color.cb_text else R.color.cb_muted))
            setPadding(0, sheet.dp(6), 0, 0)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        })
        current.addView(tile, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    }

    /** Pads the last row so its tiles keep the grid's width. */
    fun finish() {
        val last = row ?: return
        while (last.childCount < columns) {
            last.addView(View(sheet.activity), LinearLayout.LayoutParams(0, 1, 1f))
        }
    }

    private fun newRow(): LinearLayout {
        finish()
        return LinearLayout(sheet.activity).apply {
            orientation = LinearLayout.HORIZONTAL
            sheet.body.addView(this, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT))
            row = this
        }
    }

    /** One rounded card of rows: an icon on a small square, then the label. */
    class Rows(private val sheet: BrowserSheet) {
        private val card = LinearLayout(sheet.activity).apply {
            orientation = LinearLayout.VERTICAL
            background = sheet.round(R.color.cb_card, 20f, R.color.cb_line_soft)
            setPadding(0, sheet.dp(4), 0, sheet.dp(4))
            sheet.body.addView(this, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = sheet.dp(14) })
        }

        fun row(icon: Int, label: String, run: () -> Unit) {
            val a = sheet.activity
            if (card.childCount > 0) card.addView(View(a).apply {
                setBackgroundColor(sheet.color(R.color.cb_line_soft))
            },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, sheet.dp(1)).apply {
                    marginStart = sheet.dp(64)
                })
            val r = LinearLayout(a).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = sheet.dp(56)
                setPadding(sheet.dp(14), sheet.dp(6), sheet.dp(14), sheet.dp(6))
                background = sheet.ripple(sheet.round(R.color.cb_card, 20f))
                isClickable = true
                isFocusable = true
                setOnClickListener { sheet.dialog.dismiss(); run() }
            }
            r.addView(sheet.iconBadge(icon, R.color.cb_card_active, R.color.cb_accent_soft, 36, 12f),
                LinearLayout.LayoutParams(sheet.dp(36), sheet.dp(36)))
            r.addView(TextView(a).apply {
                text = label
                textSize = 15f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(sheet.color(R.color.cb_text))
                setPadding(sheet.dp(14), 0, 0, 0)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            r.addView(ImageView(a).apply {
                setImageResource(R.drawable.ic_forward)
                imageTintList = android.content.res.ColorStateList.valueOf(sheet.color(R.color.cb_muted))
                scaleX = .8f
                scaleY = .8f
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            })
            card.addView(r)
        }
    }
}
