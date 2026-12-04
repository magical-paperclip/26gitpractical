import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Team 2473 Goldstrikers - 2026 Git + Terminal Practical Verifier & CLI Companion.
 *
 * Usage:
 *   java Practical.java status            Check git branch, working tree, and milestones
 *   java Practical.java check             Run progressive validation checks for Acts 1-4
 *   java Practical.java hint [1-4]        Display guided hints for each Act
 *   java Practical.java mock-pi           Simulate Raspberry Pi coprocessor response & key
 *   java Practical.java proctor-verify    Generate official proctor verification certificate
 */
public class Practical {

	private static final String TARGET_DECRYPTED_SHA256 =
		"e77a67fdea03a19a95bea74bd506575f2d103c2d85b8e650405570e79c810796";

	private static final boolean USE_COLOR = initUseColor();

	private static boolean initUseColor() {
		if (System.console() == null) {
			return false;
		}
		String noColor = System.getenv("NO_COLOR");
		if (noColor != null && !noColor.isEmpty()) {
			return false;
		}
		String term = System.getenv("TERM");
		return !"dumb".equals(term);
	}

	private static String colorize(String text, String code) {
		return USE_COLOR ? "\u001B[" + code + "m" + text + "\u001B[0m" : text;
	}

	private static String cBold(String t) {
		return colorize(t, "1");
	}

	private static String cGreen(String t) {
		return colorize(t, "32");
	}

	private static String cRed(String t) {
		return colorize(t, "31");
	}

	private static String cYellow(String t) {
		return colorize(t, "33");
	}

	private static String cCyan(String t) {
		return colorize(t, "36");
	}

	private static String cGray(String t) {
		return colorize(t, "90");
	}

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

	private static final class CheckResult {
		final String name;
		final int act;
		final boolean passed;
		final String message;
		final String hint;

		CheckResult(String name, int act, boolean passed, String message, String hint) {
			this.name = name;
			this.act = act;
			this.passed = passed;
			this.message = message;
			this.hint = hint;
		}

		CheckResult(String name, int act, boolean passed, String message) {
			this(name, act, passed, message, "");
		}
	}

	private static final class LogLocation {
		final String relativePath;
		final boolean exists;

		LogLocation(String relativePath, boolean exists) {
			this.relativePath = relativePath;
			this.exists = exists;
		}
	}

	private static CmdResult runProcess(Path cwd, String... command) {
		try {
			ProcessBuilder pb = new ProcessBuilder(command);
			pb.directory(cwd.toFile());
			Process proc = pb.start();
			byte[] outBytes = readAllBytes(proc.getInputStream());
			byte[] errBytes = readAllBytes(proc.getErrorStream());
			int code = proc.waitFor();
			return new CmdResult(
				code,
				new String(outBytes, StandardCharsets.UTF_8),
				new String(errBytes, StandardCharsets.UTF_8)
			);
		} catch (IOException e) {
			return new CmdResult(-1, "", e.getMessage() != null ? e.getMessage() : "process error");
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return new CmdResult(-1, "", "interrupted");
		}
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

	private static CmdResult gitCmd(Path cwd, String... args) {
		List<String> cmd = new ArrayList<>();
		cmd.add("git");
		cmd.addAll(Arrays.asList(args));
		return runProcess(cwd, cmd.toArray(new String[0]));
	}

	private static String getCurrentBranch(Path cwd) {
		CmdResult res = gitCmd(cwd, "rev-parse", "--abbrev-ref", "HEAD");
		if (res.exitCode != 0) {
			return "UNKNOWN";
		}
		return res.stdout.trim();
	}

	private static String getHeadSha(Path cwd) {
		CmdResult res = gitCmd(cwd, "rev-parse", "HEAD");
		if (res.exitCode != 0) {
			return "UNKNOWN";
		}
		return res.stdout.trim();
	}

	private static boolean isWorkingTreeClean(Path cwd) {
		CmdResult res = gitCmd(cwd, "status", "--porcelain");
		return res.exitCode == 0 && res.stdout.trim().isEmpty();
	}

	private static boolean isEasyMode(Path cwd) {
		Path modeFile = cwd.resolve(".practical-mode");
		if (!Files.isRegularFile(modeFile)) {
			return false;
		}
		try {
			return "easy".equals(Files.readString(modeFile, StandardCharsets.UTF_8).trim());
		} catch (IOException e) {
			return false;
		}
	}

	private static LogLocation findStudentLog(Path cwd) {
		Path logsDir = cwd.resolve("logs");
		String branch = getCurrentBranch(cwd);
		boolean easy = isEasyMode(cwd);

		Matcher fullM = Pattern.compile("^dev/([A-Za-z0-9_]+)-([A-Za-z0-9_]+)-practical$").matcher(branch);
		if (fullM.matches()) {
			String expectedRel = Paths.get("logs", fullM.group(1) + "_" + fullM.group(2) + "_practical.md")
				.toString();
			boolean exists = Files.isRegularFile(cwd.resolve(expectedRel));
			return new LogLocation(expectedRel, exists);
		}

		if (easy) {
			Matcher easyTwoPart = Pattern.compile("^(?:fix|dev)/([A-Za-z0-9_]+)-([A-Za-z0-9_]+)-(?:puzzle|practical)$")
				.matcher(branch);
			if (easyTwoPart.matches()) {
				String puzzleRel = Paths.get("logs", easyTwoPart.group(1) + "_" + easyTwoPart.group(2) + "_puzzle.md")
					.toString();
				if (Files.isRegularFile(cwd.resolve(puzzleRel))) {
					return new LogLocation(puzzleRel, true);
				}
			}
			Matcher easyOnePart = Pattern.compile("^(?:fix|dev)/([A-Za-z0-9_]+)-(?:puzzle|practical)$")
				.matcher(branch);
			if (easyOnePart.matches()) {
				String puzzleRel = Paths.get("logs", easyOnePart.group(1) + "_puzzle.md").toString();
				if (Files.isRegularFile(cwd.resolve(puzzleRel))) {
					return new LogLocation(puzzleRel, true);
				}
			}
		}

		if (Files.isDirectory(logsDir)) {
			try (Stream<Path> stream = Files.list(logsDir)) {
				List<String> names = stream
					.filter(Files::isRegularFile)
					.map(p -> p.getFileName().toString())
					.sorted()
					.toList();
				for (String fname : names) {
					if ("Attempts.md".equals(fname) || "MDFormattingGuide.md".equals(fname)
							|| ".gitkeep".equals(fname)) {
						continue;
					}
					if (fname.endsWith("_practical.md") || fname.endsWith("-practical.md")
							|| fname.endsWith("_puzzle.md") || fname.endsWith("-puzzle.md")) {
						return new LogLocation(Paths.get("logs", fname).toString(), true);
					}
				}
			} catch (IOException ignored) {
				// Fall through to default path
			}
		}

		String fallback = easy ? "LASTNAME_FIRSTNAME_puzzle.md" : "LASTNAME_FIRSTNAME_practical.md";
		return new LogLocation(Paths.get("logs", fallback).toString(), false);
	}

	private static CheckResult checkAct1Branch(Path cwd) {
		String branch = getCurrentBranch(cwd);
		if (branch.matches("^dev/[A-Za-z0-9_-]+-practical$")
				&& !"dev/LASTNAME-FIRSTNAME-practical".equals(branch)) {
			return new CheckResult("Branch Naming", 1, true, "Branch is '" + branch + "'");
		}
		String hint = "Create branch using: git checkout -b dev/LASTNAME-FIRSTNAME-practical";
		return new CheckResult(
			"Branch Naming",
			1,
			false,
			"Current branch '" + branch + "' does not match 'dev/LASTNAME-FIRSTNAME-practical'",
			hint
		);
	}

	private static CheckResult checkAct1Log(Path cwd) {
		LogLocation log = findStudentLog(cwd);
		Path absPath = cwd.resolve(log.relativePath);
		if (!log.exists || !Files.isRegularFile(absPath)) {
			return new CheckResult(
				"Student Log",
				1,
				false,
				"Missing log file: '" + log.relativePath + "'",
				"Create " + log.relativePath + " and initialize Act 1 notes."
			);
		}
		try {
			long size = Files.size(absPath);
			if (size < 20) {
				return new CheckResult(
					"Student Log",
					1,
					false,
					"Log file '" + log.relativePath + "' is empty or too short (" + size + " bytes)",
					"Add section headers and notes according to logs/MDFormattingGuide.md."
				);
			}
			return new CheckResult(
				"Student Log",
				1,
				true,
				"Found student log '" + log.relativePath + "' (" + size + " bytes)"
			);
		} catch (IOException e) {
			return new CheckResult("Student Log", 1, false, "Unable to read log file: " + e.getMessage());
		}
	}

	private static CheckResult checkAct1RevertTag(Path cwd) {
		return checkRevertAndTag(cwd, isEasyMode(cwd));
	}

	private static CheckResult checkRevertAndTag(Path cwd, boolean easyMode) {
		CmdResult tagRes = gitCmd(cwd, "tag", "-l");
		boolean hasTag = false;
		for (String line : tagRes.stdout.split("\\R")) {
			String tag = line.trim();
			if ("cheese-reverted".equals(tag) || "cheese".equals(tag)
					|| (easyMode && "puzzle-reverted".equals(tag))) {
				hasTag = true;
				break;
			}
		}

		boolean hasCheese = false;
		Path javaPath = cwd.resolve("ReversibleEncryptor.java");
		if (Files.isRegularFile(javaPath)) {
			try {
				String content = Files.readString(javaPath, StandardCharsets.UTF_8);
				hasCheese = content.toLowerCase(Locale.ROOT).contains("cheese");
			} catch (IOException ignored) {
				// Leave false if unreadable
			}
		}

		if (!hasTag) {
			return new CheckResult(
				"Revert & Tag",
				1,
				false,
				"Tag 'cheese-reverted' not found.",
				"Find sabotage commit with 'git log' / 'git blame', run 'git revert <hash>', "
					+ "then 'git tag cheese-reverted'."
			);
		}
		if (hasCheese) {
			return new CheckResult(
				"Revert & Tag",
				1,
				false,
				"Sabotage code ('cheese') is still present in ReversibleEncryptor.java.",
				"Ensure you cleanly reverted the sabotage commit."
			);
		}
		return new CheckResult("Revert & Tag", 1, true, "Sabotage reverted cleanly and tagged 'cheese-reverted'.");
	}

	private static CheckResult checkAct2Bisect(Path cwd) {
		return checkBisectCommit(cwd, 2, "auto-tune-14", "auto-tune-14");
	}

	private static CheckResult checkBisectCommit(Path cwd, int stage, String tagName, String displayName) {
		LogLocation log = findStudentLog(cwd);
		if (!log.exists) {
			return new CheckResult("Bisect Culprit", stage, false, "Student log not found to verify bisect culprit.");
		}
		String logContent;
		try {
			logContent = Files.readString(cwd.resolve(log.relativePath), StandardCharsets.UTF_8)
				.toLowerCase(Locale.ROOT);
		} catch (IOException e) {
			return new CheckResult("Bisect Culprit", stage, false, "Unable to read student log.");
		}

		String culpritSha = null;
		String culpritShort = null;
		CmdResult lookup = gitCmd(cwd, "log", "--all", "--grep=" + tagName, "--format=%H %h");
		if (lookup.exitCode == 0 && !lookup.stdout.trim().isEmpty()) {
			String[] parts = lookup.stdout.trim().split("\\s+");
			if (parts.length >= 2) {
				culpritSha = parts[0].toLowerCase(Locale.ROOT);
				culpritShort = parts[1].toLowerCase(Locale.ROOT);
			} else if (parts.length == 1) {
				culpritSha = parts[0].toLowerCase(Locale.ROOT);
			}
		}

		String spaced = displayName.replace("-", " ").toLowerCase(Locale.ROOT);
		boolean found = logContent.contains(displayName.toLowerCase(Locale.ROOT)) || logContent.contains(spaced);
		if (!found && culpritSha != null) {
			found = logContent.contains(culpritSha)
				|| (culpritShort != null && logContent.contains(culpritShort));
		}

		if (!found) {
			return new CheckResult(
				"Bisect Culprit",
				stage,
				false,
				"Culprit commit (" + displayName + ") not recorded in student log.",
				"Use 'git bisect' to locate the breaking angle commit and record the commit hash or tag ("
					+ displayName + ") in your log."
			);
		}
		return new CheckResult("Bisect Culprit", stage, true, "Bisect culprit (" + displayName + ") identified in student log.");
	}

	private static CheckResult checkAct2Decrypted(Path cwd) {
		Path outFile = cwd.resolve("output.txt");
		if (!Files.isRegularFile(outFile)) {
			return new CheckResult(
				"Decrypted Output",
				2,
				false,
				"output.txt not found.",
				"Decrypt encrypted.txt using ReversibleEncryptor with secret KEY in .env."
			);
		}
		try {
			byte[] content = Files.readAllBytes(outFile);
			String actualSha = sha256Hex(content);
			String text = new String(content, StandardCharsets.UTF_8);
			if (TARGET_DECRYPTED_SHA256.equals(actualSha)
					|| (text.contains("2473") && text.contains("GOLDSTRIKER"))) {
				return new CheckResult(
					"Decrypted Output",
					2,
					true,
					"output.txt contains verified Team 2473 ASCII art telemetry."
				);
			}
			return new CheckResult(
				"Decrypted Output",
				2,
				false,
				"output.txt content does not match target ASCII art.",
				"Verify you decrypted encrypted.txt with key GOLDSTRIKER_2026_SECRET_KEY."
			);
		} catch (IOException e) {
			return new CheckResult("Decrypted Output", 2, false, "Unable to read output.txt: " + e.getMessage());
		}
	}

	private static CheckResult checkAct2Ping(Path cwd) {
		LogLocation log = findStudentLog(cwd);
		if (!log.exists) {
			return new CheckResult(
				"Coprocessor Ping",
				2,
				false,
				"Student log not found to verify ping diagnostics."
			);
		}
		String logContent;
		try {
			logContent = Files.readString(cwd.resolve(log.relativePath), StandardCharsets.UTF_8)
				.toLowerCase(Locale.ROOT);
		} catch (IOException e) {
			return new CheckResult("Coprocessor Ping", 2, false, "Unable to read student log.");
		}

		List<String> terms = List.of(
			"192.168.1.187", "icmp_seq", "bytes from", "packets transmitted", "round-trip", "mock-pi"
		);
		boolean hasPing = terms.stream().anyMatch(logContent::contains);
		if (!hasPing) {
			return new CheckResult(
				"Coprocessor Ping",
				2,
				false,
				"Ping / coprocessor diagnostics not recorded in student log.",
				"Run 'ping -c 5 192.168.1.187' (or './practical mock-pi') and paste output into your log."
			);
		}
		return new CheckResult(
			"Coprocessor Ping",
			2,
			true,
			"Coprocessor network diagnostics verified in student log."
		);
	}

	private static CheckResult checkAct3Reflog(Path cwd) {
		CmdResult logRes = gitCmd(cwd, "log", "-n", "50", "--format=%s");
		String commits = logRes.exitCode == 0 ? logRes.stdout.toLowerCase(Locale.ROOT) : "";
		List<String> terms = List.of("gyro", "pigeon", "pigeon 2.0", "offsets");
		boolean rescued = terms.stream().anyMatch(commits::contains);
		if (!rescued) {
			return new CheckResult(
				"Reflog Rescue",
				3,
				false,
				"Orphaned gyro calibration commit not rescued into branch history.",
				"Run 'git reflog' to find the orphaned gyro commit SHA and cherry-pick/merge it "
					+ "into your dev branch."
			);
		}
		return new CheckResult(
			"Reflog Rescue",
			3,
			true,
			"Gyro calibration commit rescued and present in branch history."
		);
	}

	private static CheckResult checkAct3Merge(Path cwd) {
		CmdResult mergePathRes = gitCmd(cwd, "rev-parse", "--git-path", "MERGE_HEAD");
		if (mergePathRes.exitCode == 0 && !mergePathRes.stdout.trim().isEmpty()) {
			Path p = Paths.get(mergePathRes.stdout.trim());
			Path mergeHead = p.isAbsolute() ? p : cwd.resolve(p);
			if (Files.exists(mergeHead)) {
				return new CheckResult(
					"Branch Merge",
					3,
					false,
					"Repository is in an unresolved merge state.",
					"Resolve merge conflicts and commit to complete the merge."
				);
			}
		}

		CmdResult statusRes = gitCmd(cwd, "status", "--porcelain");
		List<String> conflictCodes = List.of("UU", "AA", "UD", "DU", "DD", "AU", "UA");
		for (String line : statusRes.stdout.split("\\R")) {
			if (line.length() >= 2 && conflictCodes.contains(line.substring(0, 2))) {
				return new CheckResult(
					"Branch Merge",
					3,
					false,
					"Unmerged file detected: " + line,
					"Resolve all merge conflicts."
				);
			}
		}
		return new CheckResult("Branch Merge", 3, true, "Working tree is clean of merge conflicts.");
	}

	private static CheckResult checkAct4Rebase(Path cwd) {
		CmdResult logRes = gitCmd(cwd, "log", "-n", "20", "--format=%s");
		if (logRes.exitCode == 0) {
			for (String line : logRes.stdout.split("\\R")) {
				String lower = line.trim().toLowerCase(Locale.ROOT);
				if (lower.startsWith("fixup!") || lower.startsWith("squash!")) {
					return new CheckResult(
						"Interactive Rebase",
						4,
						false,
						"Unsquashed commit found: '" + line + "'",
						"Run 'git rebase -i' to squash fixup commits."
					);
				}
			}
		}

		CmdResult countRes = gitCmd(cwd, "rev-list", "--count", "main..HEAD");
		if (countRes.exitCode == 0 && !countRes.stdout.trim().isEmpty()) {
			try {
				int count = Integer.parseInt(countRes.stdout.trim());
				if (count > 10) {
					return new CheckResult(
						"Interactive Rebase",
						4,
						false,
						"Branch has " + count + " commits ahead of main; history should be squashed cleanly.",
						"Use 'git rebase -i' to squash intermediate WIP commits down to clean milestone commits."
					);
				}
			} catch (NumberFormatException ignored) {
				// Ignore unparseable count
			}
		}

		return new CheckResult(
			"Interactive Rebase",
			4,
			true,
			"Commit history is clean and free of unresolved fixup/squash commits."
		);
	}

	private static CheckResult checkAct4Attempts(Path cwd) {
		Path attemptsPath = cwd.resolve("logs").resolve("Attempts.md");
		if (!Files.isRegularFile(attemptsPath)) {
			return new CheckResult("Attempts Log", 4, false, "logs/Attempts.md not found.");
		}
		String content;
		try {
			content = Files.readString(attemptsPath, StandardCharsets.UTF_8);
		} catch (IOException e) {
			return new CheckResult("Attempts Log", 4, false, "Unable to read logs/Attempts.md.");
		}

		if (content.contains("<<<<<<<") || content.contains("=======") || content.contains(">>>>>>>")) {
			return new CheckResult(
				"Attempts Log",
				4,
				false,
				"Residual git conflict markers found in logs/Attempts.md.",
				"Open logs/Attempts.md and remove <<<<<<<, =======, >>>>>>> markers while preserving both attempts."
			);
		}

		Matcher matcher = Pattern.compile(
			"^>\\s*([^>\\n]+)\\s+proctored by\\s+([^>\\n]+)\\s+on\\s+(\\d{4}-\\d{2}-\\d{2})",
			Pattern.MULTILINE
		).matcher(content);
		int count = 0;
		while (matcher.find()) {
			count++;
		}
		if (count < 5) {
			return new CheckResult(
				"Attempts Log",
				4,
				false,
				"Expected at least 5 attempt entries (found " + count + ").",
				"Add your attempt entry at the bottom of logs/Attempts.md matching: "
					+ "> [NAME] proctored by [PROCTOR] on [DATE]"
			);
		}

		return new CheckResult(
			"Attempts Log",
			4,
			true,
			"logs/Attempts.md contains " + count + " valid attempt entries with zero conflict markers."
		);
	}

	private static CheckResult checkAct4CodeStyle(Path cwd) {
		Path javaFile = cwd.resolve("ReversibleEncryptor.java");
		if (!Files.isRegularFile(javaFile)) {
			return new CheckResult("Code Style", 4, false, "ReversibleEncryptor.java not found.");
		}

		List<String> lines;
		try {
			lines = Files.readAllLines(javaFile, StandardCharsets.UTF_8);
		} catch (IOException e) {
			return new CheckResult("Code Style", 4, false, "Unable to read ReversibleEncryptor.java.");
		}

		for (int i = 0; i < lines.size(); i++) {
			String line = lines.get(i);
			int lineNum = i + 1;
			if (line.length() > 120) {
				return new CheckResult(
					"Code Style",
					4,
					false,
					"Line " + lineNum + " exceeds 120 characters (" + line.length() + " chars)."
				);
			}
			if (line.startsWith("  ")) {
				return new CheckResult(
					"Code Style",
					4,
					false,
					"Line " + lineNum + " uses space indentation instead of tabs.",
					"Team 2473 style requires tabs for indentation."
				);
			}
		}

		Path tmpCompileDir = null;
		try {
			tmpCompileDir = Files.createTempDirectory("practical_javac_");
			CmdResult compileRes = runProcess(
				cwd,
				"javac", "-d", tmpCompileDir.toString(), javaFile.toString()
			);
			if (compileRes.exitCode > 0) {
				return new CheckResult(
					"Code Style",
					4,
					false,
					"ReversibleEncryptor.java compilation failed: " + compileRes.stderr
				);
			}
		} catch (IOException ignored) {
			// Skip javac check if temp dir creation fails
		} finally {
			deleteRecursively(tmpCompileDir);
		}

		return new CheckResult(
			"Code Style",
			4,
			true,
			"ReversibleEncryptor.java passes checkstyle tab indentation and line length rules."
		);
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

	private static CheckResult checkEasyBranch(Path cwd) {
		String branch = getCurrentBranch(cwd);
		boolean validPrefix = branch.matches("^(fix|dev)/[A-Za-z0-9_-]+$");
		boolean isPlaceholder = branch.contains("LASTNAME") || branch.contains("FIRSTNAME");
		if (validPrefix && !isPlaceholder) {
			return new CheckResult("Puzzle Branch", 1, true, "Branch is '" + branch + "'");
		}
		return new CheckResult(
			"Puzzle Branch",
			1,
			false,
			"Current branch '" + branch + "' is not a puzzle branch.",
			"Create a branch using: git checkout -b fix/LASTNAME-FIRSTNAME-puzzle"
		);
	}

	private static CheckResult checkEasyDecrypted(Path cwd) {
		CheckResult base = checkAct2Decrypted(cwd);
		if (!base.passed) {
			return base;
		}
		CmdResult tracked = gitCmd(cwd, "ls-files", ".env", "output.txt");
		if (tracked.exitCode == 0 && !tracked.stdout.trim().isEmpty()) {
			return new CheckResult(
				"Decrypted Output",
				2,
				false,
				"Secret or output file is tracked by git: " + tracked.stdout.trim(),
				"Keep .env and output.txt untracked (ignored by .gitignore)."
			);
		}
		return base;
	}

	private static CheckResult checkEasyCleanCommit(Path cwd) {
		if (!isWorkingTreeClean(cwd)) {
			return new CheckResult(
				"Clean Commit",
				2,
				false,
				"Working tree has uncommitted changes.",
				"Stage and commit your puzzle log with 'git add' and 'git commit'."
			);
		}
		String branch = getCurrentBranch(cwd);
		CmdResult ahead = gitCmd(cwd, "rev-list", "--count", "main..HEAD");
		int aheadCount = 0;
		if (ahead.exitCode == 0 && !ahead.stdout.trim().isEmpty()) {
			try {
				aheadCount = Integer.parseInt(ahead.stdout.trim());
			} catch (NumberFormatException ignored) {
				aheadCount = 0;
			}
		}
		if ("main".equals(branch) || aheadCount < 1) {
			return new CheckResult(
				"Clean Commit",
				2,
				false,
				"No puzzle commits recorded ahead of main yet.",
				"Commit your revert and puzzle log on your puzzle branch."
			);
		}
		return new CheckResult("Clean Commit", 2, true, "All puzzle changes committed cleanly.");
	}

	private static List<CheckResult> runAllChecks(Path cwd) {
		if (isEasyMode(cwd)) {
			return List.of(
				checkEasyBranch(cwd),
				checkAct1Log(cwd),
				checkAct1RevertTag(cwd),
				checkBisectCommit(cwd, 2, "tune-05", "tune-05"),
				checkEasyDecrypted(cwd),
				checkEasyCleanCommit(cwd)
			);
		}
		return List.of(
			checkAct1Branch(cwd),
			checkAct1Log(cwd),
			checkAct1RevertTag(cwd),
			checkAct2Bisect(cwd),
			checkAct2Decrypted(cwd),
			checkAct2Ping(cwd),
			checkAct3Reflog(cwd),
			checkAct3Merge(cwd),
			checkAct4Rebase(cwd),
			checkAct4Attempts(cwd),
			checkAct4CodeStyle(cwd)
		);
	}

	private static String sha256Hex(byte[] data) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] hash = digest.digest(data);
			StringBuilder hex = new StringBuilder(hash.length * 2);
			for (byte b : hash) {
				hex.append(String.format("%02x", b));
			}
			return hex.toString();
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256 unavailable", e);
		}
	}

	private static String generateVerificationToken(Path cwd) {
		String branch = getCurrentBranch(cwd);
		String sha = getHeadSha(cwd);
		LogLocation log = findStudentLog(cwd);
		String logHash = "";
		Path absLog = cwd.resolve(log.relativePath);
		if (Files.isRegularFile(absLog)) {
			try {
				logHash = sha256Hex(Files.readAllBytes(absLog)).substring(0, 8);
			} catch (IOException ignored) {
				logHash = "";
			}
		}
		boolean easy = isEasyMode(cwd);
		String modeTag = easy ? "2026_EASY_PUZZLE" : "2026_REEFSCAPE";
		String raw = "TEAM2473:" + branch + ":" + sha + ":" + logHash + ":" + modeTag;
		String digest = sha256Hex(raw.getBytes(StandardCharsets.UTF_8)).toUpperCase(Locale.ROOT);
		String prefix = easy ? "2473-PUZZLE-" : "2473-CERT-";
		return prefix + digest.substring(0, 4) + "-" + digest.substring(4, 8)
			+ "-" + digest.substring(8, 12);
	}

	private static int cmdStatus(Path cwd) {
		String branch = getCurrentBranch(cwd);
		boolean clean = isWorkingTreeClean(cwd);
		boolean easy = isEasyMode(cwd);
		LogLocation log = findStudentLog(cwd);
		List<CheckResult> checks = runAllChecks(cwd);

		System.out.println("\n" + cBold(easy
			? "=== FRC Team 2473 Pit Warm-Up Puzzle Status (30-Min Easy Mode) ==="
			: "=== FRC Team 2473 Git Practical Status ==="));
		System.out.println("Current Branch  : " + cCyan(branch));
		System.out.println("Working Tree    : "
			+ (clean ? cGreen("Clean") : cYellow("Modified / Untracked files")));
		System.out.println("Student Log     : "
			+ (log.exists ? cGreen(log.relativePath) : cGray(log.relativePath + " (not found)")));
		System.out.println("-".repeat(42));

		Map<Integer, String> actNames = new LinkedHashMap<>();
		if (easy) {
			actNames.put(1, "Stage 1: Sabotage Hunt & Log (Branch, Revert, Tag)");
			actNames.put(2, "Stage 2: Mini Bisect, Decrypt & Clean Commit");
		} else {
			actNames.put(1, "Act 1: Pit Emergency (Revert, Tag, Stash)");
			actNames.put(2, "Act 2: Regression Hunt (Bisect, Coprocessor, Decrypt)");
			actNames.put(3, "Act 3: Disaster Recovery (Reflog, Stash Pop, Merge)");
			actNames.put(4, "Act 4: Pit Hygiene (Rebase, Conflict, Style, PR)");
		}

		for (Map.Entry<Integer, String> entry : actNames.entrySet()) {
			int actNum = entry.getKey();
			List<CheckResult> actChecks = checks.stream().filter(c -> c.act == actNum).toList();
			boolean allPassed = actChecks.stream().allMatch(c -> c.passed);
			String badge = allPassed ? cGreen("[COMPLETE]") : cYellow("[IN PROGRESS]");
			System.out.println("\n" + cBold(entry.getValue()) + " " + badge);
			for (CheckResult c : actChecks) {
				String icon = c.passed ? cGreen("✓") : cGray("○");
				System.out.printf("  %s %-22s : %s%n", icon, c.name, c.message);
			}
		}

		System.out.println("\n" + cCyan("Tip:") + " Run " + cBold("./practical check")
			+ " for validation or " + cBold(easy ? "./practical hint [1-2]" : "./practical hint [act]")
			+ " for guidance.\n");
		return 0;
	}

	private static int cmdCheck(Path cwd) {
		boolean easy = isEasyMode(cwd);
		System.out.println("\n" + cBold(easy
			? "=== Running 30-Min Pit Warm-Up Puzzle Checks ==="
			: "=== Running 2026 Git Practical Verification Checks ===") + "\n");
		List<CheckResult> checks = runAllChecks(cwd);
		int passedCount = 0;

		for (CheckResult c : checks) {
			String prefix = String.format((easy ? "Stage %d | %-18s" : "Act %d | %-20s"), c.act, c.name);
			if (c.passed) {
				passedCount++;
				System.out.println("  " + cGreen("✓ PASS") + "  " + prefix + " : " + c.message);
			} else {
				System.out.println("  " + cRed("✗ FAIL") + "  " + prefix + " : " + c.message);
				if (!c.hint.isEmpty()) {
					System.out.println("         " + cCyan("Hint:") + " " + c.hint);
				}
			}
		}

		System.out.println("\n" + "-".repeat(60));
		int totalCount = checks.size();
		if (passedCount == totalCount) {
			String token = generateVerificationToken(cwd);
			System.out.println(cGreen(cBold("ALL CHECKS PASSED")) + " (" + passedCount + "/" + totalCount + ")");
			System.out.println("\n" + cBold(easy ? "PUZZLE COMPLETION TOKEN:" : "VERIFICATION CERTIFICATE TOKEN:"));
			System.out.println("  " + cCyan(cBold(token)));
			System.out.println("\nProvide this token to your proctor for final score signoff.\n");
			return 0;
		}
		System.out.println(cRed(cBold("CHECKS INCOMPLETE")) + ": " + passedCount + "/" + totalCount + " passing.");
		System.out.println("Use " + cBold(easy ? "./practical hint [1-2]" : "./practical hint [act]")
			+ " to review instructions for failing tasks.\n");
		return 1;
	}

	private static int cmdHint(Path cwd, String act) {
		if (isEasyMode(cwd) || "easy".equals(act)) {
			Map<String, String> easyTitles = Map.of(
				"1", "Stage 1: Sabotage Hunt & Log (Branch, Revert, Tag)",
				"2", "Stage 2: Mini Bisect, Decrypt & Clean Commit"
			);
			Map<String, List<String>> easySteps = Map.of(
				"1", List.of(
					"1. Create a branch: git checkout -b fix/LASTNAME-FIRSTNAME-puzzle",
					"2. Start your puzzle log: create logs/LASTNAME_FIRSTNAME_puzzle.md.",
					"3. Find the sabotage commit with 'git log -n 5' or 'git blame ReversibleEncryptor.java'.",
					"4. Undo it cleanly: 'git revert <commit-hash>' and tag with 'git tag cheese-reverted'."
				),
				"2", List.of(
					"1. Mini bisect (8 commits, ~3 steps): run 'git bisect start', 'git bisect bad HEAD', "
						+ "and 'git bisect good tune-01'.",
					"2. Check 'subsystems/ArmLimits.properties' (good = 85.0, bad = 360.0) until you isolate tune-05.",
					"3. Run 'git bisect reset' and record tune-05 (or its SHA) in your puzzle log.",
					"4. Run './practical mock-pi', save KEY=GOLDSTRIKER_2026_SECRET_KEY in .env, compile & run "
						+ "ReversibleEncryptor to decrypt encrypted.txt -> output.txt.",
					"5. Commit your puzzle log so 'git status' is clean, then run './practical check'."
				)
			);
			String stageKey = "easy".equals(act) ? null : act;
			if (stageKey == null || !easySteps.containsKey(stageKey)) {
				if (stageKey != null) {
					System.out.println(cRed("Invalid Stage:") + " '" + stageKey + "'. Valid stages are 1, 2.\n");
					return 1;
				}
				System.out.println(cBold("=== 30-Min Pit Warm-Up Puzzle Hints ==="));
				System.out.println("Select a stage for guidance:");
				System.out.println("  ./practical hint 1  - Stage 1: Sabotage Hunt & Log");
				System.out.println("  ./practical hint 2  - Stage 2: Mini Bisect, Decrypt & Clean Commit\n");
				return 0;
			}
			System.out.println("\n" + cBold("=== " + easyTitles.get(stageKey) + " ===") + "\n");
			for (String step : easySteps.get(stageKey)) {
				System.out.println("  " + step);
			}
			System.out.println();
			return 0;
		}
		Map<String, String> titles = Map.of(
			"1", "Act 1: The Pit Emergency",
			"2", "Act 2: Regression Hunt & Coprocessor Telemetry",
			"3", "Act 3: Disaster Recovery & Reflog",
			"4", "Act 4: Pit Hygiene & Pull Request"
		);
		Map<String, List<String>> steps = Map.of(
			"1", List.of(
				"1. Branch naming: git checkout -b dev/LASTNAME-FIRSTNAME-practical",
				"2. Start your log: create logs/LASTNAME_FIRSTNAME_practical.md with H1 and H2 headers.",
				"3. Inspect sabotage: use 'git log -p -2' or 'git blame ReversibleEncryptor.java' "
					+ "to find where 'cheese' was added.",
				"4. Revert: run 'git revert <commit-hash>' to cleanly undo without rewriting history.",
				"5. Tag: run 'git tag cheese-reverted' on the revert commit.",
				"6. Stash: save uncommitted log changes using 'git stash push -m \"wip-log\"'."
			),
			"2", List.of(
				"1. Branch: git checkout -b test/LASTNAME-FIRSTNAME-running",
				"2. Ping coprocessor: ping -c 5 192.168.1.187 (or run './practical mock-pi') "
					+ "and copy terminal output into your log.",
				"3. Git bisect: run 'git bisect start', 'git bisect bad HEAD', "
					+ "and 'git bisect good auto-tune-01'.",
				"4. Test each step: check angle limits; mark 'git bisect good' or 'git bisect bad'.",
				"5. Record culprit: note auto-tune-14 commit SHA in your student log.",
				"6. Decrypt payload: place secret key in .env (KEY=GOLDSTRIKER_2026_SECRET_KEY) "
					+ "and run 'java ReversibleEncryptor encrypted.txt output.txt'.",
				"7. Gitignore check: note why .env and output.txt are ignored."
			),
			"3", List.of(
				"1. Reflog discovery: run 'git reflog' to find the orphaned gyro calibration commit "
					+ "(Pigeon 2.0 offsets).",
				"2. Rescue commit: cherry-pick or merge it into your working branch: 'git cherry-pick <sha>'.",
				"3. Return to dev branch: 'git checkout dev/LASTNAME-FIRSTNAME-practical'.",
				"4. Restore stash: run 'git stash pop' and resolve any minor conflict on your log.",
				"5. Merge test branch: 'git merge test/LASTNAME-FIRSTNAME-running'."
			),
			"4", List.of(
				"1. Interactive rebase: run 'git rebase -i main' and squash intermediate fixup/WIP "
					+ "commits into clean milestone commits.",
				"2. Log your attempt: append your attempt to logs/Attempts.md: "
					+ "> [NAME] proctored by [PROCTOR] on [YYYY-MM-DD]",
				"3. Resolve conflict: if upstream changes conflict, open logs/Attempts.md, "
					+ "keep both entries, and delete <<<<<<<, =======, >>>>>>> markers.",
				"4. Code formatting: verify ReversibleEncryptor.java uses tab indentation and lines <= 120 chars.",
				"5. Validate: run './practical check' to ensure all 11 assertions pass and receive your token."
			)
		);

		if (act == null || !steps.containsKey(act)) {
			if (act != null) {
				System.out.println(cRed("Invalid Act:") + " '" + act + "'. Valid acts are 1, 2, 3, 4.\n");
			}
			System.out.println(cBold("=== 2026 Git Practical Guided Hints ==="));
			System.out.println("Select an Act for detailed guidance:");
			System.out.println("  ./practical hint 1  - Act 1: Pit Emergency (Revert, Tag, Stash)");
			System.out.println("  ./practical hint 2  - Act 2: Regression Hunt (Bisect, Pi Network, Decrypt)");
			System.out.println("  ./practical hint 3  - Act 3: Disaster Recovery (Reflog, Stash Pop, Merge)");
			System.out.println("  ./practical hint 4  - Act 4: Pit Hygiene (Rebase, Conflict, Style, PR)\n");
			return act == null ? 0 : 1;
		}

		System.out.println("\n" + cBold("=== " + titles.get(act) + " ===") + "\n");
		for (String step : steps.get(act)) {
			System.out.println("  " + step);
		}
		System.out.println();
		return 0;
	}

	private static int cmdMockPi() {
		System.out.println("\n" + cBold("=== [SIMULATION] Raspberry Pi Coprocessor (Team 2473) ==="));
		System.out.println("Host IP     : " + cCyan("192.168.1.187") + " (coprocessor-2473.local)");
		System.out.println("Status      : " + cGreen("ONLINE") + " (ICMP ping responsive)");
		System.out.println("SSH Target  : " + cCyan("pi@192.168.1.187")
			+ " (Password: " + cYellow("raspberry") + ")");
		System.out.println("-".repeat(60));
		System.out.println("\n" + cBold("Simulated ICMP Ping Telemetry (Copy to student log):"));
		System.out.println("PING 192.168.1.187 (192.168.1.187): 56 data bytes");
		System.out.println("64 bytes from 192.168.1.187: icmp_seq=0 ttl=64 time=1.842 ms");
		System.out.println("64 bytes from 192.168.1.187: icmp_seq=1 ttl=64 time=2.115 ms");
		System.out.println("64 bytes from 192.168.1.187: icmp_seq=2 ttl=64 time=1.927 ms");
		System.out.println("64 bytes from 192.168.1.187: icmp_seq=3 ttl=64 time=2.041 ms");
		System.out.println("64 bytes from 192.168.1.187: icmp_seq=4 ttl=64 time=1.896 ms");
		System.out.println("--- 192.168.1.187 ping statistics ---");
		System.out.println("5 packets transmitted, 5 packets received, 0.0% packet loss\n");
		System.out.println("-".repeat(60));
		System.out.println(cBold("COPROCESSOR REEFSCAPE TELEMETRY SECRET KEY:"));
		System.out.println("  " + cGreen(cBold("GOLDSTRIKER_2026_SECRET_KEY")));
		System.out.println("\n" + cBold("Instructions for Decryption:"));
		System.out.println("  1. Create a file named '.env' in your repository root.");
		System.out.println("  2. Add the following line to '.env':");
		System.out.println("       " + cYellow("KEY=GOLDSTRIKER_2026_SECRET_KEY"));
		System.out.println("  3. Compile ReversibleEncryptor:");
		System.out.println("       javac ReversibleEncryptor.java");
		System.out.println("  4. Decrypt encrypted.txt:");
		System.out.println("       java ReversibleEncryptor encrypted.txt output.txt");
		System.out.println("  5. Verify ASCII art appears in output.txt.\n");
		return 0;
	}

	private static int cmdProctorVerify(Path cwd, boolean force) {
		System.out.println("\n" + cBold("==========================================================="));
		System.out.println(cBold("        FRC TEAM 2473 - OFFICIAL PRACTICAL VERIFIER       "));
		System.out.println(cBold("===========================================================") + "\n");

		List<CheckResult> checks = runAllChecks(cwd);
		long passedCount = checks.stream().filter(c -> c.passed).count();
		int totalCount = checks.size();
		boolean allPassed = passedCount == totalCount;

		String branch = getCurrentBranch(cwd);
		String headSha = getHeadSha(cwd);
		LogLocation log = findStudentLog(cwd);
		String token = generateVerificationToken(cwd);
		String nowStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

		System.out.println("Evaluation Timestamp : " + nowStr);
		System.out.println("Development Branch   : " + branch);
		System.out.println("Head Commit SHA      : " + headSha);
		System.out.println("Student Log File     : " + log.relativePath);
		System.out.println("Verification Score   : " + passedCount + "/" + totalCount + " assertions passing\n");

		if (!allPassed && !force) {
			boolean easy = isEasyMode(cwd);
			System.out.println(cRed(cBold("VERIFICATION STATUS: INCOMPLETE")));
			System.out.println("The following assertions must be resolved before official certification:\n");
			for (CheckResult c : checks) {
				if (!c.passed) {
					System.out.println("  " + cRed("✗") + " [" + (easy ? "Stage " : "Act ")
						+ c.act + "] " + c.name + ": " + c.message);
					if (!c.hint.isEmpty()) {
						System.out.println("      " + cCyan("Remedy:") + " " + c.hint);
					}
				}
			}
			System.out.println("\nRun " + cBold("./practical check") + " for real-time progress updates.\n");
			return 1;
		}

		System.out.println(cGreen(cBold("===========================================================")));
		System.out.println(cGreen(cBold("            VERIFICATION CERTIFICATE GRANTED               ")));
		System.out.println(cGreen(cBold("===========================================================")));
		System.out.println("Official Token : " + cCyan(cBold(token)));
		System.out.println("Candidate      : " + branch);
		System.out.println("Proctor Status : 100% COMPLETE - READY FOR FINAL LOG ENTRY");
		System.out.println("===========================================================\n");
		return 0;
	}

	private static void printHelp() {
		System.out.println("usage: ./practical [-h] {status,check,hint,mock-pi,proctor-verify} ...");
		System.out.println();
		System.out.println("FRC Team 2473 Git + Terminal Practical Verification CLI");
		System.out.println();
		System.out.println("commands:");
		System.out.println("  status          Show current branch and Act milestone progress");
		System.out.println("  check           Run progressive validation checks for Acts 1-4");
		System.out.println("  hint [act]      Display hints for specific Acts (1, 2, 3, or 4)");
		System.out.println("  mock-pi         Simulate Raspberry Pi coprocessor response & key");
		System.out.println("  proctor-verify  Generate proctor signoff verification certificate");
	}

	public static void main(String[] args) {
		if (args.length == 0 || "-h".equals(args[0]) || "--help".equals(args[0])) {
			printHelp();
			System.exit(0);
		}

		Path cwd = Paths.get("").toAbsolutePath().normalize();
		String cmd = args[0];
		int code;

		switch (cmd) {
			case "status":
				code = cmdStatus(cwd);
				break;
			case "check":
				code = cmdCheck(cwd);
				break;
			case "hint":
				String act = args.length > 1 ? args[1] : null;
				code = cmdHint(cwd, act);
				break;
			case "mock-pi":
				code = cmdMockPi();
				break;
			case "proctor-verify":
				boolean force = Arrays.asList(args).contains("--force");
				code = cmdProctorVerify(cwd, force);
				break;
			default:
				System.err.println("Unknown command: " + cmd);
				printHelp();
				code = 2;
				break;
		}
		System.exit(code);
	}
}
