import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock
from zipfile import ZipFile

SCRIPTS_DIR = Path(__file__).resolve().parents[1]
REPO_ROOT = SCRIPTS_DIR.parent
if str(SCRIPTS_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPTS_DIR))

import cloud_build_flow  # noqa: E402
import release_pipeline  # noqa: E402


class ReleasePipelineTests(unittest.TestCase):
    def test_package_extensions_merges_core_and_adapters(self):
        with tempfile.TemporaryDirectory() as tmp:
            out_root = Path(tmp)
            zips = release_pipeline.package_extensions(output_root=out_root, repo_root=REPO_ROOT)
            self.assertEqual(len(zips), 2)

            chromium_zip = next(p for p in zips if "chromium" in p.parts)
            firefox_zip = next(p for p in zips if "firefox" in p.parts)
            self.assertTrue(chromium_zip.exists())
            self.assertTrue(firefox_zip.exists())

            expected_core = {
                "content.js",
                "popup.js",
                "popup.html",
                "popup.css",
                "background.js",
                "manifest.json",
                "icon128.png",
            }
            for archive_path in (chromium_zip, firefox_zip):
                with ZipFile(archive_path, "r") as zf:
                    names = set(zf.namelist())
                    self.assertTrue(expected_core.issubset(names), f"Missing core files in {archive_path}")
                    self.assertFalse(any(n.endswith(".md") for n in names))
                    self.assertFalse(any(n.startswith("images/") for n in names))
                    manifest = json.loads(zf.read("manifest.json").decode("utf-8"))
                    self.assertEqual(manifest["manifest_version"], 3)


class CloudBuildFlowTests(unittest.TestCase):
    def test_parse_variant_shortcuts(self):
        self.assertEqual(cloud_build_flow.parse_variant("pr"), "prodRelease")
        self.assertEqual(cloud_build_flow.parse_variant("DR"), "devRelease")
        self.assertEqual(cloud_build_flow.parse_variant("d"), "devDebug")
        self.assertEqual(cloud_build_flow.parse_variant("p"), "prodDebug")
        self.assertEqual(cloud_build_flow.parse_variant("prodRelease"), "prodRelease")
        with self.assertRaises(ValueError):
            cloud_build_flow.parse_variant("invalid")

    def test_parse_version_choice_enforces_monotonic_policy(self):
        self.assertEqual(cloud_build_flow.parse_version_choice(""), "bump")
        self.assertEqual(cloud_build_flow.parse_version_choice("  "), "bump")
        self.assertEqual(cloud_build_flow.parse_version_choice("k"), "keep")
        self.assertEqual(cloud_build_flow.parse_version_choice("K"), "keep")
        for bad in ("268", "999", "0", "bump", "yes"):
            with self.assertRaises(ValueError):
                cloud_build_flow.parse_version_choice(bad)

    def test_parse_abi_choice_menu(self):
        self.assertEqual(cloud_build_flow.parse_abi_choice(""), "all")
        self.assertEqual(cloud_build_flow.parse_abi_choice("5"), "all")
        self.assertEqual(cloud_build_flow.parse_abi_choice("1"), "arm64-v8a")
        self.assertEqual(cloud_build_flow.parse_abi_choice("2"), "armeabi-v7a")
        self.assertEqual(cloud_build_flow.parse_abi_choice("3"), "x86_64")
        self.assertEqual(cloud_build_flow.parse_abi_choice("4"), "x86")
        with self.assertRaises(ValueError):
            cloud_build_flow.parse_abi_choice("6")

    def test_bump_version_code_increments_by_one(self):
        with tempfile.TemporaryDirectory() as tmp:
            gradle = Path(tmp) / "build.gradle.kts"
            gradle.write_text('versionCode = 267\nversionName = "1.3.56-BetaC"\n', encoding="utf-8")
            old_vc, new_vc, vn = cloud_build_flow.bump_version_code(gradle)
            self.assertEqual((old_vc, new_vc, vn), (267, 268, "1.3.56-BetaC"))
            self.assertIn("versionCode = 268", gradle.read_text(encoding="utf-8"))

    def test_select_apk_for_device_and_adb_command(self):
        apks = [
            Path("Caspian-Flow-v1.3.56-BetaC-prodRelease-armeabi-v7a.apk"),
            Path("Caspian-Flow-v1.3.56-BetaC-prodRelease-arm64-v8a.apk"),
        ]
        chosen = cloud_build_flow.select_apk_for_device(apks, device_abi="arm64-v8a")
        self.assertEqual(chosen, apks[1])

        fallback = cloud_build_flow.select_apk_for_device(apks, device_abi=None, prompt_fn=lambda _: "1")
        self.assertEqual(fallback, apks[0])

        cmd = cloud_build_flow.build_adb_install_cmd(chosen)
        self.assertEqual(cmd, [r"D:\ADB\adb.exe", "install", "-r", str(apks[1])])

    def test_preflight_failure_returns_nonzero_without_bumping_version(self):
        fail_proc = subprocess.CompletedProcess(
            args=["gh", "workflow", "view", "build-flow.yml"],
            returncode=1,
            stdout="",
            stderr="HTTP 404: workflow build-flow.yml not found on the default branch",
        )
        answers = iter(["pr", "", "1"])
        with mock.patch.object(cloud_build_flow, "_run", return_value=fail_proc), mock.patch.object(
            cloud_build_flow, "bump_version_code"
        ) as bump_mock:
            rc = cloud_build_flow.main(prompt_fn=lambda _: next(answers))
        self.assertEqual(rc, 1)
        bump_mock.assert_not_called()

    def test_default_commit_message_and_commit_push_flow(self):
        self.assertEqual(
            cloud_build_flow.default_commit_message("prodRelease", 268, bumped=True),
            "chore(flow): bump versionCode to 268 (prodRelease)",
        )
        self.assertEqual(
            cloud_build_flow.default_commit_message("devDebug", 268, bumped=False),
            "chore(flow): sync changes for cloud build (devDebug, vc 268)",
        )

        # Case 1: Dirty working tree + Enter uses default message, commits all, and pushes
        calls_dirty = []

        def fake_run_dirty(cmd, cwd=cloud_build_flow.REPO_ROOT, check=True, capture=False):
            calls_dirty.append(cmd)
            if cmd[:3] == ["git", "status", "--porcelain"]:
                return subprocess.CompletedProcess(cmd, 0, stdout=" M foo.txt\n", stderr="")
            if cmd[:3] == ["git", "status", "--short"]:
                return subprocess.CompletedProcess(cmd, 0, stdout=" M foo.txt", stderr="")
            if cmd[:3] == ["git", "rev-parse", "--abbrev-ref"]:
                return subprocess.CompletedProcess(cmd, 0, stdout="origin/new-out\n", stderr="")
            if cmd[:3] == ["git", "rev-list", "--count"]:
                return subprocess.CompletedProcess(cmd, 0, stdout="1\n", stderr="")
            return subprocess.CompletedProcess(cmd, 0, stdout="", stderr="")

        with mock.patch.object(cloud_build_flow, "_run", side_effect=fake_run_dirty):
            cloud_build_flow._commit_and_push_branch("new-out", "prodRelease", 269, True, prompt_fn=lambda _: "")

        self.assertIn(["git", "add", "-A"], calls_dirty)
        self.assertIn(["git", "commit", "-m", "chore(flow): bump versionCode to 269 (prodRelease)"], calls_dirty)
        self.assertIn(["git", "push", "-u", "origin", "new-out"], calls_dirty)

        # Case 2: Clean working tree, custom message NOT prompted, still pushes ahead commits
        calls_clean = []

        def fake_run_clean(cmd, cwd=cloud_build_flow.REPO_ROOT, check=True, capture=False):
            calls_clean.append(cmd)
            if cmd[:3] == ["git", "status", "--porcelain"]:
                return subprocess.CompletedProcess(cmd, 0, stdout="", stderr="")
            if cmd[:3] == ["git", "rev-parse", "--abbrev-ref"]:
                return subprocess.CompletedProcess(cmd, 0, stdout="origin/new-out\n", stderr="")
            if cmd[:3] == ["git", "rev-list", "--count"]:
                return subprocess.CompletedProcess(cmd, 0, stdout="2\n", stderr="")
            return subprocess.CompletedProcess(cmd, 0, stdout="", stderr="")

        with mock.patch.object(cloud_build_flow, "_run", side_effect=fake_run_clean):
            cloud_build_flow._commit_and_push_branch("new-out", "devDebug", 269, False, prompt_fn=lambda _: "should-not-prompt")

        self.assertFalse(any(c[:2] == ["git", "commit"] for c in calls_clean))
        self.assertIn(["git", "push", "-u", "origin", "new-out"], calls_clean)


if __name__ == "__main__":
    unittest.main()
