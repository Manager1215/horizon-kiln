"""Unit tests of the sweep's dependency helpers (D-270):  python3 -I tools/factory/deps-test.py"""
import json, os, sys, tempfile, unittest

sys.path.append(os.path.dirname(os.path.abspath(__file__)))
import sweep  # noqa: E402


def version(number, games, files=None, loaders=("fabric",)):
    return {"version_number": number, "id": "v" + number, "game_versions": games, "loaders": list(loaders),
            "date_published": "2026-10-01T00:00:00Z",
            "files": files if files is not None else [{"filename": number + ".jar", "primary": True, "size": 10, "url": "https://x/" + number,
                                                       "hashes": {"sha512": "ab" * 64}}]}


class OlderBuild(unittest.TestCase):
    def test_takes_the_newest_26x_file(self):
        got = sweep.older_build([version("0.3", ["1.21.11"]), version("0.2.4+26.1", ["26.1"]), version("0.2.3+26.1", ["26.1"])])
        self.assertEqual(got["number"], "0.2.4+26.1")
        self.assertEqual(got["built_for"], "26.1")
        self.assertEqual(got["file"]["url"], "https://x/0.2.4+26.1")

    def test_a_build_for_older_games_only_is_none(self):
        self.assertIsNone(sweep.older_build([version("2.0.0", ["1.21.10", "1.21.9"])]))
        self.assertIsNone(sweep.older_build([]))
        self.assertIsNone(sweep.older_build(None))

    def test_a_version_without_a_jar_is_skipped(self):
        got = sweep.older_build([version("9", ["26.1.2"], files=[]), version("8", ["26.1"])])
        self.assertEqual(got["number"], "8")

    def test_built_for_is_the_newest_of_its_game_versions(self):
        got = sweep.older_build([version("1.4.b1", ["1.21.11", "26.1", "26.1.2"])])
        self.assertEqual(got["built_for"], "26.1.2")

    def test_prefers_the_primary_file(self):
        files = [{"filename": "a-sources.jar", "size": 1, "url": "https://x/s", "hashes": {}},
                 {"filename": "a.jar", "primary": True, "size": 2, "url": "https://x/p", "hashes": {"sha512": "cd"}}]
        self.assertEqual(sweep.older_build([version("1", ["26.1"], files=files)])["file"]["url"], "https://x/p")


class ExtraEntries(unittest.TestCase):
    def test_the_shipped_file_pins_pandorical(self):
        got = sweep.extra_entries()
        slug, entry = got["pandorical"]
        self.assertEqual(slug, "pandorical")
        self.assertEqual(len(entry["version"]["file"]["sha512"]), 128)
        self.assertTrue(entry["version"]["file"]["url"].startswith("https://github.com/fatlard1993/pandorical/"))

    def test_notes_and_entries_without_a_url_are_left_out(self):
        with tempfile.TemporaryDirectory() as d:
            path = os.path.join(d, "x.json")
            with open(path, "w") as f:
                json.dump({"_note": "n", "a": {"file": {}}, "b": "text", "c": {"slug": "cc", "file": {"url": "https://x/c.jar", "sha512": "00"}}}, f)
            got = sweep.extra_entries(path)
        self.assertEqual(list(got), ["c"])
        self.assertEqual(got["c"][0], "cc")

    def test_a_missing_file_is_empty(self):
        self.assertEqual(sweep.extra_entries("/nonexistent/extra.json"), {})


class ImpliedLibraries(unittest.TestCase):
    def jar(self, files):
        import zipfile
        d = tempfile.mkdtemp()
        path = os.path.join(d, "m.jar")
        with zipfile.ZipFile(path, "w") as z:
            for name, data in files.items():
                z.writestr(name, data)
        return path

    def test_kotlin_used_but_not_carried_is_fabric_language_kotlin(self):
        jar = self.jar({"a/Main.class": b"\xca\xfe kotlin/jvm/internal/Intrinsics checkNotNull"})
        self.assertEqual(sweep.implied_libraries(jar), [("fabric-language-kotlin", "fabric-language-kotlin")])

    def test_kotlin_carried_inside_the_jar_is_not_asked_for(self):
        jar = self.jar({"a/Main.class": b"kotlin/jvm/internal/Intrinsics", "kotlin/jvm/internal/Intrinsics.class": b"x"})
        self.assertEqual(sweep.implied_libraries(jar), [])

    def test_forge_config_classes_are_forge_config_api_port(self):
        jar = self.jar({"a/C.class": b"net/minecraftforge/fml/config/IConfigSpec", "b/D.class": b"net/neoforged/fml/config/ModConfig"})
        self.assertEqual(sweep.implied_libraries(jar), [("forgeconfigapiport", "forge-config-api-port")])

    def test_a_jar_that_uses_none_asks_for_none(self):
        self.assertEqual(sweep.implied_libraries(self.jar({"a/Main.class": b"net/minecraft/world/item/Item"})), [])
        self.assertEqual(sweep.implied_libraries("/nonexistent.jar"), [])


if __name__ == "__main__":
    unittest.main()
