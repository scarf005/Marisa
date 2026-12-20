package marisa

import com.megacrit.cardcrawl.cards.AbstractCard
import com.megacrit.cardcrawl.cards.AbstractCard.CardTarget
import com.megacrit.cardcrawl.cards.DamageInfo
import com.megacrit.cardcrawl.dungeons.AbstractDungeon
import com.megacrit.cardcrawl.monsters.AbstractMonster
import com.megacrit.cardcrawl.monsters.beyond.AwakenedOne
import com.megacrit.cardcrawl.relics.JuzuBracelet
import com.megacrit.cardcrawl.ui.panels.EnergyPanel
import marisa.cards.Defend_MRS
import marisa.cards.Strike_MRS
import marisa.monsters.Orin
import marisa.testing.Combat
import marisa.testing.Game
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * While the last enemy changes form, the game lets the player play cards that need no target,
 * but `getRandomMonster` finds no enemy to hit.
 */
class HalfDeadTest {
    /** Plays a copy of [prototype] and returns what it threw, if anything. */
    private fun play(prototype: AbstractCard, upgraded: Boolean, enemy: () -> AbstractMonster): Throwable? {
        // A card that threw can leave its screen open for the next fight.
        AbstractDungeon.isScreenUp = false
        val combat = Combat { listOf(enemy()) }
        val player = combat.player
        combat.resolve()
        combat.monster.damage(DamageInfo(player, 9999, DamageInfo.DamageType.THORNS))
        combat.resolve()
        assertTrue(combat.monster.halfDead)

        // Cards to exhaust, relics for Collecting Quirk and an Attack for Blaze Away.
        repeat(4) { player.hand.addToTop(Defend_MRS()) }
        repeat(4) { player.drawPile.addToTop(Strike_MRS()) }
        repeat(8) { player.relics.add(JuzuBracelet()) }
        AbstractDungeon.actionManager.cardsPlayedThisTurn.add(Strike_MRS())
        EnergyPanel.totalCount = 5
        val card = prototype.makeCopy().apply { if (upgraded) upgrade() }
        return runCatching { combat.play(card, null) }.exceptionOrNull()
    }

    private fun crashes(enemy: () -> AbstractMonster): List<String> {
        Game.init()
        val cards = MarisaContinued.cards().filter { it.target !in setOf(CardTarget.ENEMY, CardTarget.SELF_AND_ENEMY) }
        assertTrue(cards.isNotEmpty())
        return cards.flatMap { card ->
            listOf(false, true).mapNotNull { upgraded ->
                play(card, upgraded, enemy)?.let { "${card.cardID}${if (upgraded) "+" else ""}: $it" }
            }
        }
    }

    @Test
    fun `every card without a target can be played while Awakened One changes form`() =
        assertEquals(emptyList(), crashes { AwakenedOne(0f, 0f) })

    @Test
    fun `every card without a target can be played while Orin changes form`() = assertEquals(emptyList(), crashes(::Orin))
}
