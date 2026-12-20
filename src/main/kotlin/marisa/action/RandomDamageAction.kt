package marisa.action

import com.megacrit.cardcrawl.actions.AbstractGameAction
import com.megacrit.cardcrawl.actions.common.DamageAction
import com.megacrit.cardcrawl.actions.utility.WaitAction
import com.megacrit.cardcrawl.cards.DamageInfo
import com.megacrit.cardcrawl.dungeons.AbstractDungeon
import com.megacrit.cardcrawl.monsters.AbstractMonster
import marisa.p
import marisa.runThenDone


/**
 * Hits a random enemy [numTimes] times, each for [getDamage] of the enemy hit.
 * Does nothing when there is no enemy to hit, such as while the last one changes form.
 */
class RandomDamageAction(
    private val numTimes: Int,
    private val getDamage: (AbstractMonster) -> Int,
) : AbstractGameAction() {

    private fun doAttack() {
        val target = AbstractDungeon.getMonsters().getRandomMonster(null, true, AbstractDungeon.cardRandomRng) ?: return
        marisa.addToTop(
            DamageAction(
                target,
                DamageInfo(p, getDamage(target)),
                AttackEffect.FIRE
            ),
            WaitAction(POST_ATTACK_WAIT_DUR),
        )
    }

    override fun update() = runThenDone {
        if (numTimes > 0) doAttack()
        if (numTimes > 1) {
            addToTop(RandomDamageAction(numTimes - 1, getDamage))
        }
    }

    companion object {
        private const val POST_ATTACK_WAIT_DUR = 0.2f
    }
}
