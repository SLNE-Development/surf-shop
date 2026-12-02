package dev.slne.surf.shop.paper.menu.edit.storage

import com.google.common.collect.ImmutableMap
import dev.slne.surf.api.paper.builder.buildLore
import dev.slne.surf.api.paper.builder.displayName
import dev.slne.surf.api.paper.inventory.framework.view.*
import dev.slne.surf.api.paper.inventory.framework.view.container.dsl.blockRow
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIcon
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIconColor
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIconType
import dev.slne.surf.api.paper.inventory.framework.viewFrame
import dev.slne.surf.shop.api.shop.Shop
import dev.slne.surf.api.paper.inventory.framework.view.state.initialState
import dev.slne.surf.api.paper.inventory.framework.view.state.get
import dev.slne.surf.shop.paper.menu.*
import dev.slne.surf.shop.paper.menu.edit.editShopView
import dev.slne.surf.shop.paper.util.sendTr
import dev.slne.surf.shop.paper.util.text
import java.util.*

val itemStorageView: AbstractSurfView = surfView("Item Lager") {
    val shopState = initialState<Shop>("edit-shop")

    settings {
        rows(3)
        navigateBackOnOutsideClick(false)
    }

    containerDefaults {
        blockRow(1)
        blockRow(3)
    }

    onInit {
        layout("         ", "   A C   ", "B        ")
    }

    onOpen {
        translatedTitle("shop.menu.storage.title")
    }

    onFirstRender {
        val viewer = player.uniqueId
        val lockedStorageItem = lockedStorageItem(viewer)

        layoutSlot('B', backItem(viewer)).onClick { context ->
            context.playGeneralClickSound()
            context.player.closeInventory()

            viewFrame.open(
                editShopView::class.java,
                context.player,
                ImmutableMap.of("edit-shop", shopState.get(this))
            )
        }

        layoutSlot('A', lockedStorageItem).displayIf { context ->
            !context.player.canEditShopStorageFromCurrentView()
        }

        layoutSlot('A', insertItemsItem(viewer)).displayIf { context ->
            context.player.canEditShopStorageFromCurrentView()
        }.onClick { context ->
            context.playGeneralClickSound()
            if (!context.player.canEditShopStorageFromCurrentView()) {
                context.player.sendTr("shop.edit.storage-only-at-spawn")
                context.player.playNoSound()
                return@onClick
            }

            context.openForPlayer(
                itemStorageInsertView::class.java,
                ImmutableMap.of(
                    "edit-shop", shopState.get(this)
                )
            )
        }

        layoutSlot('C', lockedStorageItem).displayIf { context ->
            !context.player.canEditShopStorageFromCurrentView()
        }

        layoutSlot('C', removeItemsNotAvailable(viewer)).displayIf { context ->
            ChestShopEditState.getChest(context.player.uniqueId) != null
        }

        layoutSlot('C', removeItemsItem(viewer)).displayIf { context ->
            ChestShopEditState.getChest(context.player.uniqueId) == null && context.player.canEditShopStorageFromCurrentView()
        }.onClick { context ->
            context.playGeneralClickSound()
            if (!context.player.canEditShopStorageFromCurrentView()) {
                context.player.sendTr("shop.edit.storage-only-at-spawn")
                context.player.playNoSound()
                return@onClick
            }

            context.openForPlayer(
                itemStorageRemoveView::class.java,
                ImmutableMap.of(
                    "edit-shop", shopState.get(this),
                    "edit-amount", 0
                )
            )
        }
    }
}

private fun insertItemsItem(viewer: UUID) = ViewIcon(ViewIconType.PLUS, ViewIconColor.GREEN).build {
    displayName {
        text(viewer, "shop.storage.insert.name")
    }
}

private fun removeItemsItem(viewer: UUID) = ViewIcon(ViewIconType.MINUS, ViewIconColor.RED).build {
    displayName {
        text(viewer, "shop.storage.remove.name")
    }
}

private fun removeItemsNotAvailable(viewer: UUID) = ViewIcon(ViewIconType.CROSS, ViewIconColor.RED).build {
    displayName {
        text(viewer, "shop.storage.remove.name")
    }

    buildLore {
        emptyLine()
        line {
            text(viewer, "shop.storage.remove.not-in-chest")
        }
    }
}

private fun lockedStorageItem(viewer: UUID) = ViewIcon(ViewIconType.CROSS, ViewIconColor.RED).build {
    displayName {
        text(viewer, "shop.storage.locked.name")
    }

    buildLore {
        emptyLine()
        line {
            text(viewer, "shop.storage.locked.lore")
        }
    }
}
