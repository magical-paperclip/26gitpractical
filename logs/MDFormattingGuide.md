# Markdown Formatting Guide

This guide outlines standard Markdown conventions for student logs during the FRC Team 2473 Git + Terminal Practical.

---

## 1. Document Structure & Headings

Use headings hierarchically to delineate sections and sub-tasks:

```markdown
# Act I: The Pit Emergency
## Task 1: Repository Setup
### Command Notes
```

- `# H1`: Major document title or Act name
- `## H2`: Specific milestone or task within the Act
- `### H3`: Sub-steps, diagnostic details, or notes

---

## 2. Blockquotes

Use blockquotes (`>`) for attempt logs and important callouts:

```markdown
> Sharvil proctored by Qinzhao on 2026-10-15
```

---

## 3. Inline Code and Code Blocks

Always enclose terminal commands, file paths, branch names, and output snippets in code blocks:

- **Inline code:** Use single backticks: `` `git status` `` or `` `ReversibleEncryptor.java` ``.
- **Fenced code blocks:** Use triple backticks with a language specifier:

````markdown
```bash
git bisect start
git bisect bad HEAD
git bisect good auto-tune-01
```
````

For terminal output:

````markdown
```text
64 bytes from 192.168.1.187: icmp_seq=1 ttl=64 time=2.15 ms
```
````

---

## 4. Tables

Format diagnostic matrices or commit references using Markdown tables:

```markdown
| Step | Command | Result |
| :--- | :--- | :--- |
| Blame | `git blame ReversibleEncryptor.java` | Found culprit commit |
| Revert | `git revert <hash>` | Clean revert applied |
| Tag | `git tag cheese-reverted` | Verification tag created |
```

---

## 5. Checklists

Use task lists for tracking progress:

```markdown
- [x] Cloned repository and set up upstream
- [x] Created development branch
- [ ] Recovered gyro calibration via reflog
```

---

## 6. General Rules for Team 2473 Repositories

1. Do not commit unnecessary trailing whitespace.
2. Keep commit messages clear and adhere to Conventional Commits: `feat:`, `fix:`, `docs:`, `refactor:`.
3. Never stage secret files (`.env`, private keys) or local build artifacts.
