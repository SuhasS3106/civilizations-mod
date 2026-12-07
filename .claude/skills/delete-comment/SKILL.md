---
name: delete-comment
description: Find every code comment, classify it (Tautology, Stale, Excuse, Decision record), act on it, and lower the comment ratchet. Use for /delete-comment, or when asked to clean up or remove code comments.
---

# Delete comments

This project does not permit code comments (see CLAUDE.md). Use this skill to remove the comments that exist and to lower the comment ratchet.

## Scope

With no argument, work on all of `src/`. With a path argument, work only on that path.

## Steps

1. Run `./gradlew checkstyleMain checkstyleTest checkstyleClient --console=plain`. Each `[WARN] ... [TodoComment]` line is one comment. This is the list to work through.
2. Read each comment in its code. Put it into one of the four types:

   | Type | What it is | Action |
   |---|---|---|
   | Tautology | It repeats what the code already shows. | Delete it. |
   | Stale | It refers to code or behaviour that is no longer correct. | Delete it. |
   | Excuse | It explains a hacky implementation instead of fixing it. | Delete it. File an issue to fix the implementation. |
   | Decision record | It records an important decision that is not obvious from the code. | Move it to an ADR. Delete it from the code. |

3. Do the action for each comment.
   - **Issue:** if the repository has a GitHub remote, use `gh issue create` with the file, the line and the hack in the body. If not, add an entry to `docs/issues.md`.
   - **ADR:** write `docs/adr/NNNN-short-title.md` with the next free number. Sections: Context, Decision, Consequences. Group comments about the same decision into one ADR.
   - If a comment hides a real need (the code is unclear without it), make the code clear instead: rename, extract a function, or add a test.
4. Run `./gradlew build --console=plain`. It must pass.
5. Count the remaining comment warnings. Write that number to `config/checkstyle/comment-baseline.txt`. The number must never increase.
6. Report:
   - the number of comments for each type;
   - the issues and ADRs you created;
   - the lines of code removed (`git diff --stat`);
   - the old and new baseline.
