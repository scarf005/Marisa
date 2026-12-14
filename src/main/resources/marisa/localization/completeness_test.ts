import { assertEquals } from "@std/assert"

const path = Deno.cwd().endsWith("localization") ? "." : "src/main/resources/marisa/localization"

const readJson = async (file: string): Promise<unknown> => {
  try {
    return JSON.parse(await Deno.readTextFile(file))
  } catch (e) {
    if (e instanceof Deno.errors.NotFound) return undefined
    throw e
  }
}

type Pair = { english: unknown; translated: unknown; where: string }

/**
 * Where `translated` lacks a key of `english`, or has a shorter list, as `where: problem`.
 * Keyword `NAMES` are aliases, so a translation needs only one.
 */
function gaps({ english, translated, where }: Pair): string[] {
  if (translated === undefined) return [`${where}: missing`]
  if (Array.isArray(english)) {
    if (!Array.isArray(translated)) return [`${where}: not a list`]
    const needed = where.endsWith(".NAMES") ? Math.min(1, english.length) : english.length
    if (translated.length < needed) return [`${where}: ${translated.length} of ${needed} entries`]
    return english.slice(0, needed).flatMap((x, i) =>
      gaps({ english: x, translated: translated[i], where: `${where}[${i}]` })
    )
  }
  if (english !== null && typeof english === "object") {
    if (translated === null || typeof translated !== "object") return [`${where}: not an object`]
    return Object.entries(english).flatMap(([key, x]) =>
      gaps({
        english: x,
        translated: (translated as Record<string, unknown>)[key],
        where: `${where}.${key}`,
      })
    )
  }
  return []
}

Deno.test(async function everyLanguageTranslatesEveryEnglishString() {
  const languages = (await Array.fromAsync(Deno.readDir(path)))
    .filter((x) => x.isDirectory && /^[A-Z]{3}$/.test(x.name) && x.name !== "ENG")
    .map((x) => x.name)
  const files = (await Array.fromAsync(Deno.readDir(`${path}/ENG`)))
    .filter((x) => x.isFile && x.name.endsWith(".json"))
    .map((x) => x.name)

  const found = await Promise.all(
    languages.flatMap((language) =>
      files.map(async (file) =>
        gaps({
          english: await readJson(`${path}/ENG/${file}`),
          translated: await readJson(`${path}/${language}/${file}`),
          where: `${language}/${file}`,
        })
      )
    ),
  )
  assertEquals(found.flat(), [])
})
