package dev.slne.surf.shop.paper.menu

import dev.slne.surf.api.core.messages.Colors
import dev.slne.surf.api.paper.builder.buildItem
import dev.slne.surf.api.paper.builder.displayName
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIcon
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIconColor
import dev.slne.surf.api.paper.inventory.framework.view.icon.ViewIconType
import dev.slne.surf.shop.paper.util.formatPriceNice
import dev.slne.surf.shop.paper.util.shopText
import dev.slne.surf.shop.paper.util.tr
import dev.slne.surf.shop.paper.util.withBaseColor
import org.bukkit.Material
import java.util.*

/** Shows the price currently chosen in the price menus. */
fun priceValueItem(viewer: UUID, price: Double) = buildItem(Material.GOLD_INGOT) {
    displayName {
        shopText(viewer, "shop.price.value", "price" to formatPriceNice(price))
    }
}

val pricePlusOne = ViewIcon(ViewIconType.PLUS, ViewIconColor.GREEN).build {
    displayName { shopColored("+1") }
}

val pricePlusFifty = ViewIcon(ViewIconType.PLUS, ViewIconColor.GREEN).build {
    displayName { shopColored("+50") }
}

val priceMinusOne = ViewIcon(ViewIconType.MINUS, ViewIconColor.RED).build {
    displayName { shopColored("-1") }
}

val priceMinusFifty = ViewIcon(ViewIconType.MINUS, ViewIconColor.RED).build {
    displayName { shopColored("-50") }
}

/** The button that opens the dialog for a price typed in. */
fun ownPriceItem(viewer: UUID) = ViewIcon(ViewIconType.BELL, ViewIconColor.YELLOW).build {
    displayName { shopText(viewer, "shop.price.own") }
}

/** The button that takes over the chosen price; [success] shows it in the success colour, else the shop colour. */
fun applyPriceItem(viewer: UUID, success: Boolean) = ViewIcon(ViewIconType.CHECK, ViewIconColor.GREEN).build {
    displayName {
        if (success) {
            append(tr(viewer, "shop.price.apply").withBaseColor(Colors.SUCCESS))
        } else {
            shopText(viewer, "shop.price.apply")
        }
    }
}
