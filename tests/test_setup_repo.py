#!/usr/bin/env python3
"""
Unit tests for setup_repo.sh (Repository Seeding Script).

Verifies that setup_repo.sh creates a realistic, complete Git repository
matching all requirements for the Team 2473 Git + Terminal Practical Exam:
1. Initial baseline commit with all core files.
2. 20 auto-tune calibration commits (auto-tune-01 to auto-tune-20),
   with auto-tune-14 introducing the arm angle limit regression (360.0 vs 85.0).
3. Sabotage commit by Qinzhao (Chaos Goblin) with cheese tokens in ReversibleEncryptor.java.
4. Orphaned detached HEAD commit in git reflog with Pigeon 2.0 gyro calibration offsets.
5. Simulated upstream remote and upstream/main branch with conflicting attempt entry in logs/Attempts.md.
6. Clean execution, support for target dir argument, in-place execution, and idempotence.
"""

import json
import os
import re
import shutil
import stat
import subprocess
import tempfile
import unittest

REPO_ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
SETUP_SCRIPT = os.path.join(REPO_ROOT, "setup_repo.sh")


def run_cmd(cmd, cwd=None, env=None):
    """Executes a command and returns CompletedProcess."""
    full_env = os.environ.copy()
    if env:
        full_env.update(env)
    return subprocess.run(
        cmd,
        cwd=cwd or REPO_ROOT,
        capture_output=True,
        text=True,
        env=full_env
    )


class TestSetupRepoScript(unittest.TestCase):
    """Test suite for setup_repo.sh."""

    @classmethod
    def setUpClass(cls):
        # We will create a fresh seeded repo for shared inspection tests to speed up suite
        cls.shared_tmpdir = tempfile.mkdtemp(prefix="git_practical_seed_shared_")
        cls.seed_res = run_cmd([SETUP_SCRIPT, cls.shared_tmpdir])

    @classmethod
    def tearDownClass(cls):
        shutil.rmtree(cls.shared_tmpdir, ignore_errors=True)

    def test_01_script_file_exists_and_executable(self):
        """setup_repo.sh must exist in repository root and have execute permissions."""
        self.assertTrue(os.path.isfile(SETUP_SCRIPT), f"setup_repo.sh not found at {SETUP_SCRIPT}")
        file_stat = os.stat(SETUP_SCRIPT)
        is_executable = bool(file_stat.st_mode & (stat.S_IXUSR | stat.S_IXGRP | stat.S_IXOTH))
        self.assertTrue(is_executable, "setup_repo.sh is not marked executable (chmod +x)")

    def test_02_script_executes_successfully(self):
        """setup_repo.sh should exit with status code 0 and emit confirmation output."""
        self.assertEqual(
            self.seed_res.returncode, 0,
            f"setup_repo.sh failed:\nSTDOUT: {self.seed_res.stdout}\nSTDERR: {self.seed_res.stderr}"
        )
        self.assertTrue(
            len(self.seed_res.stdout.strip()) > 0,
            "setup_repo.sh produced no output"
        )

    def test_03_baseline_commit_and_core_files(self):
        """Baseline initial commit must contain all required core files."""
        # Check git root commit
        rev_res = run_cmd(["git", "rev-list", "--max-parents=0", "HEAD"], cwd=self.shared_tmpdir)
        self.assertEqual(rev_res.returncode, 0)
        root_commit = rev_res.stdout.strip().splitlines()[0]

        # List files in root commit
        tree_res = run_cmd(["git", "ls-tree", "--name-only", "-r", root_commit], cwd=self.shared_tmpdir)
        self.assertEqual(tree_res.returncode, 0)
        root_files = tree_res.stdout.splitlines()

        required_files = [
            "ReversibleEncryptor.java",
            "checks.xml",
            ".gitignore",
            "encrypted.txt",
            "practical",
            "logs/Attempts.md",
            "logs/MDFormattingGuide.md",
            "autonomous_config.json",
            "subsystems/ArmLimits.properties",
        ]
        for req in required_files:
            self.assertIn(req, root_files, f"Core file '{req}' missing from baseline commit {root_commit}")

        # Baseline ReversibleEncryptor.java must NOT contain cheese
        cat_java = run_cmd(["git", "show", f"{root_commit}:ReversibleEncryptor.java"], cwd=self.shared_tmpdir)
        self.assertEqual(cat_java.returncode, 0)
        self.assertNotIn("cheese", cat_java.stdout.lower(), "Baseline Java file should not contain cheese tokens")

    def test_04_twenty_auto_tune_commits_and_tags(self):
        """Verifies 20 auto-tune commits exist with corresponding tags and correct regression in auto-tune-14."""
        for i in range(1, 21):
            tag_name = f"auto-tune-{i:02d}"
            # Verify tag exists
            tag_res = run_cmd(["git", "rev-parse", "--verify", tag_name], cwd=self.shared_tmpdir)
            self.assertEqual(tag_res.returncode, 0, f"Git tag '{tag_name}' does not exist")
            tag_sha = tag_res.stdout.strip()

            # Verify commit message
            log_res = run_cmd(["git", "log", "-1", "--format=%s", tag_sha], cwd=self.shared_tmpdir)
            self.assertEqual(log_res.returncode, 0)
            self.assertIn(tag_name, log_res.stdout, f"Commit message for {tag_name} missing tag reference")

            # Check arm limit in telemetry files
            # 1. Check autonomous_config.json
            cat_json = run_cmd(["git", "show", f"{tag_sha}:autonomous_config.json"], cwd=self.shared_tmpdir)
            self.assertEqual(cat_json.returncode, 0, f"autonomous_config.json missing in commit {tag_name}")
            config = json.loads(cat_json.stdout)
            arm_deg_json = config.get("arm", {}).get("max_arm_deg")

            # 2. Check subsystems/ArmLimits.properties
            cat_props = run_cmd(["git", "show", f"{tag_sha}:subsystems/ArmLimits.properties"], cwd=self.shared_tmpdir)
            self.assertEqual(cat_props.returncode, 0, f"subsystems/ArmLimits.properties missing in {tag_name}")
            prop_match = re.search(r"max_arm_deg\s*=\s*([0-9.]+)", cat_props.stdout)
            self.assertIsNotNone(prop_match, f"max_arm_deg not found in properties file for {tag_name}")
            arm_deg_props = float(prop_match.group(1))

            if i < 14:
                self.assertEqual(arm_deg_json, 85.0, f"{tag_name} json max_arm_deg should be 85.0, got {arm_deg_json}")
                self.assertEqual(arm_deg_props, 85.0, f"{tag_name} props max_arm_deg should be 85.0, got {arm_deg_props}")
            else:
                # 14 through 20 should have the regression angle 360.0
                self.assertEqual(
                    arm_deg_json, 360.0,
                    f"{tag_name} json max_arm_deg should be regression value 360.0, got {arm_deg_json}"
                )
                self.assertEqual(
                    arm_deg_props, 360.0,
                    f"{tag_name} props max_arm_deg should be regression value 360.0, got {arm_deg_props}"
                )

    def test_05_sabotage_commit_by_qinzhao(self):
        """Sabotage commit must be authored by Qinzhao (Chaos Goblin) and contain cheese tokens."""
        # Find commit with author Qinzhao
        log_res = run_cmd(
            ["git", "log", "-n", "5", "--format=%H|%an|%ae|%s"],
            cwd=self.shared_tmpdir
        )
        self.assertEqual(log_res.returncode, 0)

        found_sabotage = False
        sabotage_sha = None
        for line in log_res.stdout.splitlines():
            parts = line.split("|")
            if len(parts) >= 4:
                sha, author_name, author_email, msg = parts[0], parts[1], parts[2], parts[3]
                if "qinzhao" in author_name.lower() or "qinzhao" in author_email.lower():
                    found_sabotage = True
                    sabotage_sha = sha
                    self.assertIn("Chaos Goblin", author_name, "Author name must include 'Chaos Goblin'")
                    self.assertEqual("qinzhao@team2473.com", author_email)
                    break

        self.assertTrue(found_sabotage, "Sabotage commit authored by Qinzhao not found in recent history")

        # Check diff of sabotage commit contains cheese tokens
        diff_res = run_cmd(["git", "show", sabotage_sha, "--", "ReversibleEncryptor.java"], cwd=self.shared_tmpdir)
        self.assertEqual(diff_res.returncode, 0)
        diff_text = diff_res.stdout
        self.assertIn("FileCheeseStream", diff_text, "Sabotage commit missing FileCheeseStream")
        self.assertIn("scanner.cheese()", diff_text, "Sabotage commit missing scanner.cheese()")

        # Verify HEAD currently contains cheese tokens
        head_java = run_cmd(["git", "show", "HEAD:ReversibleEncryptor.java"], cwd=self.shared_tmpdir)
        self.assertEqual(head_java.returncode, 0)
        self.assertIn("cheese", head_java.stdout.lower(), "HEAD of main must contain sabotage cheese before student reverts")

        # Verify that sabotage commit cleanly reverts with git revert
        test_branch = "test-revert-sabotage"
        run_cmd(["git", "checkout", "-b", test_branch], cwd=self.shared_tmpdir)
        try:
            revert_res = run_cmd(["git", "revert", "--no-edit", "HEAD"], cwd=self.shared_tmpdir)
            self.assertEqual(revert_res.returncode, 0, f"git revert failed: {revert_res.stderr}")
            reverted_java = run_cmd(["git", "show", "HEAD:ReversibleEncryptor.java"], cwd=self.shared_tmpdir)
            self.assertEqual(reverted_java.returncode, 0)
            self.assertNotIn("cheese", reverted_java.stdout.lower(), "Reverted Java file still contains cheese")
        finally:
            run_cmd(["git", "checkout", "main"], cwd=self.shared_tmpdir)
            run_cmd(["git", "branch", "-D", test_branch], cwd=self.shared_tmpdir)

    def test_06_detached_head_orphaned_reflog_commit(self):
        """Detached HEAD commit with gyro calibration offsets must exist in git reflog and be orphaned."""
        reflog_res = run_cmd(["git", "reflog", "-n", "30"], cwd=self.shared_tmpdir)
        self.assertEqual(reflog_res.returncode, 0)
        self.assertIn(
            "gyro-calibration: recalibrated Pigeon 2.0 offsets",
            reflog_res.stdout,
            "Reflog missing detached gyro calibration commit"
        )

        # Extract commit hash from reflog
        match = re.search(r"([0-9a-f]{7,40})\s+HEAD@\{[0-9]+\}:\s+commit:\s+gyro-calibration: recalibrated Pigeon 2.0 offsets", reflog_res.stdout)
        self.assertIsNotNone(match, "Could not extract gyro commit hash from git reflog")
        gyro_sha = match.group(1)

        # Verify commit is NOT on main branch (it is truly orphaned)
        contains_res = run_cmd(["git", "branch", "--contains", gyro_sha], cwd=self.shared_tmpdir)
        self.assertEqual(contains_res.returncode, 0)
        branches = [b.strip().replace("*", "").strip() for b in contains_res.stdout.splitlines() if b.strip()]
        self.assertNotIn("main", branches, f"Gyro commit {gyro_sha} should be orphaned and not on branch main")

        # Verify commit contents
        show_res = run_cmd(["git", "show", gyro_sha], cwd=self.shared_tmpdir)
        self.assertEqual(show_res.returncode, 0)
        self.assertTrue(
            "pigeon" in show_res.stdout.lower() or "gyro" in show_res.stdout.lower(),
            f"Commit {gyro_sha} did not contain pigeon/gyro content"
        )

    def test_07_simulated_upstream_remote_and_merge_conflict(self):
        """Upstream remote/main must exist and cause a merge conflict when student adds an attempt."""
        # 1. Verify upstream remote exists
        remote_res = run_cmd(["git", "remote", "get-url", "upstream"], cwd=self.shared_tmpdir)
        self.assertEqual(remote_res.returncode, 0, "Git remote 'upstream' does not exist")

        # 2. Verify upstream/main branch can be parsed
        rev_res = run_cmd(["git", "rev-parse", "--verify", "upstream/main"], cwd=self.shared_tmpdir)
        self.assertEqual(rev_res.returncode, 0, "upstream/main ref not found")
        upstream_sha = rev_res.stdout.strip()

        # 3. Check upstream/main contains conflicting attempt in logs/Attempts.md
        cat_upstream = run_cmd(["git", "show", f"{upstream_sha}:logs/Attempts.md"], cwd=self.shared_tmpdir)
        self.assertEqual(cat_upstream.returncode, 0)
        upstream_attempts = cat_upstream.stdout

        cat_main = run_cmd(["git", "show", "HEAD:logs/Attempts.md"], cwd=self.shared_tmpdir)
        self.assertEqual(cat_main.returncode, 0)
        main_attempts = cat_main.stdout

        # Upstream must have an attempt entry not present in main
        self.assertNotEqual(upstream_attempts, main_attempts, "upstream/main logs/Attempts.md should differ from main")
        self.assertIn("proctored by", upstream_attempts)

        # 4. Test actual merge conflict generation in a temporary branch
        test_branch = "test-conflict-sim"
        run_cmd(["git", "checkout", "-b", test_branch], cwd=self.shared_tmpdir)
        try:
            attempts_file = os.path.join(self.shared_tmpdir, "logs", "Attempts.md")
            with open(attempts_file, "a", encoding="utf-8") as f:
                f.write("> Test Student proctored by Mentor on 2026-11-20\n")
            run_cmd(["git", "commit", "-am", "test: student attempt"], cwd=self.shared_tmpdir)

            merge_res = run_cmd(["git", "merge", "upstream/main"], cwd=self.shared_tmpdir)
            self.assertNotEqual(merge_res.returncode, 0, "Merge should produce a conflict")
            with open(attempts_file, "r", encoding="utf-8") as f:
                content = f.read()
            self.assertIn("<<<<<<< HEAD", content, "Conflict marker <<<<<<< HEAD missing from Attempts.md")
            self.assertIn(">>>>>>> upstream/main", content, "Conflict marker >>>>>>> upstream/main missing from Attempts.md")
        finally:
            run_cmd(["git", "merge", "--abort"], cwd=self.shared_tmpdir)
            run_cmd(["git", "checkout", "main"], cwd=self.shared_tmpdir)
            run_cmd(["git", "branch", "-D", test_branch], cwd=self.shared_tmpdir)

    def test_08_run_in_place_in_working_directory(self):
        """setup_repo.sh should work when executed from inside a target directory with no arguments."""
        with tempfile.TemporaryDirectory(prefix="git_practical_inplace_") as tmpdir:
            res = run_cmd([SETUP_SCRIPT], cwd=tmpdir)
            self.assertEqual(res.returncode, 0, f"In-place run failed: {res.stderr}")

            # Verify git repo was initialized in tmpdir
            git_res = run_cmd(["git", "status"], cwd=tmpdir)
            self.assertEqual(git_res.returncode, 0, "git repo was not initialized in working directory")

            # Verify HEAD commit has sabotage
            show_res = run_cmd(["git", "show", "HEAD:ReversibleEncryptor.java"], cwd=tmpdir)
            self.assertEqual(show_res.returncode, 0)
            self.assertIn("cheese", show_res.stdout.lower())

    def test_09_idempotence(self):
        """Running setup_repo.sh multiple times on an already seeded repo should complete cleanly."""
        with tempfile.TemporaryDirectory(prefix="git_practical_idempotent_") as tmpdir:
            # First run
            res1 = run_cmd([SETUP_SCRIPT, tmpdir])
            self.assertEqual(res1.returncode, 0)

            # Second run on same directory
            res2 = run_cmd([SETUP_SCRIPT, tmpdir])
            self.assertEqual(res2.returncode, 0, f"Second run failed: {res2.stderr}")

            # Verify core state intact
            check_res = run_cmd(["git", "rev-parse", "--verify", "auto-tune-20"], cwd=tmpdir)
            self.assertEqual(check_res.returncode, 0)

    def test_10_cli_argument_parsing(self):
        """Validates --help, -h, unknown option rejection, and multiple target directories guard."""
        # 1. --help and -h
        for flag in ["--help", "-h"]:
            res = run_cmd([SETUP_SCRIPT, flag])
            self.assertEqual(res.returncode, 0, f"Failed for {flag}")
            self.assertIn("Usage:", res.stdout)
            self.assertIn("--force", res.stdout)

        # 2. Unknown flags
        for bad_flag in ["--unknown-flag", "-z"]:
            res = run_cmd([SETUP_SCRIPT, bad_flag])
            self.assertEqual(res.returncode, 1, f"Should fail for {bad_flag}")
            self.assertIn("Unknown option", res.stderr)

        # 3. Multiple positional arguments
        res_multi = run_cmd([SETUP_SCRIPT, "/tmp/dirA", "/tmp/dirB"])
        self.assertEqual(res_multi.returncode, 1)
        self.assertIn("Multiple target directories", res_multi.stderr)

    def test_11_safety_guard_rejects_dev_repo(self):
        """Running setup_repo.sh on the development source repo without --force must exit 1."""
        # Invoked with explicit dev repo path
        res1 = run_cmd([SETUP_SCRIPT, REPO_ROOT])
        self.assertEqual(res1.returncode, 1)
        self.assertIn("Refusing to seed over development source repository without --force", res1.stderr)

        # Invoked with no args inside dev repo directory
        res2 = run_cmd([SETUP_SCRIPT], cwd=REPO_ROOT)
        self.assertEqual(res2.returncode, 1)
        self.assertIn("Refusing to seed over development source repository without --force", res2.stderr)



if __name__ == "__main__":
    unittest.main()
