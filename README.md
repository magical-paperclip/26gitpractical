# Team 2473 (Goldstrikers) — 2026 Git + Terminal Practical

An interactive, high-stakes Git training practical for FRC Team 2473 (Cupertino High School Robotics), updated for the 2026 REEFSCAPE season.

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

## Interactive Companion (`./practical`)

The repository includes a zero-dependency CLI tool (`practical`) to assist students and proctors:

```bash
./practical status            # Check current branch and milestone completion
./practical check             # Run live Git assertions for Acts 1-4
./practical hint [1-4]        # Display guided, non-spoiler hints for any Act
./practical mock-pi           # Simulate the Raspberry Pi coprocessor locally
./practical proctor-verify    # Generate official completion certificate for proctors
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
3. Run `./practical status` to inspect your starting state and open the student handout in `docs/GOOGLE_DOCS_PRACTICAL_GUIDE.md`.

### For Proctors / Instructors
To seed a fresh practical repository with realistic history (20 auto-tune commits, injected regression, sabotage commit, detached HEAD reflog entries, and upstream merge conflicts):
```bash
./setup_repo.sh /path/to/student-repo
```

---

## Documentation

* **[Google Docs Practical Guide](docs/GOOGLE_DOCS_PRACTICAL_GUIDE.md)**: A complete, 1,100+ line guide containing both the **Student Mission Handout** and the **Proctor Master Answer Key & 100-Point Rubric**. Ready to copy and paste directly into Google Docs.
* **[Markdown Formatting Guide](logs/MDFormattingGuide.md)**: Rules and templates for student practical logs.

---

## Running Automated Tests

All test suites verify the Java encryptor, CLI companion, history seeder, and complete end-to-end student flow:

```bash
python3 -m unittest discover tests
```
