package dev.slne.surf.shop.paper.menu.buy

import com.github.shynixn.mccoroutine.folia.launch
import dev.slne.surf.api.core.font.toSmallCaps
import dev.slne.surf.api.core.messages.adventure.buildText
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
import dev.slne.surf.api.paper.inventory.framework.viewFrame
import dev.slne.surf.shop.api.deal.Deal
import dev.slne.surf.shop.api.shop.Shop
import dev.slne.surf.shop.core.common.service.DealService
import dev.slne.surf.shop.core.common.util.ShopPriceRules
import dev.slne.surf.shop.core.common.util.logger
import dev.slne.surf.shop.core.paper.util.item
import dev.slne.surf.shop.core.paper.util.runOnOwningThread
import dev.slne.surf.shop.core.paper.util.sellerName
import dev.slne.surf.shop.core.paper.util.updatedShop
import dev.slne.surf.shop.paper.menu.*
import dev.slne.surf.shop.paper.plugin
import dev.slne.surf.shop.paper.util.*
import kotlinx.coroutines.CancellationException
import java.util.logging.Level
import me.devnatan.inventoryframework.context.RenderContext
import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.entity.Player


val buyShopItemView: AbstractSurfView = surfView("Items Kaufen") {
    val shopState = initialState<Shop>("buy-shop")
    val amountState = mutableState(1)

    settings {
        rows(3)
        cancelAllInteractions()
        navigateBackOnOutsideClick(false)
    }

    containerDefaults {
        blockRow(1)
        blockRow(2)
        blockRow(3)
    }

    onInit {
        layout("         ", "    I C  ", "B        ")
    }

    onOpen {
        translatedTitle("shop.menu.buy.title")
    }

    onFirstRender {
        val viewer = player.uniqueId

        fun entry(key: String, vararg placeholders: Pair<String, Any?>) = buildText {
            spacer("-")
            appendSpace()
            shopText(viewer, key, *placeholders)
        }

        layoutSlot('I')
            .renderWith {
                val initialShop = shopState[this@onFirstRender]
                val shop = initialShop.updatedShop ?: initialShop
                val amount = amountState[this@onFirstRender]

                shop.item.clone().apply {
                    val oldLore = lore()?.toMutableList() ?: mutableListOf()
                    val newEntries = mutableListOf<Component>()

                    newEntries.add(Component.empty())
                    newEntries.add(buildText { shopText(viewer, "shop.buy.shop-info") })

                    newEntries.add(entry("shop.buy.unit-price", "price" to shop.pricePerItem.toString()))

                    newEntries.add(
                        if (shop.storedItemCount > 0) entry("shop.item.stock", "count" to shop.storedItemCount)
                        else entry("shop.item.sold-out")
                    )

                    newEntries.add(entry("shop.item.seller", "seller" to shop.sellerName))

                    newEntries.add(Component.empty())

                    newEntries.add(buildText { shopText(viewer, "shop.buy.purchase-info") })

                    newEntries.add(entry("shop.buy.amount", "amount" to amount))

                    newEntries.add(
                        entry(
                            "shop.buy.total",
                            "price" to formatPriceNice(ShopPriceRules.totalPrice(shop.pricePerItem, amount))
                        )
                    )

                    newEntries.add(Component.empty())
                    newEntries.add(buildText { shopText(viewer, "shop.buy.amount-title") })

                    newEntries.add(buildText {
                        appendBlob()
                        displayKey("key.mouse.left")
                        darkSpacer(":")
                        variableValue(" +1".toSmallCaps())
                    })
                    newEntries.add(buildText {
                        appendBlob()
                        displayKey("key.mouse.left")
                        spacer(" + ")
                        white("Shift")
                        darkSpacer(":")
                        variableValue(" +64".toSmallCaps())
                    })
                    newEntries.add(buildText {
                        appendBlob()
                        displayKey("key.mouse.right")
                        darkSpacer(":")
                        variableValue(" -1".toSmallCaps())
                    })
                    newEntries.add(buildText {
                        appendBlob()
                        displayKey("key.mouse.right")
                        spacer(" + ")
                        white("Shift")
                        darkSpacer(":")
                        variableValue(" -64".toSmallCaps())
                    })

                    lore(oldLore + newEntries)
                }
            }
            .onClick { context ->
                context.playGeneralClickSound()

                if (!context.player.canUseShopTransactionsFromCurrentView()) {
                    context.player.sendTr("shop.buy.view-only")
                    context.player.playNoSound()
                    return@onClick
                }

                val currentShop = shopState[context].updatedShop ?: run {
                    context.player.sendTr("shop.buy.shop-gone")

                    context.player.playNoSound()
                    if (StaticShopState.isInStaticShop(context.player.uniqueId)) {
                        StaticShopState.setInStaticShop(context.player.uniqueId, false)
                        context.player.closeInventory()
                    } else if (OwnShopState.isInOwn(context.player.uniqueId)) {
                        context.openForPlayer(ownShopsListView::class.java)
                    } else {
                        context.openForPlayer(shopListView::class.java)
                    }
                    return@onClick
                }

                val stock = currentShop.storedItemCount

                if (stock <= 0) {
                    context.player.sendTr("shop.buy.sold-out")
                    context.player.playNoSound()
                    context.update()
                    return@onClick
                }

                val delta = when {
                    context.isShiftLeftClick -> 64
                    context.isShiftRightClick -> -64
                    context.isLeftClick -> 1
                    context.isRightClick -> -1
                    else -> return@onClick
                }

                val current = amountState[context].coerceAtMost(stock)
                val newAmount = current + delta

                when {
                    newAmount < 1 -> {
                        context.player.sendTr("shop.buy.amount-too-low")
                        context.player.playNoSound()
                        amountState[context] = current
                    }

                    newAmount > stock -> {
                        context.player.sendTr("shop.buy.not-enough-stock-available", "stock" to stock)
                        context.player.playNoSound()
                        amountState[context] = current
                    }

                    else -> amountState[context] = newAmount
                }

                context.update()
            }

        this.layoutSlot('C')
            .renderWith {
                ViewIcon(ViewIconType.CHECK, ViewIconColor.GREEN).build {
                    displayName {
                        text(viewer, "shop.buy.button.name")
                    }

                    buildLore {
                        emptyLine()
                        line {
                            appendBlob()
                            text(viewer, "shop.buy.button.lore")
                        }

                        emptyLine()
                        line {
                            spacer("-")
                            appendSpace()
                            shopText(viewer, "shop.buy.amount", "amount" to amountState[this@onFirstRender])
                        }

                        line {
                            spacer("-")
                            appendSpace()
                            shopText(
                                viewer,
                                "shop.buy.total",
                                "price" to formatPriceNice(
                                    ShopPriceRules.totalPrice(
                                        shopState[this@onFirstRender].pricePerItem,
                                        amountState[this@onFirstRender]
                                    )
                                )
                            )
                        }
                    }
                }
            }
            .onClick { context ->
                context.playGeneralClickSound()

                if (!context.player.canUseShopTransactionsFromCurrentView()) {
                    context.player.sendTr("shop.buy.view-only")
                    context.player.playNoSound()
                    return@onClick
                }

                val shop = shopState[context].updatedShop ?: run {
                    context.player.sendTr("shop.buy.shop-gone")

                    context.player.playNoSound()
                    if (StaticShopState.isInStaticShop(context.player.uniqueId)) {
                        StaticShopState.setInStaticShop(context.player.uniqueId, false)
                        context.player.closeInventory()
                    } else if (OwnShopState.isInOwn(context.player.uniqueId)) {
                        context.openForPlayer(ownShopsListView::class.java)
                    } else {
                        context.openForPlayer(shopListView::class.java)
                    }
                    return@onClick
                }

                val amount = amountState[context]

                if (shop.isBlocked) {
                    context.player.sendTr("shop.buy.blocked")

                    context.player.playNoSound()
                    return@onClick
                }

                if (shop.storedItemCount < amount) {
                    context.player.sendTr("shop.buy.not-enough-stock")

                    context.player.playNoSound()
                    return@onClick
                }

                // The shop this view was opened with is the quote; refuse if the price changed since.
                val quotedShop = shopState[context]
                if (quotedShop.pricePerItem != shop.pricePerItem) {
                    context.player.sendTr("shop.buy.price-changed")

                    context.player.playNoSound()
                    openListView(this@onFirstRender)
                    return@onClick
                }

                if (!ShopPriceRules.isAllowedTotal(ShopPriceRules.totalPrice(shop.pricePerItem, amount))) {
                    context.player.sendTr("shop.buy.total-too-high")

                    context.player.playNoSound()
                    return@onClick
                }

                context.player.closeInventory()


                plugin.launch {
                    val player = context.player
                    val result = try {
                        DealService.buy(player.uniqueId, quotedShop, amount)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        logger.log(
                            Level.SEVERE,
                            "Purchase by ${player.uniqueId} in shop ${shop.shopUuid} failed unexpectedly",
                            e
                        )
                        Deal.DealResult.TransactionFailed
                    }

                    player.sendBuyResult(result, quotedShop)
                    if (result is Deal.DealResult.Success) notifySeller(player.name, quotedShop, result.deal.amount)

                    player.runOnOwningThread(plugin) {
                        if (result !is Deal.DealResult.Success) player.playNoSound()
                        openListView(this@onFirstRender)
                    }
                }
            }
        this.layoutSlot('B', ViewIcon(ViewIconType.RELOAD, ViewIconColor.RED).build {
            displayName {
                text(viewer, "shop.menu.cancel")
            }
        }).onClick { context ->
            context.playGeneralClickSound()
            if (StaticShopState.isInStaticShop(context.player.uniqueId)) {
                StaticShopState.setInStaticShop(context.player.uniqueId, false)
                context.player.closeInventory()
            } else if (OwnShopState.isInOwn(context.player.uniqueId)) {
                context.openForPlayer(ownShopsListView::class.java)
            } else {
                context.openForPlayer(shopListView::class.java)
            }
        }
    }
}

/** Returns the player to the shop list they came from. Must run on the player's thread. */
private fun openListView(context: RenderContext) {
    if (StaticShopState.isInStaticShop(context.player.uniqueId)) {
        StaticShopState.setInStaticShop(context.player.uniqueId, false)
        context.player.closeInventory()
    } else if (OwnShopState.isInOwn(context.player.uniqueId)) {
        viewFrame.open(ownShopsListView::class.java, context.player)
    } else {
        viewFrame.open(shopListView::class.java, context.player)
    }
}

private fun Player.sendBuyResult(result: Deal.DealResult, quotedShop: Shop) = when (result) {
    is Deal.DealResult.Success -> sendTr(
        "shop.buy.success",
        "amount" to result.deal.amount,
        "price" to formatPriceNice(ShopPriceRules.totalPrice(quotedShop.pricePerItem, result.deal.amount))
    )

    Deal.DealResult.InsufficientStock -> sendTr("shop.buy.not-enough-stock")
    Deal.DealResult.SelfInsufficientFounds,
    Deal.DealResult.OtherInsufficientFounds -> sendTr("shop.buy.insufficient-funds")

    Deal.DealResult.ShopBlocked -> sendTr("shop.buy.blocked")
    Deal.DealResult.ShopDeleted -> sendTr("shop.buy.shop-gone")
    Deal.DealResult.TransactionFailed -> sendTr("shop.buy.transaction-failed")
    Deal.DealResult.PlayerNotFound -> sendTr("shop.buy.player-not-found")
}

private fun notifySeller(buyerName: String, shop: Shop, amount: Int) {
    val seller = Bukkit.getPlayer(shop.seller) ?: return
    val item = buildText {
        if (amount > 1) {
            variableValue("${amount}x ")
        }
        append(shop.item.displayName())
        hoverEvent(shop.item.asHoverEvent())
    }

    seller.sendTr(
        "shop.buy.seller-notify",
        "buyer" to buyerName,
        "item" to item,
        "price" to formatPriceNice(ShopPriceRules.totalPrice(shop.pricePerItem, amount))
    )
}
