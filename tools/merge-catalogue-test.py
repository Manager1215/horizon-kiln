"""Tests of tools/merge-catalogue.py on made-up catalogue documents (no git, no game).

    python3 -I tools/merge-catalogue-test.py
"""
import importlib.util
import unittest
from pathlib import Path

HERE = Path(__file__).resolve().parent
spec = importlib.util.spec_from_file_location("merge_catalogue", HERE / "merge-catalogue.py")
mc = importlib.util.module_from_spec(spec)
spec.loader.exec_module(mc)


def tried(mod_id, works=None, why="x"):
    e = {"id": mod_id, "name": mod_id}
    if works is not None:
        e["result"] = {"works": works, "why": why}
    return e


def doc(*mods, **top):
    return {"about": ["a"], **top, "mods": list(mods)}


def triple(base, ours, theirs):
    return ({"tried": base, "verified": doc(), "checks": doc()},
            {"tried": ours, "verified": doc(), "checks": doc()},
            {"tried": theirs, "verified": doc(), "checks": doc()})


class MergeCatalogue(unittest.TestCase):
    def test_union_of_new_ids_keeps_order(self):
        base, ours, theirs = triple(doc(tried("a", True)), doc(tried("a", True), tried("b", False)),
                                    doc(tried("a", True), tried("c", True)))
        merged = mc.merge_all(base, ours, theirs)["tried"]
        self.assertEqual([m["id"] for m in merged["mods"]], ["a", "b", "c"])

    def test_one_sided_change_is_taken(self):
        old, new = tried("a", False, "old"), tried("a", True)
        base, ours, theirs = triple(doc(old), doc(old), doc(new))
        self.assertEqual(mc.merge_all(base, ours, theirs)["tried"]["mods"], [new])
        base, ours, theirs = triple(doc(old), doc(new), doc(old))
        self.assertEqual(mc.merge_all(base, ours, theirs)["tried"]["mods"], [new])

    def test_works_beats_a_recorded_failure_on_both_sides_changed(self):
        base = doc(tried("a"))
        fail, ok = tried("a", False, "cause"), tried("a", True)
        for ours, theirs in ((fail, ok), (ok, fail)):
            b, o, t = triple(base, doc(ours), doc(theirs))
            self.assertEqual(mc.merge_all(b, o, t)["tried"]["mods"], [ok])

    def test_same_entry_on_both_sides_is_one_entry(self):
        e = tried("a", True)
        b, o, t = triple(doc(), doc(e), doc(e))
        self.assertEqual(mc.merge_all(b, o, t)["tried"]["mods"], [e])

    def test_same_verdict_twice_keeps_the_first(self):
        for works in (True, False):
            b, o, t = triple(doc(tried("a")), doc(tried("a", works, "one")), doc(tried("a", works, "two")))
            self.assertEqual(mc.merge_all(b, o, t)["tried"]["mods"][0]["result"]["why"], "one")

    def test_real_clash_is_listed_and_raises(self):
        v = lambda s: {"id": "a", "status": s}
        b, o, t = triple(doc(), doc(), doc())
        b["verified"], o["verified"], t["verified"] = doc(v("x")), doc(v("in-development")), doc(v("doesnt-work"))
        with self.assertRaises(mc.Clash) as ctx:
            mc.merge_all(b, o, t)
        self.assertIn("verified: a", ctx.exception.args[0][0])

    def test_keep_decides_a_clash(self):
        b, o, t = triple(doc(tried("a")), doc(tried("a", False, "one")), doc(tried("a", False, "two")))
        b["verified"], o["verified"], t["verified"] = (doc({"id": "a", "status": s}) for s in ("x", "in-development", "doesnt-work"))
        for side, why in (("ours", "one"), ("theirs", "two")):
            merged = mc.merge_all(b, o, t, {"a": side})
            self.assertEqual(merged["verified"]["mods"][0]["status"], "in-development" if side == "ours" else "doesnt-work")

    def test_checks_follow_the_tried_winner(self):
        base, ours, theirs = triple(doc(tried("a")), doc(tried("a", False)), doc(tried("a", True)))
        base["checks"] = doc({"id": "a", "feature": "f0"})
        ours["checks"] = doc({"id": "a", "feature": "f1"})
        theirs["checks"] = doc({"id": "a", "feature": "f2"})
        self.assertEqual(mc.merge_all(base, ours, theirs)["checks"]["mods"], [{"id": "a", "feature": "f2"}])

    def test_checks_follow_verified_when_not_tried(self):
        v = {"id": "a", "status": "works"}
        base, ours, theirs = triple(doc(), doc(), doc())
        for d, f in ((base, "f0"), (ours, "f1"), (theirs, "f2")):
            d["checks"] = doc({"id": "a", "feature": f})
        ours["verified"], theirs["verified"], base["verified"] = doc(v), doc({**v, "note": "x"}), doc()
        self.assertEqual(mc.merge_all(base, ours, theirs)["checks"]["mods"], [{"id": "a", "feature": "f1"}])

    def test_verified_works_wins(self):
        v = lambda s: {"id": "a", "status": s}
        base, ours, theirs = triple(doc(), doc(), doc())
        base["verified"], ours["verified"], theirs["verified"] = doc(v("x")), doc(v("doesnt-work")), doc(v("works"))
        self.assertEqual(mc.merge_all(base, ours, theirs)["verified"]["mods"], [v("works")])

    def test_deletion_by_one_side_stands(self):
        e = tried("a", False)
        b, o, t = triple(doc(e), doc(), doc(e))
        self.assertEqual(mc.merge_all(b, o, t)["tried"]["mods"], [])

    def test_top_level_field_changed_on_one_side(self):
        b, o, t = triple(doc(kiln="1"), doc(kiln="1"), doc(kiln="2"))
        self.assertEqual(mc.merge_all(b, o, t)["tried"]["kiln"], "2")
        b, o, t = triple(doc(kiln="1"), doc(kiln="2"), doc(kiln="3"))
        with self.assertRaises(mc.Clash):
            mc.merge_all(b, o, t)


if __name__ == "__main__":
    unittest.main()
