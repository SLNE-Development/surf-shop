package dev.slne.surf.shop.paper.dialog

import dev.slne.surf.api.paper.dialog.search.searchDialog
import dev.slne.surf.api.paper.inventory.framework.viewFrame
import dev.slne.surf.shop.paper.menu.OwnShopState
import dev.slne.surf.shop.paper.menu.ownShopsListView
import dev.slne.surf.shop.paper.menu.shopListView
import dev.slne.surf.shop.paper.util.searchInputCache
import dev.slne.surf.shop.paper.util.shopColored
import dev.slne.surf.shop.paper.util.tr
import org.bukkit.entity.Player

@Suppress("UnstableApiUsage")
fun searchShopItemDialog(viewer: Player, initial: String) = searchDialog(
    title = {
        append(viewer.tr("shop.dialog.search.title").shopColored())
    },
    searchInput = {
        initialValue = initial
        label = { append(viewer.tr("shop.dialog.search.input")) }
    },
    searchButton = {
        label = { append(viewer.tr("shop.dialog.search.button")) }
        tooltip = { append(viewer.tr("shop.dialog.search.button-hover")) }
    },
    cancelButton = {
        label = { append(viewer.tr("shop.dialog.search.cancel")) }
        tooltip = { append(viewer.tr("shop.dialog.search.cancel-hover")) }
    },
    body = {
        plainMessage {
            append(viewer.tr("shop.dialog.search.body").shopColored())
        }
    },
    onSearch = { player, query ->
        searchInputCache[player.uniqueId] = query

        if (OwnShopState.isInOwn(player.uniqueId)) {
            viewFrame.open(ownShopsListView::class.java, player)
        } else {
            viewFrame.open(shopListView::class.java, player)
        }
    },
    onClose = { player, _ ->
        // Cancel keeps the previous search; the typed query is discarded.
        if (OwnShopState.isInOwn(player.uniqueId)) {
            viewFrame.open(ownShopsListView::class.java, player)
        } else {
            viewFrame.open(shopListView::class.java, player)
        }
    }
)
