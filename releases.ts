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

if (import.meta.main) {
  switch (Deno.args[0]) {
    case "github": {
      await github()
      break
    }
    case "steam": {
      await $`java -jar mod-uploader.jar upload -w ${modId}/`.cwd(stsPath)
      break
    }
    default: {
      console.log("Usage: releases.ts [github|steam]")
    }
  }
}
