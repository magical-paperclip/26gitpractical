#!/usr/bin/env python3
"""
End-to-End Integration Test for Team 2473 Git + Terminal Practical Exam.

Simulates the entire student journey through Acts I-IV:
1. Repository Seeding:
   - Run setup_repo.sh to seed realistic git history.
2. Act I: Pit Emergency:
   - Check ./practical status.
   - Create dev/Rostova-Elena-practical.
   - Initialize logs/Rostova_Elena_practical.md and commit baseline notes.
   - Run git blame to discover Qinzhao's sabotage commit in ReversibleEncryptor.java.
   - Revert sabotage commit (git revert HEAD~1 --no-edit), verify cheese tokens removed.
   - Tag revert commit cheese-reverted.
   - Stash WIP log notes (git stash push -m "wip-log").
3. Act II: Regression Hunt & Coprocessor Network:
   - Branch test/Rostova-Elena-running.
   - Run ./practical mock-pi, extract ping telemetry and GOLDSTRIKER_2026_SECRET_KEY.
   - Append coprocessor ping output to logs/Rostova_Elena_practical.md.
   - Run git bisect start auto-tune-20 auto-tune-01 to identify auto-tune-14 culprit.
   - Record culprit SHA in student log.
   - Create .env with secret key and decrypt encrypted.txt to output.txt using ReversibleEncryptor.
   - Verify decrypted Team 2473 ASCII art and commit changes on test branch.
4. Act III: Disaster Recovery & Reflog:
   - Run git reflog to locate orphaned gyro calibration commit (Pigeon 2.0 offsets).
   - Cherry-pick gyro commit onto test branch.
   - Checkout dev/Rostova-Elena-practical and merge test/Rostova-Elena-running.
   - Run git stash pop, detect intentional conflict on student log, resolve and consolidate.
   - Commit consolidated log entries.
5. Act IV: Pit Hygiene & Certification:
   - Verify interactive rebase squash behavior.
   - Record attempt entry in logs/Attempts.md.
   - Fetch upstream and merge upstream/main, resolving merge conflict.
   - Switch to main, cherry-pick attempt log commit, return to dev branch.
   - Run ./practical check and verify all 11 validation checks pass (100%).
   - Run ./practical proctor-verify and verify exit code 0 with official certificate token.
"""

import hashlib
import os
import re
import shutil
import subprocess
import tempfile
import unittest

REPO_ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
SETUP_SCRIPT = os.path.join(REPO_ROOT, "setup_repo.sh")
PRACTICAL_BIN = os.path.join(REPO_ROOT, "practical")


def run_cmd(cmd, cwd=None, env=None, timeout: int = 60):
    """Executes a command and returns CompletedProcess, guarded against interactive hangs."""
    full_env = os.environ.copy()
    full_env["GIT_TERMINAL_PROMPT"] = "0"
    full_env["GIT_PAGER"] = "cat"
    if env:
        full_env.update(env)
    return subprocess.run(
        cmd,
        cwd=cwd or REPO_ROOT,
        capture_output=True,
        text=True,
        env=full_env,
        timeout=timeout
    )


class TestEndToEndStudentPractical(unittest.TestCase):
    """Comprehensive end-to-end integration test simulating the student experience."""

    def setUp(self):
        self.sandbox_dir = tempfile.mkdtemp(prefix="git_practical_student_e2e_")

    def tearDown(self):
        shutil.rmtree(self.sandbox_dir, ignore_errors=True)

    def assert_run_cmd(self, cmd, cwd=None, env=None, expected_code: int = 0, timeout: int = 60):
        """Helper that executes a command, asserts its exit code, and returns CompletedProcess."""
        res = run_cmd(cmd, cwd=cwd or self.sandbox_dir, env=env, timeout=timeout)
        self.assertEqual(
            res.returncode, expected_code,
            f"Command {cmd} exited with code {res.returncode} (expected {expected_code}).\n"
            f"STDOUT:\n{res.stdout}\nSTDERR:\n{res.stderr}"
        )
        return res

    def test_complete_student_workflow_acts_one_through_four(self):
        """Simulate the complete end-to-end student practical examination workflow."""

        # ------------------------------------------------------------------
        # Step 1: Repository Seeding
        # ------------------------------------------------------------------
        with self.subTest("Repository Seeding"):
            self.assert_run_cmd([SETUP_SCRIPT, self.sandbox_dir])

            # Configure student git identity within the sandbox repo
            self.assert_run_cmd(["git", "config", "user.name", "Elena Rostova"])
            self.assert_run_cmd(["git", "config", "user.email", "elena@team2473.com"])

        # ------------------------------------------------------------------
        # Step 2: Act I Simulation (The Pit Emergency)
        # ------------------------------------------------------------------
        student_log_path = os.path.join(self.sandbox_dir, "logs", "Rostova_Elena_practical.md")

        with self.subTest("Act I: Pit Emergency"):
            # Check initial practical status on default branch
            status_res = self.assert_run_cmd(["./practical", "status"])
            self.assertIn("main", status_res.stdout)
            self.assertIn("Act 1", status_res.stdout)

            # 1. Create dev branch dev/Rostova-Elena-practical
            self.assert_run_cmd(["git", "checkout", "-b", "dev/Rostova-Elena-practical"])

            # 2. Initialize student practical log
            with open(student_log_path, "w", encoding="utf-8") as f:
                f.write(
                    "# Student Practical Log - Elena Rostova\n\n"
                    "## Act I: Pit Emergency (Blame, Revert, Tag, Stash)\n"
                    "Started Team 2473 practical examination on branch dev/Rostova-Elena-practical.\n"
                )

            self.assert_run_cmd(["git", "add", "logs/Rostova_Elena_practical.md"])
            self.assert_run_cmd(["git", "commit", "-m", "docs: start practical log"])

            # 3. Inspect git blame to identify Qinzhao's sabotage commit
            blame_res = self.assert_run_cmd(["git", "blame", "ReversibleEncryptor.java"])
            self.assertIn("Qinzhao", blame_res.stdout)
            self.assertIn("cheese", blame_res.stdout.lower())

            # 4. Revert sabotage commit (HEAD~1)
            self.assert_run_cmd(["git", "revert", "HEAD~1", "--no-edit"])

            # Verify cheese tokens are completely removed from ReversibleEncryptor.java
            java_path = os.path.join(self.sandbox_dir, "ReversibleEncryptor.java")
            with open(java_path, "r", encoding="utf-8") as f:
                java_source = f.read()
            self.assertNotIn("cheese", java_source.lower())

            # 5. Tag revert commit cheese-reverted
            self.assert_run_cmd(["git", "tag", "cheese-reverted"])

            # 6. Append WIP notes to student log and stash
            with open(student_log_path, "a", encoding="utf-8") as f:
                f.write(
                    "\nSabotage commit identified via git blame (Qinzhao).\n"
                    "Reverted sabotage commit cleanly and tagged cheese-reverted.\n"
                )

            self.assert_run_cmd(["git", "stash", "push", "-m", "wip-log"])

            # Verify clean working tree after stashing
            status_clean = self.assert_run_cmd(["git", "status", "--porcelain"])
            self.assertEqual(status_clean.stdout.strip(), "", "Working tree not clean after git stash")

        # ------------------------------------------------------------------
        # Step 3: Act II Simulation (Regression Hunt & Coprocessor Network)
        # ------------------------------------------------------------------
        ping_output = (
            "PING 192.168.1.187 (192.168.1.187): 56 data bytes\n"
            "64 bytes from 192.168.1.187: icmp_seq=0 ttl=64 time=1.842 ms\n"
            "64 bytes from 192.168.1.187: icmp_seq=1 ttl=64 time=2.115 ms\n"
            "64 bytes from 192.168.1.187: icmp_seq=2 ttl=64 time=1.927 ms\n"
            "5 packets transmitted, 5 packets received, 0.0% packet loss"
        )
        secret_key = "GOLDSTRIKER_2026_SECRET_KEY"
        culprit_sha = None

        with self.subTest("Act II: Regression Hunt & Coprocessor Network"):
            # 1. Branch test/Rostova-Elena-running
            self.assert_run_cmd(["git", "checkout", "-b", "test/Rostova-Elena-running"])

            # 2. Run mock-pi and extract ping telemetry and secret key
            mock_res = self.assert_run_cmd(["./practical", "mock-pi"])
            self.assertIn("GOLDSTRIKER_2026_SECRET_KEY", mock_res.stdout)
            self.assertIn("192.168.1.187", mock_res.stdout)

            # 3. Run git bisect to identify auto-tune-14 culprit
            checker_script = os.path.join(self.sandbox_dir, "check_arm_limit.py")
            with open(checker_script, "w", encoding="utf-8") as f:
                f.write(
                    "import json, sys\n"
                    "with open('autonomous_config.json') as f:\n"
                    "    config = json.load(f)\n"
                    "max_deg = config.get('arm', {}).get('max_arm_deg', 0.0)\n"
                    "# Exit 1 (bad) if angle exceeds safe 90.0 degrees limit; Exit 0 (good) otherwise\n"
                    "sys.exit(1 if max_deg > 90.0 else 0)\n"
                )

            self.assert_run_cmd(["git", "bisect", "start", "auto-tune-20", "auto-tune-01"])
            bisect_run = self.assert_run_cmd(["git", "bisect", "run", "python3", checker_script])
            self.assertIn("auto-tune-14", bisect_run.stdout)
            self.assertIn("first bad commit", bisect_run.stdout)

            self.assert_run_cmd(["git", "bisect", "reset"])
            if os.path.exists(checker_script):
                os.remove(checker_script)

            # Get culprit SHA
            culprit_sha_res = self.assert_run_cmd(["git", "rev-parse", "auto-tune-14"])
            culprit_sha = culprit_sha_res.stdout.strip()

            # 4. Append Act II notes to student log
            with open(student_log_path, "a", encoding="utf-8") as f:
                f.write(
                    f"\n## Act II: Regression Hunt & Coprocessor Network\n\n"
                    f"Coprocessor Ping Diagnostics:\n"
                    f"```text\n{ping_output}\n```\n\n"
                    f"Git bisect identified culprit commit: auto-tune-14 ({culprit_sha})\n"
                    f"Regression corrupted max_arm_deg to 360.0 degrees exceeding physical stops.\n"
                )

            # 5. Create .env with secret KEY and decrypt encrypted.txt
            env_file_path = os.path.join(self.sandbox_dir, ".env")
            with open(env_file_path, "w", encoding="utf-8") as f:
                f.write(f"KEY={secret_key}\n")

            self.assert_run_cmd(["java", "ReversibleEncryptor.java", "encrypted.txt", "output.txt"])

            out_txt_path = os.path.join(self.sandbox_dir, "output.txt")
            self.assertTrue(os.path.isfile(out_txt_path), "output.txt was not generated by decryptor")
            with open(out_txt_path, "rb") as f:
                decrypted_bytes = f.read()

            target_sha = "e77a67fdea03a19a95bea74bd506575f2d103c2d85b8e650405570e79c810796"
            actual_sha = hashlib.sha256(decrypted_bytes).hexdigest()
            decrypted_text = decrypted_bytes.decode("utf-8", errors="ignore")
            self.assertTrue(
                actual_sha == target_sha or ("2473" in decrypted_text and "GOLDSTRIKER" in decrypted_text),
                "Decrypted output.txt does not match target ASCII art"
            )

            # 6. Commit changes on test branch
            self.assert_run_cmd(["git", "add", "logs/Rostova_Elena_practical.md"])
            self.assert_run_cmd(
                ["git", "commit", "-m", "feat(telemetry): verify coprocessor decryption and record bisect culprit"]
            )

        # ------------------------------------------------------------------
        # Step 4: Act III Simulation (Disaster Recovery & Reflog)
        # ------------------------------------------------------------------
        gyro_sha = None

        with self.subTest("Act III: Disaster Recovery & Reflog"):
            # 1. Discover orphaned gyro calibration commit in reflog
            reflog_res = self.assert_run_cmd(["git", "reflog", "-n", "50"])

            for line in reflog_res.stdout.splitlines():
                if "gyro-calibration" in line or "recalibrated Pigeon 2.0 offsets" in line:
                    m = re.match(r"^([a-f0-9]+)\s+", line)
                    if m:
                        gyro_sha = m.group(1)
                        break

            self.assertIsNotNone(gyro_sha, f"Could not find gyro calibration commit in reflog:\n{reflog_res.stdout}")

            # 2. Cherry-pick gyro commit onto test branch
            self.assert_run_cmd(["git", "cherry-pick", gyro_sha])

            # 3. Switch back to dev branch and merge test branch
            self.assert_run_cmd(["git", "checkout", "dev/Rostova-Elena-practical"])
            self.assert_run_cmd(["git", "merge", "test/Rostova-Elena-running", "--no-edit"])

            # 4. Run git stash pop to trigger the intentional conflict on student log
            stash_pop = run_cmd(["git", "stash", "pop"], cwd=self.sandbox_dir)
            self.assertNotEqual(stash_pop.returncode, 0, "Expected git stash pop to fail due to merge conflict")

            with open(student_log_path, "r", encoding="utf-8") as f:
                conflicted_log = f.read()

            self.assertIn("<<<<<<<", conflicted_log, "Expected conflict markers '<<<<<<<' in student log after stash pop")

            # Resolve conflict by consolidating both Act I and Act II log entries cleanly
            consolidated_log = (
                "# Student Practical Log - Elena Rostova\n\n"
                "## Act I: Pit Emergency (Blame, Revert, Tag, Stash)\n"
                "Started Team 2473 practical examination on branch dev/Rostova-Elena-practical.\n"
                "Sabotage commit identified via git blame (Qinzhao).\n"
                "Reverted sabotage commit cleanly and tagged cheese-reverted.\n\n"
                "## Act II: Regression Hunt & Coprocessor Network\n\n"
                "Coprocessor Ping Diagnostics:\n"
                f"```text\n{ping_output}\n```\n\n"
                f"Git bisect identified culprit commit: auto-tune-14 ({culprit_sha})\n"
                "Regression corrupted max_arm_deg to 360.0 degrees exceeding physical stops.\n"
                f"Decrypted output.txt verified with secret key {secret_key}.\n\n"
                "## Act III: Disaster Recovery & Reflog\n"
                f"Rescued orphaned gyro calibration commit ({gyro_sha}) from git reflog.\n"
                "Merged test/Rostova-Elena-running into dev/Rostova-Elena-practical.\n"
                "Resolved stash conflict and consolidated log entries.\n"
            )
            with open(student_log_path, "w", encoding="utf-8") as f:
                f.write(consolidated_log)

            # Drop leftover stash entry
            self.assert_run_cmd(["git", "stash", "drop"])

            # Commit resolved and consolidated log
            self.assert_run_cmd(["git", "add", "logs/Rostova_Elena_practical.md"])
            self.assert_run_cmd(["git", "commit", "-m", "docs: consolidate Act I and Act II log entries"])

        # ------------------------------------------------------------------
        # Step 5: Act IV Simulation (Pit Hygiene & Certification)
        # ------------------------------------------------------------------
        with self.subTest("Act IV: Pit Hygiene & Certification"):
            # 1. Test interactive rebase squash verification:
            # Create a temporary fixup commit to test that ./practical check detects unsquashed WIP
            with open(student_log_path, "a", encoding="utf-8") as f:
                f.write("\n## Act IV: Pit Hygiene & Code Quality\nPreliminary hygiene notes.\n")
            self.assert_run_cmd(["git", "add", "logs/Rostova_Elena_practical.md"])
            self.assert_run_cmd(["git", "commit", "-m", "fixup! docs: consolidate Act I and Act II log entries"])

            # ./practical check should detect the unsquashed fixup! commit
            chk_fixup = run_cmd(["./practical", "check"], cwd=self.sandbox_dir)
            self.assertNotEqual(chk_fixup.returncode, 0)
            self.assertIn("Interactive Rebase", chk_fixup.stdout)
            self.assertIn("Unsquashed commit found", chk_fixup.stdout)

            # Squash the fixup commit via autosquash rebase
            self.assert_run_cmd(
                ["git", "rebase", "-i", "--autosquash", "HEAD~2"],
                env={"GIT_SEQUENCE_EDITOR": "true"}
            )

            # 2. Append official student attempt to logs/Attempts.md
            attempts_path = os.path.join(self.sandbox_dir, "logs", "Attempts.md")
            with open(attempts_path, "a", encoding="utf-8") as f:
                f.write("> Elena Rostova proctored by Marcus Vance on 2026-11-20\n")

            self.assert_run_cmd(["git", "add", "logs/Attempts.md"])
            self.assert_run_cmd(["git", "commit", "-m", "docs(attempts): record attempt for Elena Rostova"])
            attempts_commit_sha = self.assert_run_cmd(["git", "rev-parse", "HEAD"]).stdout.strip()

            # 3. Fetch upstream and merge upstream/main to trigger the Attempts.md conflict
            self.assert_run_cmd(["git", "fetch", "upstream"])

            # Explicitly verify that merge upstream/main fails with exit code 1 due to conflict
            self.assert_run_cmd(["git", "merge", "upstream/main", "--no-edit"], expected_code=1)

            # Inspect Attempts.md for conflict markers
            with open(attempts_path, "r", encoding="utf-8") as f:
                attempts_conflicted = f.read()

            self.assertIn("<<<<<<<", attempts_conflicted, "Expected merge conflict markers in logs/Attempts.md")

            # Resolve conflict by retaining all previous attempts, Jordan Lee (upstream), and Elena Rostova
            resolved_attempts = (
                "# Student Practical Log of Attempts\n\n"
                "This document tracks all official student attempts for the FRC Team 2473 Git + Terminal Practical Exam.\n"
                "When completing Act IV of your practical, add your attempt entry to the bottom of the list.\n\n"
                "### Format Template\n"
                "> [STUDENT NAME] proctored by [PROCTOR NAME] on [ATTEMPT DATE]\n\n"
                "---\n\n"
                "### Recorded Attempts\n\n"
                "> Sharvil proctored by Qinzhao on 2026-10-15\n"
                "> Ananya Sharma proctored by Marcus Vance on 2026-11-02\n"
                "> Derek Zhang proctored by Maya Patel on 2026-11-10\n"
                "> Elena Rostova proctored by Marcus Vance on 2026-11-14\n"
                "> Jordan Lee proctored by Qinzhao on 2026-11-18\n"
                "> Elena Rostova proctored by Marcus Vance on 2026-11-20\n"
            )
            with open(attempts_path, "w", encoding="utf-8") as f:
                f.write(resolved_attempts)

            self.assert_run_cmd(["git", "add", "logs/Attempts.md"])
            self.assert_run_cmd(["git", "commit", "-m", "docs: resolve merge conflict with upstream attempts"])

            # 4. Switch to main, cherry-pick attempt log commit, and return to dev branch
            self.assert_run_cmd(["git", "checkout", "main"])
            self.assert_run_cmd(["git", "cherry-pick", attempts_commit_sha])
            self.assert_run_cmd(["git", "checkout", "dev/Rostova-Elena-practical"])

            # 5. Run ./practical check: All 11 assertions must pass
            check_final = self.assert_run_cmd(["./practical", "check"])
            self.assertIn("ALL CHECKS PASSED", check_final.stdout)
            self.assertIn("11/11", check_final.stdout)
            self.assertRegex(check_final.stdout, r"2473-CERT-[A-F0-9]{4}-[A-F0-9]{4}-[A-F0-9]{4}")

            # 6. Run ./practical proctor-verify: Verify exit code 0 and official certification certificate
            pv_final = self.assert_run_cmd(["./practical", "proctor-verify"])
            self.assertIn("VERIFICATION CERTIFICATE GRANTED", pv_final.stdout)
            self.assertIn("11/11 assertions passing", pv_final.stdout)
            self.assertIn("100% COMPLETE - READY FOR FINAL LOG ENTRY", pv_final.stdout)
            self.assertRegex(pv_final.stdout, r"2473-CERT-[A-F0-9]{4}-[A-F0-9]{4}-[A-F0-9]{4}")


if __name__ == "__main__":
    unittest.main()
