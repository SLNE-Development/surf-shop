package dev.slne.surf.shop.paper.menu.edit

import com.google.common.collect.ImmutableMap
import dev.slne.surf.api.core.messages.adventure.playSound
import dev.slne.surf.api.paper.inventory.framework.view.*
import dev.slne.surf.api.paper.inventory.framework.view.container.dsl.blockRow
import dev.slne.surf.shop.api.shop.Shop
import dev.slne.surf.api.paper.inventory.framework.view.state.initialState
import dev.slne.surf.api.paper.inventory.framework.view.state.get
import dev.slne.surf.api.paper.inventory.framework.view.state.set
import dev.slne.surf.shop.paper.dialog.edit.createEditSpecificPriceDialog
import dev.slne.surf.shop.paper.menu.*
import dev.slne.surf.shop.paper.util.sendTr
import org.bukkit.Sound
import dev.slne.surf.shop.core.common.util.ShopPriceRules

val priceEditView: AbstractSurfView = surfView("Preis bearbeiten") {
    val shopState = initialState<Shop>("edit-shop")
    val priceState = initialState<Double>("edit-price")

    settings {
        rows(4)
        navigateBackOnOutsideClick(false)
    }

    containerDefaults {
        blockRow(4)
    }

    onInit {
        layout(
            "    W    ",
            " 21 P 34 ",
            "         ",
            "#       B"
        )
    }

    onOpen {
        translatedTitle("shop.menu.price-edit.title")
    }

    onFirstRender {
        val viewer = player.uniqueId

        layoutSlot('W', ownPriceItem(viewer)).onClick { context ->
            context.playGeneralClickSound()
            if (!context.player.canEditShopPrice(shopState.get(this))) {
                context.player.sendTr("shop.edit.price-not-allowed")
                context.player.playNoSound()
                return@onClick
            }

            context.player.closeInventory()
            context.player.showDialog(
                createEditSpecificPriceDialog(
                    context.player,
                    shopState.get(this).copy(pricePerItem = priceState.get(this))
                )
            )
        }

        layoutSlot('1', priceMinusOne).onClick { context ->
            priceState.set(this, ShopPriceRules.stepPrice(priceState.get(this), -1.0))
            context.update()

            context.player.playSound(true) {
                type(Sound.BLOCK_NOTE_BLOCK_IRON_XYLOPHONE)
            }
        }

        layoutSlot('2', priceMinusFifty).onClick { context ->
            priceState.set(this, ShopPriceRules.stepPrice(priceState.get(this), -50.0))
            context.update()

            context.player.playSound(true) {
                type(Sound.BLOCK_NOTE_BLOCK_IRON_XYLOPHONE)
            }
        }

        layoutSlot('3', pricePlusOne).onClick { context ->
            priceState.set(this, ShopPriceRules.stepPrice(priceState.get(this), 1.0))
            context.update()

            context.player.playSound(true) {
                type(Sound.BLOCK_NOTE_BLOCK_XYLOPHONE)
            }
        }

        layoutSlot('4', pricePlusFifty).onClick { context ->
            priceState.set(this, ShopPriceRules.stepPrice(priceState.get(this), 50.0))
            context.update()

            context.player.playSound(true) {
                type(Sound.BLOCK_NOTE_BLOCK_XYLOPHONE)
            }
        }

        layoutSlot('B', applyPriceItem(viewer, success = true)).onClick { context ->
            context.playGeneralClickSound()
            if (!context.player.canEditShopPrice(shopState.get(this))) {
                context.player.sendTr("shop.edit.price-not-allowed")
                context.player.playNoSound()
                return@onClick
            }

            context.openForPlayer(
                editShopView::class.java,
                ImmutableMap.of(
                    "edit-shop",
                    shopState.get(this).copy(pricePerItem = priceState.get(context))
                )
            )
        }

        layoutSlot('#', backItem(viewer)).onClick { click ->
            click.playGeneralClickSound()
            click.openForPlayer(
                editShopView::class.java,
                ImmutableMap.of(
                    "edit-shop",
                    shopState.get(this)
                )
            )
        }

        layoutSlot('P').renderWith {
            priceValueItem(viewer, priceState[this])
        }
    }
}
