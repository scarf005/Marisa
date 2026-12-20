package marisa.compile

import javassist.ClassPool
import javassist.CtClass
import javassist.bytecode.AnnotationsAttribute
import javassist.bytecode.annotation.Annotation
import java.io.File
import java.util.jar.JarEntry
import java.util.jar.JarOutputStream

/**
 * Methods that can return null and fields that can hold it, by class.
 * Add a member here when the mod has to check it for null.
 */
private val nullable = mapOf(
    // No enemy can be hit, such as while the last one changes form.
    "com.megacrit.cardcrawl.monsters.MonsterGroup" to setOf("getRandomMonster"),
    "com.megacrit.cardcrawl.actions.AbstractGameAction" to setOf("target"),
    // The creature or player does not have it.
    "com.megacrit.cardcrawl.core.AbstractCreature" to setOf("getPower"),
    "com.megacrit.cardcrawl.characters.AbstractPlayer" to setOf("getRelic", "getBlight"),
    "com.megacrit.cardcrawl.dungeons.AbstractDungeon" to setOf("returnRandomPotion"),
)

/**
 * Writes the classes of [nullable] into `<out.jar>` with their members marked `@Nullable`.
 *
 * The game has no nullability annotations, so Kotlin lets the mod use a null from it unchecked.
 * With this jar before the game on the compile classpath, an unchecked use does not compile.
 *
 * Usage: `AnnotateNullable <out.jar> <desktop-1.0.jar>`
 */
fun main(args: Array<String>) {
    val (out, game) = args
    val pool = ClassPool(true).apply { appendClassPath(game) }
    JarOutputStream(File(out).outputStream()).use { jar ->
        fun write(cls: CtClass) {
            jar.putNextEntry(JarEntry(cls.name.replace('.', '/') + ".class"))
            jar.write(cls.toBytecode())
        }
        nullable.forEach { (name, members) ->
            val cls = pool.get(name)
            members.forEach { member -> annotate(cls, member) }
            write(cls)
            // The compiler looks for nested classes in the jar that has the outer class.
            cls.nestedClasses.forEach(::write)
        }
    }
}

/** Marks every method and field of [cls] named [member]. */
private fun annotate(cls: CtClass, member: String) {
    val pool = cls.classFile.constPool
    fun attribute() = AnnotationsAttribute(pool, AnnotationsAttribute.invisibleTag)
        .apply { addAnnotation(Annotation("org.jetbrains.annotations.Nullable", pool)) }

    val methods = cls.declaredMethods.filter { it.name == member }.onEach { it.methodInfo.addAttribute(attribute()) }
    val fields = cls.declaredFields.filter { it.name == member }.onEach { it.fieldInfo.addAttribute(attribute()) }
    check(methods.isNotEmpty() || fields.isNotEmpty()) { "${cls.name} has no $member" }
}
