package marisa.cards

import com.megacrit.cardcrawl.cards.AbstractCard
import marisa.MarisaContinued
import marisa.testing.Combat
import marisa.testing.Game
import kotlin.test.Test
import kotlin.test.assertEquals

class PreviewTest {
    private fun Combat.statusIds() =
        listOf(player.hand, player.drawPile, player.discardPile).flatMap { it.group }
            .filter { it.type == AbstractCard.CardType.STATUS }.map { it.cardID }

    @Test
    fun `previews each status card that a played card adds`() {
        Game.init()
        // Mana Rampage plays random Attacks, whose status cards it cannot preview.
        val cards = MarisaContinued.cards().filter { it.type != AbstractCard.CardType.STATUS && it !is ManaRampage }
        val missing = cards.sortedBy { it.cardID }.mapNotNull { prototype ->
            val combat = Combat()
            val card = prototype.makeCopy()
            combat.play(card)
            val added = combat.statusIds().distinct()
            card.cardID.takeIf { added.isNotEmpty() && card.cardsToPreview?.cardID !in added }
        }
        assertEquals(emptyList(), missing)
    }
}
