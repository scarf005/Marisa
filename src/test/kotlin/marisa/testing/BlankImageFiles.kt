package marisa.testing

import com.badlogic.gdx.Files
import com.badlogic.gdx.Files.FileType
import com.badlogic.gdx.backends.headless.HeadlessFiles
import com.badlogic.gdx.files.FileHandle
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.Base64

/**
 * The game's files, except that every image reads as one transparent pixel.
 *
 * Tests never draw, but each fight loads the act's background, Marisa's images and her animation again,
 * and decoding those images took most of the time of the tests.
 */
class BlankImageFiles(private val files: Files = HeadlessFiles()) : Files by files {
    override fun getFileHandle(path: String, type: FileType): FileHandle = BlankImageHandle(files.getFileHandle(path, type))
    override fun classpath(path: String): FileHandle = BlankImageHandle(files.classpath(path))
    override fun internal(path: String): FileHandle = BlankImageHandle(files.internal(path))
    override fun external(path: String): FileHandle = BlankImageHandle(files.external(path))
    override fun absolute(path: String): FileHandle = BlankImageHandle(files.absolute(path))
    override fun local(path: String): FileHandle = BlankImageHandle(files.local(path))
}

private val pixel = Base64.getDecoder().decode(
    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAAC0lEQVR4nGNgAAIAAAUAAXpeqz8AAAAASUVORK5CYII=",
)

private class BlankImageHandle(private val handle: FileHandle) : FileHandle(handle.path(), handle.type()) {
    private val isImage get() = handle.extension().lowercase() in setOf("png", "jpg", "jpeg")

    override fun file() = handle.file()
    override fun exists() = handle.exists()
    override fun isDirectory() = handle.isDirectory
    override fun list(): Array<FileHandle> = handle.list().map(::BlankImageHandle).toTypedArray()
    override fun child(name: String): FileHandle = BlankImageHandle(handle.child(name))
    override fun sibling(name: String): FileHandle = BlankImageHandle(handle.sibling(name))
    override fun parent(): FileHandle = BlankImageHandle(handle.parent())
    override fun length() = if (isImage) pixel.size.toLong() else handle.length()
    override fun read(): InputStream = if (isImage) ByteArrayInputStream(pixel) else handle.read()
    override fun readBytes(): ByteArray = if (isImage) pixel.copyOf() else handle.readBytes()
}
