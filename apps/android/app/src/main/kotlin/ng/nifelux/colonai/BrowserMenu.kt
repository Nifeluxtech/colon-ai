package ng.nifelux.colonai

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Colon Browser's menu, tab list and the bookmarks / history / downloads lists (0.40.1: navy sheets). */
object BrowserMenu {
    /** The menu (0.40.1: a navy sheet with a grid of shortcuts and a card of page and app actions). */
    fun show(a: BrowserActivity) {
        val tab = a.tabs.active
        val pageUrl = tab?.url?.takeIf { UrlRules.isWebUrl(it) }
        val private = tab?.incognito == true
        val subtitle = when {
            private -> a.getString(R.string.private_tab)
            pageUrl != null -> UrlRules.originOf(pageUrl)?.substringAfter("://") ?: pageUrl
            else -> a.getString(R.string.new_tab)
        }
        val sheet = BrowserSheet(a, a.getString(R.string.app_name), subtitle)
        val grid = MenuGrid(sheet)
        grid.tile(R.drawable.ic_add, a.getString(R.string.new_tab)) { newTab(a) }
        grid.tile(R.drawable.ic_private, a.getString(R.string.private_label)) { a.openPrivateTab() }
        grid.tile(R.drawable.ic_tabs, a.getString(R.string.tabs_title_short)) { showTabs(a) }
        if (pageUrl != null && !private) {
            val saved = a.store.isBookmarked(pageUrl)
            grid.tile(if (saved) R.drawable.ic_star else R.drawable.ic_star_outline,
                a.getString(if (saved) R.string.bookmark_saved else R.string.bookmark_short), active = saved) {
                a.toast(a.getString(if (a.store.toggleBookmark(pageUrl, tab.title)) R.string.bookmarked
                else R.string.bookmark_removed))
            }
        }
        grid.tile(R.drawable.ic_star_outline, a.getString(R.string.bookmarks)) { showBookmarks(a) }
        grid.tile(R.drawable.ic_history, a.getString(R.string.history)) { showHistory(a) }
        grid.tile(R.drawable.ic_download, a.getString(R.string.downloads)) { showDownloads(a, a.store) }
        if (tab != null) {
            grid.tile(R.drawable.ic_desktop, a.getString(R.string.desktop_site), active = tab.desktop) {
                a.toggleDesktop()
            }
        }
        if (pageUrl != null) grid.tile(R.drawable.ic_share, a.getString(R.string.share_short)) {
            share(a, pageUrl, tab.title)
        }
        grid.finish()
        val more = MenuGrid.Rows(sheet)
        if (pageUrl != null) {
            more.row(R.drawable.ic_open_in_new, a.getString(R.string.open_in_app)) {
                UpdateChecker.openExternal(a, pageUrl)
            }
            if (!private) more.row(R.drawable.ic_sparkle, a.getString(R.string.ask_colon_ai)) {
                askColonAi(a, pageUrl, tab.title)
            }
        }
        more.row(R.drawable.ic_hand, a.getString(R.string.saga_status)) { a.saga.showStatus() }
        more.row(R.drawable.ic_delete, a.getString(R.string.clear_data)) {
            a.clearData.launch(Intent(a, ClearDataActivity::class.java))
        }
        if (a.tabs.tabs.any { it.incognito }) more.row(R.drawable.ic_close, a.getString(R.string.close_private_tabs)) {
            a.tabs.closePrivate()
        }
        more.row(R.drawable.ic_chat, a.getString(R.string.back_to_chat)) { openColonAi(a) }
        sheet.show()
    }

    /** A tap on the home page's "Hey Colon" card or Browser Tools row (HomePage.action, BrowserWeb). */
    fun homeAction(a: BrowserActivity, action: String) = when (action) {
        HomePage.ASSISTANT -> openColonAi(a)
        HomePage.TABS -> showTabs(a)
        HomePage.BOOKMARKS -> showBookmarks(a)
        HomePage.HISTORY -> showHistory(a)
        HomePage.DOWNLOADS -> showDownloads(a, a.store)
        HomePage.PRIVATE -> a.openPrivateTab()
        else -> Unit
    }

    private fun newTab(a: BrowserActivity) { if (a.tabs.open(UrlRules.HOME) == null) a.tabLimitReached() }

    fun showTabs(a: BrowserActivity) {
        val privateCount = a.tabs.tabs.count { it.incognito }
        EntryList.show(a, a.getString(R.string.tabs_title, a.tabs.tabs.size),
            a.tabs.tabs.map {
                EntryList.Item(it.id, it.label(), UrlRules.displayUrl(it.url), it === a.tabs.active, it.incognito)
            },
            a.getString(R.string.no_tabs),
            onPick = { item -> a.tabs.find(item.key)?.let { a.tabs.switchTo(it) } },
            onRemove = { item -> a.tabs.find(item.key)?.let { a.tabs.close(it) } },
            action = a.getString(R.string.new_tab) to { newTab(a) },
            neutral = a.getString(R.string.new_private_tab) to { a.openPrivateTab() },
            subtitle = if (privateCount > 0) a.getString(R.string.private_tabs_open, privateCount) else null,
            emptyIcon = R.drawable.ic_tabs, actionIcon = R.drawable.ic_add, neutralIcon = R.drawable.ic_private)
    }

    fun showBookmarks(a: BrowserActivity) =
        entries(a, R.string.bookmarks, a.store.bookmarks(), R.string.no_bookmarks, R.drawable.ic_star_outline) {
            a.store.removeBookmark(it)
        }

    fun showHistory(a: BrowserActivity) =
        entries(a, R.string.history, a.store.history(), R.string.no_history, R.drawable.ic_history) {
            a.store.removeHistory(it)
        }

    private fun entries(a: BrowserActivity, titleRes: Int, list: List<BrowserStore.Entry>, emptyRes: Int,
                        emptyIcon: Int, remove: (String) -> Unit) {
        EntryList.show(a, a.getString(titleRes),
            list.map { EntryList.Item(it.url, it.title.ifBlank { it.url }, it.url) }, a.getString(emptyRes),
            onPick = { a.navigate(it.key) }, onRemove = { remove(it.key) }, emptyIcon = emptyIcon)
    }

    /** The in-app downloads list: tap opens the file, × removes it from the list (the file stays). */
    fun showDownloads(host: BrowserHost, store: BrowserStore) {
        val c = host.activity
        EntryList.show(c, c.getString(R.string.downloads),
            store.downloads().map {
                EntryList.Item(it.id.toString(), it.name, UrlRules.displayUrl(it.url), avatar = fileBadge(it.name))
            },
            c.getString(R.string.no_downloads),
            onPick = { openDownload(host, it.key.toLongOrNull() ?: -1) },
            onRemove = { it.key.toLongOrNull()?.let { id -> store.removeDownload(id) } },
            action = c.getString(R.string.all_downloads) to { openSystemDownloads(host) },
            emptyIcon = R.drawable.ic_download, actionIcon = R.drawable.ic_open_in_new)
    }

    /** A download's avatar: its file type ("PDF", "APK"), or its first letter when it has none. */
    fun fileBadge(name: String): String {
        val ext = name.substringAfterLast('.', "").uppercase()
        return if (ext.length in 1..4 && ext.all { it.isLetterOrDigit() }) ext.take(3) else EntryList.avatarLetter(name)
    }

    private fun openDownload(host: BrowserHost, id: Long) {
        val c = host.activity
        val dm = c.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val uri = try { dm.getUriForDownloadedFile(id) } catch (_: Exception) { null }
        if (uri == null) { host.toast(c.getString(R.string.download_not_ready)); return }
        val view = Intent(Intent.ACTION_VIEW).setDataAndType(uri, dm.getMimeTypeForDownloadedFile(id))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try { c.startActivity(view) } catch (_: Exception) { host.toast(c.getString(R.string.no_app_to_open)) }
    }

    fun openSystemDownloads(host: BrowserHost) {
        try { host.activity.startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)) }
        catch (_: Exception) { host.toast(host.activity.getString(R.string.no_app_to_open)) }
    }

    private fun share(a: BrowserActivity, url: String, title: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, url)
            .putExtra(Intent.EXTRA_SUBJECT, title)
        try { a.startActivity(Intent.createChooser(send, null)) } catch (_: Exception) {}
    }

    private fun askColonAi(a: BrowserActivity, url: String, title: String) {
        if (!Handoff.askColonAi(a, a.getString(R.string.ask_colon_ai_text, url), title)) offerPartner(a)
    }

    fun openColonAi(a: BrowserActivity) {
        if (BuildConfig.IS_BROWSER_APP) { if (!Handoff.launch(a)) offerPartner(a); return }
        a.startActivity(Intent(a, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))
    }

    /** The other Colon app isn't installed: offer its download page. */
    fun offerPartner(host: BrowserHost) {
        val c = host.activity
        val toBrowser = Handoff.partnerKey() == "colonbrowser"
        MaterialAlertDialogBuilder(c)
            .setTitle(if (toBrowser) R.string.get_browser_title else R.string.get_colon_ai_title)
            .setMessage(if (toBrowser) R.string.get_browser_text else R.string.get_colon_ai_text)
            .setPositiveButton(R.string.get_app) { _, _ -> UpdateChecker.openExternal(c, Handoff.RELEASES) }
            .setNegativeButton(R.string.not_now, null)
            .show()
    }
}
