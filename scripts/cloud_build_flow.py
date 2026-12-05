#!/usr/bin/env python3
"""Interactive Cloud Build & ADB Install CLI for Caspian Flow."""

import json
import re
import shutil
import subprocess
import sys
import tempfile
import time
from pathlib import Path
from typing import Callable


REPO_ROOT = Path(__file__).resolve().parents[1]
FLOW_GRADLE = REPO_ROOT / "caspian-apks" / "caspian-flow" / "app" / "build.gradle.kts"
STAGING_DIR = REPO_ROOT / "versions" / "apks" / "caspian-flow"
WORKFLOW_FILE = "build-flow.yml"
DEFAULT_ADB = r"D:\ADB\adb.exe"

VARIANT_SHORTCUTS = {
    "pr": "prodRelease",
    "dr": "devRelease",
    "d": "devDebug",
    "p": "prodDebug",
}

VARIANT_TAGS = {
    "prodRelease": "pR",
    "devRelease": "dR",
    "prodDebug": "pD",
    "devDebug": "dD",
}

KNOWN_ABIS = ("arm64-v8a", "armeabi-v7a", "x86_64", "x86")

VALID_VARIANTS = set(VARIANT_SHORTCUTS.values())

ABI_MENU = {
    "": "all",
    "1": "arm64-v8a",
    "2": "armeabi-v7a",
    "3": "x86_64",
    "4": "x86",
    "5": "all",
}


def parse_variant(raw: str) -> str:
    """Resolve short code (pr/dr/d/p) or full Gradle variant name."""
    cleaned = raw.strip()
    lower = cleaned.lower()
    if lower in VARIANT_SHORTCUTS:
        return VARIANT_SHORTCUTS[lower]
    for variant in VALID_VARIANTS:
        if lower == variant.lower():
            return variant
    raise ValueError(
        f"Invalid variant '{raw}'. Choose one of: pr (prodRelease), dr (devRelease), d (devDebug), p (prodDebug)."
    )


def parse_version_choice(raw: str) -> str:
    """Enforce monotonic versionCode policy: Enter bumps (+1), 'k' keeps same; numbers rejected."""
    cleaned = raw.strip().lower()
    if cleaned == "":
        return "bump"
    if cleaned == "k":
        return "keep"
    raise ValueError(
        "Custom versionCode numbers are disallowed to prevent downgrades/collisions. "
        "Press Enter to auto-bump (+1) or type 'k' to keep the current versionCode."
    )


def parse_abi_choice(raw: str) -> str:
    """Map numbered ABI choice (1..5 or empty Enter=all) to ABI filter string."""
    cleaned = raw.strip()
    if cleaned in ABI_MENU:
        return ABI_MENU[cleaned]
    if cleaned in {"arm64-v8a", "armeabi-v7a", "x86_64", "x86", "all"}:
        return cleaned
    raise ValueError(
        "Invalid ABI option. Enter 1 (arm64-v8a), 2 (armeabi-v7a), 3 (x86_64), 4 (x86), or 5 / Enter (all)."
    )


def read_flow_version(gradle_path: Path = FLOW_GRADLE) -> tuple[int, str]:
    text = gradle_path.read_text(encoding="utf-8")
    vc_match = re.search(r"versionCode\s*=\s*(\d+)", text)
    vn_match = re.search(r'versionName\s*=\s*"([^"]+)"', text)
    if not vc_match or not vn_match:
        raise ValueError(f"Could not find versionCode/versionName in {gradle_path}")
    return int(vc_match.group(1)), vn_match.group(1)


def bump_version_code(gradle_path: Path = FLOW_GRADLE) -> tuple[int, int, str]:
    """Increment versionCode by 1 in build.gradle.kts and return (old_vc, new_vc, version_name)."""
    text = gradle_path.read_text(encoding="utf-8")
    old_vc, version_name = read_flow_version(gradle_path)
    new_vc = old_vc + 1
    updated = re.sub(r"(versionCode\s*=\s*)\d+", rf"\g<1>{new_vc}", text, count=1)
    gradle_path.write_text(updated, encoding="utf-8")
    return old_vc, new_vc, version_name


def _extract_abi(apk_name: str, requested_abis: str) -> str:
    lower = apk_name.lower()
    for abi in KNOWN_ABIS:
        if abi in lower:
            return abi
    req = requested_abis.strip()
    if req and req != "all" and "," not in req:
        return req
    return "universal"


def format_staged_apk_name(version_name: str, variant: str, version_code: int, abi: str) -> str:
    """Format staged APK filename as Caspian-Flow-v<base>-<variantTag>-vc<vc>-<abi>.apk."""
    base_version = version_name.split("-", 1)[0].lstrip("v")
    variant_tag = VARIANT_TAGS.get(variant, variant)
    return f"Caspian-Flow-v{base_version}-{variant_tag}-vc{version_code}-{abi}.apk"


def stage_downloaded_apks(
    download_dir: Path,
    staging_dir: Path,
    version_name: str,
    variant: str,
    version_code: int,
    requested_abis: str,
    run_id: int,
) -> list[Path]:
    """Rename and move downloaded APKs from temp dir into staging_dir without collisions."""
    staging_dir.mkdir(parents=True, exist_ok=True)
    staged: list[Path] = []
    for src in sorted(download_dir.rglob("*.apk")):
        abi = _extract_abi(src.name, requested_abis)
        filename = format_staged_apk_name(version_name, variant, version_code, abi)
        dest = staging_dir / filename
        if dest.exists():
            run_candidate = staging_dir / f"{dest.stem}-run{run_id}.apk"
            if not run_candidate.exists():
                dest = run_candidate
            else:
                suffix = 2
                while (staging_dir / f"{dest.stem}-run{run_id}-{suffix}.apk").exists():
                    suffix += 1
                dest = staging_dir / f"{dest.stem}-run{run_id}-{suffix}.apk"
        shutil.move(str(src), str(dest))
        staged.append(dest)
    return staged


def select_apk_for_device(
    apk_paths: list[Path],
    device_abi: str | None = None,
    prompt_fn: Callable[[str], str] = input,
) -> Path:
    """Pick the best APK from downloaded artifacts using device ABI, or prompt interactively."""
    if not apk_paths:
        raise FileNotFoundError("No APK files available to install.")
    if len(apk_paths) == 1:
        return apk_paths[0]

    if device_abi:
        abi_lower = device_abi.strip().lower()
        for path in apk_paths:
            if abi_lower in path.name.lower():
                return path

    print("\nDownloaded APKs:")
    for idx, path in enumerate(apk_paths, start=1):
        print(f"  {idx}. {path.name}")
    while True:
        choice = prompt_fn(f"Select APK to install [1-{len(apk_paths)}]: ").strip()
        if choice.isdigit() and 1 <= int(choice) <= len(apk_paths):
            return apk_paths[int(choice) - 1]
        print("Invalid selection.")


def build_adb_install_cmd(apk_path: Path, adb_exe: str = DEFAULT_ADB) -> list[str]:
    return [adb_exe, "install", "-r", str(apk_path)]


def _run(cmd: list[str], cwd: Path = REPO_ROOT, check: bool = True, capture: bool = False) -> subprocess.CompletedProcess:
    return subprocess.run(
        cmd,
        cwd=str(cwd),
        check=check,
        text=True,
        capture_output=capture,
    )


def _current_branch(repo_root: Path = REPO_ROOT) -> str:
    res = _run(["git", "rev-parse", "--abbrev-ref", "HEAD"], cwd=repo_root, capture=True)
    branch = res.stdout.strip()
    if not branch or branch == "HEAD":
        raise RuntimeError("Detached HEAD detected. Checkout a branch before dispatching a cloud build.")
    return branch


def default_commit_message(variant: str, version_code: int, bumped: bool) -> str:
    """Return the default commit message before triggering a cloud build."""
    if bumped:
        return f"chore(flow): bump versionCode to {version_code} ({variant})"
    return f"chore(flow): sync changes for cloud build ({variant}, vc {version_code})"


def _commit_and_push_branch(
    branch: str,
    variant: str,
    version_code: int,
    bumped: bool,
    prompt_fn: Callable[[str], str],
    repo_root: Path = REPO_ROOT,
) -> None:
    """Commit any local changes (with default or user message) and push the active branch."""
    status = _run(["git", "status", "--porcelain"], cwd=repo_root, capture=True).stdout.strip()
    if status:
        print("\nPending local changes to include in cloud build:")
        short = _run(["git", "status", "--short"], cwd=repo_root, capture=True).stdout.strip()
        if short:
            print(short)
        default_msg = default_commit_message(variant, version_code, bumped)
        custom_msg = prompt_fn(f'4. Commit message [Enter for default: "{default_msg}"]: ').strip()
        commit_msg = custom_msg or default_msg
        _run(["git", "add", "-A"], cwd=repo_root)
        _run(["git", "commit", "-m", commit_msg], cwd=repo_root)

    upstream = _run(
        ["git", "rev-parse", "--abbrev-ref", "--symbolic-full-name", "@{u}"],
        cwd=repo_root,
        check=False,
        capture=True,
    )
    needs_push = upstream.returncode != 0
    if not needs_push:
        ahead = _run(["git", "rev-list", "--count", "@{u}..HEAD"], cwd=repo_root, capture=True).stdout.strip()
        needs_push = int(ahead or "0") > 0

    if needs_push:
        print(f"Pushing '{branch}' to origin...")
        _run(["git", "push", "-u", "origin", branch], cwd=repo_root)
    else:
        print(f"Branch '{branch}' is already up to date on origin.")


def _detect_device_abi(adb_exe: str = DEFAULT_ADB) -> str | None:
    if not Path(adb_exe).exists():
        return None
    res = subprocess.run([adb_exe, "shell", "getprop", "ro.product.cpu.abi"], text=True, capture_output=True)
    if res.returncode == 0 and res.stdout.strip():
        return res.stdout.strip()
    return None


def _check_workflow_registered(repo_root: Path = REPO_ROOT) -> bool:
    """Verify build-flow.yml is registered on GitHub before bumping versionCode."""
    res = _run(["gh", "workflow", "view", WORKFLOW_FILE], cwd=repo_root, check=False, capture=True)
    if res.returncode == 0:
        return True
    err_text = (res.stderr or res.stdout or "").strip()
    print(f"\nError: Workflow '{WORKFLOW_FILE}' is not ready on GitHub.")
    if err_text:
        print(f"  {err_text}")
    if "404" in err_text or "not found" in err_text.lower():
        print("  Hint: GitHub requires .github/workflows/build-flow.yml to exist on the default branch (main) before dispatch.")
    return False


def _dispatch_and_find_run(branch: str, variant: str, abis: str, repo_root: Path = REPO_ROOT) -> int:
    before = json.loads(
        _run(
            ["gh", "run", "list", "--workflow", WORKFLOW_FILE, "--branch", branch, "--limit", "5", "--json", "databaseId"],
            cwd=repo_root,
            capture=True,
        ).stdout or "[]"
    )
    before_ids = {item["databaseId"] for item in before}

    _run(
        ["gh", "workflow", "run", WORKFLOW_FILE, "--ref", branch, "-f", f"variant={variant}", "-f", f"abis={abis}"],
        cwd=repo_root,
    )
    print(f"\nTriggered {WORKFLOW_FILE} on '{branch}' (variant={variant}, abis={abis}). Waiting for run ID...")

    for _ in range(20):
        time.sleep(2)
        runs = json.loads(
            _run(
                ["gh", "run", "list", "--workflow", WORKFLOW_FILE, "--branch", branch, "--limit", "5", "--json", "databaseId,status"],
                cwd=repo_root,
                capture=True,
            ).stdout or "[]"
        )
        for item in runs:
            if item["databaseId"] not in before_ids:
                return int(item["databaseId"])
    raise RuntimeError("Timed out waiting for GitHub Actions workflow run to appear.")


def main(prompt_fn: Callable[[str], str] = input, adb_exe: str = DEFAULT_ADB) -> int:
    print("=== Caspian Flow Cloud Build & ADB Install ===")

    # 1. Variant
    while True:
        raw_variant = prompt_fn(
            "\n1. Which variant do you want? [pr=prodRelease, dr=devRelease, d=devDebug, p=prodDebug]: "
        )
        try:
            variant = parse_variant(raw_variant)
            break
        except ValueError as err:
            print(f"   {err}")

    # 2. Version code policy
    cur_vc, cur_vn = read_flow_version()
    while True:
        raw_vc = prompt_fn(
            f"\n2. Version code (currently {cur_vc} / {cur_vn}): press Enter to auto-bump ({cur_vc} -> {cur_vc + 1}), or 'k' to keep same: "
        )
        try:
            vc_action = parse_version_choice(raw_vc)
            break
        except ValueError as err:
            print(f"   {err}")

    # 3. ABI choice
    print("\n3. Select target ABI:")
    print("   1. arm64-v8a (x8a)")
    print("   2. armeabi-v7a (x7a)")
    print("   3. x86_64")
    print("   4. x86")
    print("   5. all (default)")
    while True:
        raw_abi = prompt_fn("   Choice [1-5, default 5]: ")
        try:
            abis = parse_abi_choice(raw_abi)
            break
        except ValueError as err:
            print(f"   {err}")

    try:
        if not _check_workflow_registered():
            return 1

        branch = _current_branch()
        target_vc = cur_vc
        bumped = vc_action == "bump"
        if bumped:
            old_vc, target_vc, vn = bump_version_code()
            print(f"\nBumped versionCode: {old_vc} -> {target_vc} ({vn})")

        _commit_and_push_branch(branch, variant, target_vc, bumped=bumped, prompt_fn=prompt_fn)

        # 5. Dispatch, watch, download, install
        run_id = _dispatch_and_find_run(branch, variant, abis)
        print(f"Watching GitHub Actions run #{run_id}...")
        _run(["gh", "run", "watch", str(run_id), "--exit-status"])

        artifact_name = f"caspian-flow-{variant}-{abis}"
        with tempfile.TemporaryDirectory(prefix="caspian-flow-dl-") as tmp_dir:
            _run(["gh", "run", "download", str(run_id), "--name", artifact_name, "--dir", tmp_dir])
            candidates = stage_downloaded_apks(
                Path(tmp_dir),
                STAGING_DIR,
                cur_vn,
                variant,
                target_vc,
                abis,
                run_id,
            )
    except subprocess.CalledProcessError as err:
        print(f"\nCommand failed (exit {err.returncode}): {' '.join(str(c) for c in err.cmd)}")
        if err.stderr:
            print(err.stderr.strip())
        return err.returncode or 1

    device_abi = _detect_device_abi(adb_exe)
    if device_abi:
        print(f"\nDetected connected ADB device ABI: {device_abi}")
    chosen_apk = select_apk_for_device(candidates, device_abi=device_abi, prompt_fn=prompt_fn)
    print(f"\nReady APK: {chosen_apk}")

    confirm = prompt_fn(f"Install via ADB now ({adb_exe} install -r)? [Y/n]: ").strip().lower()
    if confirm in {"", "y", "yes"}:
        cmd = build_adb_install_cmd(chosen_apk, adb_exe=adb_exe)
        print("Running:", " ".join(cmd))
        subprocess.run(cmd, check=True)
        print("ADB install complete.")
    else:
        print(f'Skipped install. Run manually:\n  "{adb_exe}" install -r "{chosen_apk}"')

    return 0


if __name__ == "__main__":
    sys.exit(main())
