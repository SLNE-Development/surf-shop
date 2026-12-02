package dev.slne.surf.shop.paper.util

import dev.slne.surf.api.core.messages.builder.SurfComponentBuilder
import dev.slne.surf.core.api.i18n.SurfTranslationsApi
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import org.bukkit.entity.Player
import java.util.*

/** The yellow of the shop menus (texts without a colour tag of their own get it, see [shopColored]). */
val SHOP_COLOR: TextColor = TextColor.color(252, 233, 121)

/** The text [key] (namespace `shop`) in the language of this player. */
fun Player.tr(key: String, vararg placeholders: Pair<String, Any?>): Component =
    SurfTranslationsApi.translate(this, key, *placeholders)

/** The text [key] in the language of the player [viewer], for items built ahead of rendering. */
fun tr(viewer: UUID, key: String, vararg placeholders: Pair<String, Any?>): Component =
    SurfTranslationsApi.translate(viewer, key, *placeholders)

/** Sends the text [key] to this player in their language. */
fun Player.sendTr(key: String, vararg placeholders: Pair<String, Any?>) =
    SurfTranslationsApi.sendTranslated(this, key, *placeholders)

/** This text with the shop colour on every part that has no colour of its own. */
fun Component.shopColored(): Component = withBaseColor(SHOP_COLOR)

/** This text in white on every part that has no colour of its own. */
fun Component.whiteBase(): Component = withBaseColor(NamedTextColor.WHITE)

fun Component.withBaseColor(color: TextColor): Component = Component.text().color(color).append(this).build()

/** Appends the text [key] for [viewer] in the shop colour. */
fun SurfComponentBuilder.shopText(viewer: UUID, key: String, vararg placeholders: Pair<String, Any?>) =
    append(tr(viewer, key, *placeholders).shopColored())

/** Appends the text [key] for [viewer] as written (colours from its tags). */
fun SurfComponentBuilder.text(viewer: UUID, key: String, vararg placeholders: Pair<String, Any?>) =
    append(tr(viewer, key, *placeholders))
