---
name: remove-copies
description: Work through the frozen list of copied methods, move the users of each copy to one owner, and make the list shorter. Use for /remove-copies, or when asked to remove duplicate helpers or duplicate logic.
---

# Remove copies

Each question has one owner (see CLAUDE.md and `docs/owners.md`). Use this skill to remove the copies that exist and to make the frozen lists shorter.

## Scope

With no argument, work on all of `config/architecture/copied-methods.txt`. With a class or a package as argument, work only on the lines that contain it.

## Steps

1. Read `config/architecture/copied-methods.txt`. Each line is one group of equal methods. Write down the number of lines.
2. For each line, read all the methods and their callers. Decide:

   | Type | What it is | Action |
   |---|---|---|
   | Same rule | If the rule changes, all the methods must change. | Make one owner. |
   | Same form | The code is equal now, but the reasons are different. | Keep the methods and the line. |

   Compare the values of the constants also. The check does not compare them.
3. For each "same rule":
   - look in `docs/owners.md` for an owner, and extend it if necessary;
   - if there is no owner, write a test for the shared method first, then write the method in the class that knows the subject;
   - move all the callers, and delete all the copies. Do not leave a method that only calls the owner;
   - search for the same rule in code that is not a separate method;
   - delete the line from the list, and add the owner to `docs/owners.md`.
4. Run `./gradlew build --console=plain`. It must pass. If the check names a new copy, repair the code. Do not add a line.
5. Make one commit for each owner.
6. Report:
   - the old and the new number of lines;
   - the owners that you made or extended;
   - the lines that stay, and the reason;
   - each difference between two copies that you found, because one of them can be an error.
