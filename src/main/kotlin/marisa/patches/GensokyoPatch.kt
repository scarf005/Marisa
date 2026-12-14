package marisa.patches

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch
import com.evacipated.cardcrawl.modthespire.lib.SpireRawPatch
import com.megacrit.cardcrawl.cards.AbstractCard
import javassist.ClassMap
import javassist.CtBehavior
import javassist.expr.ExprEditor
import javassist.expr.MethodCall
import marisa.abstracts.amplify
import marisa.modName
import org.apache.logging.log4j.LogManager

/**
 * Gensokyo (https://steamcommunity.com/sharedfiles/filedetails/?id=1943540698) adds its Marisa events, relics and
 * Twilight Spark only when the original Marisa mod `TS05_Marisa` is loaded, and calls that mod's `ThMod` classes.
 * Load them for this mod and call its classes instead.
 */
@Suppress("unused")
@SpirePatch(cls = "Gensokyo.GensokyoMod", method = SpirePatch.STATICINITIALIZER, optional = true)
object GensokyoPatch {
    private val logger = LogManager.getLogger(GensokyoPatch::class.java.name)

    private val classes = ClassMap().apply {
        put("ThMod.ThMod", GensokyoPatch::class.java.name)
        put("ThMod.characters.Marisa", marisa.characters.Marisa::class.java.name)
        put("ThMod.cards.Marisa.AlicesGift", marisa.cards.AlicesGift::class.java.name)
        put("ThMod.cards.Marisa.FinalSpark", marisa.cards.FinalSpark::class.java.name)
        put("ThMod.cards.Marisa.MasterSpark", marisa.cards.MasterSpark::class.java.name)
        put("ThMod.patches.AbstractCardEnum", AbstractCardEnum::class.java.name)
        put("ThMod.patches.CardTagEnum", CardTagEnum::class.java.name)
    }

    private fun editor(method: String, code: String) = object : ExprEditor() {
        override fun edit(call: MethodCall) {
            if ("${call.className}.${call.methodName}" == method) call.replace(code)
        }
    }

    /** Check for this mod where Gensokyo checks for `TS05_Marisa`. */
    private val modId = editor(
        "com.evacipated.cardcrawl.modthespire.Loader.isModLoaded",
        "\$_ = \$proceed(\"TS05_Marisa\".equals(\$1) ? \"$modName\" : \$1);",
    )

    /** Also match the card ids of this mod, which start with `marisa:`, where An Old Ghost looks for Master Spark. */
    private val cardIds = editor("java.lang.String.equals", "\$_ = \$proceed(\$\$) || \$0.equals(\"$modName:\" + \$1);")

    @JvmStatic
    @SpireRawPatch
    fun raw(behavior: CtBehavior) {
        val pool = behavior.declaringClass.classPool
        // A Gensokyo update can rename or remove any of these, and a missing class must not stop the game.
        fun find(name: String) = pool.getOrNull(name) ?: null.also { logger.warn("Gensokyo has no $name, skipping it") }
        listOf(
            "Gensokyo.GensokyoMod", "Gensokyo.util.EventFilter", "Gensokyo.monsters.act1.Animal",
            "Gensokyo.monsters.act1.Reimu", "Gensokyo.cards.MarisaTwilightSpark",
            "Gensokyo.events.act1.marisaEvents.AnOldGhost", "Gensokyo.events.act1.marisaEvents.Walpurgisnacht",
        ).mapNotNull(::find).forEach { it.replaceClassName(classes) }
        behavior.declaringClass.instrument(modId)
        find("Gensokyo.events.act1.marisaEvents.AnOldGhost")?.instrument(cardIds)
    }

    /** Twilight Spark calls this in place of `ThMod.Amplified`. */
    @JvmStatic
    @Suppress("FunctionName")
    fun Amplified(card: AbstractCard, extra: Int) = card.amplify(extra)
}
