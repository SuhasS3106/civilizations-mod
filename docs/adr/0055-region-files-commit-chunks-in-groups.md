# 0055: Region files commit chunks in groups

## Context

A save of 625 chunks took 18.5 seconds. With a render distance of 32, an exit from the world took up to 33 seconds. The profiler (`profileWorldSave`) showed the cause. On Windows, the game opens the region files with synchronous writes. For each chunk, one thread writes the data, waits for the disk, writes the 8 KB header, and waits for the disk again. These two waits were 96 percent of the time. Compression was 2 percent.

If the game does not wait for the disk at all, a power failure can leave a header that points to data that is not on the disk. Then the chunk is lost.

## Decision

`RegionFileMixin` opens the file without synchronous writes and commits the chunks in groups. A commit has this order:

1. Force the data of all chunks in the group to the disk.
2. Write the header one time.
3. Force the header to the disk.
4. Release the old sectors and change the external chunk files.

A commit occurs 5 seconds after the write queue becomes empty, after 256 changes in one region file, on a flush and on a close. A chunk that is too large for the region file causes a commit immediately, because the game reads its external file.

The delay of 5 seconds is for exploration. When a player moves, the game saves a few chunks at a time and the write queue becomes empty again and again. A commit for each of these small groups forced the disk 1,379 times in one profiler run, at approximately 53 ms each. The storage thread also reads the chunks, thus new chunks waited. With the delay, all chunks of 5 seconds use one commit.

Two more changes use the time that remains. The background threads compress the chunks (`PackedChunk`). The storage thread compresses a chunk itself if no background thread started it, thus the two cannot wait for each other. Different region files commit at the same time.

The change applies only when synchronous writes are on. The format of the files does not change.

## Consequences

- The same save takes 0.36 seconds.
- After a power failure, each chunk is the old version or the new version. It is never a mixture.
- A power failure during a save can lose more new chunks than before: a maximum of 256 for each region file. These chunks go back to their previous version.
- After the last save of a chunk, a power failure in the next 5 seconds can put the chunk back to its previous version.
- A region file can become larger during a save, because the old sectors stay in use until the commit.
- A different mod that replaces the chunk storage, for example C2ME, can conflict with these mixins.
- `level.dat` and the player files continue to use the synchronous writes of the game.
