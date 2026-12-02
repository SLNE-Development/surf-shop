package dev.slne.surf.shop.paper.dialog.edit

import com.github.shynixn.mccoroutine.folia.entityDispatcher
import com.github.shynixn.mccoroutine.folia.launch
import com.google.common.collect.ImmutableMap
import dev.slne.surf.api.paper.dialog.base
import dev.slne.surf.api.paper.dialog.builder.actionButton
import dev.slne.surf.api.paper.dialog.dialog
import dev.slne.surf.api.paper.dialog.type
import dev.slne.surf.api.paper.inventory.framework.viewFrame
import dev.slne.surf.shop.api.shop.Shop
import dev.slne.surf.shop.core.common.util.ShopPriceRules
import dev.slne.surf.shop.paper.menu.edit.editShopView
import dev.slne.surf.shop.paper.plugin
import dev.slne.surf.shop.paper.util.sendInvalidPriceMessage
import dev.slne.surf.shop.paper.util.shopColored
import dev.slne.surf.shop.paper.util.tr
import org.bukkit.entity.Player

@Suppress("UnstableApiUsage")
fun createEditSpecificPriceDialog(
    viewer: Player,
    shop: Shop
) = dialog {
    base {
        title { append(viewer.tr("shop.dialog.price.edit-title").shopColored()) }
        body {
            plainMessage {
                append(viewer.tr("shop.dialog.price.edit-body"))
            }

            input {
                text("price") {
                    label { append(viewer.tr("shop.dialog.price.input").shopColored()) }
                    width(300)
                    initial(ShopPriceRules.formatPriceInput(shop.pricePerItem))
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
                            editShopView::class.java, player, ImmutableMap.of(
                                "edit-shop", shop,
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
                                editShopView::class.java, player, ImmutableMap.of(
                                    "edit-shop", shop.copy(pricePerItem = price)
                                )
                            )
                        }
                    }
                }
            })
        }
    }
}
