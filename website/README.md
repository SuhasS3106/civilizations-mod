# Website

The source of <https://civilizations.suhasshivakumar.com>. It is plain HTML on Cloudflare Workers static assets. It has no build step.

- `public/index.html`: front page, downloads, dependencies and shaders
- `public/tutorial.html`: tutorial
- `PICTURES.md`: list of the game pictures that the pages need

Git ignores `public/files/`. It must hold these files before you publish:

- `civilizations-0.1.0.jar`, from `./gradlew build`
- `fabric-api-0.161.1+26.2.jar`
- `owo-lib-0.13.1+26.2.jar`
- `civilizations-0.1.0-all.zip`, with the three jars

Publish from this folder:

```powershell
npx wrangler deploy
```

The first publish also makes the subdomain, from `routes` in `wrangler.jsonc`.
