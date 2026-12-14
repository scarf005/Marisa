package marisa.abstracts

import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.evacipated.cardcrawl.modthespire.lib.SpireOverride
import com.evacipated.cardcrawl.modthespire.lib.SpireSuper
import com.megacrit.cardcrawl.cards.AbstractCard
import com.megacrit.cardcrawl.characters.AbstractPlayer
import com.megacrit.cardcrawl.dungeons.AbstractDungeon
import com.megacrit.cardcrawl.ui.panels.EnergyPanel
import marisa.ApplyPowerToPlayerAction
import marisa.MarisaContinued.Companion.isClassic
import marisa.MarisaContinued.Companion.logger
import marisa.addToTop
import marisa.powers.Marisa.*
import marisa.relics.AmplifyWand

/**
 * returns nullable player, so it can be used in compendium.
 *
 * **warning**: it's not possible to use [marisa.p] property in compendium.
 * see [issue](https://github.com/scarf005/Marisa/issues/162)
 */
private val p: AbstractPlayer? get() = AbstractDungeon.player

private fun applyAmplify() {
    addToTop(ApplyPowerToPlayerAction(GrandCrossPower::class))
    p?.getPower(EventHorizonPower.POWER_ID)?.onSpecificTrigger()
    p?.getRelic(AmplifyWand.ID)?.onTrigger()
}


private fun isAmplifyDisabled(): Boolean {
    val player = p
    return when {
        player == null -> false
        player.hasPower(OneTimeOffPower.POWER_ID) -> true
        player.hasPower(OneTimeOffPlusPower.POWER_ID) -> true
        else -> false
    }
}

private fun AbstractCard.isFreeAmplify(): Boolean {
    val player = p ?: return false
    return player.hasPower(MillisecondPulsarsPower.POWER_ID) || player.hasPower(PulseMagicPower.POWER_ID) ||
        freeToPlayOnce || (isClassic && purgeOnUse)
}

private fun AbstractCard.canPayAmplify(extra: Int) = EnergyPanel.totalCount >= costForTurn + extra

private fun AbstractCard.canAmplify(extra: Int) = !isAmplifyDisabled() && (isFreeAmplify() || canPayAmplify(extra))

private fun AbstractCard.amplifyCostToPay(extra: Int) =
    if (!isAmplifyDisabled() && !isFreeAmplify() && canPayAmplify(extra)) extra else 0

/** Amplifies this card for [extra] more energy when possible and returns whether it did, for cards of any mod. */
fun AbstractCard.amplify(extra: Int): Boolean {
    val isAmplified = canAmplify(extra)
    if (isAmplified) {
        applyAmplify()
    }
    costForTurn += amplifyCostToPay(extra)
    return isAmplified
}

abstract class AmplifiableCard(
    id: String, image: String, cost: Int, type: CardType, rarity: CardRarity, target: CardTarget,
) : MarisaCard(id, image, cost, type, rarity, target) {
    var amplifyCost = 1
    private val actualCost get() = costForTurn + amplifyCostToPay(amplifyCost)

    @SpireOverride
    protected fun renderEnergy(sb: SpriteBatch) {
        val tmpCostModified = isCostModifiedForTurn
        isCostModifiedForTurn = isCostModifiedForTurn || canAmplify(amplifyCost)
        SpireSuper.call<SpriteBatch>(sb)
        isCostModifiedForTurn = tmpCostModified
    }

    @SpireOverride
    protected fun getCost(): String = when (cost) {
        -1 -> "X"
        else -> actualCost.toString()
    }


    override fun triggerOnGlowCheck() {
        val color = if (canAmplify(amplifyCost)) GOLD_BORDER_GLOW_COLOR else BLUE_BORDER_GLOW_COLOR
        glowColor = color.cpy()
    }

    fun tryAmplify(): Boolean = amplify(amplifyCost).also {
        logger.info("$name: { isAmplified: $it, totalCost: $costForTurn }")
    }
}
