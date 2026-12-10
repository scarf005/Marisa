package marisa.abstracts

import basemod.abstracts.CustomCard
import com.megacrit.cardcrawl.core.CardCrawlGame
import com.megacrit.cardcrawl.dungeons.AbstractDungeon
import com.megacrit.cardcrawl.localization.CardStrings
import com.megacrit.cardcrawl.monsters.AbstractMonster
import marisa.modPath
import marisa.patches.AbstractCardEnum

private fun cardStrings(id: String): CardStrings = CardCrawlGame.languagePack.getCardStrings(id)

/** A card named and described by the strings of [id], drawn with `img/cards/[image].png`. */
abstract class MarisaCard(
    id: String,
    image: String,
    cost: Int,
    type: CardType,
    rarity: CardRarity,
    target: CardTarget,
    color: CardColor = AbstractCardEnum.MARISA_COLOR,
) : CustomCard(
    id, cardStrings(id).NAME, "img/cards/$image.png".modPath(), cost, cardStrings(id).DESCRIPTION,
    type, color, rarity, target,
) {
    protected val strings = cardStrings(id)

    /**
     * The damage of [base] to each monster, with the player's and that monster's powers, as an all-enemy attack
     * deals it. Keeps the shown damage and block.
     */
    protected fun damageByMonster(base: Int = baseDamage): Map<AbstractMonster, Int> {
        val shown = Triple(baseDamage, damage, block)
        baseDamage = base
        super.calculateCardDamage(null)
        val byMonster = AbstractDungeon.getMonsters().monsters.zip(multiDamage.asList()).toMap()
        baseDamage = shown.first
        damage = shown.second
        block = shown.third
        return byMonster
    }
}
