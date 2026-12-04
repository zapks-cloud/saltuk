# يولّد ملفات نصوص وحدة الأسئلة والأجوبة (إنجليزي وعربي). التشغيل: python3 tools/gen_qa_strings.py
import os
S = [
("nav_qa","Q&A","أسئلة وأجوبة"),
("qa_title","Questions & Answers","الأسئلة والأجوبة"),
("qa_search_title","Search","بحث"),
("qa_search_hint","Search questions","ابحث في الأسئلة"),
("qa_clear","Clear","مسح"),
("qa_bookmarks_title","Saved","المحفوظات"),
("qa_stat_questions","Questions","سؤال"),
("qa_stat_categories","Categories","تصنيف"),
("qa_view_all","View all in %1$s","عرض كل أسئلة %1$s"),
("qa_empty_data","No questions yet. Content will appear after reviewed data is added.","لا توجد أسئلة بعد. سيظهر المحتوى بعد إضافة بيانات مراجَعة."),
("qa_empty_category","No questions in this category.","لا توجد أسئلة في هذا التصنيف."),
("qa_no_results","No results found.","لا توجد نتائج."),
("qa_browse","Browse categories","تصفّح التصنيفات"),
("qa_results_count","%1$d results","%1$d نتيجة"),
("qa_showing","Showing %1$d in %2$s","عرض %1$d في %2$s"),
("qa_filter_all","All","الكل"),
("madhab_general","General","عام"),
("madhab_hanafi","Hanafi","حنفي"),
("madhab_maliki","Maliki","مالكي"),
("madhab_shafii","Shafi'i","شافعي"),
("madhab_hanbali","Hanbali","حنبلي"),
("qa_show_answer","View answer","عرض الجواب"),
("qa_open_question","Open question","فتح السؤال"),
("qa_bookmark_add","Save","حفظ"),
("qa_bookmark_remove","Remove from saved","إزالة من المحفوظات"),
("qa_share","Share","مشاركة"),
("qa_question_title","Question","السؤال"),
("qa_not_found","This question was not found.","لم يُعثر على هذا السؤال."),
("qa_short_answer","Short answer","الجواب المختصر"),
("qa_detailed_answer","Detailed answer","الجواب المفصّل"),
("qa_arabic_fallback","Arabic text (no English version)","نص عربي (لا توجد نسخة إنجليزية)"),
("qa_source_card","Source and review","المصدر والمراجعة"),
("qa_source","Source","المصدر"),
("qa_reference","Reference","المرجع"),
("qa_madhab","Madhab","المذهب"),
("qa_reviewer","Reviewer","المراجع"),
("qa_reviewed_date","Review date","تاريخ المراجعة"),
("qa_compare_title","Madhab comparison","مقارنة المذاهب"),
("qa_related","Related questions","أسئلة ذات صلة"),
("qa_bookmarks_empty","You have no saved questions.","لا توجد أسئلة محفوظة."),
("qa_saved_ago","Saved %1$s","حُفظ %1$s"),
("qa_note","هذه المعلومات للتعلم العام. للمسائل الخاصة والمعقدة، راجع أهل العلم.","هذه المعلومات للتعلم العام. للمسائل الخاصة والمعقدة، راجع أهل العلم."),
("qa_note_en","This information is for general learning. For specific or complex matters, consult people of knowledge.",None),
("qa_sample_banner","بيانات تجريبية للاختبار (Sample Data) — النتائج المعروضة لغرض المعاينة.","بيانات تجريبية للاختبار (Sample Data) — النتائج المعروضة لغرض المعاينة."),
]
def esc(t): return t.replace("'", "\\'").replace("&","&amp;").replace("<","&lt;")
def write(path, idx):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path,"w",encoding="utf-8") as f:
        f.write('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n')
        for r in S:
            v = r[idx]
            if v is None: continue
            f.write('    <string name="%s">%s</string>\n' % (r[0], esc(v)))
        f.write('</resources>\n')
base = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res")
write(os.path.join(base,"values","qa_strings.xml"),1)
write(os.path.join(base,"values-ar","qa_strings.xml"),2)
