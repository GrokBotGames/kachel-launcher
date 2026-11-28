package de.grokbotgames.kachel.data

/** Verhindert doppeltes Anheften derselben App bzw. Live-Kachel auf einer Seite. */
object PinRules {
    fun hasApp(page: TilePage, packageName: String, activityName: String?): Boolean =
        page.tiles.any { tile ->
            tile.kind == TileKind.APP &&
                tile.packageName == packageName &&
                (activityName == null || tile.activityName == null || tile.activityName == activityName)
        }

    fun hasLive(page: TilePage, liveId: String): Boolean =
        page.tiles.any { it.kind == TileKind.LIVE && it.liveId == liveId }

    fun hasApp(layout: LauncherLayout, pageId: String, packageName: String, activityName: String?): Boolean =
        layout.pages.firstOrNull { it.id == pageId }?.let { hasApp(it, packageName, activityName) } ?: false

    fun hasLive(layout: LauncherLayout, pageId: String, liveId: String): Boolean =
        layout.pages.firstOrNull { it.id == pageId }?.let { hasLive(it, liveId) } ?: false
}
