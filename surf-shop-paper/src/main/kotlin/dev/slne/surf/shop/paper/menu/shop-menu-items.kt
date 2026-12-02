package dev.slne.surf.shop.paper.menu

import dev.slne.surf.api.core.messages.adventure.buildText
import dev.slne.surf.api.core.util.dateTimeFormatter
import dev.slne.surf.api.paper.builder.buildLore
import dev.slne.surf.api.paper.builder.displayName
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIcon
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIconColor
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIconType
import dev.slne.surf.shop.api.shop.Shop
import dev.slne.surf.shop.api.shop.ShopSortingType
import dev.slne.surf.shop.core.common.service.ShopDealStats
import dev.slne.surf.shop.core.paper.util.item
import dev.slne.surf.shop.core.paper.util.sellerName
import dev.slne.surf.shop.paper.util.*
import me.devnatan.inventoryframework.context.OpenContext
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.KeybindComponent
import net.kyori.adventure.text.format.NamedTextColor
import java.util.*

/** Sets the menu title to the text [key] in the language of the player opening it. */
fun OpenContext.translatedTitle(key: String, vararg placeholders: Pair<String, Any?>) {
    modifyConfig().title(player.tr(key, *placeholders))
}

/** The search button of the shop lists; [search] is the player's current search, if any. */
fun searchItem(viewer: UUID, search: String?) =
    ViewIcon(ViewIconType.SEARCH, ViewIconColor.YELLOW).build {
        displayName {
            shopText(viewer, "shop.search.name")
        }

        buildLore {
            emptyLine()

            if (search != null) {
                line {
                    appendBlob()
                    text(viewer, "shop.search.current", "search" to search)
                }

                emptyLine()
            }

            line {
                appendBlob()
                append(tr(viewer, "shop.search.seller-hint").whiteBase())
            }

            line {
                appendBlob()
                append(tr(viewer, "shop.search.reset-hint").whiteBase())
            }
        }
    }

private val SortOrder = listOf(
    ShopSortingType.ITEM_NAME to "shop.sort.item-name",
    ShopSortingType.PRICE_ASC to "shop.sort.price-asc",
    ShopSortingType.PRICE_DESC to "shop.sort.price-desc",
    ShopSortingType.TIME_ASC to "shop.sort.time-asc",
    ShopSortingType.TIME_DESC to "shop.sort.time-desc",
    ShopSortingType.MOST_STORED to "shop.sort.most-stored",
    ShopSortingType.MOST_DEALS to "shop.sort.most-deals",
    ShopSortingType.SELLER_NAME to "shop.sort.seller",
)

/** The sort button of the shop lists, [state] highlighted. */
fun sortItem(viewer: UUID, state: ShopSortingType) =
    ViewIcon(ViewIconType.COG, ViewIconColor.YELLOW).build {
        displayName {
            shopText(viewer, "shop.sort.name")
        }

        buildLore {
            emptyLine()
            line { shopText(viewer, "shop.sort.title") }

            for ((type, key) in SortOrder) {
                line {
                    if (state == type) {
                        appendSpace()
                        spacer("-")
                        appendSpace()
                        shopText(viewer, key)
                    } else {
                        spacer("-")
                        appendSpace()
                        append(tr(viewer, key).whiteBase())
                    }
                }
            }
        }
    }

/** The left mouse button as the client calls it, in white. */
private fun leftMouseKey(): KeybindComponent =
    Component.keybind("key.mouse.left").color(NamedTextColor.WHITE)

/** The item of [shop] with its sale information as seen by [viewer]. */
fun createShopItem(
    shop: Shop,
    viewer: UUID,
    shopChest: Boolean = false,
    viewOnly: Boolean = false,
    stats: ShopDealStats = ShopDealStats()
) = shop.item.clone().apply {
    amount = 1

    val oldLore = lore()?.toMutableList() ?: mutableListOf()
    val newEntries = mutableListOf<Component>()

    fun entry(key: String, vararg placeholders: Pair<String, Any?>) = buildText {
        spacer("-")
        appendSpace()
        shopText(viewer, key, *placeholders)
    }

    fun hint(key: String, vararg placeholders: Pair<String, Any?>) = buildText {
        appendBlob()
        text(viewer, key, *placeholders)
    }

    newEntries.add(Component.empty())
    newEntries.add(buildText { shopText(viewer, "shop.item.sale-info") })

    newEntries.add(entry("shop.item.price", "price" to formatPriceNice(shop.pricePerItem)))

    newEntries.add(
        if (shop.storedItemCount > 0) entry("shop.item.stock", "count" to shop.storedItemCount)
        else entry("shop.item.sold-out")
    )

    newEntries.add(entry("shop.item.seller", "seller" to shop.sellerName))

    newEntries.add(
        if (stats.dealCount > 0) entry("shop.item.deals", "count" to stats.dealCount)
        else entry("shop.item.deals-none")
    )

    newEntries.add(
        if (stats.totalSoldItems > 0) entry("shop.item.sold", "count" to stats.totalSoldItems)
        else entry("shop.item.sold-none")
    )

    newEntries.add(entry("shop.item.created-at", "date" to shop.createdAt.format(dateTimeFormatter)))

    newEntries.add(Component.empty())

    if (!shopChest) {
        if (viewOnly) {
            if (shop.seller == viewer) {
                newEntries.add(hint("shop.item.hint.edit-price"))
                newEntries.add(hint("shop.item.hint.edit-at-spawn"))
            } else {
                newEntries.add(hint("shop.item.hint.view-only"))
                newEntries.add(hint("shop.item.hint.buy-at-spawn"))
            }
        } else {
            if (shop.seller == viewer) {
                newEntries.add(hint("shop.item.hint.edit"))
                newEntries.add(buildText {
                    appendBlob()
                    append(tr(viewer, "shop.item.hint.delete", "key" to leftMouseKey()).whiteBase())
                })
            } else {
                newEntries.add(hint("shop.item.hint.buy"))
            }
        }
        newEntries.add(Component.empty())
    } else {
        newEntries.add(hint("shop.item.hint.select-chest"))
    }

    newEntries.add(buildText {
        darkSpacer(shop.shopUuid.toString())
    })

    lore(oldLore + newEntries)
}
