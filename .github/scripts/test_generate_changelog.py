import unittest

import generate_changelog as gen


class CategoriseTest(unittest.TestCase):

    def check(self, subject, section, line):
        self.assertEqual(gen.categorise(subject), (section, line))

    def test_conventional_prefixes_are_stripped(self):
        self.check("feat(network): cross-server mode with safe shared player balances (#327)",
                   "added", "Cross-server mode with safe shared player balances")
        self.check("fix(scoreboard): keep the sprite sidebar alive on a bad tag",
                   "fixed", "Keep the sprite sidebar alive on a bad tag")
        self.check("add: sellmulti pre and next button", "added", "Sellmulti pre and next button")
        self.check("Add: scoreboard Sprite mode", "added", "Scoreboard Sprite mode")
        self.check("feat!: drop the old config layout", "added", "Drop the old config layout")

    def test_dependency_bumps_keep_one_clean_line(self):
        self.check("chore(deps)(deps): bump the database-drivers group with 2 updates",
                   "changed", "Bump the database-drivers group with 2 updates")

    def test_housekeeping_is_left_out(self):
        for subject in [
            "Merge #324",
            "Merge pull request #340 from BeestoXd/fix(network)-deliver",
            "Merge branch 'main' into feature",
            "chore: bump plugin version to 1.1",
            "chore(lang): sync en_US with the sell progress category buttons",
            "style: tidy indentation and trailing whitespace from #323 and #324",
            "docs(install): note that Minecraft 26.4 needs the ProtocolLib dev build (#343)",
            "ci(release): fix the draft changelog (#345)",
            "test: cover the handoff tracker",
        ]:
            self.assertEqual(gen.categorise(subject), (None, ""), subject)

    def test_free_form_subjects_match_whole_words(self):
        self.check("Update menus.yml", "changed", "Update menus.yml")
        self.check("Strip the colour prefix from names", "changed", "Strip the colour prefix from names")
        self.check("Resolve a crash when opening /ah", "fixed", "Resolve a crash when opening /ah")
        self.check("(add) - worth.yml -> browser -> sort types", "added", "Worth.yml -> browser -> sort types")

    def test_trailing_issue_references_go(self):
        self.check("fix(network): carry wipes to players on other servers (#341) (#342)",
                   "fixed", "Carry wipes to players on other servers")


class BodyTest(unittest.TestCase):

    def test_sections_are_ordered_and_deduplicated(self):
        body = gen.build_body([
            "fix: one thing",
            "feat: new thing",
            "Merge #1",
            "fix: One thing",
            "refactor: tidy the loader",
        ])
        self.assertEqual(body, "### Added\n- New thing\n\n"
                               "### Fixed\n- One thing\n\n"
                               "### Changed / Improved\n- Tidy the loader")

    def test_nothing_left_gives_the_fallback_line(self):
        self.assertIn("General plugin stability", gen.build_body(["Merge #1", "style: spaces"]))


class RangeTest(unittest.TestCase):

    def test_commit_input_wins_and_accepts_a_url(self):
        description, args = gen.resolve_range(
            "https://github.com/x/y/commit/21ea8193fda904017b7893d1773cc04e5f5cfca0", "2026-08-03", "v1.1")
        self.assertEqual(args, ["21ea8193fda904017b7893d1773cc04e5f5cfca0..HEAD"])

    def test_date_input_comes_next(self):
        self.assertEqual(gen.resolve_range("", "2026-08-03", "v1.1")[1], ["--since=2026-08-03"])

    def test_stable_tags_only(self):
        self.assertTrue(gen.STABLE_TAG.match("v1.10.2"))
        self.assertFalse(gen.STABLE_TAG.match("v1.1-pre"))
        self.assertFalse(gen.STABLE_TAG.match("v1.1-rc1"))


if __name__ == "__main__":
    unittest.main()
