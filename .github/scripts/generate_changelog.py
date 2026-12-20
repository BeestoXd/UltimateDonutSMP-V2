#!/usr/bin/env python3
"""Builds the body of a draft release from the plugin's commit subjects.

The range, in order of preference:
  1. SINCE_COMMIT (a hash, or a GitHub commit URL) -> SINCE_COMMIT..HEAD
  2. SINCE_DATE -> commits since that date
  3. the newest stable release tag (vX, vX.Y, vX.Y.Z) that HEAD already contains,
     other than TAG_NAME itself -> that tag..HEAD
  4. the whole history

Only commits touching src/ or pom.xml count, since those are the ones that change the jar.
The body goes to stdout, and to GITHUB_OUTPUT as `changelog_body` when that is set.
"""

import os
import re
import subprocess
import sys

PATHS = ["--", "src/", "pom.xml"]

STABLE_TAG = re.compile(r"^v\d+(\.\d+)*$")

# Any conventional-commit prefix, with any number of scopes: "fix:", "feat(ui):",
# "chore(deps)(deps):", "feat!:". The type is captured for categorising.
CONVENTIONAL = re.compile(r"^(?P<type>[A-Za-z]+)(?:\([^)]*\))*!?:\s*")
# Older free-form subjects such as "(add) - worth.yml -> ..." or "[fix] ...".
BRACKETED = re.compile(r"^[(\[](?P<type>[A-Za-z]+)[)\]]\s*[-:]?\s*")
BOLD_PREFIX = re.compile(r"^\*\*[^*]+\*\*:?\s*")
TRAILING_REFS = re.compile(r"(\s*\(\s*#\d+\s*\))+\s*$")

ADDED_TYPES = {"feat", "feature", "add", "added", "new"}
FIXED_TYPES = {"fix", "fixed", "fixes", "bugfix", "hotfix"}
CHANGED_TYPES = {"perf", "refactor", "update", "updated", "improve", "improved", "change", "changed",
                 "revert"}
# Housekeeping that does not change what a server owner gets.
SKIPPED_TYPES = {"style", "test", "tests", "ci", "build", "docs", "doc"}

# Subjects that are never worth a line, whatever their prefix.
SKIPPED_SUBJECTS = [
    re.compile(r"^merge\b", re.IGNORECASE),
    re.compile(r"\bbump (the )?(plugin )?version\b", re.IGNORECASE),
    re.compile(r"\brebuilt? (the )?jar\b", re.IGNORECASE),
    re.compile(r"\bgenerate-changelog\b", re.IGNORECASE),
    re.compile(r"\bdelete note\.md\b", re.IGNORECASE),
]

# For subjects with no recognised prefix. Whole words only, so "prefix" is not a fix.
FIX_WORDS = re.compile(r"\b(fix|fixes|fixed|fixing|bug|bugs|crash|crashes|resolve|resolved)\b", re.IGNORECASE)
ADD_WORDS = re.compile(r"\b(add|adds|added|adding|new|feature|introduce|introduces)\b", re.IGNORECASE)


def git(*args):
    result = subprocess.run(["git", *args], capture_output=True, text=True)
    if result.returncode != 0:
        return ""
    return result.stdout


def previous_release_tag(tag_name):
    """The newest stable tag HEAD contains, skipping the tag being released."""
    for tag in git("tag", "--merged", "HEAD", "--sort=-v:refname").splitlines():
        tag = tag.strip()
        if tag and tag != tag_name and STABLE_TAG.match(tag):
            return tag
    return None


def resolve_range(since_commit, since_date, tag_name):
    """Returns (description, git log arguments selecting the commits)."""
    if since_commit:
        match = re.search(r"([0-9a-f]{7,40})", since_commit, re.IGNORECASE)
        if match:
            commit = match.group(1)
            return f"since commit {commit}", [f"{commit}..HEAD"]
    if since_date:
        return f"since {since_date}", [f"--since={since_date}"]
    tag = previous_release_tag(tag_name)
    if tag:
        return f"since {tag}", [f"{tag}..HEAD"]
    return "from the start of the history", []


def commit_subjects(range_args):
    output = git("log", "--no-merges", "--pretty=format:%s", *range_args, *PATHS)
    return [line.strip() for line in output.splitlines() if line.strip()]


def split_prefix(subject):
    """Returns (lower-cased type or None, scopes text, rest of the subject)."""
    for pattern in (CONVENTIONAL, BRACKETED):
        match = pattern.match(subject)
        if match:
            scopes = subject[match.start("type") + len(match.group("type")):match.end()]
            return match.group("type").lower(), scopes.lower(), subject[match.end():]
    return None, "", subject


def clean(text):
    text = BOLD_PREFIX.sub("", text.strip())
    text = TRAILING_REFS.sub("", text).strip()
    if text:
        text = text[0].upper() + text[1:]
    return text


def categorise(subject):
    """Returns (section or None to skip, cleaned line)."""
    if any(pattern.search(subject) for pattern in SKIPPED_SUBJECTS):
        return None, ""

    kind, scopes, rest = split_prefix(subject)
    line = clean(rest)
    if not line:
        return None, ""

    if kind in SKIPPED_TYPES:
        return None, ""
    if kind == "chore":
        # Dependency bumps are worth knowing about; other chores are housekeeping.
        return ("changed", line) if "deps" in scopes else (None, "")
    if kind in ADDED_TYPES:
        return "added", line
    if kind in FIXED_TYPES:
        return "fixed", line
    if kind in CHANGED_TYPES:
        return "changed", line

    if FIX_WORDS.search(subject):
        return "fixed", line
    if ADD_WORDS.search(subject):
        return "added", line
    return "changed", line


def build_body(subjects):
    sections = {"added": [], "fixed": [], "changed": []}
    seen = set()
    for subject in subjects:
        section, line = categorise(subject)
        if section is None or line.lower() in seen:
            continue
        seen.add(line.lower())
        sections[section].append(line)

    parts = []
    for key, title in (("added", "Added"), ("fixed", "Fixed"), ("changed", "Changed / Improved")):
        if sections[key]:
            parts.append(f"### {title}\n" + "\n".join(f"- {line}" for line in sections[key]))
    if not parts:
        parts.append("### Changed / Improved\n- General plugin stability and behavioral optimizations.")
    return "\n\n".join(parts)


def main():
    tag_name = os.environ.get("TAG_NAME", "").strip()
    description, range_args = resolve_range(
        os.environ.get("SINCE_COMMIT", "").strip(),
        os.environ.get("SINCE_DATE", "").strip(),
        tag_name,
    )
    subjects = commit_subjects(range_args)
    print(f"Collecting plugin commits {description}: {len(subjects)} found.", file=sys.stderr)

    body = build_body(subjects)
    print(body)

    output_file = os.environ.get("GITHUB_OUTPUT")
    if output_file:
        with open(output_file, "a", encoding="utf-8") as handle:
            handle.write("changelog_body<<EOF_CHANGELOG_MARKER\n")
            handle.write(body + "\n")
            handle.write("EOF_CHANGELOG_MARKER\n")


if __name__ == "__main__":
    main()
