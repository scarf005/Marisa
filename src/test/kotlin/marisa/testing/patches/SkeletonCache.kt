@file:Suppress("unused")

package marisa.testing.patches

import com.badlogic.gdx.files.FileHandle
import com.evacipated.cardcrawl.modthespire.lib.SpireInstrumentPatch
import com.evacipated.cardcrawl.modthespire.lib.SpirePatch
import com.esotericsoftware.spine.SkeletonData
import com.esotericsoftware.spine.SkeletonJson
import javassist.expr.ExprEditor
import javassist.expr.MethodCall

/**
 * Reads each skeleton once per path and scale, for tests.
 *
 * Every fight builds Marisa and the monsters again, and parsing their skeletons took a third of the tests.
 * A skeleton's data is shared and read-only, so every creature still gets its own skeleton and animation state.
 */
object SkeletonCache {
    private val read = HashMap<Pair<String, Float>, SkeletonData>()

    @JvmStatic
    fun read(json: SkeletonJson, file: FileHandle): SkeletonData =
        read.getOrPut(file.path() to json.scale) { json.readSkeletonData(file) }

    @SpirePatch(cls = "com.megacrit.cardcrawl.core.AbstractCreature", method = "loadAnimation")
    object ReadOnce {
        @SpireInstrumentPatch
        @JvmStatic
        fun Instrument() = object : ExprEditor() {
            override fun edit(call: MethodCall) {
                if (call.className == SkeletonJson::class.java.name && call.methodName == "readSkeletonData") {
                    call.replace("\$_ = ${SkeletonCache::class.java.name}.read(\$0, \$1);")
                }
            }
        }
    }
}
