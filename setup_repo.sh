#!/usr/bin/env bash
#
# setup_repo.sh - Team 2473 Goldstrikers 2026 Git + Terminal Practical
# Repository Seeding & Realistic Git History Generator
#
# Generates realistic git history simulating the 2026 robotics season:
# - Baseline commit with core Java, Checkstyle, and log files.
# - 20 automated calibration commits (auto-tune-01 to auto-tune-20).
# - Regression injected in auto-tune-14 (arm limit 360.0 deg vs 85.0 deg).
# - Sabotage commit by Qinzhao (Chaos Goblin) with cheese tokens.
# - Detached HEAD / orphaned reflog commit for Pigeon 2.0 gyro calibration.
# - Upstream remote (upstream/main) with conflicting student attempt in logs/Attempts.md.
#
# Usage:
#   ./setup_repo.sh [target_directory] [--force]
#

set -euo pipefail

# ----------------------------------------------------------------------
# Argument Parsing & Directory Resolution
# ----------------------------------------------------------------------
usage() {
	cat << 'EOF'
Usage: ./setup_repo.sh [target_directory] [options]

Seeds a realistic Git training repository for the Team 2473 Practical Exam.

Arguments:
  target_directory    Directory to initialize/seed (defaults to current directory)

Options:
  -f, --force         Force overwrite or re-seeding of an existing repository
  -h, --help          Show this help message and exit
EOF
	exit 0
}

TARGET_DIR=""
FORCE=0

for arg in "$@"; do
	case "$arg" in
		-h|--help)
			usage
			;;
		-f|--force)
			FORCE=1
			;;
		-*)
			echo "Error: Unknown option '$arg'." >&2
			echo "Run '$0 --help' for usage." >&2
			exit 1
			;;
		*)
			if [ -n "$TARGET_DIR" ]; then
				echo "Error: Multiple target directories provided ('$TARGET_DIR' and '$arg')." >&2
				echo "Run '$0 --help' for usage." >&2
				exit 1
			fi
			TARGET_DIR="$arg"
			;;
	esac
done

if [ -z "$TARGET_DIR" ]; then
	TARGET_DIR="."
fi

mkdir -p "$TARGET_DIR"
TARGET_DIR="$(cd "$TARGET_DIR" && pwd)"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

echo "=== FRC Team 2473 Git Practical Repository Seeder ==="
echo "Target directory: $TARGET_DIR"

# ----------------------------------------------------------------------
# Safety & Idempotence Checks
# ----------------------------------------------------------------------
# If target directory is the development repo root, guard against accidental history wipe
if [ "$TARGET_DIR" = "$SCRIPT_DIR" ]; then
	if [ -d "$TARGET_DIR/docs/superpowers" ] || [ -f "$TARGET_DIR/tests/test_setup_repo.py" ]; then
		if [ "$FORCE" -ne 1 ]; then
			echo "Error: Refusing to seed over development source repository without --force." >&2
			echo "Specify a target directory to seed a training repository:" >&2
			echo "  ./setup_repo.sh /tmp/git-practical-student" >&2
			echo "Or use --force to overwrite this repository's git history." >&2
			exit 1
		fi
	fi
fi

# Check if target is already seeded
if [ -d "$TARGET_DIR/.git" ]; then
	if git -C "$TARGET_DIR" rev-parse --verify auto-tune-20 >/dev/null 2>&1 && \
	   git -C "$TARGET_DIR" rev-parse --verify upstream/main >/dev/null 2>&1 && \
	   git -C "$TARGET_DIR" reflog -n 30 2>/dev/null | grep -q "gyro-calibration"; then
		if [ "$FORCE" -ne 1 ]; then
			echo "Repository at $TARGET_DIR is already seeded and ready for practical exams."
			echo "Run with --force to re-seed from scratch."
			exit 0
		fi
	fi
fi

# If forcing re-seed, clean up existing git metadata cleanly
if [ -d "$TARGET_DIR/.git" ] && [ "$FORCE" -eq 1 ]; then
	echo "Force flag enabled: removing existing git metadata..."
	rm -rf "$TARGET_DIR/.git"
fi

# ----------------------------------------------------------------------
# Initialize Git Repository
# ----------------------------------------------------------------------
cd "$TARGET_DIR"

if [ ! -d ".git" ]; then
	git init -b main
fi

# Configure repository-local user info for deterministic commits
git config user.name "Team 2473 Goldstrikers"
git config user.email "software@team2473.com"

# ----------------------------------------------------------------------
# Prepare Core Base Files
# ----------------------------------------------------------------------
echo "Deploying baseline core files..."
mkdir -p "$TARGET_DIR/logs"
mkdir -p "$TARGET_DIR/subsystems"

# 1. ReversibleEncryptor.java (Clean Baseline Version)
cat << 'EOF' > "$TARGET_DIR/ReversibleEncryptor.java"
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
EOF

# 2. checks.xml (Checkstyle configuration)
if [ -f "$SCRIPT_DIR/checks.xml" ] && [ "$SCRIPT_DIR" != "$TARGET_DIR" ]; then
	cp "$SCRIPT_DIR/checks.xml" "$TARGET_DIR/checks.xml"
else
	cat << 'EOF' > "$TARGET_DIR/checks.xml"
<?xml version="1.0"?>
<!DOCTYPE module PUBLIC
          "-//Puppy Crawl//DTD Check Configuration 1.3//EN"
          "http://www.puppycrawl.com/dtds/configuration_1_3.dtd">
<module name="Checker">
	<property name="charset" value="UTF-8"/>
	<property name="severity" value="warning"/>
	<property name="fileExtensions" value="java, xml, properties"/>

	<module name="FileLength"/>
	<module name="FileTabCharacter">
		<property name="eachLine" value="false"/>
	</module>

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
EOF
fi

# 3. .gitignore
cat << 'EOF' > "$TARGET_DIR/.gitignore"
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
EOF

# 4. encrypted.txt
if [ -f "$SCRIPT_DIR/encrypted.txt" ] && [ "$SCRIPT_DIR" != "$TARGET_DIR" ]; then
	cp "$SCRIPT_DIR/encrypted.txt" "$TARGET_DIR/encrypted.txt"
fi

# 5. practical CLI verifier
if [ -f "$SCRIPT_DIR/practical" ] && [ "$SCRIPT_DIR" != "$TARGET_DIR" ]; then
	cp "$SCRIPT_DIR/practical" "$TARGET_DIR/practical"
	chmod +x "$TARGET_DIR/practical"
fi

# Ensure required core files exist after copy
for required_file in "encrypted.txt" "practical"; do
	if [ ! -f "$TARGET_DIR/$required_file" ]; then
		echo "Error: Required file '$required_file' missing from target directory '$TARGET_DIR'." >&2
		exit 1
	fi
done

# 6. logs/Attempts.md & logs/MDFormattingGuide.md
cat << 'EOF' > "$TARGET_DIR/logs/Attempts.md"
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
EOF

touch "$TARGET_DIR/logs/.gitkeep"

if [ -f "$SCRIPT_DIR/logs/MDFormattingGuide.md" ] && [ "$SCRIPT_DIR" != "$TARGET_DIR" ]; then
	cp "$SCRIPT_DIR/logs/MDFormattingGuide.md" "$TARGET_DIR/logs/MDFormattingGuide.md"
else
	cat << 'EOF' > "$TARGET_DIR/logs/MDFormattingGuide.md"
# Team 2473 Markdown Formatting Guide

Follow these Markdown formatting guidelines for your practical logs:

## Document Structure
Every student log file must follow the naming pattern: `logs/LASTNAME_FIRSTNAME_practical.md`.

### Required Headers
1. `# Student Practical Log - [First Last]`
2. `## Act I: Pit Emergency (Blame, Revert, Tag, Stash)`
3. `## Act II: Regression Hunt & Coprocessor Network`
4. `## Act III: Disaster Recovery & Reflog`
5. `## Act IV: Pit Hygiene & Code Quality`
EOF
fi

# 7. Telemetry & autonomous configuration files
cat << 'EOF' > "$TARGET_DIR/autonomous_config.json"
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
EOF

cat << 'EOF' > "$TARGET_DIR/subsystems/ArmLimits.properties"
# FRC Team 2473 Arm Subsystem Limit Telemetry
max_arm_deg = 85.0
min_arm_deg = -15.0
max_arm_velocity_deg_per_sec = 120.0
arm_gear_ratio = 125.0
EOF

# ----------------------------------------------------------------------
# Step 1: Create Baseline Initial Commit
# ----------------------------------------------------------------------
echo "Creating baseline initial commit..."
git add \
	ReversibleEncryptor.java \
	checks.xml \
	.gitignore \
	encrypted.txt \
	practical \
	logs/Attempts.md \
	logs/MDFormattingGuide.md \
	logs/.gitkeep \
	autonomous_config.json \
	subsystems/ArmLimits.properties

GIT_AUTHOR_NAME="Sharvil" \
GIT_AUTHOR_EMAIL="sharvil@team2473.com" \
GIT_AUTHOR_DATE="2026-10-10 16:00:00 -0700" \
GIT_COMMITTER_NAME="Sharvil" \
GIT_COMMITTER_EMAIL="sharvil@team2473.com" \
GIT_COMMITTER_DATE="2026-10-10 16:00:00 -0700" \
git commit -m "feat(core): initial repository setup for 2026 season"

# ----------------------------------------------------------------------
# Step 2: Generate 20 Auto-Tune Commits with auto-tune-14 Regression
# ----------------------------------------------------------------------
echo "Generating 20 automated calibration commits (auto-tune-01 to auto-tune-20)..."

for i in $(seq 1 20); do
	num=$(printf "%02d" "$i")
	day=$(( 10 + i / 2 ))
	hr=$(( 10 + i % 12 ))

	if [ "$i" -ge 14 ]; then
		# Injected regression: arm limits changed to 360.0 degrees
		arm_deg="360.0"
	else
		arm_deg="85.0"
	fi

	kp=$(awk -v idx="$i" 'BEGIN { printf "%.3f", 0.040 + (idx * 0.002) }')

	cat << EOF > "$TARGET_DIR/autonomous_config.json"
{
  "system": "Team 2473 2026 REEFSCAPE Robot",
  "trajectory_version": "2026.1.0",
  "arm": {
    "max_arm_deg": $arm_deg,
    "min_arm_deg": -15.0,
    "kP": $kp,
    "kI": 0.000,
    "kD": 0.001
  },
  "drive": {
    "max_velocity_mps": 4.5,
    "max_angular_vel_radps": 6.28
  },
  "calibration_iteration": $i
}
EOF

	cat << EOF > "$TARGET_DIR/subsystems/ArmLimits.properties"
# FRC Team 2473 Arm Subsystem Limit Telemetry
max_arm_deg = $arm_deg
min_arm_deg = -15.0
max_arm_velocity_deg_per_sec = 120.0
arm_gear_ratio = 125.0
calibration_run = $num
EOF

	git add autonomous_config.json subsystems/ArmLimits.properties
	GIT_AUTHOR_NAME="Marcus Vance" \
	GIT_AUTHOR_EMAIL="marcus@team2473.com" \
	GIT_AUTHOR_DATE="2026-10-${day} ${hr}:30:00 -0700" \
	GIT_COMMITTER_NAME="Marcus Vance" \
	GIT_COMMITTER_EMAIL="marcus@team2473.com" \
	GIT_COMMITTER_DATE="2026-10-${day} ${hr}:30:00 -0700" \
	git commit -q -m "chore(tuning): auto-tune-${num} PID calibration"

	git tag -f "auto-tune-${num}"
done

# ----------------------------------------------------------------------
# Step 3: Sabotage Commit by Qinzhao (Chaos Goblin)
# ----------------------------------------------------------------------
echo "Injecting sabotage commit by Qinzhao (Chaos Goblin)..."

cat << 'EOF' > "$TARGET_DIR/ReversibleEncryptor.java"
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
EOF

git add ReversibleEncryptor.java
GIT_AUTHOR_NAME="Qinzhao (Chaos Goblin)" \
GIT_AUTHOR_EMAIL="qinzhao@team2473.com" \
GIT_AUTHOR_DATE="2026-11-15 14:22:00 -0800" \
GIT_COMMITTER_NAME="Qinzhao (Chaos Goblin)" \
GIT_COMMITTER_EMAIL="qinzhao@team2473.com" \
GIT_COMMITTER_DATE="2026-11-15 14:22:00 -0800" \
git commit -m "feat(telemetry): optimize stream parsing with cheese cache"

# ----------------------------------------------------------------------
# Step 4: Detached HEAD / Orphaned Commit in Reflog (Pigeon 2.0 Gyro)
# ----------------------------------------------------------------------
echo "Creating detached HEAD orphaned commit in reflog..."

git checkout --detach HEAD >/dev/null 2>&1

cat << 'EOF' > "$TARGET_DIR/subsystems/PigeonGyro.properties"
# Team 2473 Pigeon 2.0 Gyro Calibration Telemetry
# Calibrated on pit test bench
pigeon_yaw_offset_deg = -1.42
pigeon_pitch_offset_deg = 0.15
pigeon_roll_offset_deg = 0.05
calibration_status = CALIBRATED
device_id = 12
can_bus = rio
EOF

git add subsystems/PigeonGyro.properties
GIT_AUTHOR_NAME="Sharvil" \
GIT_AUTHOR_EMAIL="sharvil@team2473.com" \
GIT_AUTHOR_DATE="2026-11-16 09:15:00 -0800" \
GIT_COMMITTER_NAME="Sharvil" \
GIT_COMMITTER_EMAIL="sharvil@team2473.com" \
GIT_COMMITTER_DATE="2026-11-16 09:15:00 -0800" \
git commit -m "gyro-calibration: recalibrated Pigeon 2.0 offsets"

git checkout main >/dev/null 2>&1

# ----------------------------------------------------------------------
# Step 5: Simulated Upstream Remote & Conflicting Student Attempt
# ----------------------------------------------------------------------
echo "Configuring simulated upstream remote (upstream/main)..."

UPSTREAM_BARE="$TARGET_DIR/.git/upstream.git"
rm -rf "$UPSTREAM_BARE"
git init --bare "$UPSTREAM_BARE" >/dev/null 2>&1

# Create a temporary branch to prepare upstream commit
git checkout -b upstream-seed main >/dev/null 2>&1

cat << 'EOF' >> "$TARGET_DIR/logs/Attempts.md"
> Jordan Lee proctored by Qinzhao on 2026-11-18
EOF

git add logs/Attempts.md
GIT_AUTHOR_NAME="Jordan Lee" \
GIT_AUTHOR_EMAIL="jordan@team2473.com" \
GIT_AUTHOR_DATE="2026-11-18 17:45:00 -0800" \
GIT_COMMITTER_NAME="Qinzhao" \
GIT_COMMITTER_EMAIL="qinzhao@team2473.com" \
GIT_COMMITTER_DATE="2026-11-18 17:45:00 -0800" \
git commit -m "chore(attempts): add attempt log for Jordan Lee" >/dev/null 2>&1

# Push upstream-seed to bare upstream repository main branch
git push "$UPSTREAM_BARE" upstream-seed:main >/dev/null 2>&1

# Return to local main and clean up seed branch
git checkout main >/dev/null 2>&1
git branch -D upstream-seed >/dev/null 2>&1

# Configure upstream remote using relative path for portability
if git remote | grep -q "^upstream$"; then
	git remote remove upstream
fi
git remote add upstream "./.git/upstream.git"
git fetch upstream >/dev/null 2>&1

echo ""
echo "=== Practical Repository Successfully Initialized! ==="
echo "Branch          : $(git rev-parse --abbrev-ref HEAD)"
echo "Commits seeded  : $(git rev-list --count HEAD)"
echo "Bisect culprit  : $(git log -1 --format='%h (%s)' auto-tune-14)"
echo "Sabotage commit : $(git log -1 --format='%h (%s)' HEAD)"
echo "Upstream remote : $(git remote get-url upstream)"
echo "Reflog rescue   : gyro-calibration: recalibrated Pigeon 2.0 offsets"
echo ""
echo "Repository is ready for student practical exam."
exit 0

