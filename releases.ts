import { join } from "@std/path"
import $ from "@david/dax"
import { modId, steam as SteamPath } from "./paths.ts"

export const basePath = "docs/changelog"

export const changelogPath = join(basePath, "changelog.md")
export const version = (await Deno.readTextFile(join(basePath, "version.txt"))).trim()

const changelogText = await Deno.readTextFile(changelogPath)
const title = changelogText.split("\n")[0].replace("# ", "")
const body = changelogText.split("\n").slice(1).join("\n")

export const jarPath = `build/libs/${modId}.jar`
export const stsPath = join(SteamPath, "SlayTheSpire")

export const github = async () => {
  const artifact = `${jarPath}#MarisaContinued-${version}.jar`
  await $`gh release create --verify-tag --title ${title} --notes ${body} v${version} ${artifact}`
    .printCommand()
}

/** Runs the Kotlin tests and detekt, which CI cannot run without the game, and uploads only if they pass. */
export const uploadIfTestsPass = async (upload: () => PromiseLike<unknown>) => {
  await $`./gradlew check`.printCommand()
  await upload()
}

if (import.meta.main) {
  switch (Deno.args[0]) {
    case "github": {
      await uploadIfTestsPass(github)
      break
    }
    case "steam": {
      await uploadIfTestsPass(() => $`java -jar mod-uploader.jar upload -w ${modId}/`.cwd(stsPath))
      break
    }
    default: {
      console.log("Usage: releases.ts [github|steam]")
    }
  }
}
