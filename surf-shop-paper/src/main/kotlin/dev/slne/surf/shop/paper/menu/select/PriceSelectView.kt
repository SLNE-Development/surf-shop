package dev.slne.surf.shop.paper.menu.select

import com.google.common.collect.ImmutableMap
import dev.slne.surf.api.core.messages.adventure.playSound
import dev.slne.surf.api.paper.inventory.framework.view.*
import dev.slne.surf.api.paper.inventory.framework.view.state.get
import dev.slne.surf.api.paper.inventory.framework.view.state.initialState
import dev.slne.surf.api.paper.inventory.framework.view.state.set
import dev.slne.surf.shop.paper.dialog.create.createSpecificPriceDialog
import dev.slne.surf.shop.paper.menu.*
import org.bukkit.Sound
import org.bukkit.inventory.ItemStack
import dev.slne.surf.shop.core.common.util.ShopPriceRules

val priceSelectView: AbstractSurfView = surfView("Preis festlegen") {
    val itemState = initialState<ItemStack>("create-item")
    val priceState = initialState<Double>("create-price")

    settings {
        rows(5)
        cancelAllInteractions()
        navigateBackOnOutsideClick(false)
    }

    onInit {
        layout(
            "         ",
            "    W    ",
            " 21 P 34 ",
            "         ",
            "#       B"
        )
    }

    onOpen {
        translatedTitle("shop.menu.price-select.title")
    }

    onFirstRender {
        val viewer = player.uniqueId

        layoutSlot('W', ownPriceItem(viewer)).onClick { context ->
            context.playGeneralClickSound()
            context.player.closeInventory()
            context.player.showDialog(
                createSpecificPriceDialog(
                    context.player,
                    itemState[this],
                    priceState[this]
                )
            )
        }

        layoutSlot('#', backItem(viewer)).onClick { context ->
            context.playGeneralClickSound()
            context.openForPlayer(
                playerInventorySelectItemView::class.java,
                ImmutableMap.of(
                    "create-item",
                    itemState[this],
                    "create-price",
                    priceState[this]
                )
            )
        }

        layoutSlot('1', priceMinusOne).onClick { context ->
            priceState[this] = ShopPriceRules.stepPrice(priceState[this], -1.0)
            context.update()

            context.player.playSound(true) {
                type(Sound.BLOCK_NOTE_BLOCK_IRON_XYLOPHONE)
            }
        }

        layoutSlot('2', priceMinusFifty).onClick { context ->
            priceState[this] = ShopPriceRules.stepPrice(priceState[this], -50.0)
            context.update()

            context.player.playSound(true) {
                type(Sound.BLOCK_NOTE_BLOCK_IRON_XYLOPHONE)
            }
        }

        layoutSlot('3', pricePlusOne).onClick { context ->
            priceState[this] = ShopPriceRules.stepPrice(priceState[this], 1.0)
            context.update()

            context.player.playSound(true) {
                type(Sound.BLOCK_NOTE_BLOCK_XYLOPHONE)
            }
        }

        layoutSlot('4', pricePlusFifty).onClick { context ->
            priceState[this] = ShopPriceRules.stepPrice(priceState[this], 50.0)
            context.update()

            context.player.playSound(true) {
                type(Sound.BLOCK_NOTE_BLOCK_XYLOPHONE)
            }
        }

        layoutSlot('B', applyPriceItem(viewer, success = false)).onClick { context ->
            context.playGeneralClickSound()
            context.openForPlayer(
                createShopView::class.java,
                ImmutableMap.of(
                    "create-item",
                    itemState[this],
                    "create-price",
                    priceState[this]
                )
            )
        }

        layoutSlot('P').renderWith {
            priceValueItem(viewer, priceState[this])
        }
    }
}
