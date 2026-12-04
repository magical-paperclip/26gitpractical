# Team 2473 (Goldstrikers) — 2026 Git + Terminal Practical

An interactive, high-stakes Git training practical for FRC Team 2473 (Cupertino High School Robotics), updated for the 2026 REEFSCAPE season and built in pure Java.

Based on the 2025 practical (`Training-Git-Practical-2025`), this edition simulates realistic competition pit emergencies and tests the full spectrum of terminal and Git tools under pressure.

---

## What It Covers

The practical is structured into four progressive acts:

| Act | Scenario | Git & Terminal Tools Tested |
| :--- | :--- | :--- |
| **Act I** | **The Pit Emergency** | `git clone`, remotes (`upstream`), `git checkout -b`, `git blame`, `git log`, `git revert`, `git tag`, `git stash push -m` |
| **Act II** | **Regression Hunt & Coprocessor Network** | `ping`, `ssh` / mock coprocessor, `git bisect` (across 20 auto-tune commits to catch `auto-tune-14`), `.env` secrets, `.gitignore`, Java compile & run (`ReversibleEncryptor`) |
| **Act III** | **Disaster Recovery** | `git reflog` (rescuing an orphaned detached HEAD gyro commit), `git cherry-pick`, `git merge`, `git stash pop` & conflict resolution |
| **Act IV** | **Pit Hygiene & PR** | `git rebase -i` (squashing to Conventional Commits), 3-way merge conflict resolution (`logs/Attempts.md`), `checks.xml` Checkstyle compliance, Pull Request creation |

---

## Interactive Companion (`Practical.java` / `./practical`)

The repository includes a zero-dependency Java 17 CLI tool (`Practical.java`, with an optional `./practical` launcher on macOS/Linux) to assist students and proctors:

```bash
./practical status            # or: java Practical.java status
./practical check             # or: java Practical.java check
./practical hint [1-4]        # or: java Practical.java hint [1-4]
./practical mock-pi           # or: java Practical.java mock-pi
./practical proctor-verify    # or: java Practical.java proctor-verify
```

---

## Quick Start

### For Students
1. Fork this repository on GitHub.
2. Clone your personal fork and configure the `upstream` remote:
   ```bash
   git clone https://github.com/<YOUR-USERNAME>/git-practical.git
   cd git-practical
   git remote add upstream https://github.com/Tino-FRC-2473/git-practical.git
   ```
3. Run `./practical status` (or `java Practical.java status`) to inspect your starting state and open the student handout in `docs/GOOGLE_DOCS_PRACTICAL_GUIDE.md`.

### For Proctors / Instructors
To seed a fresh practical repository with realistic history (20 auto-tune commits, injected regression, sabotage commit, detached HEAD reflog entries, and upstream merge conflicts):
```bash
java SetupRepo.java /path/to/student-repo
```

For a shorter **30-minute beginner puzzle** (`--easy` mode: 8 tuning commits, sabotage revert, mini bisect, and secret decryption—no reflog, rebase, or merge conflicts):
```bash
java SetupRepo.java /path/to/puzzle-repo --easy
```

---

## Documentation

* **[30-Minute Easy Puzzle Guide](docs/EASY_PUZZLE.md)**: Beginner warm-up puzzle (`--easy` mode) with 2 stages and 6 automated checks.
* **[Google Docs Practical Guide](docs/GOOGLE_DOCS_PRACTICAL_GUIDE.md)**: Complete **Student Mission Handout** and **Proctor Master Answer Key & 100-Point Rubric**, ready to copy and paste into Google Docs.
* **[Markdown Formatting Guide](logs/MDFormattingGuide.md)**: Rules and templates for student practical logs.

---

## Running Automated Tests

Run the pure Java test suite (requires Java 17+):

```bash
java tests/PracticalTest.java
```
