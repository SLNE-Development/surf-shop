package dev.slne.surf.shop.paper.chest

import com.google.common.collect.ImmutableMap
import dev.slne.surf.api.core.messages.adventure.buildText
import dev.slne.surf.api.paper.builder.buildItem
import dev.slne.surf.api.paper.builder.buildLore
import dev.slne.surf.api.paper.builder.displayName
import dev.slne.surf.api.paper.inventory.framework.view.*
import dev.slne.surf.api.paper.inventory.framework.view.container.dsl.blockRow
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIcon
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIconColor
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIconType
import dev.slne.surf.api.paper.inventory.framework.view.state.get
import dev.slne.surf.api.paper.inventory.framework.view.state.initialState
import dev.slne.surf.shop.api.shop.Shop
import dev.slne.surf.shop.api.shopchest.StaticShopChest
import dev.slne.surf.shop.core.common.service.ShopService
import dev.slne.surf.shop.core.paper.util.item
import dev.slne.surf.shop.paper.menu.createShopView
import dev.slne.surf.shop.paper.menu.edit.editShopView
import dev.slne.surf.shop.paper.menu.playGeneralClickSound
import dev.slne.surf.shop.paper.menu.translatedTitle
import dev.slne.surf.shop.paper.util.formatPriceNice
import dev.slne.surf.shop.paper.util.shopText
import dev.slne.surf.shop.paper.util.text
import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.inventory.ItemStack
import java.util.*

val shopChestSetupView: AbstractSurfView = surfView("Shop Chest") {
    val chestState = initialState<StaticShopChest>("shop-chest")

    settings {
        rows(3)
        navigateBackOnOutsideClick(false)
    }

    containerDefaults {
        blockRow(1)

        blockRow(3)
    }

    onOpen {
        translatedTitle("shop.menu.chest-setup.title")
    }

    onFirstRender {
        val viewer = player.uniqueId
        val chest = chestState[this]

        slot(2, 3, createNewShopItem(viewer)).onClick { context ->
            context.playGeneralClickSound()
            context.openForPlayer(
                createShopView::class.java,
                ImmutableMap.of(
                    "create-item", ItemStack.empty(),
                    "create-price", 0.0
                )
            )
        }

        slot(2, 5, selectShopItem(viewer)).onClick { context ->
            context.playGeneralClickSound()
            context.openForPlayer(
                shopChestSelectShopView::class.java,
                ImmutableMap.of("shop-chest", chest)
            )
        }

        val currentShop = chest.shopUuid?.let { ShopService.getShop(it) }

        if (currentShop != null) {
            slot(2, 7, currentShopItem(viewer, currentShop)).onClick { context ->
                context.playGeneralClickSound()
                context.openForPlayer(
                    editShopView::class.java,
                    ImmutableMap.of("edit-shop", currentShop)
                )
            }
        } else {
            slot(2, 7, noShopSetItem(viewer))
        }
    }
}

private fun createNewShopItem(viewer: UUID) = ViewIcon(ViewIconType.PLUS, ViewIconColor.GREEN).build {
    displayName {
        shopText(viewer, "shop.chest.create.name")
    }

    buildLore {
        emptyLine()
        line {
            text(viewer, "shop.chest.create.lore-1")
        }
        line {
            text(viewer, "shop.chest.create.lore-2")
        }
    }
}

private fun selectShopItem(viewer: UUID) = buildItem(Material.COMPASS) {
    displayName {
        shopText(viewer, "shop.chest.select.name")
    }

    buildLore {
        emptyLine()
        line {
            text(viewer, "shop.chest.select.lore-1")
        }
        line {
            text(viewer, "shop.chest.select.lore-2")
        }
    }
}

private fun currentShopItem(viewer: UUID, shop: Shop) = shop.item.clone().apply {
    amount = 1
    displayName {
        shopText(viewer, "shop.chest.current.name")
    }

    val oldLore = lore()?.toMutableList() ?: mutableListOf()
    val newEntries = mutableListOf<Component>()

    newEntries.add(Component.empty())
    newEntries.add(buildText {
        spacer("-")
        appendSpace()
        shopText(viewer, "shop.item.price", "price" to formatPriceNice(shop.pricePerItem))
    })
    newEntries.add(buildText {
        spacer("-")
        appendSpace()
        if (shop.storedItemCount > 0) {
            shopText(viewer, "shop.item.stock", "count" to shop.storedItemCount)
        } else {
            shopText(viewer, "shop.item.sold-out")
        }
    })
    newEntries.add(Component.empty())
    newEntries.add(buildText {
        text(viewer, "shop.item.hint.edit")
    })

    lore(oldLore + newEntries)
}

private fun noShopSetItem(viewer: UUID) = ViewIcon(ViewIconType.QUESTION_MARK, ViewIconColor.YELLOW).build {
    displayName {
        shopText(viewer, "shop.chest.none.name")
    }

    buildLore {
        emptyLine()
        line {
            text(viewer, "shop.chest.none.lore-1")
        }
        line {
            text(viewer, "shop.chest.none.lore-2")
        }
    }
}
