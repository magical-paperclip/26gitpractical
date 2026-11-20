import os
import subprocess
import tempfile
import unittest
import xml.etree.ElementTree as ET

REPO_ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))

class TestReversibleEncryptor(unittest.TestCase):
    def setUp(self):
        self.key = "GOLDSTRIKER_2026_SECRET_KEY"
        self.plain_text = "TEAM 2473 GOLDSTRIKERS 2026 REEFSCAPE TELEMETRY OK\n"
        self.java_src = os.path.join(REPO_ROOT, "ReversibleEncryptor.java")
        self.checks_xml = os.path.join(REPO_ROOT, "checks.xml")
        self.gitignore = os.path.join(REPO_ROOT, ".gitignore")
        self.encrypted_file = os.path.join(REPO_ROOT, "encrypted.txt")
        self.attempts_log = os.path.join(REPO_ROOT, "logs", "Attempts.md")
        self.md_guide = os.path.join(REPO_ROOT, "logs", "MDFormattingGuide.md")

    @classmethod
    def tearDownClass(cls):
        class_file = os.path.join(REPO_ROOT, "ReversibleEncryptor.class")
        if os.path.isfile(class_file):
            os.remove(class_file)

    def test_java_file_exists_and_compiles(self):
        """ReversibleEncryptor.java must exist and compile cleanly."""
        self.assertTrue(os.path.isfile(self.java_src), "ReversibleEncryptor.java not found")
        res = subprocess.run(["javac", self.java_src], capture_output=True, text=True)
        self.assertEqual(res.returncode, 0, f"Compilation failed: {res.stderr}")

    def test_missing_args_exits_with_error(self):
        """ReversibleEncryptor must exit with status 1 if arguments are missing."""
        subprocess.run(["javac", self.java_src], check=True)
        with tempfile.TemporaryDirectory() as tmpdir:
            class_path = os.path.join(REPO_ROOT, "ReversibleEncryptor.class")
            subprocess.run(["cp", class_path, tmpdir], check=True)

            res = subprocess.run(["java", "ReversibleEncryptor"], cwd=tmpdir, capture_output=True, text=True)
            self.assertEqual(res.returncode, 1)
            self.assertIn("Usage:", res.stdout)

    def test_empty_key_throws_error(self):
        """ReversibleEncryptor must reject empty KEY in .env with clear error."""
        subprocess.run(["javac", self.java_src], check=True)
        with tempfile.TemporaryDirectory() as tmpdir:
            class_path = os.path.join(REPO_ROOT, "ReversibleEncryptor.class")
            subprocess.run(["cp", class_path, tmpdir], check=True)

            with open(os.path.join(tmpdir, ".env"), "w", encoding="utf-8") as f:
                f.write("KEY=\n")
            with open(os.path.join(tmpdir, "input.txt"), "w", encoding="utf-8") as f:
                f.write("test")

            res = subprocess.run(
                ["java", "ReversibleEncryptor", "input.txt", "output.txt"],
                cwd=tmpdir,
                capture_output=True,
                text=True
            )
            self.assertEqual(res.returncode, 1)
            self.assertIn("KEY cannot be empty in .env", res.stderr)

    def test_encrypt_decrypt_roundtrip(self):
        """Validates encryption and decryption matches byte-by-byte symmetric XOR logic."""
        res = subprocess.run(["javac", self.java_src], capture_output=True, text=True)
        self.assertEqual(res.returncode, 0, f"Compilation failed: {res.stderr}")

        with tempfile.TemporaryDirectory() as tmpdir:
            env_path = os.path.join(tmpdir, ".env")
            enc_path = os.path.join(tmpdir, "encrypted.txt")
            out_path = os.path.join(tmpdir, "output.txt")
            inp_path = os.path.join(tmpdir, "original.txt")

            with open(env_path, "w", encoding="utf-8") as f:
                f.write(f"KEY={self.key}\n")

            with open(inp_path, "w", encoding="utf-8") as f:
                f.write(self.plain_text)

            class_path = os.path.join(REPO_ROOT, "ReversibleEncryptor.class")
            self.assertTrue(os.path.isfile(class_path), "ReversibleEncryptor.class was not generated")
            subprocess.run(["cp", class_path, tmpdir], check=True)

            # 1. Encrypt input.txt -> encrypted.txt using Java
            run_res = subprocess.run(
                ["java", "ReversibleEncryptor", "original.txt", "encrypted.txt"],
                cwd=tmpdir,
                capture_output=True,
                text=True
            )
            self.assertEqual(run_res.returncode, 0, f"Java encryption failed: {run_res.stderr}")

            # Verify encrypted file bytes match manual XOR calculation
            with open(enc_path, "rb") as f:
                actual_enc_bytes = f.read()

            key_bytes = self.key.encode("utf-8")
            plain_bytes = self.plain_text.encode("utf-8")
            expected_enc_bytes = bytearray()
            for i, b in enumerate(plain_bytes):
                expected_enc_bytes.append(b ^ key_bytes[i % len(key_bytes)])
            self.assertEqual(actual_enc_bytes, bytes(expected_enc_bytes))

            # 2. Decrypt encrypted.txt -> output.txt using Java
            run_res2 = subprocess.run(
                ["java", "ReversibleEncryptor", "encrypted.txt", "output.txt"],
                cwd=tmpdir,
                capture_output=True,
                text=True
            )
            self.assertEqual(run_res2.returncode, 0, f"Java decryption failed: {run_res2.stderr}")

            with open(out_path, "r", encoding="utf-8") as f:
                decrypted = f.read()

            self.assertEqual(decrypted, self.plain_text)

    def test_repo_encrypted_payload(self):
        """encrypted.txt in root must decrypt cleanly with GOLDSTRIKER_2026_SECRET_KEY."""
        self.assertTrue(os.path.isfile(self.encrypted_file), "encrypted.txt not found")
        res = subprocess.run(["javac", self.java_src], capture_output=True, text=True)
        self.assertEqual(res.returncode, 0, f"Compilation failed: {res.stderr}")

        with tempfile.TemporaryDirectory() as tmpdir:
            env_path = os.path.join(tmpdir, ".env")
            enc_copy = os.path.join(tmpdir, "encrypted.txt")
            out_path = os.path.join(tmpdir, "output.txt")

            with open(env_path, "w", encoding="utf-8") as f:
                f.write(f"KEY={self.key}\n")

            class_path = os.path.join(REPO_ROOT, "ReversibleEncryptor.class")
            subprocess.run(["cp", class_path, tmpdir], check=True)
            subprocess.run(["cp", self.encrypted_file, enc_copy], check=True)

            run_res = subprocess.run(
                ["java", "ReversibleEncryptor", "encrypted.txt", "output.txt"],
                cwd=tmpdir,
                capture_output=True,
                text=True
            )
            self.assertEqual(run_res.returncode, 0, f"Decryption failed: {run_res.stderr}")

            with open(out_path, "r", encoding="utf-8") as f:
                content = f.read()

            self.assertIn("2473", content)
            self.assertIn("GOLDSTRIKER", content)

    def test_checkstyle_conformance(self):
        """ReversibleEncryptor.java must conform to Team 2473 rules: tab indentation, max line length <= 120."""
        self.assertTrue(os.path.isfile(self.java_src), "ReversibleEncryptor.java not found")
        with open(self.java_src, "r", encoding="utf-8") as f:
            lines = f.readlines()

        for idx, line in enumerate(lines, 1):
            line_stripped_end = line.rstrip("\r\n")
            self.assertLessEqual(
                len(line_stripped_end), 120,
                f"Line {idx} exceeds 120 chars: {line_stripped_end}"
            )
            # Leading indentation must not contain leading 4 spaces instead of tabs
            leading_whitespace = line[:len(line) - len(line.lstrip())]
            self.assertNotIn("    ", leading_whitespace, f"Line {idx} has space indentation instead of tabs: {line!r}")

    def test_checks_xml_structure(self):
        """checks.xml must be valid XML with Checker, LineLength, without FileTabCharacter."""
        self.assertTrue(os.path.isfile(self.checks_xml), "checks.xml not found")
        tree = ET.parse(self.checks_xml)
        root = tree.getroot()
        self.assertEqual(root.attrib.get("name"), "Checker")

        module_names = [m.attrib.get("name") for m in root.iter("module")]
        self.assertNotIn("FileTabCharacter", module_names, "FileTabCharacter should be removed to allow tabs")
        self.assertIn("TreeWalker", module_names)
        self.assertIn("LineLength", module_names)

    def test_gitignore_rules(self):
        """.gitignore must ignore credentials, output files, build artifacts, and OS files."""
        self.assertTrue(os.path.isfile(self.gitignore), ".gitignore not found")
        with open(self.gitignore, "r", encoding="utf-8") as f:
            content = f.read()

        required_patterns = [".env", "output.txt", "original.txt", "*.class", "*.jar"]
        for pat in required_patterns:
            self.assertIn(pat, content, f"Missing pattern {pat} in .gitignore")

    def test_log_templates(self):
        """logs/Attempts.md and logs/MDFormattingGuide.md must exist and contain proper formats."""
        self.assertTrue(os.path.isfile(self.attempts_log), "logs/Attempts.md not found")
        self.assertTrue(os.path.isfile(self.md_guide), "logs/MDFormattingGuide.md not found")

        with open(self.attempts_log, "r", encoding="utf-8") as f:
            attempts_content = f.read()

        self.assertIn("> [STUDENT NAME] proctored by [PROCTOR NAME] on [ATTEMPT DATE]", attempts_content)

        with open(self.md_guide, "r", encoding="utf-8") as f:
            guide_content = f.read()

        self.assertIn("# Markdown Formatting Guide", guide_content)

if __name__ == "__main__":
    unittest.main()
