package dev.slne.surf.shop.paper.menu.delete

import com.github.shynixn.mccoroutine.folia.entityDispatcher
import com.github.shynixn.mccoroutine.folia.launch
import com.google.common.collect.ImmutableMap
import dev.slne.surf.api.paper.builder.displayName
import dev.slne.surf.api.paper.inventory.framework.view.*
import dev.slne.surf.api.paper.inventory.framework.view.container.dsl.blockRow
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIcon
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIconColor
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIconType
import dev.slne.surf.api.paper.inventory.framework.view.state.get
import dev.slne.surf.api.paper.inventory.framework.view.state.initialState
import dev.slne.surf.api.paper.inventory.framework.viewFrame
import dev.slne.surf.shop.api.shop.Shop
import dev.slne.surf.shop.core.common.service.ShopService
import dev.slne.surf.shop.core.paper.util.item
import dev.slne.surf.shop.paper.chest.shopChestSetupView
import dev.slne.surf.shop.paper.hook.AuxProtectHook
import dev.slne.surf.shop.paper.menu.*
import dev.slne.surf.shop.paper.plugin
import dev.slne.surf.shop.paper.util.sendTr
import dev.slne.surf.shop.paper.util.text
import kotlinx.coroutines.withContext

val deleteShopView: AbstractSurfView = surfView("Shop löschen") {
    val shopState = initialState<Shop>("delete-shop")

    settings {
        rows(3)
        navigateBackOnOutsideClick(false)
    }

    containerDefaults {
        blockRow(1)
        blockRow(3)
    }

    onOpen {
        translatedTitle("shop.menu.delete.title")
    }

    onFirstRender {
        val viewer = player.uniqueId

        slot(2, 4, ViewIcon(ViewIconType.CROSS, ViewIconColor.RED).build {
            displayName {
                text(viewer, "shop.delete.cancel")
            }
        }).onClick { context ->
            context.playGeneralClickSound()
            val chest = ChestShopEditState.getChest(context.player.uniqueId)
            if (chest != null) {
                context.player.closeInventory()
                viewFrame.open(
                    shopChestSetupView::class.java,
                    context.player,
                    ImmutableMap.of("shop-chest", chest)
                )
            } else if (OwnShopState.isInOwn(context.player.uniqueId)) {
                context.openForPlayer(ownShopsListView::class.java)
            } else {
                context.openForPlayer(shopListView::class.java)
            }
        }

        val shop = shopState[this]

        slot(1, 5, shop.item.clone())
        slot(2, 6, ViewIcon(ViewIconType.CHECK, ViewIconColor.GREEN).build {
            displayName {
                text(viewer, "shop.delete.confirm")
            }
        }).onClick { context ->
            context.playGeneralClickSound()

            if (!context.player.canDeleteShopFromCurrentView()) {
                context.player.sendTr("shop.delete.only-at-spawn")
                context.player.playNoSound()
                return@onClick
            }

            context.player.sendTr("shop.delete.deleting")

            if (shop.storedItemCount > 0) {
                context.player.sendTr("shop.delete.has-stock", "count" to shop.storedItemCount)
                return@onClick
            }

            plugin.launch {
                ShopService.deleteShop(shop)

                if (plugin.auxProtectHook) {
                    AuxProtectHook.logDelete(context.player, shop)
                }

                context.player.sendTr("shop.delete.deleted")

                withContext(plugin.entityDispatcher(context.player)) {
                    val chest = ChestShopEditState.getChest(context.player.uniqueId)
                    if (chest != null) {
                        context.player.closeInventory()
                        viewFrame.open(
                            shopChestSetupView::class.java,
                            context.player,
                            ImmutableMap.of("shop-chest", chest)
                        )
                    } else if (OwnShopState.isInOwn(context.player.uniqueId)) {
                        context.openForPlayer(ownShopsListView::class.java)
                    } else {
                        context.openForPlayer(shopListView::class.java)
                    }
                }
            }
        }
    }
}
