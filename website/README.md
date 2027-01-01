# Website

The source of <https://civilizations.suhasshivakumar.com>. It is plain HTML on Cloudflare Workers static assets. It has no build step.

- `public/index.html`: front page, downloads, dependencies and shaders
- `public/tutorial.html`: tutorial
- `PICTURES.md`: list of the game pictures that the pages need

## Automatic publish

The workflow `.github/workflows/website.yml` runs on each push to `main`. It builds the mod, collects the downloads and publishes the site. It needs the repository secret `CLOUDFLARE_API_TOKEN`: a Cloudflare API token from the template "Edit Cloudflare Workers". Without the secret, the workflow builds the files, shows a warning and does not publish.

## Publish by hand

Git ignores `public/files/`. This command builds the mod and puts the three jars and the zip there. Run it in the root folder of the repository:

```powershell
./gradlew websiteFiles
```

Then publish from this folder:

```powershell
npx wrangler deploy
```

When the current version has a GitHub release, the workflow offers the jar of that release. See `docs/releasing.md`.

`prepareRelease` changes the version of the mod in the pages. When the version of Fabric API or owo-lib changes, change the links in `public/index.html` yourself. The workflow fails if a link has no file.

`public/changelog.html` is the list of releases. Add a new row and a new section for each version. Each old version that the page offers needs a step in the workflow that builds it from its commit, such as the step for the beta 0.1.0. A publish by hand does not build the old versions: copy their files to `public/files/` first.

The first publish also makes the subdomain, from `routes` in `wrangler.jsonc`.
