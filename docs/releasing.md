# Versions and releases

## The version number

`version` in `gradle.properties` is the only source of the version. The jar, the game, the website and the release read it or are checked against it.

A version has three numbers, `MAJOR.MINOR.PATCH`:

| Number | Increase it when | Example |
|---|---|---|
| PATCH | You fix bugs. Old worlds continue to work. | 0.1.0 to 0.1.1 |
| MINOR | You add features, or you change to a new Minecraft version. | 0.1.1 to 0.2.0 |
| MAJOR | The mod is complete and stable (1.0.0), or old worlds do not work any more. | 0.9.0 to 1.0.0 |

Before 1.0.0, a MINOR version can also break old worlds. Write this in the changelog.

For a test version, add `-alpha.1`, `-beta.1` or `-rc.1`. Players see each version below 1.0.0 as a beta.

## Make a release

1. Write the changes below "Unreleased" in `CHANGELOG.md`.
2. Run the tests. The release workflow does not run the in-game tests, or the unit tests with the tag `speed`, because the computers of GitHub are too slow for their limits.

   ```powershell
   ./gradlew check
   ```

   ```powershell
   ./gradlew runGameTest
   ```

3. Set the version. This command changes `gradle.properties`, `CHANGELOG.md` and the website. Keep the quotation marks, because PowerShell can divide the number without them.

   ```powershell
   ./gradlew prepareRelease "-Pto=0.2.0"
   ```

4. Commit, make the tag and push the two:

   ```powershell
   git commit -am "chore(release): 0.2.0"
   ```

   ```powershell
   git tag v0.2.0
   ```

   ```powershell
   git push origin main v0.2.0
   ```

The workflow `.github/workflows/release.yml` then does these steps:

- It stops if the tag and `gradle.properties` do not have the same version, or if the changelog has no text for the version.
- It runs Checkstyle and the unit tests without the speed tests, and builds the mod.
- It makes a GitHub release with the jar and the zip.
- It publishes the version on Modrinth, when Modrinth is set up.
- It updates the website.

To do a test of the build without a release, start the workflow by hand on GitHub. Without a tag, it publishes nothing.

Do not move or reuse a tag. If a release is bad, make a new PATCH version.

## Set up GitHub

Set these in the repository on GitHub, below Settings, Secrets and variables, Actions:

| Name | Type | Value |
|---|---|---|
| `CLOUDFLARE_API_TOKEN` | Secret | A Cloudflare API token from the template "Edit Cloudflare Workers" |
| `MODRINTH_TOKEN` | Secret | A Modrinth personal access token with the permission "Create versions" |
| `MODRINTH_PROJECT_ID` | Variable | The project ID from the Modrinth project page |

A step without its token shows a warning and does not publish. The other steps continue.

## Set up Modrinth

Read "AI content" below before you start. It decides if the project can be public.

1. Make an account on <https://modrinth.com>.
2. Make a project of the type mod. Copy the values and the description from [modrinth-page.md](modrinth-page.md). Set the content disclosure.
3. Add pictures from the game.
4. Make a personal access token in the account settings with the permission "Create versions". Copy the project ID from the project page.
5. Set `MODRINTH_TOKEN` and `MODRINTH_PROJECT_ID` on GitHub.
6. Make a release: push the tag of the version. The workflow uploads the version to the project.
7. Send the project for review, as public or as unlisted. A review can take from two days to more than two months.

Read the [content rules](https://modrinth.com/legal/rules) before you submit. These points apply to this project:

- **AI content.** Section 6 says that a project must use the disclosure "Contains AI-generated content" when AI made a large part of the code, an asset or the project page. A project that is primarily AI output cannot be public. The [AI article](https://support.modrinth.com/en/articles/16551575-disclosure-and-usage-of-ai) (read on 2027-01-01) says that ideas, game design, prompts and tests do not count as human work. Such a project can still be unlisted: only persons with the link find it. Pictures and the icon must not come from AI.
- **Name.** A different mod with the name "Civilizations" and the address `civilizations` is already on Modrinth. This project needs a different address and a name that players do not confuse with it.
