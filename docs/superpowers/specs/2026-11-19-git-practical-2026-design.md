# 2026 Git + Terminal Practical Design Specification
**Team 2473 (Goldstrikers) Training Practical — 2026 Season Edition**
**Date:** 2026-11-19  
**Status:** Approved by User  

---

## 1. Overview & Objectives

The **2026 Git + Terminal Practical** is a hands-on, interactive training exam designed for incoming high school software members on FRC Team 2473. It upgrades the 2025 practical (`Training-Git-Practical-2025`) to test the complete spectrum of essential and advanced Git/terminal skills required during build season and competition match play.

### Guiding Principles:
* **High Robotics Relevance:** Every command and task simulates a genuine situation that happens in the robotics lab or competition pit (e.g., reverting breaking changes 10 minutes before queueing, bisecting broken autonomous paths across 30 commits, recovering lost gyro calibrations via reflog, resolving concurrent attempt log merge conflicts).
* **Zero Over-Engineering & Natural Code:** No bloat, no multi-layer enterprise abstractions, no synthetic AI fluff. Keep Java and scripting code clean, straightforward, and authentic to a high school FRC team repo (~50 lines of Java, clear checkstyle, simple script verifier).
* **Interactive Validation:** An in-repo script (`./practical check`) provides instant, automated local validation and progress tracking for students and proctors.
* **Google Docs Ready Guide:** A complete, beautifully structured Markdown guide ready to be pasted directly into Google Docs for students and proctors.

---

## 2. Core Repository Structure

```
git-practical/
├── .gitignore                      # Includes .env, decrypted output, build artifacts, OS files
├── checks.xml                      # Team 2473 Checkstyle rules (tabs, Javadoc, line length, naming)
├── ReversibleEncryptor.java        # Simple, authentic ~50-line Java encryptor/decryptor
├── encrypted.txt                   # Encrypted ASCII art (robot logo / 2026 game piece)
├── practical                       # Lightweight interactive CLI verifier (clean Python 3 script)
├── setup_repo.sh                   # One-time repo setup script to generate realistic git history
├── logs/
│   ├── Attempts.md                 # Proctored student attempts (source of realistic merge conflicts)
│   ├── MDFormattingGuide.md        # Student guide to Markdown formatting
│   └── .gitkeep
├── docs/
│   ├── GOOGLE_DOCS_PRACTICAL_GUIDE.md  # Complete Student + Proctor guide for Google Docs
│   └── superpowers/specs/          # Spec and planning documentation
```

---

## 3. The 4-Act Practical Scenario

### The Story:
*Sharvil and Qinzhao set up the autonomous trajectory and coprocessor telemetry parser (`ReversibleEncryptor.java`). However, right before the mock match, Qinzhao (transformed into Olgierd / The Chaos Goblin) committed sabotage, introduced a regression, and left dirty commits across branches.*

### Act I: The Pit Emergency (Clone, Branch, Log, Blame, Revert, Tag, Stash)
1. **Clone & Setup:** Fork and clone the repository. Set up `upstream` remote tracking.
2. **Branching:** Create and switch to `dev/LASTNAME-FIRSTNAME-practical`.
3. **Log Initialization:** Create `logs/LASTNAME_FIRSTNAME_practical.md` using the provided formatting guidelines. Commit: `"Start log entry"`.
4. **Git Blame & Inspection:** Use `git log` / `git blame` to find the commit where "cheese" replaced valid Java code in `ReversibleEncryptor.java`.
5. **Git Revert:** Run `git revert <commit-hash>` to cleanly undo the sabotage commit without rewriting history.
6. **Tagging:** Tag the revert commit with `cheese-reverted`.
7. **Git Stash:** The drive team yells that they need you to test the coprocessor immediately. Stash your uncommitted log changes with `git stash push -m "wip-log"`.

### Act II: The Regression Hunt (`git bisect`) & Robot Coprocessor Network
1. **Branch Off:** Create `test/LASTNAME-FIRSTNAME-running` branching from current dev branch.
2. **Network Diagnostics:** Ping the Raspberry Pi (`192.168.1.187` or local mock IP) for 5 packets; append ping output to the log.
3. **Git Bisect:** The repository contains a series of autonomous calibration commits (`auto-tune-01` through `auto-tune-20`), one of which silently corrupted the arm angle limits. Use `git bisect start`, `git bisect bad`, `git bisect good` to find the culprit commit. Record the bad commit SHA in your log.
4. **SSH & Secret Password Retrieval:** SSH into the Pi (`pi@192.168.1.187`, password `raspberry`) or inspect local coprocessor storage to find the secret `.env` decryption password.
5. **Run the Decryptor:** Put password in `.env`, compile and run `java ReversibleEncryptor.java` with input `encrypted.txt` and output `output.txt`. Confirm the ASCII art logo appears.
6. **Gitignore Inspection:** Explain to the proctor why `output.txt` and `.env` are not staged by `git status` (exploring `.gitignore` rules).
7. **Commit:** Commit the completed log entries on the test branch.

### Act III: Disaster Recovery (`git reflog`) & Stash Restoration
1. **The Detached HEAD Scenario:** A simulated orphaned commit (`gyro-calibration`) was made on a detached HEAD before being abandoned.
2. **Git Reflog:** Use `git reflog` to identify the SHA of the orphaned commit and rescue it (`git cherry-pick` or `git merge`).
3. **Return & Unstash:** Switch back to `dev/LASTNAME-FIRSTNAME-practical`. Run `git stash pop` to restore Act I work, resolving any minor stash conflict cleanly.
4. **Branch Merge:** Merge `test/LASTNAME-FIRSTNAME-running` into `dev/LASTNAME-FIRSTNAME-practical`.

### Act IV: Pit Hygiene (Interactive Rebase, Merge Conflict, Cherry-Pick, Checkstyle, PR)
1. **Interactive Rebase (`git rebase -i`):** Clean up the branch history. Squash small intermediate/WIP commits down to 3 clean, well-structured Conventional Commits.
2. **Upstream Merge Conflict:** Edit `logs/Attempts.md` adding your name, proctor, and date. Pull/rebase against upstream containing a simulated concurrent student attempt to trigger a merge conflict. Resolve conflict cleanly using conflict markers.
3. **Cherry-Pick:** Switch to `main`, cherry-pick the isolated `Attempts.md` commit, demonstrating how to land hotfixes without merging unreviewed development branches. Switch back to your dev branch.
4. **Checkstyle Compliance:** Verify `ReversibleEncryptor.java` passes `checks.xml` (tab indentation, no trailing spaces).
5. **Pull Request:** Push your dev branch to your fork and open a Pull Request with proper title and description.
6. **Automated Verification:** Run `./practical check` to get your 100% completion verification code for proctor signoff.

---

## 4. Interactive Verifier (`./practical`) Specification

The `./practical` script is a clean, dependency-free Python 3 script (with executable permissions) providing:
* `status`: Shows current branch, clean status, and completed milestones (Acts 1-4).
* `check`: Runs live git assertions:
  - Branch name matches `dev/*`
  - Revert commit exists and is tagged `cheese-reverted`
  - Decrypted output matches target hash
  - Bisect target identified in log
  - Reflog commit restored
  - Commit history squashed cleanly
  - `Attempts.md` properly formatted without unresolved conflict markers
  - Checkstyle/formatting compliant
* `hint [act]`: Gives clear, staged hints without spoiling answers.
* `proctor-verify`: Emits a verification token for proctors.

---

## 5. Google Docs Markdown Guide Specification

A comprehensive, clean Markdown file formatted specifically for copying into Google Docs:
* **Part 1: Student Handout**
  - Mission Briefing & Scenario
  - Ground Rules (open apps, terminal-only editing, asking questions)
  - Tested Skills & Command Cheatsheet
  - Step-by-Step Act Instructions with Expected Outputs
* **Part 2: Proctor & Grading Guide**
  - Proctor Preparation Checklist (network setup, repo seeding)
  - Master Answer Key with exact terminal commands for every step
  - Common Student Mistakes & How to Guide Them
  - 100-Point Scoring Rubric & Checkoff Sheet
