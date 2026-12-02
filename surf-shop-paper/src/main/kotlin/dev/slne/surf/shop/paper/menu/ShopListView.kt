package dev.slne.surf.shop.paper.menu

import com.github.shynixn.mccoroutine.folia.scope
import com.google.common.collect.ImmutableMap
import dev.slne.surf.api.core.messages.adventure.playSound
import dev.slne.surf.api.core.messages.builder.SurfComponentBuilder
import dev.slne.surf.api.paper.builder.buildItem
import dev.slne.surf.api.paper.builder.buildLore
import dev.slne.surf.api.paper.builder.displayName
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIcon
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIconColor
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIconType
import dev.slne.surf.api.paper.inventory.framework.view.layoutTarget
import dev.slne.surf.api.paper.inventory.framework.view.onFirstRender
import dev.slne.surf.api.paper.inventory.framework.view.onOpen
import dev.slne.surf.api.paper.inventory.framework.view.paginatedSurfView
import dev.slne.surf.api.paper.inventory.framework.view.pagination.AbstractPaginatedSurfView
import dev.slne.surf.api.paper.inventory.framework.view.pagination.pagination
import dev.slne.surf.api.paper.inventory.framework.view.settings
import dev.slne.surf.api.paper.inventory.framework.view.settings.PaginationViewRows
import dev.slne.surf.api.paper.inventory.framework.view.state.get
import dev.slne.surf.api.paper.inventory.framework.view.state.mutableState
import dev.slne.surf.api.paper.inventory.framework.view.state.set
import dev.slne.surf.shop.api.shop.Shop
import dev.slne.surf.shop.api.shop.ShopSortingType
import dev.slne.surf.shop.core.common.service.DealService
import dev.slne.surf.shop.core.common.service.ShopService
import dev.slne.surf.shop.core.paper.util.item
import dev.slne.surf.shop.core.paper.util.sellerName
import dev.slne.surf.shop.paper.dialog.searchShopItemDialog
import dev.slne.surf.shop.paper.menu.buy.buyShopItemView
import dev.slne.surf.shop.paper.menu.delete.deleteShopView
import dev.slne.surf.shop.paper.menu.edit.editShopView
import dev.slne.surf.shop.paper.plugin
import dev.slne.surf.shop.paper.util.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.future.future
import kotlinx.coroutines.withContext
import me.devnatan.inventoryframework.context.Context
import me.devnatan.inventoryframework.context.RenderContext
import me.devnatan.inventoryframework.context.SlotClickContext
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration
import org.bukkit.Material
import org.bukkit.Sound
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.SkullMeta
import java.util.*

val shopListView: AbstractPaginatedSurfView = paginatedSurfView("Shops") {
    val selectedSort = mutableState(ShopSortingType.TIME_ASC)

    settings {
        paginationViewRows(PaginationViewRows.FOUR)
        navigateBackOnOutsideClick(false)
    }

    layoutTarget('I')

    onOpen {
        translatedTitle("shop.menu.list.title")
    }

    pagination {
        lazyAsyncSource { context ->
            plugin.scope.future {
                getLoadedShopsSortedFiltered(
                    plugin.getSorting(context.player.uniqueId),
                    searchInputCache[context.player.uniqueId],
                    context
                ).toMutableList()
            }
        }

        itemFactory { shop ->
            withItem(
                shop.second
            ).onClick { context ->
                context.playGeneralClickSound()
                val shop = shop.first

                if (!context.player.canUseFullShopView()) {
                    if (shop.seller == context.player.uniqueId) {
                        context.openForPlayer(
                            editShopView::class.java,
                            ImmutableMap.of(
                                "edit-shop",
                                shop
                            )
                        )
                    } else {
                        context.player.sendTr("shop.list.buy-not-at-spawn")
                    }
                    return@onClick
                }

                if (shop.seller == context.player.uniqueId) {
                    if (context.isShiftLeftClick) {
                        context.openForPlayer(
                            deleteShopView::class.java,
                            ImmutableMap.of(
                                "delete-shop",
                                shop
                            )
                        )
                    } else {
                        context.openForPlayer(
                            editShopView::class.java,
                            ImmutableMap.of(
                                "edit-shop",
                                shop
                            )
                        )
                    }
                } else {
                    context.openForPlayer(
                        buyShopItemView::class.java,
                        ImmutableMap.of(
                            "buy-shop",
                            shop
                        )
                    )
                }
            }
        }
    }

    onFirstRender {
        selectedSort[this] = plugin.getSorting(this.player.uniqueId)

        slot(5, 1)
            .updateOnClick()
            .renderWith { sortItem(this@onFirstRender.player.uniqueId, selectedSort[this@onFirstRender]) }
            .onClick { context ->
                context.playGeneralClickSound()

                if (context.isRightClick) {
                    selectedSort[this@onFirstRender] = selectedSort[this@onFirstRender].previous()
                } else {
                    selectedSort[this] = selectedSort[this].next()
                }

                plugin.setSorting(context.player.uniqueId, selectedSort[this])
                this@onFirstRender.openForPlayer(shopListView::class.java)
            }
        slot(5, 2, searchItem(this.player.uniqueId, searchInputCache[this.player.uniqueId])).onClick { context ->
            context.playGeneralClickSound()

            if (context.isShiftClick) {
                searchInputCache.remove(context.player.uniqueId)
                context.openForPlayer(shopListView::class.java)
                return@onClick
            }

            context.player.closeInventory()
            context.player.showDialog(
                searchShopItemDialog(
                    context.player,
                    searchInputCache.getOrDefault(
                        context.player.uniqueId,
                        ""
                    )
                )
            )
        }
        if (this.player.canUseFullShopView()) {
            slot(5, 9, createItem(this.player.uniqueId)).onClick { context ->
                context.playGeneralClickSound()
                context.openForPlayer(
                    createShopView::class.java,
                    ImmutableMap.of(
                        "create-item",
                        ItemStack.empty(),
                        "create-price",
                        0.0
                    )
                )
            }
        } else {
            slot(5, 9, viewOnlyItem(this.player.uniqueId)).onClick { context ->
                context.playGeneralClickSound()
                context.player.sendTr("shop.list.view-only-info")
            }
        }
        slot(5, 8, ownShopsItem(this)).onClick { click ->
            click.openForPlayer(ownShopsListView::class.java)
            click.playGeneralClickSound()

            OwnShopState.setInOwn(click.player.uniqueId, true)
        }
    }
}

private val CREATE_COLOR = TextColor.fromHexString("#91CE22")!!

private fun createItem(viewer: UUID) = ViewIcon(ViewIconType.PLUS, ViewIconColor.GREEN).build {
    displayName {
        append(tr(viewer, "shop.list.create.name").withBaseColor(CREATE_COLOR).decorate(TextDecoration.BOLD))
    }
}

private fun viewOnlyItem(viewer: UUID) = buildItem(Material.SPYGLASS) {
    displayName {
        shopText(viewer, "shop.list.view-only.name")
    }

    buildLore {
        emptyLine()
        line {
            appendBlob()
            text(viewer, "shop.list.view-only.lore-browse")
        }
        line {
            appendBlob()
            text(viewer, "shop.list.view-only.lore-spawn")
        }
        line {
            appendBlob()
            text(viewer, "shop.list.view-only.lore-own")
        }
    }
}

private fun ownShopsItem(context: RenderContext) = buildItem(Material.PLAYER_HEAD) {
    val viewer = context.player.uniqueId

    displayName {
        shopText(viewer, "shop.list.own.name")
    }

    editMeta(SkullMeta::class.java) {
        it.owningPlayer = context.player
    }

    buildLore {
        emptyLine()
        line {
            appendBlob()
            if (context.player.canUseFullShopView()) {
                text(viewer, "shop.list.own.lore-manage")
            } else {
                text(viewer, "shop.list.own.lore-view-only")
            }
        }
        line {
            appendBlob()
            text(viewer, "shop.list.own.lore-click")
        }
    }
}

fun SlotClickContext.playGeneralClickSound() {
    player.playSound(true) {
        type(Sound.UI_BUTTON_CLICK)
    }
}

fun SlotClickContext.playNewPageSound() {
    player.playSound(true) {
        type(Sound.ENTITY_CHICKEN_EGG)
    }
}

private suspend fun getLoadedShopsSortedFiltered(
    sortType: ShopSortingType,
    search: String?,
    context: Context
): MutableList<Pair<Shop, ItemStack>> = withContext(Dispatchers.Default) {
    val base = ShopService.loadedShops.filter { it.storedItemCount > 0 }

    val filtered = if (search.isNullOrBlank()) {
        base
    } else {
        val terms = search
            .trim()
            .lowercase()
            .split(' ')
            .filter { it.isNotEmpty() }

        if (terms.isEmpty()) {
            base
        } else {
            base.filter { shop ->
                val tokens = shop.searchableTokens

                for (term in terms) {
                    if (term.startsWith("@")) {
                        val sellerSearch = term.removePrefix("@")
                        if (sellerSearch.isEmpty()) continue
                        if (!shop.sellerName.lowercase().contains(sellerSearch)) return@filter false
                    } else {
                        if (tokens.none { it.contains(term) }) return@filter false
                    }
                }

                true
            }
        }
    }

    val withStats = filtered.map { shop ->
        shop to DealService.getDealStats(shop.internalId)
    }

    val sorted = when (sortType) {
        ShopSortingType.PRICE_ASC -> withStats.sortedBy { it.first.pricePerItem }
        ShopSortingType.PRICE_DESC -> withStats.sortedByDescending { it.first.pricePerItem }
        ShopSortingType.TIME_ASC -> withStats.sortedBy { it.first.createdAt }
        ShopSortingType.TIME_DESC -> withStats.sortedByDescending { it.first.createdAt }
        ShopSortingType.MOST_STORED -> withStats.sortedByDescending { it.first.storedItemCount }
        ShopSortingType.MOST_DEALS -> withStats.sortedByDescending { it.second.dealCount }
        ShopSortingType.ITEM_NAME -> withStats.sortedBy { it.first.item.type.name }
        ShopSortingType.SELLER_NAME -> withStats.sortedBy { it.first.sellerName.lowercase() }
    }

    val playerId = context.player.uniqueId
    val viewOnly = !context.player.canUseFullShopView()

    return@withContext sorted
        .map { (shop, stats) ->
            shop to createShopItem(shop, playerId, viewOnly = viewOnly, stats = stats)
        }
        .toMutableList()
}


fun SurfComponentBuilder.shopColored(text: Any, vararg decoration: TextDecoration) =
    coloredComponent(text.toString(), TextColor.color(252, 233, 121), *decoration)
