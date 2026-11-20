import hashlib
import os
import re
import shutil
import stat
import subprocess
import tempfile
import unittest

REPO_ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
PRACTICAL_BIN = os.path.join(REPO_ROOT, "practical")


def run_cmd(cmd, cwd=None, env=None):
    """Helper to run a shell command and return CompletedProcess."""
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


class TestVerifierCLIExistenceAndBasics(unittest.TestCase):
    """Tests the existence, permissions, and basic CLI invocation of ./practical."""

    def test_practical_file_exists_and_executable(self):
        """The practical script must exist in the root and have executable permissions."""
        self.assertTrue(os.path.isfile(PRACTICAL_BIN), f"practical script not found at {PRACTICAL_BIN}")
        file_stat = os.stat(PRACTICAL_BIN)
        is_executable = bool(file_stat.st_mode & (stat.S_IXUSR | stat.S_IXGRP | stat.S_IXOTH))
        self.assertTrue(is_executable, "practical script is not marked executable (chmod +x)")

    def test_practical_help_output(self):
        """./practical --help should exit with 0 and list all required subcommands."""
        res = run_cmd([PRACTICAL_BIN, "--help"])
        self.assertEqual(res.returncode, 0, f"Help command failed: {res.stderr}")
        for cmd in ["status", "check", "hint", "mock-pi", "proctor-verify"]:
            self.assertIn(cmd, res.stdout, f"Command '{cmd}' not found in help output")

    def test_practical_mock_pi(self):
        """./practical mock-pi should print coprocessor telemetry and decryption secret key."""
        res = run_cmd([PRACTICAL_BIN, "mock-pi"])
        self.assertEqual(res.returncode, 0, f"mock-pi command failed: {res.stderr}")
        self.assertIn("GOLDSTRIKER_2026_SECRET_KEY", res.stdout)
        self.assertIn("192.168.1.187", res.stdout)
        self.assertIn(".env", res.stdout)

    def test_practical_hint_general(self):
        """./practical hint with no args should list available hint acts."""
        res = run_cmd([PRACTICAL_BIN, "hint"])
        self.assertEqual(res.returncode, 0, f"hint command failed: {res.stderr}")
        self.assertIn("Act 1", res.stdout)
        self.assertIn("Act 2", res.stdout)
        self.assertIn("Act 3", res.stdout)
        self.assertIn("Act 4", res.stdout)

    def test_practical_hint_acts(self):
        """./practical hint [1-4] should return act-specific hints."""
        # Act 1
        res1 = run_cmd([PRACTICAL_BIN, "hint", "1"])
        self.assertEqual(res1.returncode, 0)
        self.assertTrue("revert" in res1.stdout.lower() or "cheese" in res1.stdout.lower())

        # Act 2
        res2 = run_cmd([PRACTICAL_BIN, "hint", "2"])
        self.assertEqual(res2.returncode, 0)
        self.assertTrue("bisect" in res2.stdout.lower() or "decrypt" in res2.stdout.lower())

        # Act 3
        res3 = run_cmd([PRACTICAL_BIN, "hint", "3"])
        self.assertEqual(res3.returncode, 0)
        self.assertTrue("reflog" in res3.stdout.lower() or "gyro" in res3.stdout.lower())

        # Act 4
        res4 = run_cmd([PRACTICAL_BIN, "hint", "4"])
        self.assertEqual(res4.returncode, 0)
        self.assertTrue("rebase" in res4.stdout.lower() or "squash" in res4.stdout.lower() or "attempts" in res4.stdout.lower())

    def test_practical_hint_invalid_act(self):
        """./practical hint with invalid act number should report invalid act and exit cleanly or with code 1."""
        res = run_cmd([PRACTICAL_BIN, "hint", "99"])
        self.assertTrue(res.returncode != 0 or "invalid" in res.stdout.lower() or "available" in res.stdout.lower())


class TestVerifierStatusAndChecks(unittest.TestCase):
    """Tests practical status and check commands under controlled mock git repository conditions."""

    def setUp(self):
        self.tmpdir = tempfile.mkdtemp(prefix="git_practical_test_")
        # Setup git repo in tmpdir
        subprocess.run(["git", "init", "-b", "main"], cwd=self.tmpdir, check=True, capture_output=True)
        subprocess.run(["git", "config", "user.name", "Test Runner"], cwd=self.tmpdir, check=True)
        subprocess.run(["git", "config", "user.email", "test@team2473.org"], cwd=self.tmpdir, check=True)

        # Copy practical binary and base files
        shutil.copy(PRACTICAL_BIN, os.path.join(self.tmpdir, "practical"))
        os.chmod(os.path.join(self.tmpdir, "practical"), 0o755)

        # Copy ReversibleEncryptor.java, checks.xml, encrypted.txt, and logs
        shutil.copy(os.path.join(REPO_ROOT, "ReversibleEncryptor.java"), os.path.join(self.tmpdir, "ReversibleEncryptor.java"))
        shutil.copy(os.path.join(REPO_ROOT, "checks.xml"), os.path.join(self.tmpdir, "checks.xml"))
        shutil.copy(os.path.join(REPO_ROOT, "encrypted.txt"), os.path.join(self.tmpdir, "encrypted.txt"))
        shutil.copytree(os.path.join(REPO_ROOT, "logs"), os.path.join(self.tmpdir, "logs"))

        # Commit initial state on main
        subprocess.run(["git", "add", "."], cwd=self.tmpdir, check=True)
        subprocess.run(["git", "commit", "-m", "feat: initial practical baseline"], cwd=self.tmpdir, check=True)

    def tearDown(self):
        shutil.rmtree(self.tmpdir, ignore_errors=True)

    def test_status_on_main(self):
        """./practical status should display current branch and pending acts without crashing."""
        res = subprocess.run(["./practical", "status"], cwd=self.tmpdir, capture_output=True, text=True)
        self.assertEqual(res.returncode, 0, f"Status failed on main: {res.stderr}")
        self.assertIn("main", res.stdout)
        self.assertIn("Act 1", res.stdout)

    def test_check_fails_on_main_due_to_branch(self):
        """./practical check should fail if run on main instead of dev/LASTNAME-FIRSTNAME-practical."""
        res = subprocess.run(["./practical", "check"], cwd=self.tmpdir, capture_output=True, text=True)
        self.assertNotEqual(res.returncode, 0, "Check should have failed on branch main")
        self.assertIn("branch", res.stdout.lower() + res.stderr.lower())

    def test_check_act1_branch_naming(self):
        """Check should validate branch naming conventions."""
        # Invalid branch name
        subprocess.run(["git", "checkout", "-b", "feature/my-work"], cwd=self.tmpdir, check=True)
        res = subprocess.run(["./practical", "check"], cwd=self.tmpdir, capture_output=True, text=True)
        self.assertNotEqual(res.returncode, 0)
        self.assertIn("branch", res.stdout.lower() + res.stderr.lower())

        # Valid branch name
        subprocess.run(["git", "checkout", "-b", "dev/Rostova-Elena-practical"], cwd=self.tmpdir, check=True)
        res2 = subprocess.run(["./practical", "check"], cwd=self.tmpdir, capture_output=True, text=True)
        # Should now pass branch check, but fail on missing log file or revert/tag
        self.assertNotIn("branch name", res2.stderr.lower())
        self.assertIn("logs/Rostova_Elena_practical.md", res2.stdout + res2.stderr)

    def test_check_act1_log_and_revert_tag(self):
        """Check should require student log and tagged revert commit."""
        subprocess.run(["git", "checkout", "-b", "dev/Rostova-Elena-practical"], cwd=self.tmpdir, check=True)

        # Create student log
        student_log = os.path.join(self.tmpdir, "logs", "Rostova_Elena_practical.md")
        with open(student_log, "w", encoding="utf-8") as f:
            f.write("# Elena Rostova Practical Log\nAct 1 started.\n")

        subprocess.run(["git", "add", "logs/Rostova_Elena_practical.md"], cwd=self.tmpdir, check=True)
        subprocess.run(["git", "commit", "-m", "docs: initialize student log"], cwd=self.tmpdir, check=True)

        res = subprocess.run(["./practical", "check"], cwd=self.tmpdir, capture_output=True, text=True)
        self.assertNotEqual(res.returncode, 0)
        self.assertTrue("revert" in res.stdout.lower() or "tag" in res.stdout.lower())

        # Tag commit with cheese-reverted
        subprocess.run(["git", "tag", "cheese-reverted"], cwd=self.tmpdir, check=True)

        # Re-run check; Act 1 checks should now pass
        res2 = subprocess.run(["./practical", "check"], cwd=self.tmpdir, capture_output=True, text=True)
        # Should proceed to Act 2 checks
        self.assertTrue("act 1" in res2.stdout.lower())

    def test_full_passing_lifecycle_and_verification_token(self):
        """Simulate complete successful practical and ensure check passes with certificate token."""
        branch_name = "dev/Rostova-Elena-practical"
        subprocess.run(["git", "checkout", "-b", branch_name], cwd=self.tmpdir, check=True)

        # 1. Student log with bisect culprit, ping output, and reflog notes
        student_log = os.path.join(self.tmpdir, "logs", "Rostova_Elena_practical.md")
        with open(student_log, "w", encoding="utf-8") as f:
            f.write(
                "# Elena Rostova Practical Log\n\n"
                "## Act 1\nReverted sabotage commit and tagged cheese-reverted.\n\n"
                "## Act 2\nPing diagnostics:\n"
                "```text\n"
                "PING 192.168.1.187 (192.168.1.187): 56 data bytes\n"
                "64 bytes from 192.168.1.187: icmp_seq=0 ttl=64 time=2.123 ms\n"
                "5 packets transmitted, 5 packets received, 0.0% packet loss\n"
                "```\n"
                "Git bisect identified culprit commit: auto-tune-14 (angle limits corrupted).\n\n"
                "## Act 3\nRescued orphaned gyro-calibration Pigeon 2.0 offsets commit from reflog.\n\n"
                "## Act 4\nInteractive rebase completed and Attempts.md updated.\n"
            )

        # 2. Tag cheese-reverted
        subprocess.run(["git", "tag", "cheese-reverted"], cwd=self.tmpdir, check=True)

        # 3. Simulate gyro commit
        subprocess.run(["git", "commit", "--allow-empty", "-m", "feat(gyro): recalibrated Pigeon 2.0 offsets"], cwd=self.tmpdir, check=True)

        # 4. Decrypted output matching target ASCII art
        key = "GOLDSTRIKER_2026_SECRET_KEY".encode("utf-8")
        with open(os.path.join(self.tmpdir, "encrypted.txt"), "rb") as f:
            enc = f.read()
        dec = bytes([b ^ key[i % len(key)] for i, b in enumerate(enc)])
        with open(os.path.join(self.tmpdir, "output.txt"), "wb") as f:
            f.write(dec)

        # 5. Attempts.md entry without conflict markers
        attempts_file = os.path.join(self.tmpdir, "logs", "Attempts.md")
        with open(attempts_file, "a", encoding="utf-8") as f:
            f.write("> Elena Rostova proctored by Marcus Vance on 2026-11-20\n")

        subprocess.run(["git", "add", "logs/"], cwd=self.tmpdir, check=True)
        subprocess.run(["git", "commit", "-m", "feat: complete practical tasks"], cwd=self.tmpdir, check=True)

        # Run ./practical check
        res = subprocess.run(["./practical", "check"], cwd=self.tmpdir, capture_output=True, text=True)
        self.assertEqual(res.returncode, 0, f"Check failed: {res.stdout}\n{res.stderr}")
        self.assertIn("ALL CHECKS PASSED", res.stdout)
        self.assertRegex(res.stdout, r"2473-CERT-[A-F0-9]{4}-[A-F0-9]{4}-[A-F0-9]{4}")

        # Run ./practical proctor-verify
        res_pv = subprocess.run(["./practical", "proctor-verify"], cwd=self.tmpdir, capture_output=True, text=True)
        self.assertEqual(res_pv.returncode, 0, f"Proctor verify failed: {res_pv.stdout}\n{res_pv.stderr}")
        self.assertIn("VERIFICATION CERTIFICATE", res_pv.stdout)
        self.assertIn("2473-CERT-", res_pv.stdout)


if __name__ == "__main__":
    unittest.main()
