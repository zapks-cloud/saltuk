import unittest, sys, os
sys.path.insert(0, os.path.dirname(__file__))
from validate_dataset import check

def q(**k):
    d = dict(id="a", category_path=["c"], question_ar="س", answer_short_ar="ج", answer_detail_ar="ت", madhab=["general"],
             source_title="م", source_reference="ر", reviewer="ب", reviewed_date="2026-01-01")
    d.update(k); return d
C = [{"id": "c", "parent_id": None}, {"id": "d", "parent_id": "c"}]

class T(unittest.TestCase):
    def test_ok(self): self.assertEqual(check(C, [q()]), ([], []))
    def test_missing(self):
        d = q(); del d["reviewer"]; self.assertTrue(check(C, [d])[0])
    def test_empty_warn_then_error(self):
        # مراجَع صراحة: المراجع والتاريخ إلزاميان حتى في release
        self.assertTrue(check(C, [q(reviewer="", review_status="reviewed")])[1]); self.assertTrue(check(C, [q(reviewer="", review_status="reviewed")], True)[0])
    def test_unreviewed_release_allowed(self):
        # غير مراجَع: يجوز فراغ المراجع والتاريخ والجواب المفصل في release مع تحذير
        d = q(reviewer="", reviewed_date="", answer_detail_ar="", review_status="unreviewed")
        e, w = check(C, [d], True); self.assertEqual(e, []); self.assertTrue(w)
    def test_unreviewed_default_status(self):
        d = q(reviewer="", reviewed_date="", answer_detail_ar="")
        e, w = check(C, [d], True); self.assertEqual(e, []); self.assertTrue(w)
    def test_bad_status(self): self.assertTrue(check(C, [q(review_status="draft")])[0])
    def test_whitespace(self): self.assertTrue(check(C, [q(reviewer="  ")])[0])
    def test_bad_category(self): self.assertTrue(check(C, [q(category_path=["zz"])])[0])
    def test_chain(self): self.assertEqual(check(C, [q(category_path=["c", "d"])]), ([], [])); self.assertTrue(check(C, [q(category_path=["d", "c"])])[0])
    def test_related(self): self.assertTrue(check(C, [q(related_ids=["nope"])])[0])
    def test_madhab(self): self.assertTrue(check(C, [q(madhab=["x"])])[0])
    def test_placeholder_release(self): self.assertEqual(check(C, [q(placeholder=True)])[0], []); self.assertTrue(check(C, [q(placeholder=True)], True)[0])
    def test_madhab_answers_exempt(self): self.assertEqual(check(C, [q(answer_short_ar="", madhab_answers=[{}])], True)[0], [])
    def test_duplicate(self): self.assertTrue(check(C, [q(), q()])[0])

if __name__ == "__main__": unittest.main()
