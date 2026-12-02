package dev.slne.surf.shop.paper.chest

import dev.slne.surf.api.paper.builder.buildItem
import dev.slne.surf.api.paper.builder.buildLore
import dev.slne.surf.api.paper.builder.displayName
import dev.slne.surf.core.api.i18n.SurfTranslationsApi
import dev.slne.surf.shop.paper.plugin
import dev.slne.surf.shop.paper.util.shopColored
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.RecipeChoice
import org.bukkit.inventory.ShapedRecipe
import org.bukkit.persistence.PersistentDataType

object ShopChestRecipe {
    val SHOP_CHEST_KEY = NamespacedKey(plugin, "shop_chest")

    /**
     * The language of the shop chest item. The item is one shared stack (recipe result, dropped and
     * kept in inventories), so it has no viewer; it carries the German texts.
     */
    private const val ITEM_LANGUAGE = "de"

    val shopChestItem: ItemStack = buildItem(Material.CHEST) {
        displayName {
            append(SurfTranslationsApi.translate(ITEM_LANGUAGE, "shop.chest.item.name").shopColored())
        }

        buildLore {
            emptyLine()
            line {
                append(SurfTranslationsApi.translate(ITEM_LANGUAGE, "shop.chest.item.lore-1"))
            }
            line {
                append(SurfTranslationsApi.translate(ITEM_LANGUAGE, "shop.chest.item.lore-2"))
            }
        }

        editMeta {
            it.persistentDataContainer.set(SHOP_CHEST_KEY, PersistentDataType.BOOLEAN, true)
        }
    }

    fun createRecipe(): ShapedRecipe {
        val recipe = ShapedRecipe(SHOP_CHEST_KEY, shopChestItem)
        recipe.shape(" B ", "BCB", " B ")
        recipe.setIngredient('B', RecipeChoice.MaterialChoice(Material.GOLD_INGOT))
        recipe.setIngredient('C', RecipeChoice.MaterialChoice(Material.CHEST))
        return recipe
    }

    fun isShopChest(item: ItemStack): Boolean {
        if (item.type != Material.CHEST) return false
        val meta = item.itemMeta ?: return false
        return meta.persistentDataContainer.getOrDefault(
            SHOP_CHEST_KEY,
            PersistentDataType.BOOLEAN,
            false
        )
    }
}
