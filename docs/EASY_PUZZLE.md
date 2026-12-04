# Team 2473 (Goldstrikers) — 30-Minute Pit Warm-Up Puzzle (`--easy` Mode)

**Target Duration:** ~30 Minutes  
**Difficulty:** Beginner / Apprentice Warm-Up (easier than the 4-Act practical: no `git stash` conflicts, no `git reflog` recovery, no `git rebase -i`, and no upstream merge conflicts)

---

## Scenario: Operation Defrost

Before heading to the practice field, Qinzhao rushed two changes onto `main`:
1. `ReversibleEncryptor.java` fails to compile because of a `"cheese"` sabotage edit.
2. Somewhere among 8 calibration commits (`tune-01` through `tune-08`), the arm limit (`max_arm_deg` in `subsystems/ArmLimits.properties`) jumped from `85.0` to `360.0`.

Your mission is to fix the repo cleanly on your own branch, track down the bad calibration commit, decrypt the hidden Team 2473 telemetry banner, and earn a `2473-PUZZLE-...` completion token.

---

## Setup (Proctor or Self-Practice)

Seed a fresh puzzle repository into a working folder:

```bash
java SetupRepo.java /tmp/pit-puzzle --easy
cd /tmp/pit-puzzle
./practical status
```

Run `./practical check` at any time to see your progress (`0/6` to `6/6`), or `./practical hint 1` / `./practical hint 2` if you get stuck.

---

## Stage 1: Sabotage Hunt & Log (~15 Minutes)

1. **Create a puzzle branch** off `main` (replace `LASTNAME-FIRSTNAME` with your name):
   ```bash
   git checkout -b fix/LASTNAME-FIRSTNAME-puzzle
   ```
2. **Start your puzzle log** at `logs/LASTNAME_FIRSTNAME_puzzle.md`:
   ```bash
   cat << 'EOF' > logs/LASTNAME_FIRSTNAME_puzzle.md
   # Pit Warm-Up Puzzle Log

   ## Stage 1: Sabotage Hunt
   - Branch created and inspecting recent commits.
   EOF
   ```
3. **Find the sabotage commit** in `ReversibleEncryptor.java` using `git log` or `git blame`:
   ```bash
   git log -n 5 --oneline
   git blame ReversibleEncryptor.java
   ```
4. **Revert the sabotage commit cleanly** (replace `<sabotage-sha>` with the commit hash you found):
   ```bash
   git revert <sabotage-sha> --no-edit
   git tag cheese-reverted
   ```
5. **Verify `ReversibleEncryptor.java` compiles** and check your progress:
   ```bash
   javac ReversibleEncryptor.java
   ./practical status
   ```

---

## Stage 2: Mini Bisect, Decrypt & Clean Commit (~15 Minutes)

1. **Run a mini `git bisect`** across the 8 tuning commits (`tune-01` to `tune-08`) to find which commit changed `max_arm_deg` from `85.0` to `360.0`:
   ```bash
   git bisect start
   git bisect bad HEAD
   git bisect good tune-01
   ```
   At each step (~3 steps total), inspect `subsystems/ArmLimits.properties`:
   ```bash
   cat subsystems/ArmLimits.properties
   ```
   - If `max_arm_deg = 85.0`, run `git bisect good`
   - If `max_arm_deg = 360.0`, run `git bisect bad`

   Once Git prints the first bad commit, record its tag/SHA (`tune-05`) in `logs/LASTNAME_FIRSTNAME_puzzle.md`, then return to your branch:
   ```bash
   git bisect reset
   ```
2. **Retrieve the secret key** from the simulated Raspberry Pi coprocessor:
   ```bash
   ./practical mock-pi
   ```
3. **Create `.env` and decrypt `encrypted.txt`** into `output.txt`:
   ```bash
   echo "KEY=GOLDSTRIKER_2026_SECRET_KEY" > .env
   javac ReversibleEncryptor.java
   java ReversibleEncryptor encrypted.txt output.txt
   cat output.txt
   ```
   Notice that `.env` and `output.txt` are automatically ignored by `.gitignore`—never force-add `.env`!
4. **Commit your puzzle log** cleanly (remove any compiled `.class` files if needed, though `*.class` is also ignored):
   ```bash
   git add logs/LASTNAME_FIRSTNAME_puzzle.md
   git commit -m "docs: complete 30-min pit warm-up puzzle log"
   git status
   ```
5. **Verify 6/6 checks pass** and collect your completion token:
   ```bash
   ./practical check
   ./practical proctor-verify
   ```

---

## Proctor Quick Answer Key

| Check | Expected Result |
| :--- | :--- |
| **Puzzle Branch** | `fix/<LASTNAME>-<FIRSTNAME>-puzzle` (or `dev/...`) |
| **Puzzle Log** | `logs/<LASTNAME>_<FIRSTNAME>_puzzle.md` (at least 20 bytes) |
| **Revert & Tag** | Sabotage commit reverted (`cheese` removed) and tagged `cheese-reverted` |
| **Bisect Culprit** | `tune-05` (`max_arm_deg = 360.0`) recorded in the puzzle log |
| **Decrypted Output** | `output.txt` matches target Team 2473 ASCII banner; `.env` & `output.txt` untracked |
| **Clean Commit** | Clean working tree (`git status --porcelain` empty); token starts with `2473-PUZZLE-` |
