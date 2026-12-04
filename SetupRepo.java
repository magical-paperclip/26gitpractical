import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermission;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * SetupRepo - Team 2473 Goldstrikers 2026 Git + Terminal Practical
 * Repository Seeding & Realistic Git History Generator.
 *
 * Generates realistic git history simulating the 2026 robotics season:
 * - Baseline commit with core Java, Checkstyle, and log files.
 * - 20 automated calibration commits (auto-tune-01 to auto-tune-20).
 * - Regression injected in auto-tune-14 (arm limit 360.0 deg vs 85.0 deg).
 * - Sabotage commit by Qinzhao (Chaos Goblin) with cheese tokens.
 * - Detached HEAD / orphaned reflog commit for Pigeon 2.0 gyro calibration.
 * - Upstream remote (upstream/main) with conflicting attempt in logs/Attempts.md.
 *
 * Usage:
 *   java SetupRepo.java [target_directory] [--force]
 */
public class SetupRepo {

	private static void printUsage() {
		System.out.println("Usage: java SetupRepo.java [target_directory] [options]");
		System.out.println();
		System.out.println("Seeds a realistic Git training repository for the Team 2473 Practical Exam.");
		System.out.println();
		System.out.println("Arguments:");
		System.out.println("  target_directory    Directory to initialize/seed (defaults to current directory)");
		System.out.println();
		System.out.println("Options:");
		System.out.println("  -e, --easy          Seed the easier 30-minute Pit Warm-Up Puzzle repository");
		System.out.println("      --puzzle        Alias for --easy");
		System.out.println("  -f, --force         Force overwrite or re-seeding of an existing repository");
		System.out.println("  -h, --help          Show this help message and exit");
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

	private static CmdResult runCmd(Path cwd, Map<String, String> extraEnv, String... command) {
		try {
			ProcessBuilder pb = new ProcessBuilder(command);
			pb.directory(cwd.toFile());
			if (extraEnv != null) {
				pb.environment().putAll(extraEnv);
			}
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

	private static void runChecked(Path cwd, Map<String, String> extraEnv, String... command)
			throws IOException {
		CmdResult res = runCmd(cwd, extraEnv, command);
		if (res.exitCode != 0) {
			throw new IOException("Command failed (" + res.exitCode + "): "
				+ String.join(" ", command) + "\n" + res.stderr);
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

	private static void deleteRecursively(Path dir) throws IOException {
		if (dir == null || !Files.exists(dir)) {
			return;
		}
		try (Stream<Path> walk = Files.walk(dir)) {
			List<Path> paths = walk.sorted(Comparator.reverseOrder()).toList();
			for (Path p : paths) {
				Files.deleteIfExists(p);
			}
		}
	}

	private static Path resolveSourceDir() {
		String javaCmd = System.getProperty("sun.java.command", "").trim();
		if (!javaCmd.isEmpty()) {
			String firstToken = javaCmd.split("\\s+")[0];
			if (firstToken.endsWith(".java")) {
				Path p = Paths.get(firstToken).toAbsolutePath().normalize().getParent();
				if (p != null && Files.isRegularFile(p.resolve("encrypted.txt"))) {
					return p;
				}
			}
		}
		try {
			Path codePath = Paths.get(
				SetupRepo.class.getProtectionDomain().getCodeSource().getLocation().toURI()
			).toAbsolutePath().normalize();
			if (Files.isDirectory(codePath) && Files.isRegularFile(codePath.resolve("encrypted.txt"))) {
				return codePath;
			}
		} catch (URISyntaxException | SecurityException ignored) {
			// Fall back to current directory
		}
		return Paths.get("").toAbsolutePath().normalize();
	}

	private static Map<String, String> gitAuthorEnv(String name, String email, String date) {
		Map<String, String> env = new HashMap<>();
		env.put("GIT_AUTHOR_NAME", name);
		env.put("GIT_AUTHOR_EMAIL", email);
		env.put("GIT_AUTHOR_DATE", date);
		env.put("GIT_COMMITTER_NAME", name);
		env.put("GIT_COMMITTER_EMAIL", email);
		env.put("GIT_COMMITTER_DATE", date);
		return env;
	}

	private static void writeText(Path path, String content) throws IOException {
		if (path.getParent() != null) {
			Files.createDirectories(path.getParent());
		}
		Files.writeString(path, content, StandardCharsets.UTF_8);
	}

	private static void makeExecutable(Path path) {
		File f = path.toFile();
		if (!f.setExecutable(true, false)) {
			try {
				Set<PosixFilePermission> perms = Files.getPosixFilePermissions(path);
				perms.add(PosixFilePermission.OWNER_EXECUTE);
				perms.add(PosixFilePermission.GROUP_EXECUTE);
				perms.add(PosixFilePermission.OTHERS_EXECUTE);
				Files.setPosixFilePermissions(path, perms);
			} catch (IOException | UnsupportedOperationException ignored) {
				// Best-effort on non-POSIX filesystems
			}
		}
	}

	private static void copyIfPresent(Path sourceDir, Path targetDir, String relativeName, boolean executable)
			throws IOException {
		Path src = sourceDir.resolve(relativeName);
		Path dst = targetDir.resolve(relativeName);
		if (Files.isRegularFile(src) && !src.toAbsolutePath().normalize().equals(dst.toAbsolutePath().normalize())) {
			if (dst.getParent() != null) {
				Files.createDirectories(dst.getParent());
			}
			Files.copy(src, dst, StandardCopyOption.REPLACE_EXISTING);
			if (executable) {
				makeExecutable(dst);
			}
		}
	}

	private static boolean isAlreadySeeded(Path targetDir, boolean easyMode) {
		if (!Files.isDirectory(targetDir.resolve(".git"))) {
			return false;
		}
		if (easyMode) {
			Path modeFile = targetDir.resolve(".practical-mode");
			if (!Files.isRegularFile(modeFile)) {
				return false;
			}
			try {
				if (!"easy".equals(Files.readString(modeFile, StandardCharsets.UTF_8).trim())) {
					return false;
				}
			} catch (IOException e) {
				return false;
			}
			return runCmd(targetDir, null, "git", "rev-parse", "--verify", "tune-08").exitCode == 0;
		}
		if (runCmd(targetDir, null, "git", "rev-parse", "--verify", "auto-tune-20").exitCode != 0) {
			return false;
		}
		if (runCmd(targetDir, null, "git", "rev-parse", "--verify", "upstream/main").exitCode != 0) {
			return false;
		}
		CmdResult reflog = runCmd(targetDir, null, "git", "reflog", "-n", "30");
		return reflog.exitCode == 0 && reflog.stdout.contains("gyro-calibration");
	}

	private static void seedTuningCommits(
			Path targetDir, String tagPrefix, int totalCommits, int culpritIndex) throws IOException {
		System.out.println("Generating " + totalCommits + " automated calibration commits ("
			+ tagPrefix + "-01 to " + tagPrefix + "-" + String.format("%02d", totalCommits) + ")...");
		for (int i = 1; i <= totalCommits; i++) {
			String num = String.format("%02d", i);
			int day = 10 + i / 2;
			int hr = 10 + i % 12;
			String armDeg = i >= culpritIndex ? "360.0" : "85.0";
			String kp = String.format(Locale.US, "%.3f", 0.040 + (i * 0.002));

			writeText(targetDir.resolve("autonomous_config.json"), String.format("""
				{
				  "system": "Team 2473 2026 REEFSCAPE Robot",
				  "trajectory_version": "2026.1.0",
				  "arm": {
				    "max_arm_deg": %s,
				    "min_arm_deg": -15.0,
				    "kP": %s,
				    "kI": 0.000,
				    "kD": 0.001
				  },
				  "drive": {
				    "max_velocity_mps": 4.5,
				    "max_angular_vel_radps": 6.28
				  },
				  "calibration_iteration": %d
				}
				""", armDeg, kp, i));

			writeText(targetDir.resolve("subsystems/ArmLimits.properties"), String.format("""
				# FRC Team 2473 Arm Subsystem Limit Telemetry
				max_arm_deg = %s
				min_arm_deg = -15.0
				max_arm_velocity_deg_per_sec = 120.0
				arm_gear_ratio = 125.0
				calibration_run = %s
				""", armDeg, num));

			runChecked(targetDir, null, "git", "add",
				"autonomous_config.json", "subsystems/ArmLimits.properties");
			String dateStr = String.format("2026-10-%02d %02d:30:00 -0700", day, hr);
			runChecked(
				targetDir,
				gitAuthorEnv("Marcus Vance", "marcus@team2473.com", dateStr),
				"git", "commit", "-q", "-m", "chore(tuning): " + tagPrefix + "-" + num + " PID calibration"
			);
			runChecked(targetDir, null, "git", "tag", "-f", tagPrefix + "-" + num);
		}
	}

	private static String baselineEncryptorJava() {
		return """
			import java.io.File;
			import java.io.FileOutputStream;
			import java.io.IOException;
			import java.nio.charset.StandardCharsets;
			import java.nio.file.Files;
			import java.util.Scanner;

			/**
			 * ReversibleEncryptor utility for FRC Team 2473 telemetry.
			 * Applies symmetric XOR byte cipher using key from .env file.
			 */
			public class ReversibleEncryptor {

				private static String loadKey() throws IOException {
					File envFile = new File(".env");
					if (!envFile.exists()) {
						throw new IOException("Missing .env file. Please create .env with KEY=<password>");
					}
					try (Scanner scanner = new Scanner(envFile)) {
						while (scanner.hasNextLine()) {
							String line = scanner.nextLine().trim();
							if (line.startsWith("KEY=")) {
								String key = line.substring(4).trim();
								if (key.isEmpty()) {
									throw new IOException("KEY cannot be empty in .env");
								}
								return key;
							}
						}
					}
					throw new IOException("KEY not found in .env file.");
				}

				public static void main(String[] args) {
					if (args.length < 2) {
						System.out.println("Usage: java ReversibleEncryptor <inputFile> <outputFile>");
						System.exit(1);
					}

					String inputFile = args[0];
					String outputFile = args[1];

					try {
						String key = loadKey();
						byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
						byte[] fileBytes = Files.readAllBytes(new File(inputFile).toPath());

						byte[] processedBytes = new byte[fileBytes.length];
						for (int i = 0; i < fileBytes.length; i++) {
							processedBytes[i] = (byte) (fileBytes[i] ^ keyBytes[i % keyBytes.length]);
						}

						try (FileOutputStream fos = new FileOutputStream(outputFile)) {
							fos.write(processedBytes);
						}

						System.out.println("Successfully processed " + inputFile + " -> " + outputFile);
					} catch (IOException e) {
						System.err.println("Error: " + e.getMessage());
						System.exit(1);
					}
				}
			}
			""";
	}

	private static String sabotagedEncryptorJava() {
		return """
			import java.io.File;
			import java.io.FileOutputStream;
			import java.io.IOException;
			import java.nio.charset.StandardCharsets;
			import java.nio.file.Files;
			import java.util.Scanner;

			/**
			 * ReversibleEncryptor utility for FRC Team 2473 telemetry.
			 * Applies symmetric XOR byte cipher using key from .env file.
			 */
			public class ReversibleEncryptor {

				private static String loadKey() throws IOException {
					File envFile = new File(".env");
					if (!envFile.exists()) {
						throw new IOException("Missing .env file. Please create .env with KEY=<password>");
					}
					// Cheese cache stream optimization injected by Qinzhao
					FileCheeseStream cheeseStream = new FileCheeseStream(envFile);
					try (Scanner scanner = new Scanner(envFile)) {
						scanner.cheese();
						while (scanner.hasNextLine()) {
							String line = scanner.nextLine().trim();
							if (line.startsWith("KEY=")) {
								String key = line.substring(4).trim();
								if (key.isEmpty()) {
									throw new IOException("KEY cannot be empty in .env");
								}
								return key;
							}
						}
					}
					throw new IOException("KEY not found in .env file.");
				}

				public static void main(String[] args) {
					if (args.length < 2) {
						System.out.println("Usage: java ReversibleEncryptor <inputFile> <outputFile>");
						System.exit(1);
					}

					String inputFile = args[0];
					String outputFile = args[1];

					try {
						String key = loadKey();
						byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
						byte[] fileBytes = Files.readAllBytes(new File(inputFile).toPath());

						byte[] processedBytes = new byte[fileBytes.length];
						for (int i = 0; i < fileBytes.length; i++) {
							processedBytes[i] = (byte) (fileBytes[i] ^ keyBytes[i % keyBytes.length]);
						}

						try (FileOutputStream fos = new FileOutputStream(outputFile)) {
							fos.write(processedBytes);
						}

						System.out.println("Successfully processed " + inputFile + " -> " + outputFile);
					} catch (IOException e) {
						System.err.println("Error: " + e.getMessage());
						System.exit(1);
					}
				}
			}
			""";
	}

	private static String defaultGitignore() {
		return """
			# Secret credentials & keys
			.env
			*.env

			# Decrypted outputs and temporary test artifacts
			output.txt
			original.txt
			*.log

			# Java build artifacts
			*.class
			*.jar
			bin/
			build/
			.gradle/

			# OS and Editor files
			.DS_Store
			Thumbs.db
			*.swp
			*~
			.idea/
			.vscode/
			*.iml
			""";
	}

	private static String defaultChecksXml() {
		return """
			<?xml version="1.0"?>
			<!DOCTYPE module PUBLIC
			          "-//Puppy Crawl//DTD Check Configuration 1.3//EN"
			          "http://www.puppycrawl.com/dtds/configuration_1_3.dtd">
			<module name="Checker">
				<property name="charset" value="UTF-8"/>
				<property name="severity" value="warning"/>
				<property name="fileExtensions" value="java, xml, properties"/>

				<module name="FileLength"/>

				<module name="TreeWalker">
					<module name="ConstantName"/>
					<module name="LocalFinalVariableName"/>
					<module name="LocalVariableName"/>
					<module name="MemberName"/>
					<module name="MethodName"/>
					<module name="PackageName"/>
					<module name="ParameterName"/>
					<module name="StaticVariableName"/>
					<module name="TypeName"/>
					<module name="AvoidStarImport"/>
					<module name="IllegalImport"/>
					<module name="RedundantImport"/>
					<module name="UnusedImports"/>
					<module name="LineLength">
						<property name="max" value="120"/>
					</module>
					<module name="MethodLength"/>
					<module name="EmptyBlock"/>
					<module name="LeftCurly"/>
					<module name="RightCurly"/>
					<module name="NeedBraces"/>
					<module name="ArrayTypeStyle"/>
				</module>
			</module>
			""";
	}

	private static String defaultAttemptsMd() {
		return """
			# Student Practical Log of Attempts

			This document tracks all official student attempts for the FRC Team 2473 Git + Terminal Practical Exam.
			When completing Act IV of your practical, add your attempt entry to the bottom of the list.

			### Format Template
			> [STUDENT NAME] proctored by [PROCTOR NAME] on [ATTEMPT DATE]

			---

			### Recorded Attempts

			> Sharvil proctored by Qinzhao on 2026-10-15
			> Ananya Sharma proctored by Marcus Vance on 2026-11-02
			> Derek Zhang proctored by Maya Patel on 2026-11-10
			> Elena Rostova proctored by Marcus Vance on 2026-11-14
			""";
	}

	public static void main(String[] args) throws IOException {
		String targetArg = "";
		boolean force = false;
		boolean easyMode = false;

		for (String arg : args) {
			if ("-h".equals(arg) || "--help".equals(arg)) {
				printUsage();
				System.exit(0);
			} else if ("-f".equals(arg) || "--force".equals(arg)) {
				force = true;
			} else if ("-e".equals(arg) || "--easy".equals(arg) || "--puzzle".equals(arg)) {
				easyMode = true;
			} else if (arg.startsWith("-")) {
				System.err.println("Error: Unknown option '" + arg + "'.");
				System.err.println("Run 'java SetupRepo.java --help' for usage.");
				System.exit(1);
			} else {
				if (!targetArg.isEmpty()) {
					System.err.println("Error: Multiple target directories provided ('"
						+ targetArg + "' and '" + arg + "').");
					System.err.println("Run 'java SetupRepo.java --help' for usage.");
					System.exit(1);
				}
				targetArg = arg;
			}
		}

		if (targetArg.isEmpty()) {
			targetArg = ".";
		}

		Path targetDir = Paths.get(targetArg).toAbsolutePath().normalize();
		Files.createDirectories(targetDir);
		Path sourceDir = resolveSourceDir();

		System.out.println("=== FRC Team 2473 Git Practical Repository Seeder ===");
		System.out.println("Target directory: " + targetDir);

		// Guard against overwriting development source repo without --force
		if (targetDir.equals(sourceDir)
				&& (Files.isRegularFile(targetDir.resolve("tests/PracticalTest.java"))
					|| Files.isRegularFile(targetDir.resolve("docs/GOOGLE_DOCS_PRACTICAL_GUIDE.md")))) {
			if (!force) {
				System.err.println(
					"Error: Refusing to seed over development source repository without --force."
				);
				System.err.println("Specify a target directory to seed a training repository:");
				System.err.println("  java SetupRepo.java /tmp/git-practical-student");
				System.err.println("Or use --force to overwrite this repository's git history.");
				System.exit(1);
			}
		}

		if (isAlreadySeeded(targetDir, easyMode) && !force) {
			System.out.println("Repository at " + targetDir
				+ " is already seeded and ready for "
				+ (easyMode ? "easy puzzle mode." : "practical exams."));
			System.out.println("Run with --force to re-seed from scratch.");
			System.exit(0);
		}

		if (Files.isDirectory(targetDir.resolve(".git")) && force) {
			System.out.println("Force flag enabled: removing existing git metadata...");
			deleteRecursively(targetDir.resolve(".git"));
		}
		if (!easyMode) {
			Files.deleteIfExists(targetDir.resolve(".practical-mode"));
		}

		if (!Files.isDirectory(targetDir.resolve(".git"))) {
			runChecked(targetDir, null, "git", "init", "-b", "main");
		}
		runChecked(targetDir, null, "git", "config", "user.name", "Team 2473 Goldstrikers");
		runChecked(targetDir, null, "git", "config", "user.email", "software@team2473.com");

		System.out.println("Deploying baseline core files...");
		Files.createDirectories(targetDir.resolve("logs"));
		Files.createDirectories(targetDir.resolve("subsystems"));

		writeText(targetDir.resolve("ReversibleEncryptor.java"), baselineEncryptorJava());

		if (Files.isRegularFile(sourceDir.resolve("checks.xml")) && !sourceDir.equals(targetDir)) {
			copyIfPresent(sourceDir, targetDir, "checks.xml", false);
		} else if (!Files.isRegularFile(targetDir.resolve("checks.xml"))) {
			writeText(targetDir.resolve("checks.xml"), defaultChecksXml());
		}

		writeText(targetDir.resolve(".gitignore"), defaultGitignore());

		copyIfPresent(sourceDir, targetDir, "encrypted.txt", false);
		copyIfPresent(sourceDir, targetDir, "Practical.java", false);
		copyIfPresent(sourceDir, targetDir, "practical", true);

		for (String required : List.of("encrypted.txt", "Practical.java", "practical")) {
			if (!Files.isRegularFile(targetDir.resolve(required))) {
				System.err.println("Error: Required file '" + required
					+ "' missing from target directory '" + targetDir + "'.");
				System.exit(1);
			}
		}

		writeText(targetDir.resolve("logs/Attempts.md"), defaultAttemptsMd());
		Path gitkeep = targetDir.resolve("logs/.gitkeep");
		if (!Files.exists(gitkeep)) {
			Files.createFile(gitkeep);
		}
		if (Files.isRegularFile(sourceDir.resolve("logs/MDFormattingGuide.md"))
				&& !sourceDir.equals(targetDir)) {
			copyIfPresent(sourceDir, targetDir, "logs/MDFormattingGuide.md", false);
		} else if (!Files.isRegularFile(targetDir.resolve("logs/MDFormattingGuide.md"))) {
			writeText(targetDir.resolve("logs/MDFormattingGuide.md"),
				"# Team 2473 Markdown Formatting Guide\n");
		}

		writeText(targetDir.resolve("autonomous_config.json"), """
			{
			  "system": "Team 2473 2026 REEFSCAPE Robot",
			  "trajectory_version": "2026.1.0",
			  "arm": {
			    "max_arm_deg": 85.0,
			    "min_arm_deg": -15.0,
			    "kP": 0.040,
			    "kI": 0.000,
			    "kD": 0.001
			  },
			  "drive": {
			    "max_velocity_mps": 4.5,
			    "max_angular_vel_radps": 6.28
			  }
			}
			""");

		writeText(targetDir.resolve("subsystems/ArmLimits.properties"), """
			# FRC Team 2473 Arm Subsystem Limit Telemetry
			max_arm_deg = 85.0
			min_arm_deg = -15.0
			max_arm_velocity_deg_per_sec = 120.0
			arm_gear_ratio = 125.0
			""");

		System.out.println("Creating baseline initial commit...");
		List<String> baselineFiles = new ArrayList<>(List.of(
			"ReversibleEncryptor.java",
			"checks.xml",
			".gitignore",
			"encrypted.txt",
			"Practical.java",
			"practical",
			"logs/Attempts.md",
			"logs/MDFormattingGuide.md",
			"logs/.gitkeep",
			"autonomous_config.json",
			"subsystems/ArmLimits.properties"
		));
		if (easyMode) {
			writeText(targetDir.resolve(".practical-mode"), "easy\n");
			baselineFiles.add(".practical-mode");
		}
		List<String> gitAddCmd = new ArrayList<>();
		gitAddCmd.add("git");
		gitAddCmd.add("add");
		gitAddCmd.addAll(baselineFiles);
		runChecked(targetDir, null, gitAddCmd.toArray(new String[0]));
		runChecked(
			targetDir,
			gitAuthorEnv("Sharvil", "sharvil@team2473.com", "2026-10-10 16:00:00 -0700"),
			"git", "commit", "-m", "feat(core): initial repository setup for 2026 season"
		);

		String tagPrefix = easyMode ? "tune" : "auto-tune";
		int tuningCount = easyMode ? 8 : 20;
		int culpritIndex = easyMode ? 5 : 14;
		seedTuningCommits(targetDir, tagPrefix, tuningCount, culpritIndex);

		System.out.println("Injecting sabotage commit by Qinzhao (Chaos Goblin)...");
		writeText(targetDir.resolve("ReversibleEncryptor.java"), sabotagedEncryptorJava());
		runChecked(targetDir, null, "git", "add", "ReversibleEncryptor.java");
		runChecked(
			targetDir,
			gitAuthorEnv("Qinzhao (Chaos Goblin)", "qinzhao@team2473.com", "2026-11-15 14:22:00 -0800"),
			"git", "commit", "-m", "feat(telemetry): optimize stream parsing with cheese cache"
		);

		if (!easyMode) {
			System.out.println("Creating detached HEAD orphaned commit in reflog...");
			runChecked(targetDir, null, "git", "checkout", "--detach", "HEAD");
			writeText(targetDir.resolve("subsystems/PigeonGyro.properties"), """
				# Team 2473 Pigeon 2.0 Gyro Calibration Telemetry
				# Calibrated on pit test bench
				pigeon_yaw_offset_deg = -1.42
				pigeon_pitch_offset_deg = 0.15
				pigeon_roll_offset_deg = 0.05
				calibration_status = CALIBRATED
				device_id = 12
				can_bus = rio
				""");
			runChecked(targetDir, null, "git", "add", "subsystems/PigeonGyro.properties");
			runChecked(
				targetDir,
				gitAuthorEnv("Sharvil", "sharvil@team2473.com", "2026-11-16 09:15:00 -0800"),
				"git", "commit", "-m", "gyro-calibration: recalibrated Pigeon 2.0 offsets"
			);
			runChecked(targetDir, null, "git", "checkout", "main");

			System.out.println("Configuring simulated upstream remote (upstream/main)...");
			Path upstreamBare = targetDir.resolve(".git/upstream.git");
			deleteRecursively(upstreamBare);
			runChecked(targetDir, null, "git", "init", "--bare", upstreamBare.toString());
			runChecked(targetDir, null, "git", "checkout", "-b", "upstream-seed", "main");

			String attemptsContent = Files.readString(
				targetDir.resolve("logs/Attempts.md"), StandardCharsets.UTF_8
			);
			writeText(
				targetDir.resolve("logs/Attempts.md"),
				attemptsContent + "> Jordan Lee proctored by Qinzhao on 2026-11-18\n"
			);
			runChecked(targetDir, null, "git", "add", "logs/Attempts.md");
			runChecked(
				targetDir,
				gitAuthorEnv("Jordan Lee", "jordan@team2473.com", "2026-11-18 17:45:00 -0800"),
				"git", "commit", "-m", "chore(attempts): add attempt log for Jordan Lee"
			);
			runChecked(targetDir, null, "git", "push", upstreamBare.toString(), "upstream-seed:main");
			runChecked(targetDir, null, "git", "checkout", "main");
			runChecked(targetDir, null, "git", "branch", "-D", "upstream-seed");

			if (Arrays.asList(runCmd(targetDir, null, "git", "remote").stdout.split("\\R"))
					.contains("upstream")) {
				runChecked(targetDir, null, "git", "remote", "remove", "upstream");
			}
			runChecked(targetDir, null, "git", "remote", "add", "upstream", "./.git/upstream.git");
			runChecked(targetDir, null, "git", "fetch", "upstream");
		}

		String branch = runCmd(targetDir, null, "git", "rev-parse", "--abbrev-ref", "HEAD").stdout.trim();
		String count = runCmd(targetDir, null, "git", "rev-list", "--count", "HEAD").stdout.trim();
		String culpritTag = easyMode ? "tune-05" : "auto-tune-14";
		String bisect = runCmd(targetDir, null, "git", "log", "-1", "--format=%h (%s)", culpritTag)
			.stdout.trim();
		String sabotage = runCmd(targetDir, null, "git", "log", "-1", "--format=%h (%s)", "HEAD")
			.stdout.trim();

		System.out.println();
		if (easyMode) {
			System.out.println("=== Easy Pit Warm-Up Puzzle Initialized! (30-Min Mode) ===");
			System.out.println("Mode            : easy (.practical-mode)");
			System.out.println("Branch          : " + branch);
			System.out.println("Commits seeded  : " + count);
			System.out.println("Bisect culprit  : " + bisect);
			System.out.println("Sabotage commit : " + sabotage);
			System.out.println();
			System.out.println("Run './practical status' or read docs/EASY_PUZZLE.md to begin.");
		} else {
			String remoteUrl = runCmd(targetDir, null, "git", "remote", "get-url", "upstream").stdout.trim();
			System.out.println("=== Practical Repository Successfully Initialized! ===");
			System.out.println("Branch          : " + branch);
			System.out.println("Commits seeded  : " + count);
			System.out.println("Bisect culprit  : " + bisect);
			System.out.println("Sabotage commit : " + sabotage);
			System.out.println("Upstream remote : " + remoteUrl);
			System.out.println("Reflog rescue   : gyro-calibration: recalibrated Pigeon 2.0 offsets");
			System.out.println();
			System.out.println("Repository is ready for student practical exam.");
		}
	}
}
