# Agent rules

## Pull requests

- Attach an animated WebP recording of the game at 10 to 20 fps to every pull request. Show clearly what the pull request changes.
- For a bug fix or a performance change, show the same steps before and after the change, side by side.
- Attach a screenshot instead only when it makes the change obvious, such as a typo fix.

## Code and tests

- Game methods are Java, so Kotlin does not warn when they return null. Before code starts to use a value from the game, read the game method and handle every case in which it returns null or an empty list. Add a method that can return null to `AnnotateNullable.kt`, which makes the compiler check it.
- A bug fix needs a test for the reported bug and a test for each input that the changed code newly depends on: no target, an empty pile, or a last enemy that is changing form (`halfDead`).
- When you fix a crash, search for every other caller of the same game method and fix those in the same pull request.
- Do not use `!!`, or `as` on a value that can be null. Handle the null instead. `detekt` rejects both.
- CI does not run the Kotlin tests or `detekt`. Run `./gradlew check` on the final code before every push, and report the result.
