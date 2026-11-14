---
name: update-docs
description: Use after any change to this project's files, behaviour, commands or decisions, and before committing, to keep SUMMARY.md, CHANGES.md, CLAUDE.md and project.md accurate.
---

# Update the docs

| Doc | Update when | What to write |
|---|---|---|
| `SUMMARY.md` | A file is added, removed, renamed or changes role; a "how to change" recipe changes | The row in the relevant table (§3–§8); a recipe in §9; the contents list if a heading was added. Keep §1 "What exists today" true. |
| `CHANGES.md` | Every session that changes the repo | One entry per session, newest first, linked from the contents list: decisions, added/changed/removed, technical choices with reasons, **Verified** (commands and results), **Not verified**, next step. Append to today's entry rather than starting a second one. |
| `CLAUDE.md` | Commands, rules, conventions or pitfalls change | Keep it short; it is read at the start of every session. |
| `project.md` | Scope or design decisions change | Edit the relevant section; move resolved items out of "Open questions". |
| `handoff.md` | Only when the owner asks | Recent work in detail, current state, next tasks, known issues. |
| `fastlane/.../changelogs/<versionCode>.txt` | `app-versionCode` changes | User-facing release notes. |

## Check before finishing

```bash
# every file path mentioned in SUMMARY.md tables should exist
grep -o '`[A-Za-z0-9_./-]*\.\(kts\|kt\|xml\|yml\|toml\|sh\|md\|pro\|properties\)`' SUMMARY.md | tr -d '`' | sort -u | while read -r f; do
  ls "$f" >/dev/null 2>&1 || find . -path ./build -prune -o -name "$(basename "$f")" -print | grep -q . || echo "missing: $f"
done
```

- Markdown anchors in the contents lists match the headings.
- Claims about verification match what was actually run this session.
- No AI attribution or session links anywhere in the docs.
