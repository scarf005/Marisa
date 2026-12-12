package marisa.cards

import marisa.powers.Marisa.ChargeUpPower
import marisa.testing.Combat
import kotlin.test.Test
import kotlin.test.assertEquals

class UltraShortWaveTest {
    private val combat = Combat()
    private val player = combat.player

    private fun stacks() = player.getPower(ChargeUpPower.POWER_ID)?.amount ?: 0

    @Test
    fun `gives 1 and then 3 Charge-up on the first 2 plays of the upgraded card`() {
        // The game plays copies of the deck's cards in a fight.
        val card = UltraShortWave().apply { upgrade() }.makeStatEquivalentCopy()
        combat.play(card)
        assertEquals(1, stacks())
        combat.play(card)
        assertEquals(1 + 3, stacks())
    }
}
