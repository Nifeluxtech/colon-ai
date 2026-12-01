package ng.nifelux.colonai

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetDialog

/**
 * A list in a Colon Browser sheet (tabs, bookmarks, history, downloads): rounded cards with a letter avatar
 * (coloured per site), tap to open, × to remove, and the list's actions as buttons at the bottom (0.40.1; before,
 * a plain list dialog).
 */
object EntryList {
    /** [avatar] replaces the title's first letter (a file type); [private] marks a private tab (violet, no letter). */
    data class Item(val key: String, val title: String, val subtitle: String, val highlighted: Boolean = false,
                    val private: Boolean = false, val avatar: String? = null)

    /** Rows drawn at most (history keeps 300). */
    private const val MAX_ROWS = 300

    fun show(
        activity: Activity,
        title: String,
        items: List<Item>,
        emptyText: String,
        onPick: (Item) -> Unit,
        onRemove: ((Item) -> Unit)?,
        action: Pair<String, () -> Unit>? = null,
        neutral: Pair<String, () -> Unit>? = null,
        subtitle: String? = null,
        emptyIcon: Int = R.drawable.ic_info,
        actionIcon: Int? = null,
        neutralIcon: Int? = null,
    ): BottomSheetDialog {
        val sheet = BrowserSheet(activity, title, subtitle)
        val empty = sheet.emptyView(emptyText, emptyIcon)
        sheet.body.addView(empty)
        var left = items.size
        empty.visibility = if (left == 0) View.VISIBLE else View.GONE
        for (item in items.take(MAX_ROWS)) {
            val v = LayoutInflater.from(activity).inflate(R.layout.item_entry, sheet.body, false)
            bind(sheet, v, item)
            v.setOnClickListener { sheet.dialog.dismiss(); onPick(item) }
            v.findViewById<ImageButton>(R.id.entry_remove).apply {
                visibility = if (onRemove == null) View.GONE else View.VISIBLE
                contentDescription = activity.getString(R.string.remove_item, item.title)
                setOnClickListener {
                    sheet.body.removeView(v)
                    onRemove?.invoke(item)
                    left--
                    empty.visibility = if (left <= 0) View.VISIBLE else View.GONE
                }
            }
            sheet.body.addView(v)
        }
        // The neutral action (a secondary choice) sits first, the main action last, as in the old dialog's buttons.
        neutral?.let { (label, run) -> sheet.action(label, neutralIcon, primary = false, run = run) }
        action?.let { (label, run) -> sheet.action(label, actionIcon, primary = true, run = run) }
        sheet.show()
        return sheet.dialog
    }

    private fun bind(sheet: BrowserSheet, v: View, item: Item) {
        v.findViewById<TextView>(R.id.entry_title).text = item.title
        v.findViewById<TextView>(R.id.entry_subtitle).apply {
            text = item.subtitle
            visibility = if (item.subtitle.isBlank()) View.GONE else View.VISIBLE
        }
        v.isActivated = item.highlighted
        v.findViewById<View>(R.id.entry_tag).visibility = if (item.highlighted) View.VISIBLE else View.GONE
        val letter = v.findViewById<TextView>(R.id.entry_avatar)
        val icon = v.findViewById<ImageView>(R.id.entry_icon)
        if (item.private) {
            letter.background = sheet.round(R.color.cb_private_field, 12f, R.color.cb_private_accent)
            letter.text = ""
            icon.visibility = View.VISIBLE
            icon.setImageResource(R.drawable.ic_private)
            icon.imageTintList = ColorStateList.valueOf(sheet.color(R.color.cb_private_accent))
        } else {
            val key = item.subtitle.ifBlank { item.title }
            letter.background = sheet.round(R.color.cb_card, 12f).apply {
                setColor(Color.parseColor(HomePage.avatarColor(key)))
            }
            letter.text = item.avatar ?: avatarLetter(item.title)
            icon.visibility = View.GONE
        }
    }

    /** The first letter or digit of [title], upper-cased ("•" when there is none). */
    fun avatarLetter(title: String): String =
        (title.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar() ?: '•').toString()
}
