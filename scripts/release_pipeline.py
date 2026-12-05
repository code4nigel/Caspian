#!/usr/bin/env python3
"""Unified product registry and release packaging/staging pipeline for Caspian."""

import argparse
import json
import re
import shutil
import sys
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile, ZipInfo


REPO_ROOT = Path(__file__).resolve().parents[1]
PRODUCTS_FILE = Path(__file__).resolve().with_name("products.json")


def load_products(repo_root: Path = REPO_ROOT) -> dict:
    products_path = repo_root / "scripts" / "products.json"
    if not products_path.exists():
        products_path = PRODUCTS_FILE
    return json.loads(products_path.read_text(encoding="utf-8"))


def parse_gradle_version(gradle_path: Path) -> dict:
    content = gradle_path.read_text(encoding="utf-8")
    vc_match = re.search(r"versionCode\s*=\s*(\d+)", content)
    vn_match = re.search(r'versionName\s*=\s*"([^"]+)"', content)
    if not vc_match or not vn_match:
        raise ValueError(f"Could not parse versionCode/versionName from {gradle_path}")
    return {
        "versionCode": int(vc_match.group(1)),
        "versionName": vn_match.group(1),
    }


def _collect_extension_files(directory: Path) -> dict[str, Path]:
    files: dict[str, Path] = {}
    for path in sorted(directory.rglob("*")):
        rel = path.relative_to(directory)
        if not path.is_file() or any(part.startswith(".") for part in rel.parts):
            continue
        if rel.parts[0] == "images" or path.suffix.lower() in {".md", ".zip", ".xpi"}:
            continue
        files[rel.as_posix()] = path
    return files


def package_extensions(output_root: Path | None = None, repo_root: Path = REPO_ROOT) -> list[Path]:
    """Merge shared extension core with each browser adapter into reproducible ZIPs."""
    registry = load_products(repo_root)
    base_versions = Path(output_root) if output_root is not None else (repo_root / "versions")
    created: list[Path] = []

    for platform, cfg in registry.get("extensions", {}).items():
        core_dir = repo_root / cfg["core"]
        adapter_dir = repo_root / cfg["adapter"]
        manifest = json.loads((adapter_dir / "manifest.json").read_text(encoding="utf-8"))
        version = manifest["version"]
        prefix = cfg["asset_prefix"]

        merged = _collect_extension_files(core_dir)
        merged.update(_collect_extension_files(adapter_dir))

        dest_dir = base_versions / "extensions" / platform
        dest_dir.mkdir(parents=True, exist_ok=True)
        dest_zip = dest_dir / f"{prefix}-v{version}.zip"

        with ZipFile(dest_zip, "w") as archive:
            for rel_posix in sorted(merged):
                entry = ZipInfo(rel_posix)
                archive.writestr(entry, merged[rel_posix].read_bytes(), compress_type=ZIP_DEFLATED)

        created.append(dest_zip)
        print(dest_zip)

    return created


def stage_apk(
    product: str,
    apk_path: Path,
    version: str | None = None,
    abi: str | None = None,
    variant: str | None = None,
    output_root: Path | None = None,
    repo_root: Path = REPO_ROOT,
) -> Path:
    """Copy a built APK into versions/apks/<product>/ with canonical naming."""
    registry = load_products(repo_root)
    apk_registry = registry.get("apks", {})
    if product not in apk_registry:
        raise ValueError(f"Unknown APK product '{product}'. Expected one of: {', '.join(apk_registry)}")

    cfg = apk_registry[product]
    src = Path(apk_path)
    if not src.exists():
        raise FileNotFoundError(f"APK file not found: {src}")

    resolved_version = version
    if not resolved_version and "gradle_file" in cfg:
        resolved_version = parse_gradle_version(repo_root / cfg["gradle_file"])["versionName"]

    parts = [cfg["asset_prefix"]]
    if resolved_version:
        parts.append(f"v{resolved_version}")
    if variant:
        parts.append(variant)
    if abi:
        parts.append(abi)
    filename = "-".join(parts) + ".apk"

    if output_root is not None:
        dest_dir = Path(output_root) / "apks" / product
    else:
        dest_dir = repo_root / cfg["staging_dir"]
    dest_dir.mkdir(parents=True, exist_ok=True)
    dest = dest_dir / filename
    shutil.copyfile(src, dest)
    print(dest)
    return dest


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Caspian unified release pipeline CLI.")
    sub = parser.add_subparsers(dest="command", required=True)

    pkg_p = sub.add_parser("package-extensions", help="Build Chromium and Firefox extension ZIPs.")
    pkg_p.add_argument("--output-root", type=Path, default=None, help="Root output directory (defaults to versions/).")

    stage_p = sub.add_parser("stage-apk", help="Copy a built APK into the canonical versions/apks/<product>/ dir.")
    stage_p.add_argument("--product", required=True, help="Product key from scripts/products.json.")
    stage_p.add_argument("--apk", required=True, type=Path, help="Path to source APK.")
    stage_p.add_argument("--version", default=None, help="Version string override.")
    stage_p.add_argument("--abi", default=None, help="Target ABI label (if split APK).")
    stage_p.add_argument("--variant", default=None, help="Build variant name (e.g. prodRelease).")
    stage_p.add_argument("--output-root", type=Path, default=None, help="Root output directory (defaults to versions/).")

    sub.add_parser("flow-version", help="Print Caspian Flow versionCode and versionName as JSON.")

    args = parser.parse_args(argv)
    if args.command == "package-extensions":
        package_extensions(output_root=args.output_root)
    elif args.command == "stage-apk":
        stage_apk(
            product=args.product,
            apk_path=args.apk,
            version=args.version,
            abi=args.abi,
            variant=args.variant,
            output_root=args.output_root,
        )
    elif args.command == "flow-version":
        registry = load_products()
        gradle_path = REPO_ROOT / registry["apks"]["caspian-flow"]["gradle_file"]
        print(json.dumps(parse_gradle_version(gradle_path)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
