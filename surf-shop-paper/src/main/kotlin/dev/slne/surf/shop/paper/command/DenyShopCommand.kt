package dev.slne.surf.shop.paper.command

import dev.jorel.commandapi.kotlindsl.commandTree
import dev.jorel.commandapi.kotlindsl.playerExecutor
import dev.slne.surf.core.api.i18n.SurfTranslationsApi
import dev.slne.surf.shop.core.paper.util.denyShopKey
import dev.slne.surf.shop.paper.permission.PermissionRegistry
import org.bukkit.persistence.PersistentDataType

fun denyShopCommand() = commandTree("denyshop") {
    withPermission(PermissionRegistry.SHOP_DENY_SHOP_COMMAND)
    playerExecutor { player, _ ->
        val item = player.inventory.itemInMainHand

        if (item.isEmpty) {
            SurfTranslationsApi.sendTranslated(player, "shop.deny.no-item")
            return@playerExecutor
        }

        val isDenied = item.persistentDataContainer.has(denyShopKey)

        if (isDenied) {
            item.editPersistentDataContainer {
                it.remove(denyShopKey)
            }
            SurfTranslationsApi.sendTranslated(player, "shop.deny.allowed")
        } else {
            item.editPersistentDataContainer {
                it.set(denyShopKey, PersistentDataType.BOOLEAN, true)
            }
            SurfTranslationsApi.sendTranslated(player, "shop.deny.denied")
        }
    }
}
