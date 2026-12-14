package marisa.patches

import javassist.ClassPool
import javassist.CtNewMethod
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GensokyoPatchTest {
    @Test
    fun `patches the Gensokyo classes it finds and skips the ones it does not`() {
        val pool = ClassPool(true)
        pool.makeClass("ThMod.ThMod").apply { addMethod(CtNewMethod.make("public static void f() {}", this)) }
        val mod = pool.makeClass("Gensokyo.GensokyoMod")
        val filter = pool.makeClass("Gensokyo.util.EventFilter").apply {
            addMethod(CtNewMethod.make("public static void g() { ThMod.ThMod.f(); }", this))
        }

        GensokyoPatch.raw(mod.makeClassInitializer())

        assertTrue(GensokyoPatch::class.java.name in filter.refClasses)
        assertFalse("ThMod.ThMod" in filter.refClasses)
    }
}
