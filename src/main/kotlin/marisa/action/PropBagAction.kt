package marisa.action

import com.megacrit.cardcrawl.actions.AbstractGameAction
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction
import com.megacrit.cardcrawl.core.Settings
import com.megacrit.cardcrawl.dungeons.AbstractDungeon
import com.megacrit.cardcrawl.relics.*
import com.megacrit.cardcrawl.relics.AbstractRelic.RelicTier
import marisa.MarisaContinued.Companion.logger
import marisa.powers.Marisa.PropBagPower
import marisa.random
import marisa.relics.AmplifyWand

class PropBagAction : AbstractGameAction() {
    init {
        actionType = ActionType.CARD_MANIPULATION
        duration = Settings.ACTION_DUR_FAST
    }

    override fun update() {
        val p = AbstractDungeon.player
        logger.info("PropBagAction : Checking for relics")

        // Roll the tier like a relic reward. Use the other tiers when the player has every relic of it.
        val tiers = listOf(AbstractDungeon.returnRandomRelicTier(), RelicTier.COMMON, RelicTier.UNCOMMON, RelicTier.RARE)
        val relics = tiers.distinct().map { tier -> relics(tier).filterNot { p.hasRelic(it.relicId) } }
            .firstOrNull { it.isNotEmpty() }.orEmpty()

        when (relics.size) {
            0 -> {
                logger.info("PropBagAction : No relic to give")
            }

            else -> {
                val relic = relics.random()
                logger.info("PropBagAction : Giving relic : $relic")
                addToBot(ApplyPowerAction(p, p, PropBagPower(p, relic)))
            }
        }
        isDone = true
    }

    companion object {
        private fun relicWithCounters() =
            listOf(LetterOpener(), Shuriken(), Kunai(), OrnamentalFan())
                .onEach(AbstractRelic::atTurnStart)

        /** The relics of [tier] that work when gained in the middle of a fight. */
        internal fun relics(tier: RelicTier) = when (tier) {
            RelicTier.COMMON -> listOf(
                Anchor(), BagOfMarbles(), BronzeScales(), OddlySmoothStone(), Vajra(), Orichalcum(), RedSkull(),
            )

            RelicTier.UNCOMMON -> listOf(
                MeatOnTheBone(), MummifiedHand(), BlueCandle(), AmplifyWand(),
                GremlinHorn(), MercuryHourglass(), Sundial(),
            ) + relicWithCounters()

            else -> listOf(
                FossilizedHelix(), ThreadAndNeedle(), Torii(), TungstenRod(), IceCream(), Calipers(), DeadBranch(),
            )
        }
    }
}
