package dev.slne.surf.shop.paper.dialog.create

import com.github.shynixn.mccoroutine.folia.entityDispatcher
import com.github.shynixn.mccoroutine.folia.launch
import com.google.common.collect.ImmutableMap
import dev.slne.surf.api.paper.dialog.base
import dev.slne.surf.api.paper.dialog.builder.actionButton
import dev.slne.surf.api.paper.dialog.dialog
import dev.slne.surf.api.paper.dialog.type
import dev.slne.surf.api.paper.inventory.framework.viewFrame
import dev.slne.surf.shop.core.common.util.ShopPriceRules
import dev.slne.surf.shop.paper.menu.createShopView
import dev.slne.surf.shop.paper.plugin
import dev.slne.surf.shop.paper.util.sendInvalidPriceMessage
import dev.slne.surf.shop.paper.util.shopColored
import dev.slne.surf.shop.paper.util.tr
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack

@Suppress("UnstableApiUsage")
fun createSpecificPriceDialog(
    viewer: Player,
    itemStack: ItemStack,
    initialPrice: Double
) = dialog {
    base {
        title { append(viewer.tr("shop.dialog.price.create-title").shopColored()) }
        body {
            plainMessage {
                append(viewer.tr("shop.dialog.price.create-body"))
            }

            input {
                text("price") {
                    label { append(viewer.tr("shop.dialog.price.input").shopColored()) }
                    width(300)
                    initial(ShopPriceRules.formatPriceInput(initialPrice))
                    maxLength(64)
                }
            }
        }

        type {
            confirmation(actionButton {
                label { append(viewer.tr("shop.dialog.cancel")) }
                tooltip { append(viewer.tr("shop.dialog.cancel-hover")) }
                width(200)

                action {
                    customPlayerClick { _, player ->
                        player.closeDialog()
                        viewFrame.open(
                            createShopView::class.java, player, ImmutableMap.of(
                                "create-item", itemStack,
                                "create-price", initialPrice
                            )
                        )
                    }
                }
            }, actionButton {
                label { append(viewer.tr("shop.dialog.confirm")) }
                tooltip { append(viewer.tr("shop.dialog.price.confirm-hover")) }
                width(200)

                action {
                    customPlayerClick { response, player ->
                        val price = ShopPriceRules.parsePriceInput(response.getText("price"))

                        if (price == null) {
                            player.sendInvalidPriceMessage()
                            return@customPlayerClick
                        }

                        plugin.launch(plugin.entityDispatcher(player)) {
                            player.closeDialog()

                            viewFrame.open(
                                createShopView::class.java, player, ImmutableMap.of(
                                    "create-item", itemStack,
                                    "create-price", price
                                )
                            )
                        }
                    }
                }
            })
        }
    }
}
