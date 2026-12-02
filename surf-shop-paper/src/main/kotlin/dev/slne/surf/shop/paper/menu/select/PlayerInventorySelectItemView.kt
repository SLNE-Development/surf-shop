package dev.slne.surf.shop.paper.menu.select

import com.google.common.collect.ImmutableMap
import dev.slne.surf.api.core.messages.adventure.playSound
import dev.slne.surf.api.paper.builder.buildLore
import dev.slne.surf.api.paper.builder.displayName
import dev.slne.surf.api.paper.inventory.framework.view.*
import dev.slne.surf.api.paper.inventory.framework.view.container.dsl.blockRow
import dev.slne.surf.api.paper.inventory.framework.view.pagination.pagination
import dev.slne.surf.api.paper.inventory.framework.view.settings.PaginationViewRows
import dev.slne.surf.api.paper.inventory.framework.view.state.get
import dev.slne.surf.api.paper.inventory.framework.view.state.initialState
import dev.slne.surf.shop.core.paper.util.isAllowedToSell
import dev.slne.surf.shop.paper.menu.createShopView
import dev.slne.surf.shop.paper.menu.playGeneralClickSound
import dev.slne.surf.shop.paper.menu.translatedTitle
import dev.slne.surf.shop.paper.util.MenuHeads
import dev.slne.surf.shop.paper.util.sendTr
import dev.slne.surf.shop.paper.util.shopText
import dev.slne.surf.shop.paper.util.text
import org.bukkit.Sound
import org.bukkit.inventory.ItemStack
import java.util.*

val playerInventorySelectItemView: AbstractSurfView = paginatedSurfView("Item wählen") {
    val priceState = initialState<Double>("create-price")
    val itemState = initialState<ItemStack>("create-item")

    settings {
        paginationEmptyRows(1)
        paginationViewRows(PaginationViewRows.FOUR)
        cancelAllInteractions()
        navigateBackOnOutsideClick(false)
    }

    pagination {
        computedSource { context ->
            context.player.inventory.storageContents.filterNotNull().toMutableList()
        }

        itemFactory { item ->
            withItem(item).onClick { context ->
                if (!isAllowedToSell(item)) {
                    context.player.playSound(true) {
                        type(Sound.BLOCK_NOTE_BLOCK_BASS)
                        pitch(2f)
                    }
                    context.player.sendTr("shop.select.not-sellable")
                    return@onClick
                }

                context.player.playSound(true) {
                    type(Sound.BLOCK_NOTE_BLOCK_PLING)
                    pitch(2f)
                }

                context.openForPlayer(
                    createShopView::class.java,
                    ImmutableMap.of(
                        "create-item",
                        item.clone().apply {
                            amount = 1
                        },
                        "create-price",
                        priceState[context]
                    )
                )
            }
        }
    }

    layoutTarget('I')

    containerDefaults {
        blockRow(1)
    }

    onOpen {
        translatedTitle("shop.menu.select.title")
    }

    onFirstRender {
        val viewer = player.uniqueId

        slot(1, 5, explainItem(viewer))
        slot(5, 1, cancelItem(viewer)).onClick { context ->
            context.playGeneralClickSound()
            context.openForPlayer(
                createShopView::class.java, ImmutableMap.of(
                    "create-price", priceState[context],
                    "create-item", itemState[context]
                )
            )
        }
    }
}

private fun cancelItem(viewer: UUID) = MenuHeads.CROSS.clone().apply {
    displayName {
        text(viewer, "shop.menu.cancel")
    }
}

private fun explainItem(viewer: UUID) = MenuHeads.QUESTION.clone().apply {
    displayName {
        shopText(viewer, "shop.menu.explanation")
    }

    buildLore {
        emptyLine()
        line {
            spacer("-")
            appendSpace()
            shopText(viewer, "shop.select.explain-1")
        }
        line {
            spacer("-")
            appendSpace()
            shopText(viewer, "shop.select.explain-2")
        }
        line {
            appendSpace()
            appendSpace()
            appendSpace()
            shopText(viewer, "shop.select.explain-3")
        }
    }
}