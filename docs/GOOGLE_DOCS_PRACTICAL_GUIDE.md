# Team 2473 (Goldstrikers) — 2026 Git + Terminal Practical Exam
## Student Mission Handout & Proctor Evaluation Guide

**Target Season:** FIRST Robotics Competition (FRC) 2026 — REEFSCAPE  
**Target Audience:** FRC Team 2473 Software Subsystem Apprentices, Pit Crew Candidates, and Returning Veterans  
**Prerequisites:** Basic Command Line Orientation, Team GitHub Organization Access  
**Evaluation Mode:** 1-on-1 Proctored Practical Exam (Simulated Pit Emergency)  
**Standard Duration:** 45 to 60 Minutes  

> **Google Docs Copying Instructions:**  
> This document is authored in standard GitHub Flavored Markdown designed to paste seamlessly into Google Docs while preserving headings, bold text, blockquotes, code fences, native checklists, and diagnostic matrix tables. When transferring this document to Google Docs:
> 1. Select all content (`Ctrl+A` or `Cmd+A`) and copy.
> 2. In Google Docs, paste directly (`Ctrl+V` or `Cmd+V`).
> 3. Verify that the table borders, code blocks, checklists, and blockquotes render with clean font styling (Consolas / Courier New for monospace code blocks, Arial / Roboto for prose).
> 4. **Note on Mermaid Diagrams:** Google Docs does not natively render Mermaid diagram code blocks. For the 4-Act workflow flowchart and the git bisect tree diagram, paste the diagram source into [mermaid.live](https://mermaid.live), export as high-resolution PNG/SVG (or capture a quick screenshot), and insert directly into your Google Doc at the diagram location.

---

# PART 1: STUDENT MISSION HANDOUT

---

## 1. Scenario & Context: The Autonomous Pit Emergency

```text
========================================================================================
   MATCH 42 QUEUEING ALERT: 15 MINUTES REMAINING UNTIL ON-FIELD SYSTEM CHECK
   LOCATION: SILICON VALLEY REGIONAL (SVR) — PIT 2473, SAN JOSE STATE EVENT CENTER
   ROBOT STATUS: ARM ANGLE SUBSYSTEM THROWING CRITICAL RUNTIME EXCEPTIONS
   TELEMETRY STREAM: CORRUPTED BY UNKNOWN REPOSITORY INJECTION
========================================================================================
```

It is 2:15 PM on Friday afternoon at the 2026 Silicon Valley Regional. Qualification Match 42 is scheduled to queue in exactly **15 minutes**. Your alliance partner needs Team 2473 to score on the high Reef branch during the autonomous period, which requires full arm rotation and vision-assisted alignment via the Raspberry Pi coprocessor.

Disaster strikes: thirty minutes ago, software lead Qinzhao—under the influence of caffeine deprivation and tournament delirium—transformed into **Olgierd / The Chaos Goblin**. In a frantic attempt to "optimize" the autonomous trajectory and coprocessor telemetry stream, Qinzhao committed unverified code to the main development line, injected nonsense syntax ("cheese cache streams"), triggered an arm limit regression buried deep inside automated calibration passes, orphaned critical Pigeon 2.0 gyro calibrations in detached HEAD space, and left dirty working directory state across branches.

When you compile `ReversibleEncryptor.java` to test coprocessor communication, the build crashes with syntax errors. When the drive coach loads the autonomous routine, the arm tries to swing 360 degrees into the robot frame perimeter.

You are the **Pit Software Lead**. You have your laptop, your terminal, and 15 minutes before the robot must be wheeled to the queuing area. Your mission is to systematically diagnose the repository, revert sabotage, isolate the regression using binary search, rescue orphaned gyro calibrations from Git's internal object store, re-establish secure coprocessor communication, clean up the commit history, resolve upstream conflicts, and produce an official verification certificate before Match 42 begins.

---

## 2. Rules of Engagement & Permitted Resources

In competition pit environments, Internet access is unreliable, cell service is heavily throttled inside arena concrete walls, and stack traces must be debugged under intense time pressure. This practical tests real-world autonomy and terminal fluency.

### Allowed Resources
* **The System Terminal:** Any standard POSIX shell (macOS/Linux `bash`, `zsh`) or Windows shell (PowerShell, Git Bash).
* **GitHub Web Interface:** `github.com` exclusively for forking the team repository, reviewing Pull Requests, and checking branch comparisons.
* **In-Repo Verification Companion:** `./practical` CLI utility (`./practical status`, `./practical check`, `./practical hint [1-4]`, `./practical mock-pi`, `./practical proctor-verify`).
* **Offline / Built-In References:** Built-in `man` pages (e.g., `man git-revert`, `man git-bisect`), `git --help`, and the emergency reference site [DangitGit](https://dangitgit.com/).
* **Terminal Text Editors:** Terminal-based editors only (`nano`, `vim`, `nvim`, `micro`).

### Strictly Prohibited Resources
* **No Search Engines:** No Google, DuckDuckGo, Bing, or Yahoo search queries for command syntax or problem solutions.
* **No Question & Answer Forums:** No StackOverflow, Reddit, Chief Delphi, or FRC Discord channels.
* **No External AI Code Assistants:** No ChatGPT, Claude, GitHub Copilot, Gemini web UI, or external LLM prompts.
* **No Git GUI Clients:** No GitHub Desktop, GitKraken, Sourcetree, or graphical VS Code source control panels. All Git staging, commits, rebases, and merges must be executed through terminal commands.

### The Pit Resilience Rule
> **Mistakes do not count against you if you can fix them.**  
> In robotics software, breaking a branch or getting trapped in a detached HEAD state is not fatal—failing to recover is. If you run into an accidental merge conflict, rebase onto the wrong commit, or make a typo, use Git's diagnostic tools (`git status`, `git reflog`, `git rebase --abort`) to recover. Your proctor will evaluate how you troubleshoot under pressure.

---

## 3. Terminal Quick Reference & Cross-Platform Equivalents

FRC programming carts often host a mix of macOS, Linux (Ubuntu on coprocessors), and Windows (Driver Station laptops). You must be able to navigate filesystems and inspect processes across operating systems.

### Command Matrix: POSIX (Bash/Zsh) vs. Windows (PowerShell)

| POSIX Command (macOS / Linux) | Windows PowerShell Equivalent | Purpose & Pit Operational Context |
| :--- | :--- | :--- |
| `ls -la` | `dir` or `Get-ChildItem -Force` | List all files including hidden `.env`, `.git`, and permissions |
| `cd <directory>` | `cd <directory>` or `Set-Location` | Navigate into subsystems, logs, or repository directories |
| `pwd` | `pwd` or `(Get-Location).Path` | Print current working directory path |
| `mkdir -p <dir/subdir>` | `mkdir <dir\subdir>` | Create directory hierarchy for log files or modules |
| `rm -f <file>` | `rm <file>` or `Remove-Item -Force` | Remove temporary build files, stale logs, or rogue outputs |
| `rm -rf <directory>` | `rm -Recurse -Force <directory>` | Recursively delete directories (use with extreme caution) |
| `cat <file>` | `cat <file>` or `Get-Content <file>` | Print contents of properties, JSON configs, or student logs |
| `grep -rn "<pattern>" .` | `Select-String -Pattern "<pattern>" *` | Search files recursively for sabotage tokens, keys, or errors |
| `ping -c 5 <ip>` | `Test-Connection -TargetName <ip> -Count 5` | Verify ICMP network reachability to Raspberry Pi coprocessor |
| `ssh <user>@<ip>` | `ssh <user>@<ip>` | Open remote encrypted shell on robot coprocessor / Orange Pi |
| `curl -O <url>` | `curl.exe -O <url>` or `Invoke-WebRequest` | Download telemetry packets or dependencies over HTTP |
| `chmod +x <file>` | *(Not applicable / attribute-based)* | Grant executable permissions to test scripts and binaries |
| `clear` | `cls` or `Clear-Host` | Clear cluttered terminal output before running verifications |
| `diff -u <file1> <file2>` | `Compare-Object (cat file1) (cat file2)` | Compare configuration drift between baseline and modified files |

### Essential Terminal Shortcuts

* **`Ctrl + C`**: SIGINT interrupt. Kills the currently hanging process (e.g., stuck infinite loops or continuous pings).
* **`Ctrl + L`**: Clears the terminal screen without losing history.
* **`Tab` / `Double-Tab`**: Autocompletes commands, branch names, and filesystem paths. Eliminates typographical errors.
* **`Up Arrow` / `Down Arrow`**: Cycles through previously executed shell history.
* **`Ctrl + R`**: Reverse-i-search. Searches command history interactively by keyword (e.g., search `rebase` or `bisect`).

### Terminal Text Editors: Survival Reference

#### GNU nano (Simpler, intuitive)
* Open: `nano <filename>`
* Insert text: Type naturally.
* Save changes: Press `Ctrl + O`, then press `Enter` to confirm filename.
* Exit editor: Press `Ctrl + X` (if prompted to save, press `Y` then `Enter`).
* Cut / Paste line: `Ctrl + K` (cut), `Ctrl + U` (paste).

#### Vim / Neovim (Standard on Unix and remote robot coprocessors)
* Open: `vim <filename>`
* Switch to Insert Mode (to type): Press `i`.
* Return to Normal Mode: Press `Esc`.
* Save changes: In Normal Mode, type `:w` and press `Enter`.
* Save and Quit: In Normal Mode, type `:wq` and press `Enter`.
* Quit without saving: In Normal Mode, type `:q!` and press `Enter`.
* Undo previous change: In Normal Mode, press `u`.

---

## 4. Step-by-Step Instructions Across 4 Acts

```mermaid
flowchart TD
    subgraph Act1["Act I: The Pit Emergency"]
        A1[Fork & Clone Repo] --> A2[Set Upstream Remote]
        A2 --> A3[Branch: dev/LASTNAME-FIRSTNAME-practical]
        A3 --> A4[Initialize Student Log]
        A4 --> A5[Git Blame / Sabotage Hunt]
        A5 --> A6[Git Revert Sabotage Commit]
        A6 --> A7[Tag: cheese-reverted]
        A7 --> A8[Stash WIP Log Changes]
    end

    subgraph Act2["Act II: Regression Hunt & Coprocessor Network"]
        B1[Branch: test/LASTNAME-FIRSTNAME-running] --> B2[Ping Coprocessor 192.168.1.187]
        B2 --> B3[Git Bisect auto-tune-01 to auto-tune-20]
        B3 --> B4[Isolate Culprit auto-tune-14]
        B4 --> B5[SSH / mock-pi Decryption Key Retrieval]
        B5 --> B6[Create .env & Decrypt encrypted.txt]
        B6 --> B7[Verify ASCII Art & .gitignore Rules]
    end

    subgraph Act3["Act III: Disaster Recovery & Stash Restoration"]
        C1[Inspect git reflog] --> C2[Rescue Orphaned Gyro Calibration]
        C2 --> C3[Git Cherry-Pick to Branch]
        C3 --> C4[Switch Back to dev Branch]
        C4 --> C5[Merge test Branch into dev Branch]
        C5 --> C6[Git Stash Pop & Resolve Stash Conflict]
        C6 --> C7[Consolidate Act I & II Log Entries]
    end

    subgraph Act4["Act IV: Pit Hygiene & Code Quality"]
        D1[Interactive Rebase: git rebase -i main] --> D2[Squash WIP to Clean Commits]
        D2 --> D3[Append Entry to logs/Attempts.md]
        D3 --> D4[Fetch upstream & Trigger Merge Conflict]
        D4 --> D5[Resolve Conflict & Stage Attempts.md]
        D5 --> D6[Cherry-Pick Hotfix to local main]
        D6 --> D7[Checkstyle Compliance Verification]
        D7 --> D8[Push Branch & Open GitHub PR]
        D8 --> D9[Run ./practical check & proctor-verify]
    end

    Act1 --> Act2
    Act2 --> Act3
    Act3 --> Act4
```

---

### ACT I: The Pit Emergency (Clone, Branch, Blame, Revert, Tag, Stash)

#### Goal
Establish your isolated development environment, initialize your practical tracking log, locate and undo the sabotage commit without rewriting shared history, tag the milestone, and stash work in progress when the drive coach interrupts.

#### Step 1.1: Fork, Clone, and Configure Remotes
1. Open GitHub in your browser. Navigate to the practical repository:  
   `https://github.com/frc-2473/git-practical` (or the URL assigned by your instructor).
2. Click **Fork** in the upper-right corner and fork the repository to your personal GitHub account.
3. Open your terminal, navigate to your robotics workspace directory, and clone your personal fork:
   ```bash
   git clone https://github.com/<YOUR-GITHUB-USERNAME>/git-practical.git
   cd git-practical
   ```
4. Configure the official team repository as the `upstream` remote:
   ```bash
   git remote add upstream https://github.com/frc-2473/git-practical.git
   ```
   *(Note: If you initialized your training workspace using the in-repo `./setup_repo.sh` seeding script, the `upstream` remote is already pre-configured to point to `./.git/upstream.git`, and you can proceed directly to verifying with `git remote -v`.)*
5. Confirm your remote configuration:
   ```bash
   git remote -v
   ```
   *Expected Output:*
   ```text
   origin    https://github.com/<YOUR-GITHUB-USERNAME>/git-practical.git (fetch)
   origin    https://github.com/<YOUR-GITHUB-USERNAME>/git-practical.git (push)
   upstream  https://github.com/frc-2473/git-practical.git (fetch)
   upstream  https://github.com/frc-2473/git-practical.git (push)
   ```

#### Step 1.2: Branch Creation and Log Initialization
1. Create and switch to your official development branch following the mandatory team naming convention (`dev/LASTNAME-FIRSTNAME-practical` in kebab-case):
   ```bash
   git checkout -b dev/ROSTOVA-ELENA-practical
   ```
   *(Replace `ROSTOVA-ELENA` with your actual uppercase last name and first name).*
2. Initialize your student practical log file in `logs/` following the format specified in [MDFormattingGuide.md](logs/MDFormattingGuide.md):
   ```bash
   nano logs/ROSTOVA_ELENA_practical.md
   ```
   *(Ensure the filename uses underscores: `logs/LASTNAME_FIRSTNAME_practical.md`).*
3. Add the initial Markdown header structure:
   ```markdown
   # Student Practical Log - Elena Rostova
   
   ## Act I: Pit Emergency (Blame, Revert, Tag, Stash)
   - Branch: dev/ROSTOVA-ELENA-practical
   - Status: Initialized repository and verified remotes.
   ```
4. Save and exit the editor.
5. Stage and commit your initial log entry:
   ```bash
   git add logs/ROSTOVA_ELENA_practical.md
   git commit -m "docs: initialize student practical log"
   ```

#### Step 1.3: Inspect Sabotage via Git Blame and Git Log
1. Attempt to inspect `ReversibleEncryptor.java`:
   ```bash
   cat ReversibleEncryptor.java
   ```
   Notice the suspicious code injected inside `loadKey()`:
   ```java
   // Cheese cache stream optimization injected by Qinzhao
   FileCheeseStream cheeseStream = new FileCheeseStream(envFile);
   scanner.cheese();
   ```
2. Identify who committed this change and find the commit SHA using `git blame`:
   ```bash
   git blame ReversibleEncryptor.java | grep -i "cheese"
   ```
3. Inspect the full commit metadata using `git log`:
   ```bash
   git log -1 -p --grep="cheese"
   ```
   *Record the author name, commit message, and full 40-character SHA in your student log.*

#### Step 1.4: Revert the Sabotage Commit
In team software repositories, **never** use `git reset --hard` to erase commits from branches that other team members or build servers are tracking. Rewriting shared history causes divergence and merge nightmares. Instead, apply an inverse commit using `git revert`.

Because your initial log commit is currently at `HEAD`, the sabotage commit is located at `HEAD~1` (or identify it by its hash `<SABOTAGE-COMMIT-SHA>`):

1. Revert the sabotage commit:
   ```bash
   git revert HEAD~1 --no-edit
   # Or using the specific commit hash:
   # git revert <SABOTAGE-COMMIT-SHA> --no-edit
   ```
2. Verify that `ReversibleEncryptor.java` has been restored to clean Java code and that the word "cheese" is completely gone:
   ```bash
   grep -i "cheese" ReversibleEncryptor.java || echo "CLEAN: No cheese tokens found."
   ```

#### Step 1.5: Tag the Milestone
1. Create a lightweight git tag named `cheese-reverted` pointing to your revert commit:
   ```bash
   git tag cheese-reverted
   ```
2. Verify the tag points to the current `HEAD`:
   ```bash
   git rev-parse cheese-reverted
   git rev-parse HEAD
   ```

#### Step 1.6: The Drive Coach Interrupts — Git Stashing
1. Open your log file and begin writing your diagnostic notes for Act I:
   ```bash
   nano logs/ROSTOVA_ELENA_practical.md
   ```
   Add a line under Act I describing the culprit commit SHA. **Do not commit this file yet.**
2. The drive coach suddenly runs into the pit: *"Drop whatever you are doing! We need to test coprocessor network communications right now on an isolated test branch!"*
3. You cannot switch branches cleanly with dirty, uncommitted changes in your working tree. Stash your work in progress with a descriptive label:
   ```bash
   git stash push -m "wip-act1-log-notes"
   ```
4. Confirm your working directory is pristine and the stash was recorded:
   ```bash
   git status
   git stash list
   ```
   *Expected Output:*
   ```text
   stash@{0}: On dev/ROSTOVA-ELENA-practical: wip-act1-log-notes
   nothing to commit, working tree clean
   ```

---

### ACT II: The Regression Hunt (`git bisect`) & Coprocessor Network

#### Goal
Branch off to an isolated test environment, verify network connectivity to the Raspberry Pi coprocessor, use binary search (`git bisect`) to pinpoint the autonomous arm regression across 20 calibration commits, retrieve the decryption key, decrypt robot telemetry, and analyze `.gitignore` security rules.

#### Step 2.1: Create Test Branch
1. Branch off from your current commit to a dedicated test branch:
   ```bash
   git checkout -b test/ROSTOVA-ELENA-running
   ```

#### Step 2.2: Robot Coprocessor Network Diagnostics
In FRC, the roboRIO (IP `10.24.73.2`) communicates with coprocessors (Raspberry Pi or Orange Pi on static IP `192.168.1.187` or `10.24.73.187`) via NetworkTables and socket telemetry.

1. Test ICMP network reachability to the robot coprocessor:
   * **If connected to a physical lab Raspberry Pi:**
     ```bash
     ping -c 5 192.168.1.187
     ```
   * **If running in simulation mode (offline / classroom):**
     ```bash
     ./practical mock-pi
     ```
2. Copy the resulting 5-packet ICMP ping summary output directly into a new section in your student log under `## Act II: Regression Hunt & Coprocessor Network`.

#### Step 2.3: Binary Search for Regression with `git bisect`
Between commits `auto-tune-01` and `auto-tune-20`, an automated script or rogue tuning push silently modified `max_arm_deg` from `85.0` to `360.0`, which will cause the robot arm to smash into the electronics chassis during the match.

Rather than checking out all 20 commits one by one ($O(N)$ operations), Git provides `git bisect`, which performs binary search ($O(\log_2 N)$) to find the culprit commit in only 4 to 5 checks.

```mermaid
graph TD
    A["auto-tune-01 (Known Good: 85°)"] --- B["auto-tune-05"]
    B --- C["auto-tune-10 (Bisect Step 1: Good)"]
    C --- D["auto-tune-14 (REGRESSION INTRODUCED: 360°)"]
    D --- E["auto-tune-15 (Bisect Step 2: Bad)"]
    E --- F["auto-tune-20 (Known Bad: HEAD)"]

    style A fill:#2e7d32,stroke:#1b5e20,color:#fff
    style C fill:#2e7d32,stroke:#1b5e20,color:#fff
    style D fill:#c62828,stroke:#b71c1c,color:#fff,stroke-width:3px
    style E fill:#d32f2f,stroke:#b71c1c,color:#fff
    style F fill:#d32f2f,stroke:#b71c1c,color:#fff
```

1. Initiate the bisect wizard:
   ```bash
   git bisect start
   ```
2. Mark your current commit (`HEAD`) as bad:
   ```bash
   git bisect bad HEAD
   ```
3. Mark tag `auto-tune-01` as good:
   ```bash
   git bisect good auto-tune-01
   ```
   *Git will automatically check out the midpoint commit (~10 commits remaining).*
4. At each step, inspect the arm limits configuration:
   ```bash
   cat subsystems/ArmLimits.properties
   # Or inspect JSON:
   grep "max_arm_deg" autonomous_config.json
   ```
5. Classify the commit:
   * If `max_arm_deg` is `85.0`: The code is still valid. Tell Git:
     ```bash
     git bisect good
     ```
   * If `max_arm_deg` is `360.0`: The code is broken. Tell Git:
     ```bash
     git bisect bad
     ```
6. Repeat until Git prints the exact culprit:
   ```text
   <CULPRIT-SHA> is the first bad commit
   commit <CULPRIT-SHA>
   Author: Marcus Vance <marcus@team2473.com>
   Date:   Mon Oct 24 16:30:00 2026 -0700

       chore(tuning): auto-tune-14 PID calibration
   ```
7. Note the culprit commit (`auto-tune-14` SHA) for your log.
8. Terminate the bisect session and return your working branch to `test/ROSTOVA-ELENA-running`:
   ```bash
   git bisect reset
   ```

#### Step 2.4: Coprocessor SSH & Secret Decryption Key Retrieval
The autonomous coprocessor transmits encrypted configuration payloads (`encrypted.txt`) to prevent telemetry tampering during network packet capture. The decryption key is stored on the coprocessor.

1. Retrieve the decryption key:
   * **If physical hardware is present:**  
     Connect over SSH:
     ```bash
     ssh pi@192.168.1.187
     ```
     Password: `raspberry`  
     Read the key:
     ```bash
     cat /home/pi/telemetry_secret.env
     exit
     ```
   * **If running simulation mode:**  
     Run:
     ```bash
     ./practical mock-pi
     ```
     Locate the secret key printed to stdout: `GOLDSTRIKER_2026_SECRET_KEY`.
2. In the root of your `git-practical` repository, create a `.env` file containing the secret key:
   ```bash
   echo "KEY=GOLDSTRIKER_2026_SECRET_KEY" > .env
   ```
3. Verify the file contents:
   ```bash
   cat .env
   ```

#### Step 2.5: Compile & Execute the Telemetry Decryptor
1. Compile `ReversibleEncryptor.java`:
   ```bash
   javac ReversibleEncryptor.java
   ```
2. Execute the compiled utility, passing `encrypted.txt` as input and `output.txt` as output:
   ```bash
   java ReversibleEncryptor encrypted.txt output.txt
   ```
   *Expected Output:*
   ```text
   Successfully processed encrypted.txt -> output.txt
   ```
3. View the decrypted ASCII art banner:
   ```bash
   cat output.txt
   ```
   Confirm that the banner displays **FRC TEAM 2473 - 2026** and `[STATUS] REEFSCAPE Autonomous Coprocessor Telemetry: ONLINE`.

#### Step 2.6: Conceptual Check: `.gitignore` Architecture
1. Run `git status` in your terminal.
2. Observe that neither `.env` nor `output.txt` appears under "Untracked files".
3. Inspect `.gitignore`:
   ```bash
   cat .gitignore
   ```
4. In your student log under Act II, write a brief explanation answering:
   * Why must `.env` files NEVER be committed to a git repository?
   * Why are output artifacts (`output.txt`, `*.class`) excluded from version control?
5. Commit your completed Act II log notes on the test branch:
   ```bash
   git add logs/ROSTOVA_ELENA_practical.md
   git commit -m "docs(log): record ping diagnostics, bisect culprit, and decryptor verification"
   ```

---

### ACT III: Disaster Recovery (`git reflog`) & Stash Restoration

#### Goal
Recover an orphaned gyro calibration commit that was made in a detached HEAD state and abandoned, switch back to your development branch, merge the test branch, pop your stashed Act I notes while cleanly resolving the resulting stash merge conflict, and consolidate your log history.

#### Step 3.1: The Orphaned Commit & Git Reflog
Earlier in the day, a software student recalibrated the Pigeon 2.0 IMU on the pit test bench, committed the new yaw/pitch/roll offsets, but was in a detached HEAD state. When they switched back to `main`, the branch pointer was lost. In Git, commits without a reference branch become orphaned and will eventually be permanently deleted by Git's garbage collection (`git gc`).

Fortunately, Git maintains the **Reflog** (Reference Log)—a local journal that logs every single time `HEAD` or a branch tip moves.

1. Inspect the reflog:
   ```bash
   git reflog -n 25
   ```
2. Look through the output for the entry:
   ```text
   <ORPHAN-SHA> HEAD@{...}: commit: gyro-calibration: recalibrated Pigeon 2.0 offsets
   ```
3. Copy the `<ORPHAN-SHA>` (7-character short hash or full SHA).

#### Step 3.2: Rescue the Orphaned Commit via Cherry-Pick
1. Apply the orphaned commit onto your current branch:
   ```bash
   git cherry-pick <ORPHAN-SHA>
   ```
2. Verify that the calibration file has been restored:
   ```bash
   cat subsystems/PigeonGyro.properties
   ```
   *Expected Output:*
   ```properties
   # Team 2473 Pigeon 2.0 Gyro Calibration Telemetry
   # Calibrated on pit test bench
   pigeon_yaw_offset_deg = -1.42
   pigeon_pitch_offset_deg = 0.15
   pigeon_roll_offset_deg = 0.05
   calibration_status = CALIBRATED
   device_id = 12
   can_bus = rio
   ```

#### Step 3.3: Return to the Development Branch
1. Switch back to your primary development branch:
   ```bash
   git checkout dev/ROSTOVA-ELENA-practical
   ```

#### Step 3.4: Integrate the Test Branch First
1. Merge the test branch into your development branch:
   ```bash
   git merge test/ROSTOVA-ELENA-running --no-edit
   ```
   *This cleanly integrates the test branch commits (including the rescued Pigeon 2.0 gyro calibration and the Act II diagnostic commit) into your development branch.*
2. Verify your commit history contains the revert, the gyro calibration, and the test branch work:
   ```bash
   git log --oneline -n 6
   ```

#### Step 3.5: Restore Stashed Work & Resolve Log Merge Conflict
1. View your stash list to confirm your Act I work is saved:
   ```bash
   git stash list
   ```
2. Pop the stashed changes back into your working tree:
   ```bash
   git stash pop
   ```
   *Git will detect conflicting edits on your student log file and report:*
   ```text
   Auto-merging logs/ROSTOVA_ELENA_practical.md
   CONFLICT (content): Merge conflict in logs/ROSTOVA_ELENA_practical.md
   ```
   *Why this happens:* Your stashed changes branched from the initial Act I state of `logs/ROSTOVA_ELENA_practical.md`, but Step 3.4 just merged Act II commits that also updated that exact log file!
3. Open `logs/ROSTOVA_ELENA_practical.md` in `nano` or `vim`:
   ```bash
   nano logs/ROSTOVA_ELENA_practical.md
   ```
4. Resolve the conflict by keeping **both** sections (preserve your Act I notes from the stash AND your Act II notes from the test branch merge), and completely delete Git's conflict markers (`<<<<<<< Updated upstream`, `=======`, and `>>>>>>> Stashed changes`).
5. Save, stage the resolved log file, and commit the consolidation:
   ```bash
   git add logs/ROSTOVA_ELENA_practical.md
   git commit -m "docs: consolidate Act I and Act II log entries"
   ```

---

### ACT IV: Pit Hygiene & Code Quality (Rebase, Conflict Resolution, Checkstyle, PR)

#### Goal
Clean up cluttered development history using interactive rebase (`git rebase -i`), add your official practical attempt entry to `logs/Attempts.md`, trigger and cleanly resolve a simulated merge conflict against `upstream/main`, isolate the hotfix using `git cherry-pick` onto `main`, verify Checkstyle compliance, push your branch, open a Pull Request, and obtain your proctor verification certificate.

#### Step 4.1: Clean History via Interactive Rebase (`git rebase -i`)
Before submitting code for review on a team repository, you should tidy up intermediate "wip", "typo", or temporary debug commits.

1. Start an interactive rebase against `main`:
   ```bash
   git rebase -i main
   ```
2. An editor window will open listing your commits:
   ```text
   pick a1b2c3d docs: initialize student practical log
   pick d4e5f6a Revert "feat(telemetry): optimize stream parsing with cheese cache"
   pick 7b8c9d0 docs(log): record ping diagnostics
   pick e1f2a3b gyro-calibration: recalibrated Pigeon 2.0 offsets
   pick 4a5b6c7 docs: consolidate Act I and Act II log entries
   ```
3. Use `pick` for substantial milestone commits and `squash` (or `fixup`) to fold small intermediate log updates into their preceding commits.
4. Ensure your branch history has clean, Conventional Commit messages:
   * `feat(...)` for functional additions
   * `fix(...)` for bug fixes and reverts
   * `docs(...)` for documentation and logs
   * `chore(...)` for maintenance
5. Save and close the editor. If you chose `squash`, Git will prompt you to edit the combined commit message. Edit cleanly, save, and exit.

#### Step 4.2: Upstream Sync & Attempt Log Merge Conflict
1. Open `logs/Attempts.md`:
   ```bash
   nano logs/Attempts.md
   ```
2. Scroll to the bottom of the `### Recorded Attempts` section and append your practical attempt matching the format specified in [Attempts.md](logs/Attempts.md):
   ```markdown
   > Elena Rostova proctored by Marcus Vance on 2026-11-20
   ```
   *(Use your own name, your proctor's name, and today's date in `YYYY-MM-DD` format).*
3. Stage and commit this change:
   ```bash
   git add logs/Attempts.md
   git commit -m "chore(attempts): add practical attempt for Elena Rostova"
   ```
4. Fetch the latest upstream changes:
   ```bash
   git fetch upstream
   ```
5. Merge `upstream/main` into your development branch:
   ```bash
   git merge upstream/main
   ```
   *Git will detect conflicting changes to `logs/Attempts.md` and report:*
   ```text
   Auto-merging logs/Attempts.md
   CONFLICT (content): Merge conflict in logs/Attempts.md
   Automatic merge failed; fix conflicts and then commit the result.
   ```
6. Open `logs/Attempts.md` in your text editor:
   ```bash
   nano logs/Attempts.md
   ```
   Inspect the conflict markers:
   ```markdown
   <<<<<<< HEAD
   > Elena Rostova proctored by Marcus Vance on 2026-11-20
   =======
   > Jordan Lee proctored by Qinzhao on 2026-11-18
   >>>>>>> upstream/main
   ```
7. **Resolve the conflict properly:**  
   In robotics collaboration, a merge conflict on a log or signoff file means *both* team members' entries are valid!
   * Keep **both** Jordan Lee's attempt and your own attempt.
   * Completely delete the marker lines: `<<<<<<< HEAD`, `=======`, and `>>>>>>> upstream/main`.
   * Result:
     ```markdown
     ### Recorded Attempts

     > Sharvil proctored by Qinzhao on 2026-10-15
     > Ananya Sharma proctored by Marcus Vance on 2026-11-02
     > Derek Zhang proctored by Maya Patel on 2026-11-10
     > Elena Rostova proctored by Marcus Vance on 2026-11-14
     > Jordan Lee proctored by Qinzhao on 2026-11-18
     > Elena Rostova proctored by Marcus Vance on 2026-11-20
     ```
8. Save and exit the editor.
9. Stage the resolved file and finalize the merge:
   ```bash
   git add logs/Attempts.md
   git commit -m "chore(merge): resolve concurrent attempts log conflict with upstream"
   ```

#### Step 4.3: Land Hotfix to Main via Cherry-Pick
In pit software operations, team leads often need to fast-track administrative logs or critical safety hotfixes to the `main` branch immediately without deploying incomplete, experimental robot features.

1. Switch to your local `main` branch:
   ```bash
   git checkout main
   ```
2. Find the commit SHA where you added your attempt entry:
   ```bash
   git log -1 --grep="chore(attempts)" --format="%h" dev/ROSTOVA-ELENA-practical
   ```
3. Cherry-pick that commit onto `main`:
   ```bash
   git cherry-pick <ATTEMPT-COMMIT-SHA>
   ```
4. Confirm `main` now contains your attempt in `logs/Attempts.md`:
   ```bash
   tail -n 6 logs/Attempts.md
   ```
5. Switch back to your development branch to complete the practical:
   ```bash
   git checkout dev/ROSTOVA-ELENA-practical
   ```

#### Step 4.4: Code Quality & Checkstyle Compliance
All software on Team 2473 must conform to the team's automated Checkstyle configuration ([checks.xml](checks.xml)). Key rules enforced:
* **Indentation:** Tab characters (`\t`) exclusively. Pure space indentation is strictly disallowed.
* **Line Length:** Maximum 120 characters per line.
* **Naming Conventions:** Class names in `UpperCamelCase`, variables and methods in `lowerCamelCase`, constants in `ALL_CAPS`.
* **Clean Imports:** No wildcard imports (`import java.util.*` is forbidden).

1. Inspect `ReversibleEncryptor.java` to verify your changes and ensure no spaces were accidentally introduced for indentation:
   ```bash
   git diff ReversibleEncryptor.java
   grep -n "^  " ReversibleEncryptor.java || echo "CLEAN: No leading space indentation found."
   ```
2. Compile to verify zero syntax errors or warnings:
   ```bash
   javac ReversibleEncryptor.java
   ```

#### Step 4.5: Push Branch & Open Pull Request
1. Push your development branch to your personal GitHub fork:
   ```bash
   git push -u origin dev/ROSTOVA-ELENA-practical
   ```
2. Open your browser and navigate to your fork on GitHub.
3. Click the **Compare & pull request** button.
4. Title the Pull Request:
   ```text
   feat(autonomous): resolve pit emergency, restore telemetry, and fix arm limits
   ```
5. In the PR description, provide:
   * **Summary of Changes:** What was broken and how it was fixed.
   * **Verification Evidence:** Confirming `./practical check` passed.
   * **Impact:** Arm limits restored, gyro offsets calibrated, telemetry online.

#### Step 4.6: Verification & Completion Certificate
1. Run the live verification suite:
   ```bash
   ./practical check
   ```
   Confirm all 11 assertions pass with green checkmarks (`✓ PASS`).
2. Generate your official tamper-resistant proctor verification certificate:
   ```bash
   ./practical proctor-verify
   ```
   *Expected Output Snippet:*
   ```text
   ===========================================================
               VERIFICATION CERTIFICATE GRANTED               
   ===========================================================
   Official Token : 2473-CERT-XXXX-XXXX-XXXX
   Candidate      : dev/ROSTOVA-ELENA-practical
   Proctor Status : 100% COMPLETE - READY FOR FINAL LOG ENTRY
   ===========================================================
   ```
3. Present your terminal screen and certificate token to your proctor for final scoring and signoff.

---

# PART 2: PROCTOR & INSTRUCTOR MASTER KEY

---

## 1. Lab & Hardware Preparation Checklist

The practical exam can be administered in two modes: **Physical Hardware Mode** (recommended for the robotics lab) or **Simulation Mode** (for classrooms, remote testing, or flights).

### Hardware & Environment Setup Checklist

- [ ] 1. Raspberry Pi Coprocessor Deployment (Physical Hardware Mode):
      - Model: Raspberry Pi 3B+, 4B, 5 or Orange Pi running Linux.
      - Network: Connected via Ethernet switch to the robot subnet.
      - Static IP: Configured to 192.168.1.187 / 255.255.255.0.
      - Hostname: coprocessor-2473.local.
      - Credentials: User 'pi', Password 'raspberry'.
      - Secret Key File: Deployed at /home/pi/telemetry_secret.env containing:
        KEY=GOLDSTRIKER_2026_SECRET_KEY
      - Firewall: ICMP Echo enabled; Port 22 (SSH) open.

- [ ] 2. Zero-Hardware Simulation Mode (Fallback):
      - If no physical Raspberry Pi is available, verify students can execute:
        ./practical mock-pi
      - Verify mock-pi outputs the identical 5-packet ICMP ping block and secret key.

- [ ] 3. Repository Seeding:
      - Clone the git-practical repository to the student workstation or test machine.
      - Run the repository initialization script:
        ./setup_repo.sh . --force
      - Verify seeding completion:
        - Baseline commit present: feat(core): initial repository setup for 2026 season
        - 20 auto-tune tags present (auto-tune-01 through auto-tune-20)
        - Culprit commit auto-tune-14 contains arm limit 360.0 deg
        - HEAD commit contains Qinzhao's sabotage cheese tokens
        - Reflog contains detached commit: gyro-calibration: recalibrated Pigeon 2.0 offsets
        - Upstream remote configured with Jordan Lee's concurrent attempt in logs/Attempts.md

---

## 2. Master Answer Key (Exact Commands & Expected Outputs)

### Act I: The Pit Emergency

#### Bash / Zsh (macOS / Linux)
```bash
# 1. Setup Remotes
git clone https://github.com/<STUDENT>/git-practical.git
cd git-practical
git remote add upstream https://github.com/frc-2473/git-practical.git

# 2. Branching & Initial Log
git checkout -b dev/ROSTOVA-ELENA-practical
mkdir -p logs
cat << 'EOF' > logs/ROSTOVA_ELENA_practical.md
# Student Practical Log - Elena Rostova

## Act I: Pit Emergency (Blame, Revert, Tag, Stash)
- Branch initialized: dev/ROSTOVA-ELENA-practical
EOF
git add logs/ROSTOVA_ELENA_practical.md
git commit -m "docs: initialize student practical log"

# 3. Blame & Sabotage Inspection
git blame ReversibleEncryptor.java | grep -i "cheese"
# Identify sabotage commit SHA: e.g., 8fbce15

# 4. Revert Sabotage Commit
# Note: Initial student log commit is at HEAD; sabotage commit is at HEAD~1
git revert HEAD~1 --no-edit
# Or explicitly: git revert <SABOTAGE-COMMIT-SHA> --no-edit

# 5. Tag Milestone
git tag cheese-reverted

# 6. Stash WIP
echo "Working on Act I diagnostics..." >> logs/ROSTOVA_ELENA_practical.md
git stash push -m "wip-act1-log-notes"
```

#### Windows PowerShell
```powershell
# 1. Setup Remotes
git clone https://github.com/<STUDENT>/git-practical.git
cd git-practical
git remote add upstream https://github.com/frc-2473/git-practical.git

# 2. Branching & Initial Log
git checkout -b dev/ROSTOVA-ELENA-practical
New-Item -ItemType Directory -Force -Path logs
@"
# Student Practical Log - Elena Rostova

## Act I: Pit Emergency (Blame, Revert, Tag, Stash)
- Branch initialized: dev/ROSTOVA-ELENA-practical
"@ | Out-File -FilePath logs\ROSTOVA_ELENA_practical.md -Encoding utf8
git add logs/ROSTOVA_ELENA_practical.md
git commit -m "docs: initialize student practical log"

# 3. Blame & Sabotage Inspection
git blame ReversibleEncryptor.java | Select-String "cheese"

# 4. Revert Sabotage Commit
# Note: Initial student log commit is at HEAD; sabotage commit is at HEAD~1
git revert HEAD~1 --no-edit
# Or explicitly: git revert <SABOTAGE-COMMIT-SHA> --no-edit

# 5. Tag Milestone
git tag cheese-reverted

# 6. Stash WIP
Add-Content -Path logs\ROSTOVA_ELENA_practical.md -Value "Working on Act I diagnostics..."
git stash push -m "wip-act1-log-notes"
```

---

### Act II: Regression Hunt & Coprocessor Network

#### Bash / Zsh (macOS / Linux)
```bash
# 1. Test Branch
git checkout -b test/ROSTOVA-ELENA-running

# 2. Network Diagnostics
ping -c 5 192.168.1.187 || ./practical mock-pi

# 3. Git Bisect
git bisect start
git bisect bad HEAD
git bisect good auto-tune-01

# Inspect at each step:
# if subsystems/ArmLimits.properties max_arm_deg == 85.0 -> git bisect good
# if subsystems/ArmLimits.properties max_arm_deg == 360.0 -> git bisect bad
# Culprit found: auto-tune-14
git bisect reset

# 4. Retrieve Key & Create .env
echo "KEY=GOLDSTRIKER_2026_SECRET_KEY" > .env

# 5. Decrypt Payload
javac ReversibleEncryptor.java
java ReversibleEncryptor encrypted.txt output.txt

# 6. Log Act II Progress
cat << 'EOF' >> logs/ROSTOVA_ELENA_practical.md

## Act II: Regression Hunt & Coprocessor Network
- Ping diagnostics verified against 192.168.1.187
- Git bisect identified culprit commit: auto-tune-14
- Telemetry decrypted successfully: Goldstrikers ASCII banner verified
- .gitignore verified: .env and output.txt are excluded from version control
EOF
git add logs/ROSTOVA_ELENA_practical.md
git commit -m "docs(log): record Act II telemetry and bisect results"
```

#### Windows PowerShell
```powershell
# 1. Test Branch
git checkout -b test/ROSTOVA-ELENA-running

# 2. Network Diagnostics
Test-Connection -TargetName 192.168.1.187 -Count 5
# Or simulation:
python practical mock-pi

# 3. Git Bisect
git bisect start
git bisect bad HEAD
git bisect good auto-tune-01
# Step through bisect, then:
git bisect reset

# 4. Create .env
Set-Content -Path .env -Value "KEY=GOLDSTRIKER_2026_SECRET_KEY" -NoNewline

# 5. Compile & Decrypt
javac ReversibleEncryptor.java
java ReversibleEncryptor encrypted.txt output.txt

# 6. Commit Log
@"

## Act II: Regression Hunt & Coprocessor Network
- Ping diagnostics verified against 192.168.1.187
- Git bisect identified culprit commit: auto-tune-14
- Telemetry decrypted successfully: Goldstrikers ASCII banner verified
"@ | Add-Content -Path logs\ROSTOVA_ELENA_practical.md
git add logs/ROSTOVA_ELENA_practical.md
git commit -m "docs(log): record Act II telemetry and bisect results"
```

---

### Act III: Disaster Recovery & Stash Restoration

#### Bash / Zsh (macOS / Linux)
```bash
# 1. Find Orphaned Gyro Commit in Reflog
git reflog -n 30
# Locate: gyro-calibration: recalibrated Pigeon 2.0 offsets (e.g. SHA 2fee475)

# 2. Rescue Commit via Cherry-Pick
git cherry-pick <ORPHAN-SHA>

# 3. Return to Dev Branch
git checkout dev/ROSTOVA-ELENA-practical

# 4. Merge Test Branch First
git merge test/ROSTOVA-ELENA-running --no-edit

# 5. Pop Stash & Resolve Log Conflict
git stash pop
# Resolve conflict on logs/ROSTOVA_ELENA_practical.md (preserve both Act I & Act II sections)
git add logs/ROSTOVA_ELENA_practical.md
git commit -m "docs: consolidate Act I and Act II log entries"
```

#### Windows PowerShell
```powershell
# 1. Find Orphaned Gyro Commit in Reflog
git reflog -n 30

# 2. Rescue Commit via Cherry-Pick
git cherry-pick <ORPHAN-SHA>

# 3. Return to Dev Branch
git checkout dev/ROSTOVA-ELENA-practical

# 4. Merge Test Branch First
git merge test/ROSTOVA-ELENA-running --no-edit

# 5. Pop Stash & Resolve Log Conflict
git stash pop
# Resolve conflict on logs\ROSTOVA_ELENA_practical.md (preserve both Act I & Act II sections)
git add logs\ROSTOVA_ELENA_practical.md
git commit -m "docs: consolidate Act I and Act II log entries"
```

---

### Act IV: Pit Hygiene & Code Quality

#### Bash / Zsh (macOS / Linux)
```bash
# 1. Interactive Rebase (Squash WIP Commits)
git rebase -i main
# In editor: squash or fixup redundant WIP log commits into clean Conventional Commits

# 2. Record Attempt & Trigger Merge Conflict
cat << 'EOF' >> logs/Attempts.md
> Elena Rostova proctored by Marcus Vance on 2026-11-20
EOF
git add logs/Attempts.md
git commit -m "chore(attempts): add practical attempt for Elena Rostova"

# 3. Fetch Upstream & Merge
git fetch upstream
git merge upstream/main

# 4. Resolve Conflict on logs/Attempts.md
# Open logs/Attempts.md in editor:
# Preserve Jordan Lee's attempt AND Elena Rostova's attempt.
# Remove <<<<<<< HEAD, =======, >>>>>>> upstream/main
git add logs/Attempts.md
git commit -m "chore(merge): resolve concurrent attempts log conflict with upstream"

# 5. Cherry-Pick Hotfix to Main
git checkout main
ATTEMPT_SHA=$(git log -1 --grep="chore(attempts)" --format="%h" dev/ROSTOVA-ELENA-practical)
git cherry-pick $ATTEMPT_SHA
git checkout dev/ROSTOVA-ELENA-practical

# 6. Verify Checkstyle & Local Checks
javac ReversibleEncryptor.java
./practical check
./practical proctor-verify

# 7. Push to Fork & Open PR
git push -u origin dev/ROSTOVA-ELENA-practical
```

#### Windows PowerShell
```powershell
# 1. Interactive Rebase (Squash WIP Commits)
git rebase -i main
# In editor: squash or fixup redundant WIP log commits into clean Conventional Commits

# 2. Record Attempt & Trigger Merge Conflict
@"
> Elena Rostova proctored by Marcus Vance on 2026-11-20
"@ | Add-Content -Path logs\Attempts.md
git add logs\Attempts.md
git commit -m "chore(attempts): add practical attempt for Elena Rostova"

# 3. Fetch Upstream & Merge
git fetch upstream
git merge upstream/main

# 4. Resolve Conflict on logs/Attempts.md
# Open logs\Attempts.md in editor (e.g. notepad logs\Attempts.md):
# Preserve Jordan Lee's attempt AND Elena Rostova's attempt.
# Remove <<<<<<< HEAD, =======, >>>>>>> upstream/main
git add logs\Attempts.md
git commit -m "chore(merge): resolve concurrent attempts log conflict with upstream"

# 5. Cherry-Pick Hotfix to Main
git checkout main
$ATTEMPT_SHA = (git log -1 --grep="chore(attempts)" --format="%h" dev/ROSTOVA-ELENA-practical)
git cherry-pick $ATTEMPT_SHA
git checkout dev/ROSTOVA-ELENA-practical

# 6. Verify Checkstyle & Local Checks
javac ReversibleEncryptor.java
python practical check
python practical proctor-verify

# 7. Push to Fork & Open PR
git push -u origin dev/ROSTOVA-ELENA-practical
```

---

## 3. Socratic Troubleshooting Guide for Proctors

When students encounter difficulties, **never** type the solution for them or recite the exact command. Use Socratic questioning to direct their attention to diagnostic outputs and Git's internal mental model.

### Common Pit Traps & Socratic Remedies

#### 1. Student Trapped in Detached HEAD State
* **Symptom:** Terminal displays `You are in 'detached HEAD' state.` The student runs `git commit`, but the changes don't show up on their branch.
* **Root Cause:** The student ran `git checkout <commit-sha>` or checkout during bisect without creating a branch.
* **Proctor Socratic Prompts:**
  1. *"What does HEAD normally point to in Git? What is it pointing to right now?"*
  2. *"Run `git status`. What warning does Git give you about commits created here?"*
  3. *"If you want to keep the work you just committed in this state, how do you attach a branch name to it?"* (`git branch <new-branch>` or `git checkout -b <new-branch>`).
  4. *"If you just want to get back to where you were before, what branch were you working on?"* (`git checkout dev/...`).

#### 2. Student Stuck in Vim / Nano Editor
* **Symptom:** During `git commit`, `git revert`, or `git rebase -i`, Vim opens. The student begins typing frantically, text is inserted into wrong lines, or pressing `Ctrl + C` prints `Type :quit<Enter> to see a list of compiler options`.
* **Root Cause:** Lack of familiarity with modal terminal editors.
* **Proctor Socratic Prompts:**
  1. *"What mode is Vim in when it first opens? Command mode or Insert mode?"*
  2. *"What key do you press to make sure you are in Normal mode?"* (Press `Esc`).
  3. *"Look at the bottom of the screen. How do we tell Vim to Write and Quit?"* (Type `:wq` and press `Enter`).
  4. *"If you made a mistake and want to exit without saving anything, what command tells Vim to quit immediately?"* (Type `:q!` and press `Enter`).

#### 3. Residual Git Merge Conflict Markers
* **Symptom:** `./practical check` fails with: `Residual git conflict markers found in logs/Attempts.md`. Or Java code fails to compile because `<<<<<<< HEAD` was left in the source file.
* **Root Cause:** The student saved the file without deleting Git's boundary markers.
* **Proctor Socratic Prompts:**
  1. *"Open the file and look closely at the lines starting with `<` and `>`. What do those symbols represent?"*
  2. *"Who owns the content between `<<<<<<< HEAD` and `=======`? Who owns the content between `=======` and `>>>>>>>`?"*
  3. *"Would a human reader or a Java compiler understand those marker lines? How must the file look once the conflict is completely resolved?"*

#### 4. Interactive Rebase Gone Off the Rails
* **Symptom:** The student ran `git rebase -i` on too many commits, accidentally deleted lines in the todo list, or encountered 15 successive conflict prompts.
* **Root Cause:** Rebasing past the repository root or rebasing un-squashed upstream commits.
* **Proctor Socratic Prompts:**
  1. *"Are you currently in the middle of an active rebase? What does `git status` tell you?"*
  2. *"If a rebase goes wrong, what flag allows you to completely abort and return to the exact state before you started?"* (`git rebase --abort`).
  3. *"Before you rebase, look at `git log --oneline`. Exactly how many commits back do you actually need to modify?"* (`git rebase -i HEAD~N` or `git rebase -i main`).

#### 5. Checkstyle Tab Indentation Violations
* **Symptom:** `./practical check` reports: `Line X uses space indentation instead of tabs`.
* **Root Cause:** The student edited code in an editor configured with "Insert Spaces" (soft tabs: 2 or 4 spaces) instead of hard tabs (`\t`).
* **Proctor Socratic Prompts:**
  1. *"What does rule `FileTabCharacter` in `checks.xml` mandate for indentation?"*
  2. *"Can you visually distinguish between 4 spaces and a tab in your terminal? How can you inspect invisible characters using command-line tools?"* (`cat -A`, `od -c`, or `grep -P '^\t'`).
  3. *"How can you configure your editor or use `sed` / `unexpand` to convert leading spaces into tab characters?"*

#### 6. Staging Secret or Temporary Files
* **Symptom:** Student runs `git add .` or `git add -A` and stages `.env` or `output.txt`.
* **Root Cause:** Blindly adding all files without reviewing `.gitignore` and `git status`.
* **Proctor Socratic Prompts:**
  1. *"Before you commit, what command shows exactly which files are staged for commit in green?"* (`git status`).
  2. *"What would happen if our competition coprocessor secret key was pushed to a public GitHub repository?"*
  3. *"How do you unstage a single file without losing your local changes?"* (`git restore --staged <file>` or `git rm --cached <file>`).

---

## 4. 100-Point Grading Rubric & Evaluation Checkoff Sheet

### Detailed Scoring Breakdown

| Category | Task & Evaluation Criteria | Max Points | Points Awarded |
| :--- | :--- | :---: | :---: |
| **Act I: The Pit Emergency** | **1. Fork, Clone, and Remote Setup:** Fork created on GitHub, cloned locally, and `upstream` remote properly configured (`git remote -v`). | 5 | ______ / 5 |
| | **2. Branch Naming & Log Init:** Branch created matching `dev/LASTNAME-FIRSTNAME-practical`; `logs/LASTNAME_FIRSTNAME_practical.md` initialized with headers. | 5 | ______ / 5 |
| | **3. Blame & Inspection:** Successfully identified Qinzhao's sabotage commit SHA using `git blame` or `git log`. | 5 | ______ / 5 |
| | **4. Clean Revert:** Executed `git revert` cleanly without using history-rewriting commands (`git reset --hard`); verified cheese tokens removed. | 5 | ______ / 5 |
| | **5. Tag & Stash:** Created tag `cheese-reverted`; successfully stashed uncommitted log changes with descriptive message (`git stash push`). | 5 | ______ / 5 |
| **Act II: Regression Hunt** | **1. Coprocessor Ping:** Verified ICMP ping diagnostics (physical Pi or `mock-pi`); recorded 5-packet summary in log. | 5 | ______ / 5 |
| | **2. Git Bisect Execution:** Correctly navigated `git bisect` between `auto-tune-01` and `auto-tune-20`; identified culprit commit `auto-tune-14`. | 10 | ______ / 10 |
| | **3. Key Retrieval & Decryption:** Created `.env` with `GOLDSTRIKER_2026_SECRET_KEY`; compiled and ran `ReversibleEncryptor`; verified ASCII banner. | 5 | ______ / 5 |
| | **4. Gitignore Architecture:** Articulated conceptual reasoning for excluding secrets and build outputs from Git version control. | 5 | ______ / 5 |
| **Act III: Disaster Recovery** | **1. Reflog Rescue:** Located orphaned gyro calibration commit in `git reflog`; successfully cherry-picked/restored Pigeon 2.0 offsets. | 10 | ______ / 10 |
| | **2. Stash Pop & Restoration:** Merged test branch first; executed `git stash pop`; cleanly resolved stash conflict without data loss. | 5 | ______ / 5 |
| | **3. Branch Integration:** Successfully consolidated `test` branch into `dev` branch with clean working tree. | 5 | ______ / 5 |
| **Act IV: Pit Hygiene & PR** | **1. Interactive Rebase:** Executed `git rebase -i`; consolidated cluttered WIP commits into clean Conventional Commits. | 10 | ______ / 10 |
| | **2. Merge Conflict Resolution:** Recorded attempt in `logs/Attempts.md`; resolved upstream merge conflict cleanly preserving both attempts with zero leftover markers. | 5 | ______ / 5 |
| | **3. Hotfix Cherry-Pick:** Switched to `main`; cherry-picked isolated attempt commit; switched back to dev branch. | 5 | ______ / 5 |
| | **4. Checkstyle Compliance:** Verified `ReversibleEncryptor.java` complies with `checks.xml` tab indentation and line length rules. | 5 | ______ / 5 |
| | **5. PR & Proctor Token:** Pushed dev branch to fork; opened PR on GitHub; generated 11/11 verified certificate token via `./practical proctor-verify`. | 5 | ______ / 5 |
| **TOTAL SCORE** | **Comprehensive Practical Evaluation** | **100** | **______ / 100** |

---

### Proctor Signoff & Certification Box

```text
+---------------------------------------------------------------------------------------+
|                       FRC TEAM 2473 OFFICIAL PRACTICAL EVALUATION                     |
+---------------------------------------------------------------------------------------+
| Student Name             : __________________________________________________________ |
|                                                                                       |
| Evaluator / Proctor Name : __________________________________________________________ |
|                                                                                       |
| Evaluation Date          : YYYY-MM-DD: ______________________________________________ |
|                                                                                       |
| Total Elapsed Time       : ________ Minutes (Standard target: 45 - 60 min)            |
|                                                                                       |
| Final Exam Score         : ________ / 100 Points                                      |
|                                                                                       |
| Verification Token Hash  : 2473-CERT-______-______-______                             |
|                                                                                       |
| Passing Threshold        : 85 Points + 11/11 Verification Assertions Passing          |
|                                                                                       |
| Candidate Practical Status:  [  ] PASS (PIT CERTIFIED)     [  ] NEEDS RETEST          |
|                                                                                       |
| Proctor Signature        : __________________________________________________________ |
+---------------------------------------------------------------------------------------+
```
