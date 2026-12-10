package marisa.cards

import com.megacrit.cardcrawl.relics.Courier
import com.megacrit.cardcrawl.relics.JuzuBracelet
import com.megacrit.cardcrawl.relics.MembershipCard
import com.megacrit.cardcrawl.relics.SmilingMask
import marisa.testing.Combat
import kotlin.test.Test
import kotlin.test.assertEquals

class CollectingQuirkTest {
    private val combat = Combat()
    private val player = combat.player

    init {
        player.relics.addAll(listOf(Courier(), MembershipCard(), SmilingMask(), JuzuBracelet()))
    }

    @Test
    fun `relic projectiles finish after flying off the screen`() {
        val hp = combat.monster.currentHealth
        combat.play(CollectingQuirk())
        assertEquals(9, hp - combat.monster.currentHealth)
    }
}
