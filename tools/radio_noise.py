#!/usr/bin/env python3
from pathlib import Path
import subprocess

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src/main/resources/assets/civilizations/sounds/craft/radio_noise.ogg"


def main() -> None:
	OUT.parent.mkdir(parents=True, exist_ok=True)
	subprocess.run(
		[
			"ffmpeg",
			"-y",
			"-f",
			"lavfi",
			"-i",
			"anoisesrc=color=pink:duration=3:amplitude=0.35:sample_rate=44100",
			"-af",
			"highpass=f=300,lowpass=f=3600",
			"-ac",
			"1",
			"-c:a",
			"libvorbis",
			"-q:a",
			"3",
			str(OUT),
		],
		check=True,
	)


if __name__ == "__main__":
	main()
