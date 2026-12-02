package dev.slne.surf.shop.paper.menu

import com.github.shynixn.mccoroutine.folia.entityDispatcher
import com.github.shynixn.mccoroutine.folia.launch
import com.google.common.collect.ImmutableMap
import dev.slne.surf.api.core.messages.Colors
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
import dev.slne.surf.api.paper.inventory.framework.viewFrame
import dev.slne.surf.shop.core.common.service.ShopService
import dev.slne.surf.shop.core.common.service.StaticShopChestService
import dev.slne.surf.shop.core.common.util.ShopPriceRules
import dev.slne.surf.shop.core.paper.util.base64
import dev.slne.surf.shop.paper.chest.shopChestSetupView
import dev.slne.surf.shop.paper.hook.AuxProtectHook
import dev.slne.surf.shop.paper.hook.FancyHologramsHook
import dev.slne.surf.shop.paper.menu.edit.editShopView
import dev.slne.surf.shop.paper.menu.select.playerInventorySelectItemView
import dev.slne.surf.shop.paper.menu.select.priceSelectView
import dev.slne.surf.shop.paper.plugin
import dev.slne.surf.shop.paper.util.*
import kotlinx.coroutines.withContext
import net.kyori.adventure.text.Component
import org.bukkit.Sound
import org.bukkit.inventory.ItemStack
import java.util.*

val createShopView = surfView("Shop erstellen") {
    val itemState = initialState<ItemStack>("create-item")
    val priceState = initialState<Double>("create-price")

    settings {
        rows(4)
        navigateBackOnOutsideClick(false)
    }

    onInit {
        layout("         ", "O  P I  O", "         ", "B       C")
    }


    containerDefaults {
        blockRow(4)
    }

    onOpen {
        translatedTitle("shop.menu.create.title")
    }

    onFirstRender {
        val viewer = player.uniqueId

        layoutSlot('P', pricePerItemItem(viewer).apply {
            if (priceState[this@onFirstRender] > 0) {
                buildLore {
                    emptyLine()
                    line {
                        spacer("-")
                        appendSpace()
                        shopText(viewer, "shop.create.current-price", "price" to priceState[this@onFirstRender].toString())
                    }
                }
            }
        }).onClick { context ->
            context.playGeneralClickSound()
            context.openForPlayer(
                priceSelectView::class.java,
                ImmutableMap.of(
                    "create-item", itemState[this@onFirstRender],
                    "create-price", priceState[this@onFirstRender]
                )
            )
        }

        if (itemState[this].isEmpty) {
            layoutSlot('I', itemNotSet(viewer)).onClick { context ->
                context.playGeneralClickSound()
                context.openForPlayer(
                    playerInventorySelectItemView::class.java,
                    ImmutableMap.of(
                        "create-price",
                        priceState[context],
                        "create-item",
                        ItemStack.empty()
                    )
                )
            }
        } else {
            layoutSlot('I', itemState[this].clone().apply {
                amount = 1
            }).onClick { context ->
                context.playGeneralClickSound()
                context.openForPlayer(
                    playerInventorySelectItemView::class.java,
                    ImmutableMap.of(
                        "create-price",
                        priceState[context],
                        "create-item",
                        ItemStack.empty()
                    )
                )
            }
        }

        layoutSlot('C', createItem(viewer, itemState[this], priceState[this])).onClick { context ->
            context.playGeneralClickSound()

            if (!context.player.canCreateShopFromCurrentView()) {
                context.player.sendTr("shop.create.only-at-spawn")
                context.player.playNoSound()
                return@onClick
            }

            val item = itemState[context]
            val price = priceState[context]

            if (item.isEmpty) {
                context.player.sendTr("shop.create.no-item")
                context.player.playSound(true) {
                    type(Sound.ENTITY_VILLAGER_NO)
                }
                return@onClick
            }

            if (price <= 0) {
                context.player.sendTr("shop.create.no-price")
                context.player.playSound(true) {
                    type(Sound.ENTITY_VILLAGER_NO)
                }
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
                val shop = ShopService.createShop(item.clone().apply {
                    amount = 1
                }.base64, 0, price, context.player.uniqueId)

                if (plugin.auxProtectHook) {
                    AuxProtectHook.logCreate(context.player, shop)
                }

                val chest = ChestShopEditState.getChest(context.player.uniqueId)
                if (chest != null) {
                    val updatedChest =
                        StaticShopChestService.updateChestShop(chest.chestUuid, shop.shopUuid)
                    if (updatedChest != null) {
                        ChestShopEditState.setChest(context.player.uniqueId, updatedChest)
                    }

                    if (plugin.hasFancyHolograms) {
                        chest.location?.let {
                            FancyHologramsHook.createAndOrDelete(chest.chestUuid, it, shop)
                        }
                    }
                }

                context.player.playSound(true) {
                    type(Sound.ENTITY_PLAYER_LEVELUP)
                }

                context.player.sendTr("shop.create.created")

                withContext(plugin.entityDispatcher(context.player)) {
                    context.player.closeInventory()
                    viewFrame.open(
                        editShopView::class.java,
                        context.player,
                        ImmutableMap.of("edit-shop", shop)
                    )
                }
            }
        }
        layoutSlot('B', backItem(viewer)).onClick { context ->
            context.playGeneralClickSound()
            context.player.closeInventory()

            val chest = ChestShopEditState.getChest(context.player.uniqueId)
            if (chest != null) {
                viewFrame.open(
                    shopChestSetupView::class.java,
                    context.player,
                    ImmutableMap.of("shop-chest", chest)
                )
            } else if (OwnShopState.isInOwn(context.player.uniqueId)) {
                viewFrame.open(ownShopsListView::class.java, context.player)
            } else {
                viewFrame.open(shopListView::class.java, context.player)
            }
        }
    }
}

private fun createItem(viewer: UUID, item: ItemStack, price: Double) =
    ViewIcon(ViewIconType.PLUS, ViewIconColor.GREEN).build {
        displayName {
            text(viewer, "shop.create.button.name")
        }

        buildLore {
            emptyLine()
            line {
                spacer("-")
                appendSpace()
                if (item.isEmpty) {
                    shopText(viewer, "shop.create.item-none")
                } else {
                    shopText(
                        viewer,
                        "shop.create.item",
                        "item" to Component.translatable(item.type.translationKey()).color(Colors.VARIABLE_VALUE)
                    )
                }
            }

            line {
                spacer("-")
                appendSpace()
                if (price <= 0) {
                    shopText(viewer, "shop.create.price-none")
                } else {
                    shopText(viewer, "shop.create.price", "price" to formatPriceNice(price))
                }
            }
        }
    }

private fun itemNotSet(viewer: UUID) = ViewIcon(ViewIconType.QUESTION_MARK, ViewIconColor.YELLOW).build {
    displayName {
        shopText(viewer, "shop.create.no-item-selected")
    }
}

/** The red back button of the shop menus. */
fun backItem(viewer: UUID) = ViewIcon(ViewIconType.RELOAD, ViewIconColor.RED).build {
    displayName {
        text(viewer, "shop.menu.back")
    }
}

/** The button that opens the price selection. */
fun pricePerItemItem(viewer: UUID) = ViewIcon(ViewIconType.BELL, ViewIconColor.YELLOW).build {
    displayName {
        shopText(viewer, "shop.menu.set-price")
    }
}
