package dev.slne.surf.shop.paper.menu.deal

import dev.slne.surf.api.core.font.toSmallCaps
import dev.slne.surf.api.core.messages.adventure.buildText
import dev.slne.surf.api.core.util.dateTimeFormatter
import dev.slne.surf.api.paper.builder.buildItem
import dev.slne.surf.api.paper.builder.displayName
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIcon
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIconColor
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIconType
import dev.slne.surf.api.paper.inventory.framework.view.layoutTarget
import dev.slne.surf.api.paper.inventory.framework.view.onFirstRender
import dev.slne.surf.api.paper.inventory.framework.view.paginatedSurfView
import dev.slne.surf.api.paper.inventory.framework.view.pagination.AbstractPaginatedSurfView
import dev.slne.surf.api.paper.inventory.framework.view.pagination.pagination
import dev.slne.surf.api.paper.inventory.framework.view.settings
import dev.slne.surf.api.paper.inventory.framework.view.settings.PaginationViewRows
import dev.slne.surf.shop.api.deal.Deal
import dev.slne.surf.shop.api.shop.Shop
import dev.slne.surf.shop.core.common.service.DealService
import dev.slne.surf.shop.core.common.service.ShopService
import dev.slne.surf.shop.core.paper.util.boughtByName
import dev.slne.surf.shop.core.paper.util.item
import dev.slne.surf.api.paper.inventory.framework.view.onOpen
import dev.slne.surf.shop.paper.menu.backItem
import dev.slne.surf.shop.paper.menu.ownShopsListView
import dev.slne.surf.shop.paper.menu.playGeneralClickSound
import dev.slne.surf.shop.paper.menu.translatedTitle
import dev.slne.surf.shop.paper.util.formatPriceNice
import dev.slne.surf.shop.paper.util.shopText
import dev.slne.surf.shop.paper.util.text
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import java.util.*
import java.util.concurrent.CompletableFuture

val doneDealsView: AbstractPaginatedSurfView = paginatedSurfView("Verkaufsverlauf") {
    settings {
        paginationViewRows(PaginationViewRows.FOUR)
        navigateBackOnOutsideClick(false)
    }

    layoutTarget('I')

    pagination {
        lazyAsyncSource { context ->
            CompletableFuture.supplyAsync {
                DealService.loadedDeals.asSequence()
                    .mapNotNull { deal ->
                        val shop = ShopService.getShopByInternalId(deal.shopInternalId)
                        if (shop?.seller == context.player.uniqueId) deal to shop else null
                    }
                    .sortedByDescending { it.first.boughtAt }
                    .toMutableList()
            }
        }

        elementFactory { context, builder, _, dealToShop ->
            builder.withItem(createDealAndShopItem(context.player.uniqueId, dealToShop)).onClick { click ->
                click.playGeneralClickSound()
            }
        }
    }

    onOpen {
        translatedTitle("shop.menu.deals.title")
    }

    onFirstRender {
        slot(5, 1, backItem(player.uniqueId)).onClick { click ->
            click.playGeneralClickSound()
            click.openForPlayer(ownShopsListView::class.java)
        }
    }
}

private fun createDealAndShopItem(viewer: UUID, dealAndShop: Pair<Deal, Shop?>): ItemStack {
    val deal = dealAndShop.first
    val shop = dealAndShop.second ?: return buildItem(Material.BARRIER) {
        displayName {
            text(viewer, "shop.deals.shop-not-found")
        }
    }

    fun entry(key: String, vararg placeholders: Pair<String, Any?>) = buildText {
        spacer("-")
        appendSpace()
        shopText(viewer, key, *placeholders)
    }

    return shop.item.clone().apply {
        amount = 1

        val oldLore = lore()?.toMutableList() ?: mutableListOf()
        val newEntries = mutableListOf<Component>()

        newEntries.add(Component.empty())
        newEntries.add(buildText { shopText(viewer, "shop.deals.log") })

        newEntries.add(entry("shop.deals.amount", "amount" to "${deal.amount}x"))
        newEntries.add(entry("shop.buy.total", "price" to formatPriceNice(shop.pricePerItem * deal.amount)))
        newEntries.add(entry("shop.deals.buyer", "buyer" to deal.boughtByName))
        newEntries.add(entry("shop.deals.sold-at", "date" to deal.boughtAt.format(dateTimeFormatter)))

        newEntries.add(Component.empty())


        lore(oldLore + newEntries)
    }
}
