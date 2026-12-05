#!/usr/bin/env python3
"""Package the Chromium and Firefox extensions via the unified release pipeline."""

from pathlib import Path
import sys

SCRIPTS_DIR = Path(__file__).resolve().parent
if str(SCRIPTS_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPTS_DIR))

from release_pipeline import package_extensions  # noqa: E402


def main():
    package_extensions()


if __name__ == "__main__":
    main()
