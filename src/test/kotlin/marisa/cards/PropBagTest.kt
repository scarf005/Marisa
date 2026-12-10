package marisa.cards

import com.megacrit.cardcrawl.core.Settings
import com.megacrit.cardcrawl.dungeons.AbstractDungeon
import com.megacrit.cardcrawl.relics.AbstractRelic.RelicTier
import marisa.action.PropBagAction
import marisa.powers.Marisa.PropBagPower
import marisa.testing.Combat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PropBagTest {
    @Test
    fun `gives Common, Uncommon and Rare relics over 200 seeds`() {
        val tiers = (0L until 200L).flatMap { seed ->
            val combat = Combat()
            Settings.seed = seed
            AbstractDungeon.generateSeeds()
            combat.play(PropBag())
            combat.player.relics.map { it.tier }
        }.toSet()
        assertEquals(setOf(RelicTier.COMMON, RelicTier.UNCOMMON, RelicTier.RARE), tiers)
    }

    @Test
    fun `keeps each relic it can give through a turn and loses it when the fight is won`() {
        for (tier in listOf(RelicTier.COMMON, RelicTier.UNCOMMON, RelicTier.RARE)) {
            for (relic in PropBagAction.relics(tier)) {
                val combat = Combat()
                combat.apply(PropBagPower(combat.player, relic))
                combat.play(Strike_MRS())
                combat.endTurn()
                assertTrue(combat.player.hasRelic(relic.relicId), relic.relicId)
                combat.player.powers.forEach { it.onVictory() }
                assertTrue(!combat.player.hasRelic(relic.relicId), relic.relicId)
            }
        }
    }
}
