import re
import subprocess
import sys
from pathlib import Path

TARGET = Path(__file__).resolve().parents[1] / "src/main/resources/assets/civilizations/sounds/craft"
RATE = 44100
LOOP_MEAN = -20
LOOP_PEAK = -2
SHOT_PEAK = -2

LOOPS = {
    "engine_tracks": ("tank_diesel_engine_with_tracks", 0.1, 11.0, 0.5),
    "engine_truck": ("armoured_car_truck_engine", 0.1, 5.3, 0.4),
    "engine_steam": ("steam_locomotive", 1, 16.0, 0.6),
    "engine_propeller": ("propeller_fighter_plane", 14, 12.0, 1.0),
    "engine_bomber": ("heavy_propeller_bomber", 113, 12.0, 1.0),
    "engine_jet": ("jet_engine_idle_or_cruise", 6, 14.0, 1.5),
    "engine_rotor": ("helicopter_rotor", 0.1, 5.3, 0.15),
    "engine_ship": ("large_ship_engine", 5, 12.0, 1.0),
    "engine_boat": ("small_motor_boat", 0.1, 2.6, 0.3),
    "engine_drone": ("small_quadcopter_drone", 0.1, 6.5, 0.4),
    "booster": ("jet_afterburner", 12, 12.0, 1.5),
    "turret": ("turret_motor_turning", 4, 6.0, 0.5),
    "missile_flight": ("missile_flight_whoosh", 0.05, 1.1, 0.3),
    "falling_bomb": ("falling_bomb_whistle", 3.2, 3.0, 0.5),
}

SHOTS = {
    "shot_cannon": ("large_tank_cannon_shot", 0, 3.2, 1.2),
    "shot_autocannon": ("autocannon_or_anti_air_gun_burst", 0, 0.2, 0.08),
    "shot_machine_gun": ("machine_gun_burst", 0, 0.32, 0.1),
    "shot_missile": ("missile_or_rocket_launch", 0, 4.0, 1.5),
    "shot_catapult": ("catapult_creak", 0, 0.8, 0.2),
    "ready": ("shell_reload_breech_clank", 0, 1.0, 0.2),
    "hit": ("metal_hit_on_armour", 0, 1.6, 0.6),
    "crash": ("metal_vehicle_crash", 0, 0.54, 0.1),
    "explosion": ("large_explosion", 0, 5.0, 2.0),
    "far_explosion": ("distant_explosion", 0, 5.5, 2.0),
}


def ffmpeg(*arguments):
    return subprocess.run(["ffmpeg", "-hide_banner", "-y", *map(str, arguments)], capture_output=True, text=True,
                          check=True).stderr


def level(file, name):
    return float(re.search(rf"{name}_volume: (-?[\d.]+) dB", ffmpeg("-i", file, "-af", "volumedetect", "-f", "null", "-"))[1])


def write(source, chain, gain_of, target):
    raw = target.with_suffix(".wav")
    ffmpeg("-i", source, "-filter_complex", chain, "-map", "[out]", "-ar", RATE, "-ac", 1, raw)
    ffmpeg("-i", raw, "-af", gain_of(raw), "-ar", RATE, "-ac", 1, "-map_metadata", -1, "-c:a", "libvorbis", "-q:a", 4,
           target)
    raw.unlink()


def loop(start, length, fade):
    end = start + length + fade
    return (
        "[0:a]aformat=channel_layouts=mono,asplit[a][b];"
        f"[a]atrim={start + fade}:{end},asetpts=PTS-STARTPTS[body];"
        f"[b]atrim={start}:{start + fade},asetpts=PTS-STARTPTS[head];"
        f"[body][head]acrossfade=d={fade}:c1=qsin:c2=qsin[out]")


def shot(start, length, fade):
    return (f"[0:a]aformat=channel_layouts=mono,atrim={start}:{start + length},asetpts=PTS-STARTPTS,"
            f"afade=t=out:st={length - fade}:d={fade}[out]")


def heavy_shot(recordings):
    sources = [recordings / f"{name}.mp3" for name in ("heavy_artillery_coast_gun_shot", "large_tank_cannon_shot")]
    raw = TARGET / "shot_heavy.wav"
    chain = (f"[0:a]aformat=channel_layouts=mono,aresample={RATE},apad=whole_dur=4[near];"
             f"[1:a]aformat=channel_layouts=mono,aresample={RATE},atrim=0:3.2,asetrate={RATE * 0.75},aresample={RATE},"
             "atrim=0:4,afade=t=out:st=2.2:d=1.8,volume=0.8[deep];"
             "[near][deep]amix=inputs=2:normalize=0,alimiter=limit=0.9:level=false[out]")
    ffmpeg("-i", sources[0], "-i", sources[1], "-filter_complex", chain, "-map", "[out]", "-ac", 1, "-ar", RATE, raw)
    ffmpeg("-i", raw, "-af", shot_gain(raw), "-map_metadata", -1, "-c:a", "libvorbis", "-q:a", 4,
           TARGET / "shot_heavy.ogg")
    raw.unlink()


def loop_gain(raw):
    gain = LOOP_MEAN - level(raw, "mean")
    return f"volume={gain}dB,alimiter=limit={10 ** (LOOP_PEAK / 20)}:level=false"


def shot_gain(raw):
    return f"volume={SHOT_PEAK - level(raw, 'max')}dB"


def main(recordings):
    TARGET.mkdir(parents=True, exist_ok=True)
    for name, (source, *cut) in LOOPS.items():
        write(recordings / f"{source}.mp3", loop(*cut), loop_gain, TARGET / f"{name}.ogg")
    for name, (source, *cut) in SHOTS.items():
        write(recordings / f"{source}.mp3", shot(*cut), shot_gain, TARGET / f"{name}.ogg")
    heavy_shot(recordings)
    for file in sorted(TARGET.glob("*.ogg")):
        print(f"{file.name:24}{file.stat().st_size // 1024:5} KB  mean {level(file, 'mean')}  peak {level(file, 'max')}")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
