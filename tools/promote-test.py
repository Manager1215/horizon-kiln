"""Tests of tools/promote.py on a made-up catalogue and results folder (no game, no git history needed).

    python3 -I tools/promote-test.py
"""
import importlib.util
import io
import json
import tempfile
import unittest
from contextlib import redirect_stderr, redirect_stdout
from pathlib import Path

HERE = Path(__file__).resolve().parent
spec = importlib.util.spec_from_file_location("promote", HERE / "promote.py")
promote = importlib.util.module_from_spec(spec)
spec.loader.exec_module(promote)

COMMIT = "a" * 40
JAR = {"url": "https://cdn.example/m.jar", "sha256": "b" * 64}


def tried_entry(mod_id):
    return {"id": mod_id, "name": mod_id.title(), "version": "1", "feature": f"{mod_id}'s feature", "jar": JAR,
            "checks": [], "proof": {"env": {}, "with_jar": True, "try": {"steps": []}},
            "kind": "structures, data only", "softOff": {"class": "partial", "why": "generates in the world"}}


def write_run(folder, mod_id, suffix, ok, shots=("1.png",), commit="abcdef12"):
    run = folder / f"try-{mod_id}{suffix}"
    run.mkdir(parents=True)
    for s in shots:
        (run / s).write_bytes(b"png")
    report = {"commit": commit, "time": "20261121-101500", "ok": ok, "problems": [] if ok else ["boom: not located"],
              "mods": {mod_id: {"proof": {"passed": ok, "error": None if ok else "structure x: not located\nmore",
                                          "screenshots": list(shots)}, "game": {}}}}
    (run / "report.json").write_text(json.dumps(report))
    (folder / f"try-{mod_id}{suffix}.{'ok' if ok else 'failed'}").write_text("")


class Promote(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.root = Path(self.tmp.name) / "repo"
        (self.root / "catalogue").mkdir(parents=True)
        mods = [tried_entry(i) for i in ("alpha", "beta", "gamma", "delta", "eps")]
        promote.dump(self.root / "catalogue/tried.json", {"about": ["x"], "mods": mods})
        promote.dump(self.root / "catalogue/verified.json", {"kiln": "0.4.0", "mods": []})
        promote.dump(self.root / "catalogue/checks.json", {"about": ["x"], "mods": []})
        self.results = Path(self.tmp.name) / "results"
        self.results.mkdir()
        self.review = Path(self.tmp.name) / "review.json"
        self.real = promote.full_commit
        promote.full_commit = lambda root, short: COMMIT
        self.addCleanup(lambda: setattr(promote, "full_commit", self.real))
        self.addCleanup(self.tmp.cleanup)

    def run_main(self, ids, review):
        self.review.write_text(json.dumps(review))
        out, err = io.StringIO(), io.StringIO()
        with redirect_stdout(out), redirect_stderr(err):
            code = promote.main([ids, "--results", str(self.results), "--review", str(self.review), "--no-verify",
                                 "--horizon", "Nightly X"], root=self.root)
        return code, out.getvalue(), err.getvalue()

    def records(self, name):
        return {m["id"]: m for m in json.loads((self.root / f"catalogue/{name}.json").read_text())["mods"]}

    def test_a_pass_and_a_review_write_the_three_records(self):
        write_run(self.results, "alpha", "", True)
        code, out, err = self.run_main("alpha", {"alpha": "The tower shows at the located spot."})
        self.assertEqual(code, 0, err)
        result = self.records("tried")["alpha"]["result"]
        self.assertEqual((result["works"], result["commit"], result["horizon"], result["date"], result["kiln"]),
                         (True, COMMIT, "Nightly X", "2026-11-21", "main"))
        self.assertEqual(result["evidence"], "The tower shows at the located spot.")
        v = self.records("verified")["alpha"]
        self.assertEqual((v["status"], v["checked"]["kiln"], v["checked"]["commit"], v["works"]),
                         ("works", "main", COMMIT, "alpha's feature"))
        self.assertEqual(v["url"], "https://modrinth.com/mod/alpha")
        c = self.records("checks")["alpha"]
        self.assertEqual((c["jar"], c["feature"]), (JAR, "alpha's feature"))
        self.assertEqual(set(c), {"id", "feature", "jar", "checks", "proof"})

    def test_one_pass_is_enough(self):
        write_run(self.results, "beta", "", True)
        code, out, err = self.run_main("beta", {"beta": "seen"})
        self.assertEqual(code, 0, err)
        self.assertIn("beta", self.records("verified"))

    def test_a_try_with_no_verdict_is_refused(self):
        code, out, err = self.run_main("beta", {"beta": "seen"})
        self.assertEqual(code, 1)
        self.assertIn("no try-beta.ok", err)
        self.assertEqual(self.records("verified"), {})

    def test_no_review_line_is_refused(self):
        write_run(self.results, "gamma", "", True)
        code, out, err = self.run_main("gamma", {"other": "seen", "gamma": "  "})
        self.assertEqual(code, 1)
        self.assertIn("no review line", err)
        self.assertEqual(self.records("checks"), {})

    def test_no_screenshot_is_refused(self):
        write_run(self.results, "gamma", "", True, shots=())
        self.assertIn("no screenshot", self.run_main("gamma", {"gamma": "seen"})[2])

    def test_a_failed_try_is_recorded_with_its_first_error_line(self):
        write_run(self.results, "delta", "", False)
        code, out, err = self.run_main("delta", {})
        self.assertEqual(code, 0, err)
        result = self.records("tried")["delta"]["result"]
        self.assertFalse(result["works"])
        self.assertIn("structure x: not located", result["why"])
        self.assertNotIn("more", result["why"])
        self.assertEqual(self.records("verified"), {})

    def test_pending_is_never_left_written(self):
        write_run(self.results, "alpha", "", True)
        tried = json.loads((self.root / "catalogue/tried.json").read_text())
        tried["mods"][1]["result"] = {"works": True, "commit": "PENDING"}
        promote.dump(self.root / "catalogue/tried.json", tried)
        code, out, err = self.run_main("alpha", {"alpha": "seen"})
        self.assertEqual(code, 1)
        self.assertIn("PENDING", err)

    def test_repair_adds_the_checks_a_working_mod_lacks(self):
        promote.dump(self.root / "catalogue/verified.json", {"kiln": "0.4.0", "mods": [
            {"id": "beta", "status": "works", "checked": {"kiln": "main", "commit": COMMIT}}]})
        cat = promote.Catalogue(self.root)
        self.assertEqual(promote.repair_checks(cat), ["beta"])
        self.assertEqual(cat.find("checks", "beta")["jar"], JAR)


if __name__ == "__main__":
    unittest.main()
