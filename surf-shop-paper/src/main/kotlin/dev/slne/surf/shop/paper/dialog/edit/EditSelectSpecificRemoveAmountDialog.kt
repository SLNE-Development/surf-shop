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
import dev.slne.surf.shop.paper.menu.edit.storage.itemStorageRemoveView
import dev.slne.surf.shop.paper.plugin
import dev.slne.surf.shop.paper.util.shopColored
import dev.slne.surf.shop.paper.util.tr
import org.bukkit.entity.Player

@Suppress("UnstableApiUsage")
fun createEditSpecificRemoveAmountPriceDialog(
    viewer: Player,
    shop: Shop
) = dialog {
    base {
        title { append(viewer.tr("shop.dialog.amount.title").shopColored()) }
        body {
            plainMessage {
                append(viewer.tr("shop.dialog.amount.body"))
            }

            input {
                text("amount") {
                    label { append(viewer.tr("shop.dialog.amount.input").shopColored()) }
                    width(300)
                    initial(if (shop.storedItemCount > 64) "64" else shop.storedItemCount.toString())
                    maxLength(5)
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
                            itemStorageRemoveView::class.java, player, ImmutableMap.of(
                                "edit-shop", shop,
                                "edit-amount", 0
                            )
                        )
                    }
                }
            }, actionButton {
                label { append(viewer.tr("shop.dialog.confirm")) }
                tooltip { append(viewer.tr("shop.dialog.amount.confirm-hover")) }
                width(200)

                action {
                    customPlayerClick { response, player ->
                        val amount = response.getText("amount")?.trim()?.toIntOrNull() ?: 0


                        plugin.launch(plugin.entityDispatcher(player)) {
                            player.closeDialog()

                            viewFrame.open(
                                itemStorageRemoveView::class.java, player, ImmutableMap.of(
                                    "edit-shop", shop,
                                    "edit-amount", amount
                                )
                            )
                        }
                    }
                }
            })
        }
    }
}
