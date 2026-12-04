import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Pure Java test suite for the Team 2473 Git + Terminal Practical.
 * Run with: java tests/PracticalTest.java
 */
public class PracticalTest {

	private static final String SECRET_KEY = "GOLDSTRIKER_2026_SECRET_KEY";
	private static int passed = 0;
	private static int failed = 0;

	private static final class CmdResult {
		final int exitCode;
		final String stdout;
		final String stderr;

		CmdResult(int exitCode, String stdout, String stderr) {
			this.exitCode = exitCode;
			this.stdout = stdout;
			this.stderr = stderr;
		}
	}

	private static Path resolveRepoRoot() {
		String cmd = System.getProperty("sun.java.command", "").trim();
		if (!cmd.isEmpty()) {
			String first = cmd.split("\\s+")[0];
			if (first.endsWith(".java")) {
				Path parent = Paths.get(first).toAbsolutePath().normalize().getParent();
				if (parent != null && parent.getFileName() != null
						&& "tests".equals(parent.getFileName().toString())) {
					return parent.getParent();
				}
			}
		}
		return Paths.get("").toAbsolutePath().normalize();
	}

	private static CmdResult runCmd(Path cwd, Map<String, String> extraEnv, String... command)
			throws IOException {
		ProcessBuilder pb = new ProcessBuilder(command);
		pb.directory(cwd.toFile());
		pb.environment().put("GIT_TERMINAL_PROMPT", "0");
		pb.environment().put("GIT_PAGER", "cat");
		if (extraEnv != null) {
			pb.environment().putAll(extraEnv);
		}
		Process proc = pb.start();
		byte[] outBytes = readAllBytes(proc.getInputStream());
		byte[] errBytes = readAllBytes(proc.getErrorStream());
		try {
			if (!proc.waitFor(60, TimeUnit.SECONDS)) {
				proc.destroyForcibly();
				throw new IOException("Timed out running: " + String.join(" ", command));
			}
			return new CmdResult(
				proc.exitValue(),
				new String(outBytes, StandardCharsets.UTF_8),
				new String(errBytes, StandardCharsets.UTF_8)
			);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IOException("Interrupted running command", e);
		}
	}

	private static CmdResult assertCmd(Path cwd, int expectedCode, String... command)
			throws IOException {
		CmdResult res = runCmd(cwd, null, command);
		if (res.exitCode != expectedCode) {
			throw new AssertionError("Command " + String.join(" ", command)
				+ " exited " + res.exitCode + " (expected " + expectedCode + ")\n"
				+ "STDOUT:\n" + res.stdout + "\nSTDERR:\n" + res.stderr);
		}
		return res;
	}

	private static byte[] readAllBytes(InputStream in) throws IOException {
		ByteArrayOutputStream buffer = new ByteArrayOutputStream();
		byte[] chunk = new byte[4096];
		int read;
		while ((read = in.read(chunk)) != -1) {
			buffer.write(chunk, 0, read);
		}
		return buffer.toByteArray();
	}

	private static void deleteRecursively(Path dir) {
		if (dir == null || !Files.exists(dir)) {
			return;
		}
		try (Stream<Path> walk = Files.walk(dir)) {
			walk.sorted(Comparator.reverseOrder()).forEach(p -> {
				try {
					Files.deleteIfExists(p);
				} catch (IOException ignored) {
					// Best-effort cleanup
				}
			});
		} catch (IOException ignored) {
			// Best-effort cleanup
		}
	}

	private static void assertTrue(boolean cond, String message) {
		if (!cond) {
			throw new AssertionError(message);
		}
	}

	private static void assertEquals(Object expected, Object actual, String message) {
		if (expected == null ? actual != null : !expected.equals(actual)) {
			throw new AssertionError(message + " (expected=" + expected + ", actual=" + actual + ")");
		}
	}

	@FunctionalInterface
	private interface TestBody {
		void run() throws Exception;
	}

	private static void runTest(String name, TestBody body) {
		try {
			body.run();
			passed++;
			System.out.println("  [PASS] " + name);
		} catch (Throwable t) {
			failed++;
			System.err.println("  [FAIL] " + name + " -> " + t.getMessage());
		}
	}

	private static void testEncryptor(Path repoRoot) throws Exception {
		Path tmp = Files.createTempDirectory("test_encryptor_");
		try {
			Files.copy(repoRoot.resolve("ReversibleEncryptor.java"), tmp.resolve("ReversibleEncryptor.java"));
			Files.copy(repoRoot.resolve("encrypted.txt"), tmp.resolve("encrypted.txt"));

			assertCmd(tmp, 0, "javac", "ReversibleEncryptor.java");

			CmdResult usageRes = assertCmd(tmp, 1, "java", "ReversibleEncryptor");
			assertTrue(usageRes.stdout.contains("Usage:"), "Missing usage output");

			Files.writeString(tmp.resolve(".env"), "KEY=\n", StandardCharsets.UTF_8);
			Files.writeString(tmp.resolve("plain.txt"), "TEAM 2473 TEST\n", StandardCharsets.UTF_8);
			CmdResult emptyKey = assertCmd(tmp, 1, "java", "ReversibleEncryptor", "plain.txt", "enc.txt");
			assertTrue(emptyKey.stderr.contains("KEY cannot be empty"), "Empty key not rejected");

			Files.writeString(tmp.resolve(".env"), "KEY=" + SECRET_KEY + "\n", StandardCharsets.UTF_8);
			assertCmd(tmp, 0, "java", "ReversibleEncryptor", "plain.txt", "enc.txt");
			assertCmd(tmp, 0, "java", "ReversibleEncryptor", "enc.txt", "dec.txt");
			assertEquals(
				Files.readString(tmp.resolve("plain.txt"), StandardCharsets.UTF_8),
				Files.readString(tmp.resolve("dec.txt"), StandardCharsets.UTF_8),
				"Roundtrip decryption mismatch"
			);

			assertCmd(tmp, 0, "java", "ReversibleEncryptor", "encrypted.txt", "output.txt");
			String banner = Files.readString(tmp.resolve("output.txt"), StandardCharsets.UTF_8);
			assertTrue(banner.contains("2473") && banner.contains("GOLDSTRIKER"),
				"Decrypted banner missing expected markers");
		} finally {
			deleteRecursively(tmp);
		}
	}

	private static void testPracticalCli(Path repoRoot) throws Exception {
		CmdResult help = assertCmd(repoRoot, 0, "./practical", "--help");
		for (String sub : List.of("status", "check", "hint", "mock-pi", "proctor-verify")) {
			assertTrue(help.stdout.contains(sub), "Help missing subcommand: " + sub);
		}

		Map<String, String> noColor = new HashMap<>();
		noColor.put("NO_COLOR", "1");
		CmdResult mockPi = runCmd(repoRoot, noColor, "./practical", "mock-pi");
		assertEquals(0, mockPi.exitCode, "mock-pi failed");
		assertTrue(mockPi.stdout.contains(SECRET_KEY), "mock-pi missing secret key");
		assertTrue(!mockPi.stdout.contains("\u001B["), "NO_COLOR ignored");

		assertCmd(repoRoot, 0, "./practical", "hint");
		for (String act : List.of("1", "2", "3", "4")) {
			assertCmd(repoRoot, 0, "./practical", "hint", act);
		}
		assertCmd(repoRoot, 1, "./practical", "hint", "99");

		CmdResult javaDirect = assertCmd(repoRoot, 0, "java", "Practical.java", "mock-pi");
		assertTrue(javaDirect.stdout.contains(SECRET_KEY), "Direct java Practical.java failed");
	}

	private static void testSetupRepo(Path repoRoot) throws Exception {
		CmdResult help = assertCmd(repoRoot, 0, "java", "SetupRepo.java", "--help");
		assertTrue(help.stdout.contains("--force"), "SetupRepo help missing --force");

		CmdResult guard = runCmd(repoRoot, null, "java", "SetupRepo.java", ".");
		assertTrue(guard.exitCode != 0, "SetupRepo must refuse overwriting dev repo without --force");

		Path tmp = Files.createTempDirectory("test_setup_");
		try {
			assertCmd(repoRoot, 0, "java", "SetupRepo.java", tmp.toString());

			CmdResult tags = assertCmd(tmp, 0, "git", "tag", "-l", "auto-tune-*");
			assertEquals(20, tags.stdout.trim().split("\\R").length, "Expected 20 auto-tune tags");

			String arm14 = assertCmd(tmp, 0, "git", "show", "auto-tune-14:subsystems/ArmLimits.properties")
				.stdout;
			assertTrue(arm14.contains("360.0"), "auto-tune-14 must inject 360.0 regression");

			String arm13 = assertCmd(tmp, 0, "git", "show", "auto-tune-13:subsystems/ArmLimits.properties")
				.stdout;
			assertTrue(arm13.contains("85.0"), "auto-tune-13 must remain 85.0");

			String encryptor = Files.readString(tmp.resolve("ReversibleEncryptor.java"), StandardCharsets.UTF_8);
			assertTrue(encryptor.toLowerCase(Locale.ROOT).contains("cheese"),
				"HEAD ReversibleEncryptor.java must contain sabotage");

			CmdResult reflog = assertCmd(tmp, 0, "git", "reflog", "-n", "30");
			assertTrue(reflog.stdout.contains("gyro-calibration"), "Reflog missing gyro-calibration");

			assertCmd(tmp, 0, "git", "rev-parse", "--verify", "upstream/main");

			CmdResult idempotent = assertCmd(repoRoot, 0, "java", "SetupRepo.java", tmp.toString());
			assertTrue(idempotent.stdout.contains("already seeded"), "Idempotence message missing");
		} finally {
			deleteRecursively(tmp);
		}
	}

	private static void testEndToEndStudentFlow(Path repoRoot) throws Exception {
		Path sandbox = Files.createTempDirectory("test_e2e_");
		try {
			assertCmd(repoRoot, 0, "java", "SetupRepo.java", sandbox.toString());
			assertCmd(sandbox, 0, "git", "config", "user.name", "Elena Rostova");
			assertCmd(sandbox, 0, "git", "config", "user.email", "elena@team2473.com");

			// Act I: Branch, log, revert sabotage, tag, stash
			assertCmd(sandbox, 0, "./practical", "status");
			assertCmd(sandbox, 0, "git", "checkout", "-b", "dev/Rostova-Elena-practical");

			Path logFile = sandbox.resolve("logs/Rostova_Elena_practical.md");
			Files.writeString(
				logFile,
				"# Student Practical Log - Elena Rostova\n\n"
					+ "## Act I: Pit Emergency (Blame, Revert, Tag, Stash)\n"
					+ "Initialized dev branch and inspected ReversibleEncryptor.java.\n",
				StandardCharsets.UTF_8
			);
			assertCmd(sandbox, 0, "git", "add", "logs/Rostova_Elena_practical.md");
			assertCmd(sandbox, 0, "git", "commit", "-m", "docs: initialize student practical log");

			assertCmd(sandbox, 0, "git", "revert", "HEAD~1", "--no-edit");
			assertCmd(sandbox, 0, "git", "tag", "cheese-reverted");

			String cleanJava = Files.readString(
				sandbox.resolve("ReversibleEncryptor.java"), StandardCharsets.UTF_8
			);
			assertTrue(!cleanJava.toLowerCase(Locale.ROOT).contains("cheese"), "Sabotage not reverted");

			Files.writeString(
				logFile,
				Files.readString(logFile, StandardCharsets.UTF_8)
					+ "\n### Act I Notes\n- Reverted Qinzhao sabotage commit and tagged cheese-reverted.\n",
				StandardCharsets.UTF_8
			);
			assertCmd(sandbox, 0, "git", "stash", "push", "-m", "wip-log");

			// Act II: Test branch, mock-pi, bisect, decrypt
			assertCmd(sandbox, 0, "git", "checkout", "-b", "test/Rostova-Elena-running");
			CmdResult mockPi = assertCmd(sandbox, 0, "./practical", "mock-pi");
			assertTrue(mockPi.stdout.contains(SECRET_KEY), "mock-pi missing key");

			assertCmd(sandbox, 0, "git", "bisect", "start", "auto-tune-20", "auto-tune-01");
			CmdResult bisectOut = assertCmd(
				sandbox, 0,
				"git", "bisect", "run", "sh", "-c",
				"grep -q 'max_arm_deg = 85.0' subsystems/ArmLimits.properties"
			);
			assertTrue(bisectOut.stdout.contains("auto-tune-14"), "Bisect did not isolate auto-tune-14");
			assertCmd(sandbox, 0, "git", "bisect", "reset");

			Files.writeString(sandbox.resolve(".env"), "KEY=" + SECRET_KEY + "\n", StandardCharsets.UTF_8);
			assertCmd(sandbox, 0, "javac", "ReversibleEncryptor.java");
			assertCmd(sandbox, 0, "java", "ReversibleEncryptor", "encrypted.txt", "output.txt");
			String decrypted = Files.readString(sandbox.resolve("output.txt"), StandardCharsets.UTF_8);
			assertTrue(decrypted.contains("2473") && decrypted.contains("GOLDSTRIKER"), "Bad output.txt");

			Files.writeString(
				logFile,
				Files.readString(logFile, StandardCharsets.UTF_8)
					+ "\n## Act II: Regression Hunt & Coprocessor Network\n"
					+ "- Ping 192.168.1.187: 5 packets transmitted, 5 packets received, 0.0% packet loss\n"
					+ "- Culprit commit: auto-tune-14\n"
					+ "- Decrypted encrypted.txt -> output.txt successfully.\n",
				StandardCharsets.UTF_8
			);
			assertCmd(sandbox, 0, "git", "add", "logs/Rostova_Elena_practical.md");
			assertCmd(sandbox, 0, "git", "commit", "-m", "docs(log): record Act II bisect and decrypt");

			// Act III: Reflog rescue, merge test into dev, stash pop conflict resolution
			CmdResult reflog = assertCmd(sandbox, 0, "git", "reflog", "-n", "30");
			Matcher m = Pattern.compile("([0-9a-f]{7,40}).*gyro-calibration").matcher(reflog.stdout);
			assertTrue(m.find(), "Orphaned gyro commit not found in reflog");
			assertCmd(sandbox, 0, "git", "cherry-pick", m.group(1));

			assertCmd(sandbox, 0, "git", "checkout", "dev/Rostova-Elena-practical");
			assertCmd(sandbox, 0, "git", "merge", "test/Rostova-Elena-running", "--no-edit");

			CmdResult popRes = runCmd(sandbox, null, "git", "stash", "pop");
			if (popRes.exitCode != 0) {
				String conflicted = Files.readString(logFile, StandardCharsets.UTF_8);
				List<String> cleaned = new ArrayList<>();
				for (String line : conflicted.split("\\R")) {
					if (!line.startsWith("<<<<<<<") && !line.startsWith("=======")
							&& !line.startsWith(">>>>>>>")) {
						cleaned.add(line);
					}
				}
				Files.writeString(logFile, String.join("\n", cleaned) + "\n", StandardCharsets.UTF_8);
			}
			assertCmd(sandbox, 0, "git", "add", "logs/Rostova_Elena_practical.md");
			assertCmd(sandbox, 0, "git", "commit", "-m", "docs: consolidate Act I and Act II logs");

			// Act IV: Attempts conflict, cherry-pick to main, verify 11/11 checks
			Path attempts = sandbox.resolve("logs/Attempts.md");
			Files.writeString(
				attempts,
				Files.readString(attempts, StandardCharsets.UTF_8)
					+ "> Elena Rostova proctored by Marcus Vance on 2026-11-20\n",
				StandardCharsets.UTF_8
			);
			assertCmd(sandbox, 0, "git", "add", "logs/Attempts.md");
			assertCmd(sandbox, 0, "git", "commit", "-m", "chore(attempts): add attempt for Elena Rostova");
			String attemptSha = assertCmd(sandbox, 0, "git", "rev-parse", "HEAD").stdout.trim();

			assertCmd(sandbox, 0, "git", "fetch", "upstream");
			CmdResult mergeUp = runCmd(sandbox, null, "git", "merge", "upstream/main");
			assertTrue(mergeUp.exitCode != 0, "Expected merge conflict on logs/Attempts.md");

			String attemptsConflict = Files.readString(attempts, StandardCharsets.UTF_8);
			List<String> resolvedLines = new ArrayList<>();
			for (String line : attemptsConflict.split("\\R")) {
				if (!line.startsWith("<<<<<<<") && !line.startsWith("=======")
						&& !line.startsWith(">>>>>>>")) {
					resolvedLines.add(line);
				}
			}
			Files.writeString(attempts, String.join("\n", resolvedLines) + "\n", StandardCharsets.UTF_8);
			assertCmd(sandbox, 0, "git", "add", "logs/Attempts.md");
			assertCmd(sandbox, 0, "git", "commit", "-m", "chore(merge): resolve upstream attempts conflict");

			assertCmd(sandbox, 0, "git", "checkout", "main");
			assertCmd(sandbox, 0, "git", "cherry-pick", attemptSha);
			assertCmd(sandbox, 0, "git", "checkout", "dev/Rostova-Elena-practical");

			CmdResult checkRes = assertCmd(sandbox, 0, "./practical", "check");
			assertTrue(checkRes.stdout.contains("11/11"), "Expected 11/11 passing checks");
			assertTrue(checkRes.stdout.contains("2473-CERT-"), "Missing verification token");

			CmdResult pvRes = assertCmd(sandbox, 0, "./practical", "proctor-verify");
			assertTrue(pvRes.stdout.contains("VERIFICATION CERTIFICATE GRANTED"), "Certificate not granted");
		} finally {
			deleteRecursively(sandbox);
		}
	}

	private static void testEasyPuzzleSetup(Path repoRoot) throws Exception {
		CmdResult help = assertCmd(repoRoot, 0, "java", "SetupRepo.java", "--help");
		assertTrue(help.stdout.contains("--easy"), "SetupRepo help missing --easy");

		Path tmp = Files.createTempDirectory("test_easy_setup_");
		try {
			assertCmd(repoRoot, 0, "java", "SetupRepo.java", tmp.toString(), "--easy");

			String mode = Files.readString(tmp.resolve(".practical-mode"), StandardCharsets.UTF_8).trim();
			assertEquals("easy", mode, "Expected .practical-mode to be easy");

			CmdResult tags = assertCmd(tmp, 0, "git", "tag", "-l", "tune-*");
			assertEquals(8, tags.stdout.trim().split("\\R").length, "Expected 8 tune tags");

			String arm05 = assertCmd(tmp, 0, "git", "show", "tune-05:subsystems/ArmLimits.properties").stdout;
			assertTrue(arm05.contains("360.0"), "tune-05 must inject 360.0 regression");

			String arm04 = assertCmd(tmp, 0, "git", "show", "tune-04:subsystems/ArmLimits.properties").stdout;
			assertTrue(arm04.contains("85.0"), "tune-04 must remain 85.0");

			String encryptor = Files.readString(tmp.resolve("ReversibleEncryptor.java"), StandardCharsets.UTF_8);
			assertTrue(encryptor.toLowerCase(Locale.ROOT).contains("cheese"),
				"HEAD ReversibleEncryptor.java must contain sabotage");

			CmdResult remotes = assertCmd(tmp, 0, "git", "remote");
			assertTrue(remotes.stdout.trim().isEmpty(), "Easy mode should not configure upstream remote");

			CmdResult reflog = assertCmd(tmp, 0, "git", "reflog", "-n", "30");
			assertTrue(!reflog.stdout.contains("gyro-calibration"),
				"Easy mode should not inject detached HEAD gyro-calibration");

			CmdResult idempotent = assertCmd(repoRoot, 0, "java", "SetupRepo.java", tmp.toString(), "--easy");
			assertTrue(idempotent.stdout.contains("already seeded"), "Easy mode idempotence message missing");
		} finally {
			deleteRecursively(tmp);
		}
	}

	private static void testEndToEndEasyPuzzleFlow(Path repoRoot) throws Exception {
		Path sandbox = Files.createTempDirectory("test_easy_e2e_");
		try {
			assertCmd(repoRoot, 0, "java", "SetupRepo.java", sandbox.toString(), "--easy");
			assertCmd(sandbox, 0, "git", "config", "user.name", "Elena Rostova");
			assertCmd(sandbox, 0, "git", "config", "user.email", "elena@team2473.com");

			CmdResult statusRes = assertCmd(sandbox, 0, "./practical", "status");
			assertTrue(statusRes.stdout.contains("30-Min Easy Mode"), "Easy status banner missing");

			CmdResult initCheck = assertCmd(sandbox, 1, "./practical", "check");
			assertTrue(initCheck.stdout.contains("0/6"), "Expected 0/6 initially in easy mode");

			assertCmd(sandbox, 0, "./practical", "hint");
			assertCmd(sandbox, 0, "./practical", "hint", "1");
			assertCmd(sandbox, 0, "./practical", "hint", "2");
			assertCmd(sandbox, 1, "./practical", "hint", "3");

			// Stage 1: Branch, revert sabotage, tag
			assertCmd(sandbox, 0, "git", "checkout", "-b", "fix/Rostova-Elena-puzzle");
			assertCmd(sandbox, 0, "git", "revert", "HEAD", "--no-edit");
			assertCmd(sandbox, 0, "git", "tag", "cheese-reverted");

			// Stage 2: Mini bisect (tune-01..tune-08), decrypt, puzzle log, clean commit
			assertCmd(sandbox, 0, "git", "bisect", "start", "tune-08", "tune-01");
			CmdResult bisectOut = assertCmd(
				sandbox, 0,
				"git", "bisect", "run", "sh", "-c",
				"grep -q 'max_arm_deg = 85.0' subsystems/ArmLimits.properties"
			);
			assertTrue(bisectOut.stdout.contains("tune-05"), "Easy bisect did not isolate tune-05");
			assertCmd(sandbox, 0, "git", "bisect", "reset");

			Files.writeString(sandbox.resolve(".env"), "KEY=" + SECRET_KEY + "\n", StandardCharsets.UTF_8);
			assertCmd(sandbox, 0, "javac", "ReversibleEncryptor.java");
			assertCmd(sandbox, 0, "java", "ReversibleEncryptor", "encrypted.txt", "output.txt");

			Path puzzleLog = sandbox.resolve("logs/Rostova_Elena_puzzle.md");
			Files.writeString(
				puzzleLog,
				"# Pit Warm-Up Puzzle Log - Elena Rostova\n\n"
					+ "- Reverted cheese sabotage commit and tagged cheese-reverted.\n"
					+ "- Isolated arm regression at tune-05 via git bisect.\n"
					+ "- Decrypted encrypted.txt -> output.txt cleanly.\n",
				StandardCharsets.UTF_8
			);
			assertCmd(sandbox, 0, "git", "add", "logs/Rostova_Elena_puzzle.md");
			assertCmd(sandbox, 0, "git", "commit", "-m", "docs: complete 30-min pit puzzle log");

			CmdResult checkRes = assertCmd(sandbox, 0, "./practical", "check");
			assertTrue(checkRes.stdout.contains("6/6"), "Expected 6/6 passing checks in easy mode");
			assertTrue(checkRes.stdout.contains("2473-PUZZLE-"), "Missing easy puzzle token");

			CmdResult pvRes = assertCmd(sandbox, 0, "./practical", "proctor-verify");
			assertTrue(pvRes.stdout.contains("VERIFICATION CERTIFICATE GRANTED"), "Easy certificate not granted");
		} finally {
			deleteRecursively(sandbox);
		}
	}

	public static void main(String[] args) {
		Path repoRoot = resolveRepoRoot();
		System.out.println("=== Running Team 2473 Java Practical Test Suite ===");

		runTest("ReversibleEncryptor", () -> testEncryptor(repoRoot));
		runTest("Practical CLI", () -> testPracticalCli(repoRoot));
		runTest("SetupRepo Seeder", () -> testSetupRepo(repoRoot));
		runTest("End-to-End Student Flow (Acts I-IV)", () -> testEndToEndStudentFlow(repoRoot));
		runTest("Easy Puzzle Setup (--easy)", () -> testEasyPuzzleSetup(repoRoot));
		runTest("End-to-End Easy Puzzle Flow (30-Min Mode)", () -> testEndToEndEasyPuzzleFlow(repoRoot));

		System.out.println("--------------------------------------------------");
		System.out.println("Passed: " + passed + ", Failed: " + failed);
		System.exit(failed == 0 ? 0 : 1);
	}
}
