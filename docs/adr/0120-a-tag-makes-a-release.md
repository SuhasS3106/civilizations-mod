# 0120: A tag makes a release

Date: 2026-12-30. Status: accepted.

## Context

The version was 0.1.0 in `gradle.properties` and in the text of the website. No release, tag or changelog existed. The website publishes on each push to `main`. Thus, two different jars could have the same version.

## Decision

- **One source.** `version` in `gradle.properties` is the version. `prepareRelease` changes it, the changelog and the website in one step.
- **Semantic versions.** The rules are in `docs/releasing.md`. Versions below 1.0.0 are betas.
- **A tag makes a release.** A push of `vX.Y.Z` starts the workflow. The workflow compares the tag with the version, runs the tests, and publishes on GitHub and Modrinth.
- **The website offers the release.** When the current version has a GitHub release, the website gives the jar of that release. Before the release, it gives the build of `main`.
- **In-game tests stay local.** Some of them fail at random (`docs/issues.md`). A release must not depend on chance.

## Other options

- **A release on each push to `main`.** Players would get work that is not complete, and the changelog would have no use.
- **A Gradle plugin for Modrinth.** The API needs one request. A plugin would be one more dependency with access to the token.

## Consequences

- Between two releases, a fix on `main` is not in the download of the website.
- The person who makes the release must run `runGameTest` first.
