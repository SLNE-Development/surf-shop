package dev.slne.surf.shop.paper.menu.edit.storage

import com.github.shynixn.mccoroutine.folia.launch
import dev.slne.surf.api.core.messages.adventure.playSound
import dev.slne.surf.api.paper.builder.buildLore
import dev.slne.surf.api.paper.builder.displayName
import dev.slne.surf.api.paper.inventory.framework.view.*
import dev.slne.surf.api.paper.inventory.framework.view.container.dsl.blockRow
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIcon
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIconColor
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIconType
import dev.slne.surf.api.paper.inventory.framework.view.state.get
import dev.slne.surf.api.paper.inventory.framework.view.state.initialState
import dev.slne.surf.api.paper.inventory.framework.view.state.mutableState
import dev.slne.surf.api.paper.inventory.framework.view.state.set
import dev.slne.surf.shop.api.shop.Shop
import dev.slne.surf.shop.core.common.service.ShopService
import dev.slne.surf.shop.core.common.service.StockChangeResult
import dev.slne.surf.shop.core.common.util.logger
import dev.slne.surf.shop.core.paper.util.giveItems
import dev.slne.surf.shop.core.paper.util.item
import dev.slne.surf.shop.core.paper.util.runOnOwningThread
import dev.slne.surf.shop.paper.hook.AuxProtectHook
import dev.slne.surf.shop.paper.menu.*
import dev.slne.surf.shop.paper.plugin
import dev.slne.surf.shop.paper.util.*
import net.kyori.adventure.text.Component
import org.bukkit.Sound
import org.bukkit.inventory.ItemStack
import java.util.*
import java.util.logging.Level

val itemStorageInsertView: AbstractSurfView = surfView("Items einlagern") {
    val shopState = initialState<Shop>("edit-shop")
    val itemInsertedState = mutableState(0)

    settings {
        rows(5)
        cancelOnClick()
        cancelOnDrag()
        cancelOnDrop()
        cancelOnPickup(false)
        navigateBackOnOutsideClick(false)
    }

    containerDefaults {
        blockRow(1)
        blockRow(5)
    }

    onInit {
        layout(
            "         ",
            " SSSSSSS ",
            " SSSSSSS ",
            " SSSSSSS ",
            "B        ",
        )
    }

    onOpen {
        translatedTitle("shop.menu.storage-insert.title")
    }

    onFirstRender {
        val viewer = player.uniqueId

        layoutSlot('S', ItemStack.empty()).onClick { context ->
            context.isCancelled = false
        }

        slot(1, 5).renderWith {
            explainItem(viewer, shopState[this].storedItemCount)
        }

        layoutSlot('B', backItem(viewer)).onClick { click ->
            click.playGeneralClickSound()
            click.openForPlayer(itemStorageView::class.java, mapOf("edit-shop" to shopState[this]))
        }
    }

    onClick {
        if (!this.clickedContainer.isEntityContainer) {
            return@onClick
        }

        if (!this.player.canEditShopStorageFromCurrentView()) {
            this.player.sendTr("shop.edit.storage-only-at-spawn")
            this.player.playNoSound()
            return@onClick
        }

        val item = this.item ?: return@onClick
        val shop = shopState[this]

        if (!item.isSimilar(shop.item)) {
            return@onClick
        }

        this.isCancelled = false
        this.clickOrigin.currentItem = ItemStack.empty()

        plugin.launch {
            val player = this@onClick.player
            val amount = item.amount
            val shopUuid = shopState[this@onClick].shopUuid

            when (val result = ShopService.changeStock(shopUuid, amount)) {
                is StockChangeResult.Changed -> {
                    shopState[this@onClick] = result.shop
                    itemInsertedState[this@onClick] = itemInsertedState[this@onClick] + amount

                    if (plugin.auxProtectHook) {
                        AuxProtectHook.logDeposit(player, result.shop, amount)
                    }

                    player.runOnOwningThread(plugin) {
                        player.sendActionBar(player.tr("shop.storage.insert.done-action-bar", "amount" to amount))
                        player.playSound(true) { type(Sound.ENTITY_PLAYER_LEVELUP) }
                    }
                }

                is StockChangeResult.Unknown -> {
                    // In doubt, no items: the deposit may have been applied, so the item is not returned.
                    logger.log(
                        Level.SEVERE,
                        "MANUAL RECONCILIATION REQUIRED: deposit of $amount x ${item.type} by ${player.name} " +
                                "(${player.uniqueId}) into shop $shopUuid has an unknown outcome; the items were NOT " +
                                "returned. Verify the shop stock and refund the player if the deposit is missing.",
                        result.cause
                    )
                    player.sendTr("shop.storage.insert.support-error")
                    player.runOnOwningThread(plugin) { player.playNoSound() }
                }

                else -> {
                    // Definitely not deposited: hand the item back.
                    if (result is StockChangeResult.Rejected) {
                        logger.warning("Deposit of $amount items into shop $shopUuid was rejected: ${result.reason}")
                    }

                    val returned = player.runOnOwningThread(plugin) {
                        player.giveItems(item)
                        player.playNoSound()
                    }

                    if (returned == null) {
                        logger.severe(
                            "MANUAL RECONCILIATION REQUIRED: deposit of $amount x ${item.type} into shop $shopUuid " +
                                    "failed and ${player.name} (${player.uniqueId}) left before the item could be " +
                                    "returned. Give the item back."
                        )
                    }

                    player.sendTr(
                        when (result) {
                            StockChangeResult.Overflow -> "shop.storage.insert.full"
                            StockChangeResult.NotFound -> "shop.edit.shop-gone"
                            else -> "shop.storage.insert.failed"
                        }
                    )
                }
            }
        }
    }

    onClose {
        val added = itemInsertedState[this]
        if (added > 0) {
            this.player.sendTr(
                "shop.storage.insert.done",
                "amount" to "${added}x",
                "item" to Component.translatable(shopState[this@onClose].item.type.translationKey())
            )

            this.player.playSound(true) {
                type(Sound.ENTITY_VILLAGER_YES)
            }
        }
    }
}

private fun explainItem(viewer: UUID, amount: Int) = MenuHeads.QUESTION.clone().apply {
    displayName {
        shopText(viewer, "shop.menu.explanation")
    }

    buildLore {
        emptyLine()
        line {
            appendBlob()
            shopText(viewer, "shop.storage.insert.explain-1")
        }
        line {
            appendBlob()
            shopText(viewer, "shop.storage.insert.explain-2")
        }
        line {
            appendSpace()
            appendSpace()
            appendSpace()
            shopText(viewer, "shop.storage.insert.explain-3")
        }
        emptyLine()
        line {
            text(viewer, "shop.storage.current-stock", "count" to amount)
        }
    }
}
