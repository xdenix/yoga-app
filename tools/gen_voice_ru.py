#!/usr/bin/env python3
"""Generate offline Russian male voice MP3s for YogaApp (Edge TTS neural)."""

from __future__ import annotations

import argparse
import asyncio
import os
import re
import subprocess
import sys
from dataclasses import dataclass
from pathlib import Path

import edge_tts

ROOT = Path(__file__).resolve().parents[1]
MODEL_DIR = ROOT / "app" / "src" / "main" / "java" / "com" / "example" / "yogaapp" / "domain" / "model"
OUT_ROOT = ROOT / "app" / "src" / "main" / "assets" / "voice_ru"

VOICE = "ru-RU-DmitryNeural"

# Natural timbre variants at synthesis time (not MediaPlayer pitch shift).
PROFILES: dict[str, dict[str, str]] = {
    "male1": {"rate": "+0%", "pitch": "+0Hz", "atempo": None},
    "male2": {"rate": "+0%", "pitch": "+0Hz", "atempo": 0.90},
    "male3": {"rate": "+0%", "pitch": "+0Hz", "atempo": 1.06},
}

COUNTDOWN = {
    5: "пять",
    4: "четыре",
    3: "три",
    2: "два",
    1: "один",
}


@dataclass(frozen=True)
class Clip:
    file_stem: str
    text: str


def parse_poses() -> list[tuple[str, str, str, bool]]:
    files = [MODEL_DIR / "PoseLibrary.kt", MODEL_DIR / "StrengthLibrary.kt"]
    poses: list[tuple[str, str, str, bool]] = []
    for fp in files:
        txt = fp.read_text(encoding="utf-8")
        blocks = re.split(r"\n\s*(?:pose|strength)\(\s*\n", txt)[1:]
        for b in blocks:
            end = b.find("\n        ),")
            chunk = b[:end] if end != -1 else b
            mid = re.search(r'id\s*=\s*"([^"]+)"', chunk)
            mru = re.search(r'(?:ruName|ru)\s*=\s*"([^"]+)"', chunk)
            mdesc = re.search(r'(?:ruDescription|ruDesc)\s*=\s*"([^"]+)"', chunk)
            if not (mid and mru and mdesc):
                continue
            bilateral = "bilateral = true" in chunk
            poses.append((mid.group(1), mru.group(1), mdesc.group(1), bilateral))
    return poses


def build_clips(include_full: bool = True, include_name: bool = True) -> list[Clip]:
    clips: list[Clip] = []
    for pose_id, ru_name, ru_desc, bilateral in parse_poses():
        if include_full:
            base = f"{ru_name}. {ru_desc}"
            clips.append(Clip(pose_id, base))
            if bilateral:
                clips.append(Clip(f"{pose_id}_right", f"{ru_name} справа. {ru_desc}"))
                clips.append(Clip(f"{pose_id}_left", f"{ru_name} слева. {ru_desc}"))
        if include_name:
            clips.append(Clip(f"{pose_id}_name", ru_name))
            if bilateral:
                clips.append(Clip(f"{pose_id}_right_name", f"{ru_name}, справа"))
                clips.append(Clip(f"{pose_id}_left_name", f"{ru_name}, слева"))
    for sec, word in COUNTDOWN.items():
        clips.append(Clip(f"count_{sec}", word))
    return clips


async def synth_one(
    sem: asyncio.Semaphore,
    text: str,
    out_path: Path,
    rate: str,
    pitch: str,
    skip_existing: bool,
) -> None:
    async with sem:
        if skip_existing and out_path.is_file() and out_path.stat().st_size > 400:
            return
        out_path.parent.mkdir(parents=True, exist_ok=True)
        tmp = out_path.with_suffix(".tmp.mp3")
        last_err: Exception | None = None
        for attempt in range(5):
            try:
                communicate = edge_tts.Communicate(text, VOICE, rate=rate, pitch=pitch)
                await communicate.save(str(tmp))
                if tmp.stat().st_size < 400:
                    raise RuntimeError(f"too small: {out_path.name}")
                tmp.replace(out_path)
                return
            except Exception as exc:  # noqa: BLE001
                last_err = exc
                if tmp.exists():
                    tmp.unlink(missing_ok=True)
                await asyncio.sleep(1.5 * (attempt + 1))
        raise RuntimeError(f"{out_path.name}: {last_err}") from last_err


async def generate_profile(
    profile: str,
    clips: list[Clip],
    concurrency: int,
    skip_existing: bool,
) -> None:
    params = PROFILES[profile]
    out_dir = OUT_ROOT / profile
    atempo = params.get("atempo")
    if atempo is not None:
        await asyncio.to_thread(
            build_tempo_profile,
            profile,
            clips,
            float(atempo),
            skip_existing,
        )
        print(f"{profile}: {len(clips)} tempo copies -> {out_dir}")
        return
    sem = asyncio.Semaphore(concurrency)
    tasks = []
    for clip in clips:
        out = out_dir / f"{clip.file_stem}.mp3"
        tasks.append(
            synth_one(sem, clip.text, out, params["rate"], params["pitch"], skip_existing),
        )
    await asyncio.gather(*tasks)
    print(f"{profile}: {len(clips)} files -> {out_dir}")


def ffmpeg_bin() -> str:
    env = os.environ.get("FFMPEG")
    if env and Path(env).is_file():
        return env
    try:
        import imageio_ffmpeg  # type: ignore

        return imageio_ffmpeg.get_ffmpeg_exe()
    except Exception:
        return "ffmpeg"


def build_tempo_profile(
    profile: str,
    clips: list[Clip],
    atempo: float,
    skip_existing: bool,
) -> None:
    src_dir = OUT_ROOT / "male1"
    out_dir = OUT_ROOT / profile
    out_dir.mkdir(parents=True, exist_ok=True)
    ff = ffmpeg_bin()
    for clip in clips:
        src = src_dir / f"{clip.file_stem}.mp3"
        dst = out_dir / f"{clip.file_stem}.mp3"
        if skip_existing and dst.is_file() and dst.stat().st_size > 400:
            continue
        if not src.is_file():
            raise FileNotFoundError(f"missing base clip: {src}")
        cmd = [
            ff,
            "-hide_banner",
            "-loglevel",
            "error",
            "-y",
            "-i",
            str(src),
            "-filter:a",
            f"atempo={atempo}",
            "-b:a",
            "64k",
            str(dst),
        ]
        subprocess.run(cmd, check=True)


async def main_async(
    profiles: list[str],
    concurrency: int,
    name_only: bool,
    skip_existing: bool,
) -> None:
    clips = build_clips(include_full=not name_only, include_name=True)
    if name_only:
        clips = [c for c in clips if c.file_stem.endswith("_name")]
    print(f"clips={len(clips)} profiles={profiles} name_only={name_only}")
    for profile in profiles:
        await generate_profile(profile, clips, concurrency, skip_existing)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument(
        "--profile",
        action="append",
        choices=list(PROFILES.keys()),
        help="Generate only this profile (repeatable)",
    )
    parser.add_argument("--concurrency", type=int, default=2)
    parser.add_argument(
        "--name-only",
        action="store_true",
        help="Generate only short *_name.mp3 clips (PoseSpeechMode.NameOnly)",
    )
    parser.add_argument(
        "--skip-existing",
        action="store_true",
        help="Do not overwrite clips that already exist",
    )
    args = parser.parse_args()
    profiles = args.profile or list(PROFILES.keys())
    try:
        asyncio.run(
            main_async(
                profiles,
                max(1, args.concurrency),
                args.name_only,
                args.skip_existing,
            ),
        )
    except Exception as exc:  # noqa: BLE001
        print(f"FAIL: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
