package marisa.cards

import com.megacrit.cardcrawl.cards.AbstractCard
import com.megacrit.cardcrawl.monsters.exordium.Cultist
import com.megacrit.cardcrawl.powers.VulnerablePower
import com.megacrit.cardcrawl.relics.Courier
import com.megacrit.cardcrawl.relics.JuzuBracelet
import com.megacrit.cardcrawl.relics.MembershipCard
import com.megacrit.cardcrawl.relics.SmilingMask
import marisa.testing.Combat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Cards that hit random enemies, played without a target as the game plays an all-enemy card. */
class RandomHitsTest {
    private fun damageTo(vulnerable: Boolean, card: () -> AbstractCard): Int {
        val combat = Combat()
        combat.player.relics.addAll(listOf(Courier(), MembershipCard(), SmilingMask(), JuzuBracelet()))
        if (vulnerable) combat.apply(VulnerablePower(combat.monster, 2, false))
        val hp = combat.monster.currentHealth
        combat.play(card(), null)
        return hp - combat.monster.currentHealth
    }

    @Test
    fun `Collecting Quirk deals 13 instead of 9 to a Vulnerable enemy`() {
        assertEquals(9, damageTo(false, ::CollectingQuirk))
        assertEquals(13, damageTo(true, ::CollectingQuirk))
    }

    @Test
    fun `Unstable Bomb deals more to a Vulnerable enemy with the same rolls`() {
        val plain = damageTo(false, ::UnstableBomb)
        val vulnerable = damageTo(true, ::UnstableBomb)
        assertTrue(vulnerable > plain, "plain $plain, vulnerable $vulnerable")
    }

    /**
     * The damage each of two Cultists takes from 8 Meteoric Shower hits of 3, with Vulnerable on one of them.
     * 3 energy exhausts 4 cards for 2 hits each.
     */
    private fun meteorDamage(vulnerableIndex: Int): List<Int> {
        val combat = Combat { listOf(Cultist(-200f, 0f), Cultist(200f, 0f)) }
        combat.apply(VulnerablePower(combat.monsters[vulnerableIndex], 2, false))
        repeat(5) { combat.player.hand.addToTop(Defend_MRS()) }
        val hp = combat.monsters.map { it.currentHealth }
        combat.play(MeteoricShower(), null)
        return combat.monsters.mapIndexed { i, m -> hp[i] - m.currentHealth }
    }

    @Test
    fun `Meteoric Shower hits deal 4 to the Vulnerable enemy and 3 to the other`() {
        for (vulnerableIndex in 0..1) {
            val dealt = meteorDamage(vulnerableIndex)
            val perHit = List(2) { if (it == vulnerableIndex) 4 else 3 }
            dealt.zip(perHit).forEach { (total, hit) -> assertEquals(0, total % hit, "$dealt") }
            assertEquals(8, dealt.zip(perHit).sumOf { (total, hit) -> total / hit }, "$dealt")
        }
    }
}
