package dev.slne.surf.shop.paper.menu.edit

import com.github.shynixn.mccoroutine.folia.launch
import com.google.common.collect.ImmutableMap
import dev.slne.surf.api.core.messages.Colors
import dev.slne.surf.api.core.messages.adventure.playSound
import dev.slne.surf.api.paper.builder.buildItem
import dev.slne.surf.api.paper.builder.buildLore
import dev.slne.surf.api.paper.builder.displayName
import dev.slne.surf.api.paper.inventory.framework.view.*
import dev.slne.surf.api.paper.inventory.framework.view.container.dsl.blockRow
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIcon
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIconColor
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIconType
import dev.slne.surf.api.paper.inventory.framework.viewFrame
import dev.slne.surf.shop.api.shop.Shop
import dev.slne.surf.shop.core.common.service.PriceUpdateResult
import dev.slne.surf.shop.core.common.service.ShopService
import dev.slne.surf.shop.core.common.util.ShopPriceRules
import dev.slne.surf.shop.core.common.util.logger
import dev.slne.surf.shop.core.paper.util.item
import dev.slne.surf.shop.core.paper.util.runOnOwningThread
import dev.slne.surf.api.paper.inventory.framework.view.state.initialState
import dev.slne.surf.api.paper.inventory.framework.view.state.get
import dev.slne.surf.shop.paper.chest.shopChestSetupView
import dev.slne.surf.shop.paper.menu.*
import dev.slne.surf.shop.paper.menu.edit.storage.itemStorageView
import dev.slne.surf.shop.paper.plugin
import dev.slne.surf.shop.paper.util.*
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.Sound
import org.bukkit.entity.Player
import java.util.*
import java.util.logging.Level

val editShopView: AbstractSurfView = surfView("Shop bearbeiten") {
    val shopState = initialState<Shop>("edit-shop")

    settings {
        rows(5)
        navigateBackOnOutsideClick(false)
    }

    containerDefaults {
        blockRow(1)
        blockRow(5)
    }

    onInit {
        layout("    I    ", "         ", "  P F C  ", "         ", "B        ")
    }

    onOpen {
        translatedTitle("shop.menu.edit.title")
    }

    onFirstRender {
        val viewer = player.uniqueId
        val canEditStorage = this.player.canEditShopStorageFromCurrentView()

        layoutSlot('P', pricePerItemItem(viewer).apply {
            if (shopState.get(this@onFirstRender).pricePerItem > 0) {
                buildLore {
                    emptyLine()
                    line {
                        spacer("-")
                        appendSpace()
                        shopText(
                            viewer,
                            "shop.create.current-price",
                            "price" to formatPriceNice(shopState.get(this@onFirstRender).pricePerItem)
                        )
                    }
                }
            }
        }).onClick { context ->
            context.playGeneralClickSound()

            val shop = shopState.get(this@onFirstRender)
            if (!context.player.canEditShopPrice(shop)) {
                context.player.sendTr("shop.edit.price-not-allowed")
                context.player.playNoSound()
                return@onClick
            }

            context.openForPlayer(
                priceEditView::class.java,
                ImmutableMap.of(
                    "edit-shop", shop,
                    "edit-price", shop.pricePerItem
                )
            )
        }

        layoutSlot('I', shopState.get(this@onFirstRender).item.apply {
            amount = 1
        })

        layoutSlot(
            'F',
            if (canEditStorage) storageItem(viewer, shopState.get(this@onFirstRender).storedItemCount)
            else lockedStorageItem(viewer, shopState.get(this@onFirstRender).storedItemCount)
        )
            .onClick { context ->
                context.playGeneralClickSound()
                if (!context.player.canEditShopStorageFromCurrentView()) {
                    context.player.sendTr("shop.edit.storage-only-at-spawn")
                    context.player.playNoSound()
                    return@onClick
                }

                context.openForPlayer(
                    itemStorageView::class.java,
                    ImmutableMap.of(
                        "edit-shop", shopState.get(this@onFirstRender)
                    )
                )
            }

        layoutSlot('C', saveItem(viewer, shopState[this@onFirstRender])).onClick { context ->
            context.playGeneralClickSound()

            val shop = shopState.get(context)
            val price = shop.pricePerItem

            if (!context.player.canEditShopPrice(shop)) {
                context.player.sendTr("shop.edit.not-allowed")
                context.player.playNoSound()
                return@onClick
            }

            if (!ShopPriceRules.isValidPrice(price)) {
                context.player.sendInvalidPriceMessage()
                context.player.playSound(true) {
                    type(Sound.ENTITY_VILLAGER_NO)
                }
                return@onClick
            }

            plugin.launch {
                val player = context.player

                // Only the price is taken from this view; stock stays whatever is current.
                when (val result = ShopService.updatePrice(shop.shopUuid, price)) {
                    is PriceUpdateResult.Updated -> {
                        player.sendTr("shop.edit.updated")
                        player.runOnOwningThread(plugin) {
                            player.playSound(true) { type(Sound.ENTITY_PLAYER_LEVELUP) }
                            player.returnToShopOverview()
                        }
                    }

                    PriceUpdateResult.NotFound -> {
                        player.sendTr("shop.edit.shop-gone")
                        player.runOnOwningThread(plugin) { player.playNoSound() }
                    }

                    is PriceUpdateResult.Rejected -> {
                        logger.warning("Price update of shop ${shop.shopUuid} to $price was rejected: ${result.reason}")
                        player.sendTr("shop.edit.price-not-saved")
                        player.runOnOwningThread(plugin) { player.playNoSound() }
                    }

                    is PriceUpdateResult.Unknown -> {
                        logger.log(
                            Level.SEVERE,
                            "Price update of shop ${shop.shopUuid} to $price has an unknown outcome; the shop is " +
                                    "quarantined until shops are reloaded.",
                            result.cause
                        )
                        player.sendTr("shop.edit.price-save-error")
                        player.runOnOwningThread(plugin) { player.playNoSound() }
                    }
                }
            }
        }
        layoutSlot('B', cancelItem(viewer)).onClick { context ->
            context.playGeneralClickSound()
            context.player.returnToShopOverview()
        }
    }
}

/** Closes the editor and returns to where the player came from (shop chest, own shops or shop list). */
private fun Player.returnToShopOverview() {
    closeInventory()

    val chest = ChestShopEditState.getChest(uniqueId)
    if (chest != null) {
        viewFrame.open(shopChestSetupView::class.java, this, ImmutableMap.of("shop-chest", chest))
    } else if (OwnShopState.isInOwn(uniqueId)) {
        viewFrame.open(ownShopsListView::class.java, this)
    } else {
        viewFrame.open(shopListView::class.java, this)
    }
}

private fun saveItem(viewer: UUID, shop: Shop) = ViewIcon(ViewIconType.CHECK, ViewIconColor.GREEN).build {
    displayName {
        text(viewer, "shop.edit.save.name")
    }

    buildLore {
        emptyLine()
        line {
            spacer("-")
            appendSpace()
            shopText(
                viewer,
                "shop.create.item",
                "item" to Component.translatable(shop.item.type.translationKey()).color(Colors.VARIABLE_VALUE)
            )
        }

        line {
            spacer("-")
            appendSpace()
            if (shop.pricePerItem <= 0) {
                shopText(viewer, "shop.create.price-none")
            } else {
                shopText(viewer, "shop.create.price", "price" to formatPriceNice(shop.pricePerItem))
            }
        }
    }
}

private fun cancelItem(viewer: UUID) = ViewIcon(ViewIconType.RELOAD, ViewIconColor.RED).build {
    displayName {
        text(viewer, "shop.menu.cancel")
    }
}

private fun storageItem(viewer: UUID, amount: Int) = buildItem(Material.CHEST) {
    displayName {
        shopText(viewer, "shop.edit.storage.name")
    }

    buildLore {
        emptyLine()
        line {
            if (amount <= 0) {
                shopText(viewer, "shop.item.sold-out")
            } else {
                shopText(viewer, "shop.item.stock", "count" to amount)
            }
        }
    }
}

private fun lockedStorageItem(viewer: UUID, amount: Int) = buildItem(Material.BARRIER) {
    displayName {
        shopText(viewer, "shop.edit.storage.name")
    }

    buildLore {
        emptyLine()
        line {
            if (amount <= 0) {
                shopText(viewer, "shop.item.sold-out")
            } else {
                shopText(viewer, "shop.item.stock", "count" to amount)
            }
        }

        emptyLine()
        line {
            appendBlob()
            text(viewer, "shop.edit.storage.locked-hint")
        }
    }
}
