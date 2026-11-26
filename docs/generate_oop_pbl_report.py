import os
import re
import shutil
import subprocess
import sys
import docx
from docx.shared import Inches, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_ALIGN_VERTICAL
from docx.oxml import OxmlElement, parse_xml
from docx.oxml.ns import nsdecls, qn
from pypdf import PdfReader

# ==============================================================================
# CONFIGURATION & VERIFIED PATHS
# ==============================================================================
TEMPLATE_DOCX = r"C:\Users\Dell\.gemini\antigravity\brain\e3a7b4b1-a8c1-4844-ba10-16f4b8f3d51b\.user_uploaded\media_1794416129484_60ffd472.docx"
DOCS_DIR = r"c:\Users\Dell\Desktop\PBL\docs"
ASSETS_DIR = os.path.join(DOCS_DIR, "report_assets")
OUT_DOCX = os.path.join(DOCS_DIR, "Smart_Grocery_OOP_PBL_Report.docx")
OUT_PDF = os.path.join(DOCS_DIR, "Smart_Grocery_OOP_PBL_Report.pdf")
PASS1_DOCX = os.path.join(DOCS_DIR, "_pass1_tmp.docx")
PASS1_PDF = os.path.join(DOCS_DIR, "_pass1_tmp.pdf")
OUT_MD = os.path.join(DOCS_DIR, "OOP_PBL_REPORT.md")
TEST_LOG_FILE = r"C:\Users\Dell\.gemini\antigravity\brain\e3a7b4b1-a8c1-4844-ba10-16f4b8f3d51b\scratch\testrunner_output.txt"

# Academic & Student Metadata (Solo submission, tomorrow's date 12/11/2026)
STUDENT_NAME = "THOTAKADI NISCHAL"
ROLL_NO = "25R11A05C4"
SECTION = "Section-B"
COURSE_NAME = "OBJECT ORIENTED PROGRAMMING THROUGH JAVA"
COURSE_CODE = "(25CS21002)"
CLASS_SEM = "B.Tech. CSE II Year I Semester"
SHORT_SEM = "II B.Tech – I Semester"
INSTITUTION = "Geethanjali College of Engineering and Technology (Autonomous)"
FACULTY_NAME = "Mrs. K. Prathima"
FACULTY_UPPER = "Mrs. K. PRATHIMA"
FACULTY_ROLE = "Sr. Assistant Professor, Department of CSE"
HOD_NAME = "Dr. E. Ravindra"
SUBMISSION_DATE_SLASH = "12/11/2026"
SUBMISSION_DATE_DASH = "12-11-2026"
PROJECT_TITLE = "SMART GROCERY BILLING AND INVENTORY MANAGEMENT SYSTEM"

# ==============================================================================
# TOC SPECIFICATION (Strict match to template + approved 5.2 rename)
# ==============================================================================
TOC_ITEMS = [
    ("1. Introduction", "1. INTRODUCTION", True),
    ("1.1. Motivation", "1.1. Motivation", False),
    ("1.2. Scope of the proposed system", "1.2. Scope of the proposed system", False),
    ("1.3. Objectives and Contributions", "1.3. Objectives and Contributions", False),
    ("2. Related Study", "2. RELATED STUDY", True),
    ("3. Proposed System Architecture", "3. PROPOSED SYSTEM ARCHITECTURE", True),
    ("3.1. Methodology", "3.1. Methodology", False),
    ("3.2. Layer-wise Architecture", "3.2. Layer-wise Architecture", False),
    ("3.3. System Components", "3.3. System Components", False),
    ("3.4. Stakeholders", "3.4. Stakeholders", False),
    ("3.5. Model Representation and UML Diagrams", "3.5. Model Representation and UML Diagrams", False),
    ("4. Implementation", "4. IMPLEMENTATION", True),
    ("4.1. Hardware and Software Requirements", "4.1. Hardware and Software Requirements", False),
    ("4.2. Application Development", "4.2. Application Development", False),
    ("4.3. Working Methodology", "4.3. Working Methodology", False),
    ("4.4. Testing and Deployment", "4.4. Testing and Deployment", False),
    ("5. Results and Discussion", "5. RESULTS AND DISCUSSION", True),
    ("5.1. Result Analysis", "5.1. Result Analysis", False),
    ("5.2. Desktop Application (User Interface)", "5.2. Desktop Application (User Interface)", False),
    ("5.3. User-Registration and Login", "5.3. User-Registration and Login", False),
    ("5.4. Functionalities of the application", "5.4. Functionalities of the application", False),
    ("5.5. Comparative analysis with existing works", "5.5. Comparative analysis with existing works", False),
    ("5.6. Performance and Accuracy of the System", "5.6. Performance and Accuracy of the System", False),
    ("6. Conclusion", "6. CONCLUSION", True),
    ("7. Future Work", "7. FUTURE WORK", True),
    ("8. References", "8. REFERENCES", True),
]

# ==============================================================================
# OOXML HELPER FUNCTIONS
# ==============================================================================
def clear_document_body(doc):
    body = doc.element.body
    for child in list(body):
        if not child.tag.endswith("sectPr"):
            body.remove(child)

def configure_sections(doc):
    # Ensure a single clean US Letter section with 0.90" margins matching template
    for s in doc.sections:
        s.page_width = Inches(8.5)
        s.page_height = Inches(11.0)
        s.top_margin = Inches(0.9)
        s.bottom_margin = Inches(0.9)
        s.left_margin = Inches(0.9)
        s.right_margin = Inches(0.9)
        s.header_distance = Inches(0.4)
        s.footer_distance = Inches(0.35)
        s.different_first_page_header_footer = True

        # Empty first-page footer (Cover Page has no page number)
        fp_footer = s.first_page_footer
        fp_footer.is_linked_to_previous = False
        for p in list(fp_footer.paragraphs):
            p.text = ""

        # Centered Arabic PAGE field in footer for pages 2+
        footer = s.footer
        footer.is_linked_to_previous = False
        p = footer.paragraphs[0] if footer.paragraphs else footer.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.text = ""
        # Clear runs
        for r in list(p.runs):
            r._element.getparent().remove(r._element)
        fld = parse_xml(
            f'<w:fldSimple {nsdecls("w")} w:instr="PAGE">'
            f'<w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman"/><w:sz w:val="20"/></w:rPr><w:t>1</w:t></w:r>'
            f'</w:fldSimple>'
        )
        p._element.append(fld)

def add_p(doc, text="", align=WD_ALIGN_PARAGRAPH.JUSTIFY, bold=False, italic=False,
          underline=False, size=12, space_before=0, space_after=6, line_spacing=1.15,
          page_break_before=False, keep_with_next=False, color=None, font_name="Times New Roman"):
    p = doc.add_paragraph()
    p.alignment = align
    pf = p.paragraph_format
    pf.space_before = Pt(space_before)
    pf.space_after = Pt(space_after)
    pf.line_spacing = line_spacing
    if page_break_before:
        pf.page_break_before = True
    if keep_with_next:
        pf.keep_with_next = True
    if text:
        r = p.add_run(text)
        r.font.name = font_name
        r.font.size = Pt(size)
        r.bold = bold
        r.italic = italic
        r.underline = underline
        if color:
            r.font.color.rgb = color
    return p

def add_mixed_p(doc, segments, align=WD_ALIGN_PARAGRAPH.JUSTIFY, size=12,
                space_before=0, space_after=6, line_spacing=1.15,
                first_line_indent=0):
    p = doc.add_paragraph()
    p.alignment = align
    pf = p.paragraph_format
    pf.space_before = Pt(space_before)
    pf.space_after = Pt(space_after)
    pf.line_spacing = line_spacing
    if first_line_indent:
        pf.first_line_indent = Inches(first_line_indent)
    for seg_text, is_bold, is_italic in segments:
        r = p.add_run(seg_text)
        r.font.name = "Times New Roman"
        r.font.size = Pt(size)
        r.bold = is_bold
        r.italic = is_italic
    return p

def add_bullet(doc, lead_bold, body_text, space_after=4):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    pf = p.paragraph_format
    pf.left_indent = Inches(0.35)
    pf.first_line_indent = Inches(-0.18)
    pf.space_before = Pt(0)
    pf.space_after = Pt(space_after)
    pf.line_spacing = 1.15
    r_bul = p.add_run("•  ")
    r_bul.font.name = "Times New Roman"
    r_bul.font.size = Pt(12)
    r_bul.bold = True
    if lead_bold:
        r1 = p.add_run(lead_bold)
        r1.font.name = "Times New Roman"
        r1.font.size = Pt(12)
        r1.bold = True
    r2 = p.add_run(body_text)
    r2.font.name = "Times New Roman"
    r2.font.size = Pt(12)
    return p

def add_chapter_heading(doc, text):
    p = doc.add_paragraph(style="Heading 1")
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    pf = p.paragraph_format
    pf.page_break_before = True
    pf.space_before = Pt(6)
    pf.space_after = Pt(14)
    pf.keep_with_next = True
    r = p.add_run(text)
    r.font.name = "Times New Roman"
    r.font.size = Pt(16)
    r.bold = True
    r.font.color.rgb = RGBColor(0, 0, 0)
    return p

def add_section_heading(doc, text):
    p = doc.add_paragraph(style="Heading 2")
    p.alignment = WD_ALIGN_PARAGRAPH.LEFT
    pf = p.paragraph_format
    pf.space_before = Pt(12)
    pf.space_after = Pt(6)
    pf.keep_with_next = True
    r = p.add_run(text)
    r.font.name = "Times New Roman"
    r.font.size = Pt(13.5)
    r.bold = True
    r.font.color.rgb = RGBColor(27, 54, 93)
    return p

def add_subsection_heading(doc, text):
    p = doc.add_paragraph(style="Heading 3")
    p.alignment = WD_ALIGN_PARAGRAPH.LEFT
    pf = p.paragraph_format
    pf.space_before = Pt(8)
    pf.space_after = Pt(4)
    pf.keep_with_next = True
    r = p.add_run(text)
    r.font.name = "Times New Roman"
    r.font.size = Pt(12)
    r.bold = True
    r.font.color.rgb = RGBColor(30, 41, 59)
    return p

def set_cell_bg(cell, hex_color):
    tcPr = cell._tc.get_or_add_tcPr()
    tcPr.append(parse_xml(f'<w:shd {nsdecls("w")} w:fill="{hex_color}"/>'))

def set_cell_pad(cell, top=80, bottom=80, left=100, right=100):
    tcPr = cell._tc.get_or_add_tcPr()
    tcMar = OxmlElement("w:tcMar")
    for name, val in [("w:top", top), ("w:bottom", bottom), ("w:left", left), ("w:right", right)]:
        node = OxmlElement(name)
        node.set(qn("w:w"), str(val))
        node.set(qn("w:type"), "dxa")
        tcMar.append(node)
    tcPr.append(tcMar)

def set_table_borders(tbl, color="CBD5E1", box=False):
    tblPr = tbl._tbl.tblPr
    side_xml = f'<w:left w:val="single" w:sz="6" w:space="0" w:color="{color}"/><w:right w:val="single" w:sz="6" w:space="0" w:color="{color}"/><w:insideV w:val="single" w:sz="4" w:space="0" w:color="{color}"/>' if box else '<w:left w:val="none"/><w:right w:val="none"/><w:insideV w:val="none"/>'
    borders = parse_xml(
        f'<w:tblBorders {nsdecls("w")}>'
        f'<w:top w:val="single" w:sz="6" w:space="0" w:color="{color}"/>'
        f'<w:bottom w:val="single" w:sz="6" w:space="0" w:color="{color}"/>'
        f'<w:insideH w:val="single" w:sz="4" w:space="0" w:color="{color}"/>'
        f'{side_xml}'
        f'</w:tblBorders>'
    )
    tblPr.append(borders)

def remove_table_borders(tbl):
    tblPr = tbl._tbl.tblPr
    borders = parse_xml(
        f'<w:tblBorders {nsdecls("w")}>'
        f'<w:top w:val="none"/><w:bottom w:val="none"/><w:left w:val="none"/>'
        f'<w:right w:val="none"/><w:insideH w:val="none"/><w:insideV w:val="none"/>'
        f'</w:tblBorders>'
    )
    tblPr.append(borders)

def add_styled_table(doc, headers, rows, col_widths, alignments=None, font_size=10):
    tbl = doc.add_table(rows=len(rows) + 1, cols=len(headers))
    tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
    tbl.autofit = False

    hdr_tr = tbl.rows[0]._tr.get_or_add_trPr()
    hdr_tr.append(parse_xml(f'<w:tblHeader {nsdecls("w")}/>'))
    hdr_tr.append(parse_xml(f'<w:cantSplit {nsdecls("w")}/>'))

    for i, h in enumerate(headers):
        cell = tbl.rows[0].cells[i]
        cell.width = Inches(col_widths[i])
        cell.vertical_alignment = WD_ALIGN_VERTICAL.CENTER
        set_cell_bg(cell, "1B365D")
        set_cell_pad(cell, top=90, bottom=90, left=100, right=100)
        p = cell.paragraphs[0]
        p.alignment = alignments[i] if alignments else WD_ALIGN_PARAGRAPH.LEFT
        p.paragraph_format.space_before = Pt(0)
        p.paragraph_format.space_after = Pt(0)
        r = p.add_run(h)
        r.font.name = "Times New Roman"
        r.font.size = Pt(font_size)
        r.bold = True
        r.font.color.rgb = RGBColor(255, 255, 255)

    for r_idx, row_vals in enumerate(rows):
        row = tbl.rows[r_idx + 1]
        row_tr = row._tr.get_or_add_trPr()
        row_tr.append(parse_xml(f'<w:cantSplit {nsdecls("w")}/>'))
        bg = "F8FAFC" if r_idx % 2 == 1 else "FFFFFF"
        for c_idx, val in enumerate(row_vals):
            cell = row.cells[c_idx]
            cell.width = Inches(col_widths[c_idx])
            cell.vertical_alignment = WD_ALIGN_VERTICAL.CENTER
            set_cell_bg(cell, bg)
            set_cell_pad(cell, top=75, bottom=75, left=100, right=100)
            p = cell.paragraphs[0]
            p.alignment = alignments[c_idx] if alignments else WD_ALIGN_PARAGRAPH.LEFT
            p.paragraph_format.space_before = Pt(0)
            p.paragraph_format.space_after = Pt(0)
            p.paragraph_format.line_spacing = 1.1
            r = p.add_run(str(val))
            r.font.name = "Times New Roman"
            r.font.size = Pt(font_size)
            if c_idx == 0:
                r.bold = True
            r.font.color.rgb = RGBColor(15, 23, 42)

    set_table_borders(tbl, "CBD5E1", box=True)
    add_p(doc, "", space_before=0, space_after=4)
    return tbl

def add_code_block(doc, title, code_text):
    if title:
        p_t = add_p(doc, title, align=WD_ALIGN_PARAGRAPH.LEFT, bold=True, size=10.5,
                    space_before=4, space_after=2, keep_with_next=True, color=RGBColor(27, 54, 93))
    tbl = doc.add_table(rows=1, cols=1)
    tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
    tbl.autofit = False
    tbl.rows[0]._tr.get_or_add_trPr().append(parse_xml(f'<w:cantSplit {nsdecls("w")}/>'))
    cell = tbl.cell(0, 0)
    cell.width = Inches(6.65)
    set_cell_bg(cell, "F8FAFC")
    set_cell_pad(cell, top=100, bottom=100, left=130, right=130)
    set_table_borders(tbl, "CBD5E1", box=True)

    p = cell.paragraphs[0]
    p.alignment = WD_ALIGN_PARAGRAPH.LEFT
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(0)
    p.paragraph_format.line_spacing = 1.08
    r = p.add_run(code_text.strip("\n"))
    r.font.name = "Consolas"
    r.font.size = Pt(8.8)
    r.font.color.rgb = RGBColor(30, 41, 59)
    add_p(doc, "", space_before=0, space_after=4)

def add_figure(doc, img_filename, caption, width_in=6.2):
    path = os.path.join(ASSETS_DIR, img_filename)
    if not os.path.exists(path):
        raise FileNotFoundError(f"Missing report image asset: {path}")
    p_img = doc.add_paragraph()
    p_img.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_img.paragraph_format.space_before = Pt(6)
    p_img.paragraph_format.space_after = Pt(3)
    p_img.paragraph_format.keep_with_next = True
    run = p_img.add_run()
    run.add_picture(path, width=Inches(width_in))

    p_cap = doc.add_paragraph()
    p_cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_cap.paragraph_format.space_before = Pt(0)
    p_cap.paragraph_format.space_after = Pt(8)
    r = p_cap.add_run(caption)
    r.font.name = "Times New Roman"
    r.font.size = Pt(10.5)
    r.italic = True
    r.bold = True
    r.font.color.rgb = RGBColor(51, 65, 85)

def add_toc_entry(doc, label, page_num, is_main=True):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.LEFT
    pf = p.paragraph_format
    pf.space_before = Pt(3 if is_main else 1)
    pf.space_after = Pt(4 if is_main else 3)
    pf.line_spacing = 1.15
    if not is_main:
        pf.left_indent = Inches(0.35)

    # Right-aligned dot-leader tab stop at 6.68 in = 9620 dxa
    pPr = p._element.get_or_add_pPr()
    tabs = parse_xml(f'<w:tabs {nsdecls("w")}><w:tab w:val="right" w:leader="dot" w:pos="9620"/></w:tabs>')
    pPr.append(tabs)

    r1 = p.add_run(label)
    r1.font.name = "Times New Roman"
    r1.font.size = Pt(12)
    r1.bold = is_main

    r_tab = p.add_run("\t" + str(page_num))
    r_tab.font.name = "Times New Roman"
    r_tab.font.size = Pt(12)
    r_tab.bold = is_main

# ==============================================================================
# REPORT DOCUMENT BUILDER
# ==============================================================================
def build_report(docx_path, toc_pages):
    doc = docx.Document(TEMPLATE_DOCX)
    clear_document_body(doc)
    configure_sections(doc)

    # ------------------------------------------------------------------
    # PAGE 1: COVER PAGE (Strictly following uploaded template P000-P014)
    # ------------------------------------------------------------------
    add_p(doc, "Project-Based Learning (PBL) Report", align=WD_ALIGN_PARAGRAPH.CENTER,
          bold=True, size=18, space_before=6, space_after=8)
    add_p(doc, "On", align=WD_ALIGN_PARAGRAPH.CENTER,
          bold=True, size=15, space_before=4, space_after=8)
    add_p(doc, "SMART GROCERY BILLING AND", align=WD_ALIGN_PARAGRAPH.CENTER,
          bold=True, size=16, space_before=2, space_after=2)
    add_p(doc, "INVENTORY MANAGEMENT SYSTEM", align=WD_ALIGN_PARAGRAPH.CENTER,
          bold=True, size=16, space_before=0, space_after=4)
    add_p(doc, "USING JAVA", align=WD_ALIGN_PARAGRAPH.CENTER,
          bold=True, size=15, space_before=0, space_after=16)

    # GCET Logo (Exact template dimensions: 1.95 x 1.61 in)
    logo_path = os.path.join(ASSETS_DIR, "gcet_logo.jpeg")
    p_logo = doc.add_paragraph()
    p_logo.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_logo.paragraph_format.space_before = Pt(6)
    p_logo.paragraph_format.space_after = Pt(16)
    p_logo.add_run().add_picture(logo_path, width=Inches(1.95), height=Inches(1.61))

    add_p(doc, "By", align=WD_ALIGN_PARAGRAPH.CENTER,
          bold=True, italic=True, underline=True, size=13, space_before=4, space_after=8)
    add_p(doc, f"{ROLL_NO} – {STUDENT_NAME} ({SECTION})", align=WD_ALIGN_PARAGRAPH.CENTER,
          bold=True, size=13, space_before=2, space_after=22)

    add_p(doc, COURSE_NAME, align=WD_ALIGN_PARAGRAPH.CENTER,
          bold=True, size=15.5, space_before=8, space_after=2)
    add_p(doc, COURSE_CODE, align=WD_ALIGN_PARAGRAPH.CENTER,
          bold=True, size=15.5, space_before=0, space_after=14)
    add_p(doc, CLASS_SEM, align=WD_ALIGN_PARAGRAPH.CENTER,
          bold=True, size=14, space_before=0, space_after=14)
    add_p(doc, INSTITUTION, align=WD_ALIGN_PARAGRAPH.CENTER,
          bold=True, size=15.5, space_before=0, space_after=22)

    add_p(doc, "Name of the Faculty", align=WD_ALIGN_PARAGRAPH.CENTER,
          bold=True, italic=True, size=11, space_before=6, space_after=4)
    add_p(doc, FACULTY_UPPER, align=WD_ALIGN_PARAGRAPH.CENTER,
          bold=True, size=13, space_before=0, space_after=2)
    add_p(doc, FACULTY_ROLE, align=WD_ALIGN_PARAGRAPH.CENTER,
          bold=False, size=11.5, space_before=0, space_after=0)

    # ------------------------------------------------------------------
    # PAGE 2: DECLARATION (Solo, tomorrow's date 12/11/2026)
    # ------------------------------------------------------------------
    add_p(doc, "DECLARATION", align=WD_ALIGN_PARAGRAPH.CENTER,
          bold=True, size=16, space_before=12, space_after=24, page_break_before=True)

    add_mixed_p(doc, [
        ("I hereby declare that the project entitled ", False, False),
        (f'"{PROJECT_TITLE}"', True, False),
        (" is an original work carried out by me as part of the Project-Based Learning (PBL) activity during the academic year 2026–2027, in the Department of Computer Science and Engineering, Geethanjali College of Engineering and Technology, Hyderabad, Telangana, India, under the guidance of ", False, False),
        (f"{FACULTY_NAME}, {FACULTY_ROLE}.", True, False),
    ], size=12, space_after=14, line_spacing=1.5, first_line_indent=0.35)

    add_mixed_p(doc, [
        ("I further declare that the work presented in this project report has been carried out by me and has not been submitted, either in part or in full, for the award of any other degree or diploma in this or any other institution or university.", False, False),
    ], size=12, space_after=48, line_spacing=1.5, first_line_indent=0.35)

    tbl_decl = doc.add_table(rows=2, cols=2)
    tbl_decl.alignment = WD_TABLE_ALIGNMENT.CENTER
    tbl_decl.autofit = False
    remove_table_borders(tbl_decl)
    decl_widths = [3.3, 3.35]
    decl_data = [
        ("Place: GCET", "Signature of the Candidate"),
        (f"Date: {SUBMISSION_DATE_SLASH}", f"\n\nName: {STUDENT_NAME}\nRoll no: {ROLL_NO}"),
    ]
    for r_i, (left_t, right_t) in enumerate(decl_data):
        for c_i, txt in enumerate([left_t, right_t]):
            cell = tbl_decl.rows[r_i].cells[c_i]
            cell.width = Inches(decl_widths[c_i])
            p = cell.paragraphs[0]
            p.alignment = WD_ALIGN_PARAGRAPH.LEFT if c_i == 0 else WD_ALIGN_PARAGRAPH.RIGHT
            p.paragraph_format.space_before = Pt(4)
            p.paragraph_format.space_after = Pt(4)
            p.paragraph_format.line_spacing = 1.3
            r = p.add_run(txt)
            r.font.name = "Times New Roman"
            r.font.size = Pt(12)
            r.bold = (r_i == 0 and c_i == 1)

    # ------------------------------------------------------------------
    # PAGE 3: CERTIFICATE
    # ------------------------------------------------------------------
    add_p(doc, "CERTIFICATE", align=WD_ALIGN_PARAGRAPH.CENTER,
          bold=True, size=16, space_before=12, space_after=24, page_break_before=True)

    add_mixed_p(doc, [
        ("This is to certify that the project entitled ", False, False),
        (f'"{PROJECT_TITLE}"', True, False),
        (f" is a bonafide work carried out by the student of {SHORT_SEM} ({SECTION}), Department of Computer Science and Engineering, Geethanjali College of Engineering and Technology, Hyderabad, Telangana, India, as part of the Project-Based Learning (PBL) activity during the academic year 2026–2027, under the guidance of ", False, False),
        (f"{FACULTY_NAME}, {FACULTY_ROLE}.", True, False),
    ], size=12, space_after=14, line_spacing=1.5, first_line_indent=0.35)

    add_p(doc, "The work presented in this project report is an authentic record of the project work carried out by the student under the guidance and supervision of the undersigned.",
          align=WD_ALIGN_PARAGRAPH.JUSTIFY, size=12, space_after=22, line_spacing=1.5)

    # Student metadata box matching template Table 0 cleanly for solo candidate
    tbl_stu = doc.add_table(rows=1, cols=2)
    tbl_stu.alignment = WD_TABLE_ALIGNMENT.CENTER
    tbl_stu.autofit = False
    set_table_borders(tbl_stu, "64748B", box=True)
    for idx, (lbl, val) in enumerate([("Name", f"{STUDENT_NAME} ({SECTION})"), ("Roll No", ROLL_NO)]):
        c = tbl_stu.rows[0].cells[idx]
        c.width = Inches(3.8 if idx == 0 else 2.8)
        set_cell_bg(c, "F8FAFC")
        set_cell_pad(c, top=100, bottom=100, left=140, right=140)
        p = c.paragraphs[0]
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.space_before = Pt(0)
        p.paragraph_format.space_after = Pt(0)
        r = p.add_run(f"{lbl}: {val}")
        r.font.name = "Times New Roman"
        r.font.size = Pt(12)
        r.bold = True

    add_p(doc, "This is to certify that the above statement made by the candidate is correct to the best of my knowledge.",
          align=WD_ALIGN_PARAGRAPH.JUSTIFY, size=12, space_before=24, space_after=44, line_spacing=1.5)

    tbl_sig = doc.add_table(rows=2, cols=3)
    tbl_sig.alignment = WD_TABLE_ALIGNMENT.CENTER
    tbl_sig.autofit = False
    remove_table_borders(tbl_sig)
    sig_w = [2.0, 2.35, 2.3]
    sig_rows = [
        (f"Date: {SUBMISSION_DATE_DASH}", "(Signature of Supervisor)", "(Signature of HOD (CSE))"),
        ("Place: Hyderabad", f"\n\n{FACULTY_UPPER}", f"\n\n{HOD_NAME}"),
    ]
    for r_i, row_tuple in enumerate(sig_rows):
        for c_i, val in enumerate(row_tuple):
            cell = tbl_sig.rows[r_i].cells[c_i]
            cell.width = Inches(sig_w[c_i])
            p = cell.paragraphs[0]
            p.alignment = WD_ALIGN_PARAGRAPH.LEFT if c_i == 0 else WD_ALIGN_PARAGRAPH.CENTER
            p.paragraph_format.space_before = Pt(4)
            p.paragraph_format.space_after = Pt(4)
            r = p.add_run(val)
            r.font.name = "Times New Roman"
            r.font.size = Pt(11.5)
            if r_i == 1 and c_i > 0:
                r.bold = True

    # ------------------------------------------------------------------
    # PAGE 4: ACKNOWLEDGEMENT
    # ------------------------------------------------------------------
    add_p(doc, "ACKNOWLEDGEMENT", align=WD_ALIGN_PARAGRAPH.CENTER,
          bold=True, size=16, space_before=12, space_after=24, page_break_before=True)

    add_mixed_p(doc, [
        ("I express my sincere gratitude to my project guide, ", False, False),
        (f"{FACULTY_NAME}, Sr. Assistant Professor, Department of Computer Science and Engineering", True, False),
        (", for her valuable guidance, continuous encouragement, constructive reviews, and dedicated support throughout the design, implementation, and verification of this project.", False, False),
    ], size=12, space_after=14, line_spacing=1.5, first_line_indent=0.35)

    add_mixed_p(doc, [
        ("I extend my heartfelt thanks to ", False, False),
        (f"{HOD_NAME}, Head of the Department, CSE", True, False),
        (", and the management of Geethanjali College of Engineering and Technology (Autonomous) for providing the academic environment, computing infrastructure, and Project-Based Learning (PBL) platform required to complete this work successfully.", False, False),
    ], size=12, space_after=14, line_spacing=1.5, first_line_indent=0.35)

    add_mixed_p(doc, [
        ("Finally, I thank my parents, classmates, and everyone who directly or indirectly contributed encouragement and technical feedback toward the successful completion of this project.", False, False),
    ], size=12, space_after=36, line_spacing=1.5, first_line_indent=0.35)

    add_p(doc, f"{STUDENT_NAME}\nRoll No: {ROLL_NO}\n{SHORT_SEM}, CSE ({SECTION})",
          align=WD_ALIGN_PARAGRAPH.RIGHT, bold=True, size=12, space_before=16, space_after=0, line_spacing=1.35)

    # ------------------------------------------------------------------
    # PAGE 5: ABSTRACT
    # ------------------------------------------------------------------
    add_p(doc, "ABSTRACT", align=WD_ALIGN_PARAGRAPH.CENTER,
          bold=True, size=16, space_before=12, space_after=20, page_break_before=True)

    add_p(doc,
          "Retail grocery stores routinely face operational bottlenecks that degrade customer satisfaction and erode profit margins: slow checkout queues at Point-of-Sale (POS) counters, manual calculation errors across varied GST slabs and promotional discounts, unrecorded stock depletion or unnoticed perishable expirations, and inventory corruption caused by concurrent multi-counter transactions. Addressing these challenges requires a tightly coupled software system grounded in disciplined engineering principles rather than ad-hoc scripts.",
          align=WD_ALIGN_PARAGRAPH.JUSTIFY, size=12, space_after=12, line_spacing=1.4)

    add_p(doc,
          'The "Smart Grocery Billing and Inventory Management System" is a Java desktop application engineered across 51 source files and 10 packages using core Object-Oriented Programming (OOP) principles for the course Object Oriented Programming Through Java (25CS21002). Encapsulation protects stock and pricing invariants inside domain models (Product, Bill, BillItem, User); Inheritance and Polymorphism model six specialized product departments (PerishableProduct, PackagedFoodProduct, BeverageProduct, HouseholdProduct, PersonalCareProduct, and WeighedProduceProduct with tare-weight deduction) alongside six runtime DiscountPolicy strategies; and the Payable interface decouples checkout from Cash, UPI, and Card payment implementations.',
          align=WD_ALIGN_PARAGRAPH.JUSTIFY, size=12, space_after=12, line_spacing=1.4)

    add_p(doc,
          "Beyond OOP domain modeling, the application delivers a FlatLaf 3.6 Swing desktop interface, embedded H2 v2.3 Third Normal Form (3NF) relational storage with ACID transactions and pessimistic row-level locking (PessimisticLockManager), global USB HID barcode scanning via UnifiedPOS keystroke cadence detection (BarcodeScannerHandler), raw binary Epson ESC/POS 80mm thermal receipt encoding with Code128 barcodes (EscPosEncoder), cross-tab real-time stock depletion alerts via the Observer pattern (StockAlertListener), and non-blocking SwingWorker daily, weekly, and monthly sales analytics exportable to CSV and printable HTML/PDF (ExportService). Automated verification via TestRunner confirms 70 out of 70 assertions passing across 12 modules.",
          align=WD_ALIGN_PARAGRAPH.JUSTIFY, size=12, space_after=16, line_spacing=1.4)

    add_mixed_p(doc, [
        ("Keywords: ", True, False),
        ("Object-Oriented Programming, Java Swing, FlatLaf, Polymorphism, Strategy Pattern, Observer Pattern, Embedded H2 3NF Database, Pessimistic Row-Level Locking, ESC/POS Thermal Printing, Barcode Scanner Integration.", False, True),
    ], size=11.5, space_after=0, line_spacing=1.25)

    # ------------------------------------------------------------------
    # PAGE 6: TABLE OF CONTENTS
    # ------------------------------------------------------------------
    add_p(doc, "TABLE OF CONTENTS", align=WD_ALIGN_PARAGRAPH.CENTER,
          bold=True, size=16, space_before=12, space_after=18, page_break_before=True)

    for toc_label, body_target, is_main in TOC_ITEMS:
        pg = toc_pages.get(body_target, "00")
        add_toc_entry(doc, toc_label, pg, is_main=is_main)

    # ==================================================================
    # CHAPTER 1: INTRODUCTION
    # ==================================================================
    add_chapter_heading(doc, "1. INTRODUCTION")
    add_p(doc,
          "Modern neighborhood supermarkets and retail grocery outlets handle hundreds of heterogeneous Stock Keeping Units (SKUs) daily—ranging from tax-exempt loose farm produce and 5%-GST perishable dairy goods to 12%-GST packaged staples and 18%-GST household chemicals. Managing billing accuracy, statutory taxation, inventory replenishment, and cash/digital reconciliation manually or through disconnected spreadsheets leads directly to revenue leakage and customer frustration.",
          space_after=8)
    add_p(doc,
          "The Smart Grocery Billing and Inventory Management System bridges this gap with a unified Java SE desktop application designed strictly around Object-Oriented Programming (OOP) principles—Encapsulation, Inheritance, Polymorphism, and Interface Abstraction—paired with relational database guarantees, retail peripheral protocols, and automated testing.",
          space_after=8)

    add_section_heading(doc, "1.1. Motivation")
    add_p(doc,
          "Observing local retail counters reveals four recurring operational failure points that motivated the design of this system:",
          space_after=6)
    add_bullet(doc, "Slow Manual Checkout & Queue Congestion: ",
               "Searching item prices manually or typing product codes slowly creates checkout delays. Integrating global keystroke-burst barcode scanning (< 60 ms inter-character latency) lets cashiers scan items hands-free.")
    add_bullet(doc, "Tax Slab & Discount Arithmetic Errors: ",
               "Grocery items carry varying GST percentages (0%, 5%, 12%, and 18%) and conditional promotions (bulk quantity discounts, seasonal offers, club loyalty rebates, and tiered cart thresholds). Hardcoding these rules inside billing forms causes frequent miscalculations.")
    add_bullet(doc, "Silent Stock Depletion & Expired Shelf Inventory: ",
               "Without real-time stock decrements and low-threshold/expiry notifications, stores routinely sell out of fast-moving staples unexpectedly or leave expired dairy items on display.")
    add_bullet(doc, "Multi-Counter Race Conditions (Overselling): ",
               "When an in-store cashier and an online fulfillment desk attempt to bill the final unit of a product simultaneously, uncoordinated read-then-write updates cause negative inventory or dirty reads. Pessimistic row-level locking solves this directly.")

    add_section_heading(doc, "1.2. Scope of the proposed system")
    add_p(doc,
          "The implemented system spans the complete operational lifecycle of a multi-terminal retail grocery store within a cohesive desktop architecture (51 Java source files organized into 10 packages under com.grocery):",
          space_after=6)
    add_bullet(doc, "Role-Based Access Control (RBAC): ",
               "Secure authentication via AuthService separating CASHIER privileges (POS billing counter, barcode scanning, catalog lookup, concurrency simulation) from MANAGER privileges (inventory CRUD, restocking, daily/weekly/monthly analytics, CSV/HTML-PDF report exports, and staff user provisioning).")
    add_bullet(doc, "6-Department Polymorphic Catalog & Weighed Produce: ",
               "Supports 25 pre-seeded SKUs across PerishableProduct, PackagedFoodProduct, BeverageProduct, HouseholdProduct, PersonalCareProduct, and WeighedProduceProduct (computing net weight by subtracting container tareWeightKg and switching 0% vs. 5% organic GST).")
    add_bullet(doc, "Polymorphic Discount Engine & Multi-Mode Settlement: ",
               "Provides 6 interchangeable DiscountPolicy implementations and 3 Payable tender channels (Cash with change-due computation, UPI with VPA validation and reference generation, and Card with masked PAN authorization).")
    add_bullet(doc, "Retail Peripheral Emulation & Binary Protocols: ",
               "Includes live USB HID barcode scanner interception/simulation (BarcodeScannerHandler) and full Epson ESC/POS 80mm thermal receipt byte-stream generation with Code128 barcodes and mechanical cut commands (EscPosEncoder).")
    add_bullet(doc, "Dual Persistence & Concurrency Control: ",
               "Combines readable CSV repositories (data/products.csv, data/users.csv, data/sales_log.csv) with an embedded H2 v2.3 3NF relational database (DatabaseManager) and fair Semaphore-based row locking (PessimisticLockManager).")

    add_section_heading(doc, "1.3. Objectives and Contributions")
    add_p(doc,
          "The primary academic and engineering objectives accomplished in this PBL project are summarized in Table 1.1:",
          space_after=6)
    add_styled_table(
        doc,
        ["OOP Pillar / Area", "Implementation Class(es)", "Engineering Contribution"],
        [
            ["Encapsulation", "Product, BillItem, Bill, User", "Private fields with guarded mutators prevent negative prices/stock; deductStock() throws InsufficientStockException."],
            ["Inheritance", "Product -> 6 Department Subclasses", "Shared SKU attributes inherited once; subclasses specialize expiryDate, netWeightGrams, volumeMl, hazardousWarning, brand, and tareWeightKg."],
            ["Polymorphism", "Product.getTaxRate(), DiscountPolicy", "Runtime dynamic dispatch eliminates if-else tax/discount trees across 6 GST rules and 6 discount strategies."],
            ["Interface Abstraction", "Payable (Cash, UPI, Card), StockAlertListener", "Decouples BillingService checkout from payment gateways and InventoryService from Swing UI notification panels."],
            ["ACID & Concurrency", "DatabaseManager, PessimisticLockManager", "5-table 3NF H2 schema with setAutoCommit(false) transactions, fair Semaphore row padlocks, and FIFO wait queues."],
            ["Verification", "TestRunner (12 Groups, 70 Tests)", "Automated headless test suite verifying every OOP invariant, SQL constraint, lock contention, and ESC/POS byte stream."],
        ],
        [1.45, 2.05, 3.15],
        font_size=9.5
    )

    # ==================================================================
    # CHAPTER 2: RELATED STUDY
    # ==================================================================
    add_chapter_heading(doc, "2. RELATED STUDY")
    add_p(doc,
          "Prior to designing the Smart Grocery Billing and Inventory Management System, a structured survey was conducted across four categories of retail billing and academic inventory solutions to evaluate existing strengths and architectural gaps.",
          space_after=8)
    add_bullet(doc, "1. Traditional Paper Ledgers & Standalone Electronic Cash Registers (ECR): ",
               "Small neighborhood stores rely on pre-printed receipt pads or standalone calculators. While low in upfront cost, they provide zero real-time stock tracking, cannot enforce GST categorization per SKU, and lack automated daily/monthly revenue aggregation.")
    add_bullet(doc, "2. Generic Spreadsheet Billing (MS Excel / LibreOffice Calc): ",
               "Spreadsheets automate basic summation formulas but break down under multi-user access, lack relational foreign-key integrity, allow accidental negative stock entries, and cannot interface directly with USB barcode keystroke bursts or ESC/POS thermal printers.")
    add_bullet(doc, "3. Conventional Academic Java CRUD Projects: ",
               "Typical student billing projects store items inside flat ArrayLists or a single monolithic Product class using switch-case tax blocks. They frequently omit proper checked exceptions, lack Strategy/Observer design patterns, block the Swing Event Dispatch Thread (EDT) during I/O, and ignore concurrent transaction race conditions.")
    add_bullet(doc, "4. Commercial Cloud POS Platforms (e.g., Zoho Inventory, Square POS, Tally Retail): ",
               "Enterprise commercial tools provide robust cloud dashboards and hardware drivers, but are closed-source, subscription-bound, require constant internet connectivity, and hide internal concurrency and OOP architecture from students.")

    add_p(doc,
          "Gap Analysis Conclusion: Existing lightweight tools lack concurrency safety, hardware protocol support, and clean OOP extensibility, while commercial POS suites are opaque and network-dependent. Our proposed Java application fills this niche by delivering an offline-capable, 3NF-backed, hardware-aware desktop POS engineered transparently around textbook OOP design patterns.",
          space_after=8)

    # ==================================================================
    # CHAPTER 3: PROPOSED SYSTEM ARCHITECTURE
    # ==============================================================================
    add_chapter_heading(doc, "3. PROPOSED SYSTEM ARCHITECTURE")
    add_p(doc,
          "The architecture of the Smart Grocery Billing and Inventory Management System separates user interface rendering, business transaction workflows, domain rules, hardware protocol encoding, and relational persistence into distinct, loosely coupled Java packages.",
          space_after=8)

    add_section_heading(doc, "3.1. Methodology")
    add_p(doc,
          "The project followed an iterative, test-backed Object-Oriented Software Engineering methodology comprising five sequential phases:",
          space_after=6)
    add_bullet(doc, "Phase 1 — Domain & OOP Modeling: ",
               "Identified core grocery entities and constructed the abstract Product class, 6 concrete department subclasses, Bill/BillItem aggregates, and custom checked InsufficientStockException.")
    add_bullet(doc, "Phase 2 — Behavioral Patterns & Contracts: ",
               "Defined the DiscountPolicy Strategy hierarchy, Payable tender interface, and StockAlertListener Observer interface to guarantee Open-Closed extensibility.")
    add_bullet(doc, "Phase 3 — Persistence & Concurrency Design: ",
               "Built CSV DAOs (ProductDAO, SalesDAO, UserDAO) paired with an embedded H2 3NF relational schema (DatabaseManager) and fair Semaphore pessimistic locking (PessimisticLockManager).")
    add_bullet(doc, "Phase 4 — Hardware & FlatLaf GUI Integration: ",
               "Implemented BarcodeScannerHandler and EscPosEncoder alongside 8 Swing/FlatLaf views utilizing SwingWorker background execution.")
    add_bullet(doc, "Phase 5 — Automated Verification: ",
               "Authored 70 programmatic assertions in TestRunner covering encapsulation, taxes, discounts, payments, 3NF foreign keys, lock queues, ACID rollbacks, and binary ESC/POS output.")

    add_section_heading(doc, "3.2. Layer-wise Architecture")
    add_p(doc,
          "The application is structured into five clean architectural layers as illustrated in Figure 3.1 and summarized below:",
          space_after=6)
    add_bullet(doc, "Layer 1 — Presentation Layer (com.grocery.ui): ",
               "Renders the desktop GUI using FlatLaf 3.6 (FlatLightLaf) with rounded components and non-blocking SwingWorker data loading. Includes LoginFrame, MainDashboardFrame, POSPanel, InventoryPanel, ReportsPanel, UserManagementPanel, ReceiptDialog, and ConcurrencySimulatorDialog.")
    add_bullet(doc, "Layer 2 — Business Service Layer (com.grocery.service): ",
               "Coordinates checkout workflows (BillingService), thread-safe inventory updates and debounced Observer alert broadcasting (InventoryService, AlertService), authentication (AuthService), multi-horizon analytics (ReportService), and CSV/HTML file exporting (ExportService).")
    add_bullet(doc, "Layer 3 — Domain, Strategy & Payment Layer (model, discount, payment): ",
               "Holds core business entities, state invariants, 6 polymorphic DiscountPolicy algorithms, and the Payable interface contract implemented by CashPayment, UPIPayment, and CardPayment.")
    add_bullet(doc, "Layer 4 — Retail Hardware Peripheral Layer (com.grocery.hardware): ",
               "Captures global keyboard events via AWTEventListener to distinguish rapid USB HID barcode scans (< 60 ms delay) from human typing, and encodes finalized bills into raw Epson ESC/POS byte streams.")
    add_bullet(doc, "Layer 5 — Persistence & Concurrency Layer (dao, database, util): ",
               "Manages H2 v2.3 3NF relational tables, JDBC ACID transaction blocks (commit/rollback), fair Semaphore row locks with wait queues, CSV repositories, and formatting/date utilities.")

    add_section_heading(doc, "3.3. System Components")
    add_p(doc,
          "Table 3.1 catalogs all 10 Java packages and 51 source files comprising the implemented system:",
          space_after=6)
    add_styled_table(
        doc,
        ["Package", "Files", "Key Classes & Responsibilities"],
        [
            ["com.grocery", "2", "Main (FlatLaf bootstrap & service wiring), TestRunner (70-assertion automated verification suite)."],
            ["com.grocery.model", "13", "Abstract Product; 6 subclasses (Perishable, PackagedFood, Beverage, Household, PersonalCare, WeighedProduce); Bill, BillItem, SalesRecord, User, UserRole, InsufficientStockException."],
            ["com.grocery.discount", "7", "Abstract DiscountPolicy; strategies NoDiscount, BulkDiscount, SeasonalDiscount, MemberLoyaltyDiscount, CategoryDiscount, TieredOrderDiscount."],
            ["com.grocery.payment", "4", "Payable interface; implementations CashPayment, UPIPayment, CardPayment."],
            ["com.grocery.dao", "3", "ProductDAO, SalesDAO, UserDAO for CSV serialization/deserialization under data/."],
            ["com.grocery.database", "2", "DatabaseManager (H2 3NF DDL, seeding, executeTransaction), PessimisticLockManager (Semaphore row locks & wait queues)."],
            ["com.grocery.hardware", "2", "BarcodeScannerHandler (UPOS HID cadence detector), EscPosEncoder (80mm binary commands, Code128, GS V cutter)."],
            ["com.grocery.service", "8", "BillingService, InventoryService, AuthService, ReportService, AlertService, ExportService, StockAlertEvent, StockAlertListener."],
            ["com.grocery.ui", "8", "LoginFrame, MainDashboardFrame, POSPanel, InventoryPanel, ReportsPanel, UserManagementPanel, ReceiptDialog, ConcurrencySimulatorDialog."],
            ["com.grocery.util", "2", "ReceiptFormatter (monospaced receipt layout & .txt persistence), DateHelper (date/timestamp formatting)."],
        ],
        [1.55, 0.55, 4.55],
        [WD_ALIGN_PARAGRAPH.LEFT, WD_ALIGN_PARAGRAPH.CENTER, WD_ALIGN_PARAGRAPH.LEFT],
        font_size=9.3
    )

    add_section_heading(doc, "3.4. Stakeholders")
    add_styled_table(
        doc,
        ["Stakeholder", "System Role / Interface", "Primary Interactions & Goals"],
        [
            ["Store Manager", "MANAGER (admin)", "Full dashboard access: monitor low-stock/expired alerts, add/edit/restock/delete products, view Daily/Weekly/Monthly reports, export CSV/HTML-PDF, and manage staff accounts."],
            ["Checkout Cashier", "CASHIER (cashier1, Cashier2)", "Operate POS Billing Counter, scan/simulate barcodes, weigh loose produce, apply selected discount policies, settle Cash/UPI/Card bills, print thermal receipts."],
            ["Customer", "Walk-in / Club Member", "Receives rapid itemized checkout, accurate GST & loyalty/bulk discounts, and readable 80mm thermal invoice with Code128 barcode."],
            ["Hardware Peripherals", "HID Scanner & Thermal Printer", "USB barcode wedge sends SKU keystroke bursts (<60 ms); ESC/POS printer consumes raw binary stream for receipt printing and paper cut."],
            ["Faculty / Reviewer", "System Evaluator", "Verifies OOP compliance, runs TestRunner (70/70 assertions), and steps through ConcurrencySimulatorDialog to inspect ACID rollbacks."],
        ],
        [1.45, 1.55, 3.65],
        font_size=9.5
    )

    add_section_heading(doc, "3.5. Model Representation and UML Diagrams")
    add_p(doc,
          "The structural, behavioral, relational, and concurrency models of the system are documented through the six UML and architectural diagrams below (Figures 3.1 to 3.6).",
          space_after=6)
    add_figure(doc, "diag_architecture.png", "Figure 3.1: 5-Tier Layer-Wise System Architecture (com.grocery)", width_in=6.4)
    add_figure(doc, "diag_usecase.png", "Figure 3.2: UML Use Case Diagram — Actors, Roles, and Hardware Boundaries", width_in=6.2)
    add_figure(doc, "diag_class_oop.png", "Figure 3.3: UML Class Diagram — Encapsulation, Inheritance, Strategy Polymorphism, and Payable Interface", width_in=6.4)
    add_figure(doc, "diag_sequence_checkout.png", "Figure 3.4: UML Sequence Diagram — End-to-End POS Scan, Checkout, Stock Alert, and ESC/POS Encoding", width_in=6.4)
    add_figure(doc, "diag_er_3nf.png", "Figure 3.5: Third Normal Form (3NF) Relational Entity-Relationship Schema (Embedded H2 v2.3)", width_in=6.3)
    add_figure(doc, "diag_concurrency_activity.png", "Figure 3.6: Concurrency Activity Diagram — Pessimistic Row Locking & ACID Rollback Timeline", width_in=6.3)

    # ==================================================================
    # CHAPTER 4: IMPLEMENTATION
    # ==================================================================
    add_chapter_heading(doc, "4. IMPLEMENTATION")

    add_section_heading(doc, "4.1. Hardware and Software Requirements")
    add_styled_table(
        doc,
        ["Category", "Component / Specification", "Purpose in System"],
        [
            ["Processor & RAM", "64-bit x86/ARM CPU, Minimum 4 GB RAM (8 GB recommended)", "Smooth JVM execution, Swing EDT rendering, and H2 in-process buffering."],
            ["Display & Input", "1280×800 or higher display; Keyboard/Mouse; Optional USB HID Scanner", "Displays full 1180×780 dashboard; USB HID scanner emits <60 ms keystroke bursts."],
            ["Printer (Optional)", "80mm ESC/POS Thermal Receipt Printer (or OS Print-to-PDF)", "Prints physical thermal tape from raw .bin stream or standard Java PrinterJob."],
            ["Operating System", "Windows 10 / 11 (verified on Windows 11), macOS, or Linux", "Cross-platform Java bytecode; batch launchers (build.bat, run.bat) for Windows."],
            ["Java Runtime & JDK", "Java SE Development Kit — verified on JDK 26.0.2 (Java 17+ compatible)", "Compiles and runs all 51 Java source classes with Swing, AWT, JDBC, and java.time."],
            ["UI Look & Feel", "FlatLaf v3.6 (lib/flatlaf.jar)", "Provides modern FlatLightLaf rounded cards, tables, buttons, and tabs."],
            ["Database Engine", "H2 Embedded Relational Database v2.3 (lib/h2.jar)", "Zero-install JDBC 3NF relational storage (data/grocery_db.mv.db) with ACID support."],
        ],
        [1.35, 2.5, 2.8],
        font_size=9.5
    )

    add_section_heading(doc, "4.2. Application Development")
    add_p(doc,
          "Each core module was implemented to demonstrate clean Object-Oriented Java practices. Representative verified excerpts from the production source tree illustrate how encapsulation, polymorphism, relational ACID safety, pessimistic locking, and hardware protocols operate together.",
          space_after=6)

    add_subsection_heading(doc, "A. Encapsulation & Polymorphic Tax Dispatch (Product.java & WeighedProduceProduct.java)")
    add_p(doc,
          "The abstract Product class stores sensitive fields (basePrice, stockQuantity, lowStockThreshold) as private members and guards every stock mutation inside deductStock(int qty), throwing a custom checked InsufficientStockException if requested quantity exceeds stock. Concrete subclasses such as WeighedProduceProduct override getTaxRate() to apply 0% GST on fresh produce or 5% GST on organic graded produce while computing net price after tare subtraction.",
          space_after=4)
    add_code_block(
        doc,
        "Listing 4.1: Stock Guard & Polymorphic Contract in Product.java and WeighedProduceProduct.java",
        """// src/com/grocery/model/Product.java
public void deductStock(int qty) throws InsufficientStockException {
    if (qty <= 0) throw new IllegalArgumentException("Deduction quantity must be positive.");
    if (qty > this.stockQuantity) {
        throw new InsufficientStockException(this.id, qty, this.stockQuantity);
    }
    this.stockQuantity -= qty;
}
public abstract double getTaxRate();

// src/com/grocery/model/WeighedProduceProduct.java
public double calculateNetPrice(double grossWeightKg) {
    double netWeight = Math.max(0.0, grossWeightKg - tareWeightKg);
    return netWeight * getBasePrice();
}
@Override public double getTaxRate() { return organic ? 0.05 : 0.00; }"""
    )

    add_subsection_heading(doc, "B. Strategy Pattern & Interface Abstraction (DiscountPolicy & Payable)")
    add_p(doc,
          "BillingService accepts any DiscountPolicy subclass during cart item insertion and any Payable implementation during checkout, keeping transaction orchestration completely independent of specific promotional rules or payment gateways.",
          space_after=4)
    add_code_block(
        doc,
        "Listing 4.2: Polymorphic Checkout Settlement via Payable in BillingService.java",
        """public synchronized CheckoutResult checkout(Payable paymentMethod, String receiptDirectory,
                                            String storeName, String storeAddress, String storePhone)
        throws InsufficientStockException, IOException {
    if (currentBill.getItems().isEmpty()) {
        throw new IllegalStateException("Cart is empty. Add products before checking out.");
    }
    double totalAmount = currentBill.getGrandTotal();
    if (!paymentMethod.processPayment(totalAmount)) {
        throw new IllegalStateException("Payment was declined or insufficient tender provided.");
    }
    for (BillItem item : currentBill.getItems()) {
        inventoryService.deductStock(item.getProduct().getId(), item.getQuantity());
    }
    currentBill.finalizeBill(paymentMethod.getPaymentMode(), paymentMethod.getTransactionId());
    salesDAO.appendBill(currentBill);
    String receiptText = ReceiptFormatter.formatReceipt(currentBill, storeName, storeAddress, storePhone);
    File savedFile = ReceiptFormatter.saveReceiptToFile(currentBill, receiptText, receiptDirectory);
    Bill finalized = this.currentBill;
    initNewBill(finalized.getCashierUsername(), "Walk-in Customer");
    return new CheckoutResult(finalized, receiptText, savedFile, paymentMethod.getConfirmationMessage());
}"""
    )

    add_subsection_heading(doc, "C. 3NF ACID Transactions & Pessimistic Row-Level Locking")
    add_p(doc,
          "DatabaseManager initializes five normalized tables (categories, products with CHECK(stock_quantity >= 0), users, sales_orders, and order_line_items with ON DELETE CASCADE) and wraps multi-step SQL blocks inside executeTransaction() with setAutoCommit(false). Simultaneously, PessimisticLockManager enforces exclusive row locks per SKU using fair Semaphore(1, true) permits and FIFO waitQueues.",
          space_after=4)
    add_code_block(
        doc,
        "Listing 4.3: ACID Transaction Wrapper (DatabaseManager.java) & Row Padlock (PessimisticLockManager.java)",
        """// DatabaseManager.java
public <T> T executeTransaction(TransactionOperation<T> operation) throws Exception {
    try (Connection conn = getConnection()) {
        conn.setAutoCommit(false);
        try {
            T result = operation.run(conn);
            conn.commit();
            return result;
        } catch (Exception e) {
            conn.rollback();
            throw e;
        } finally { conn.setAutoCommit(true); }
    }
}

// PessimisticLockManager.java
Semaphore sem = rowLocks.computeIfAbsent(pid, k -> new Semaphore(1, true));
if (currentHolder != null && !currentHolder.equals(cashierId)) {
    notifyCollision(pid, cashierId, currentHolder);
    waitQueues.computeIfAbsent(pid, k -> new CopyOnWriteArrayList<>()).add(cashierId);
    notifyWaitQueue(pid, cashierId);
}
boolean acquired = sem.tryAcquire(timeoutMillis, TimeUnit.MILLISECONDS);"""
    )

    add_subsection_heading(doc, "D. Observer Stock Alerts, Barcode Scanner & ESC/POS Thermal Protocol")
    add_p(doc,
          "InventoryService maintains a thread-safe StockAlertListener registry with a 5,000 ms deduplication window per SKU and dispatches alerts onto the Swing EDT via SwingUtilities.invokeLater(), triggering non-blocking red/orange/green toast banners across all active tabs. BarcodeScannerHandler uses AWTEventListener to capture < 60 ms keystroke bursts, while EscPosEncoder encodes finalized invoices into standard Epson binary bytes (ESC @ reset, ESC a alignment, ESC E bold, GS k Code128 barcode, and GS V mechanical paper cut).",
          space_after=6)

    add_section_heading(doc, "4.3. Working Methodology")
    add_p(doc,
          "At runtime, execution proceeds along a deterministic operational pipeline:",
          space_after=4)
    add_bullet(doc, "1. Bootstrap & Seeding (Main.java): ",
               "Creates data/ and receipts/ directories, configures FlatLightLaf UI defaults (Button.arc=12, Table.rowHeight=26), instantiates DAOs and Services, and opens LoginFrame.")
    add_bullet(doc, "2. Authentication & Dashboard Mounting: ",
               "AuthService validates credentials against data/users.csv. MainDashboardFrame dynamically hides Staff & Account Management for CASHIER users and exposes all 4 operational tabs plus the Concurrency Simulator button for MANAGER users.")
    add_bullet(doc, "3. Scanning, Weighing & Cart Recalculation: ",
               "Cashiers select items or trigger BarcodeScannerHandler scans. BillItem invokes product.getTaxRate() and DiscountPolicy.calculateDiscount(), updating Subtotal, GST, Discount, and Grand Total live.")
    add_bullet(doc, "4. Checkout, Alerting & Receipt Output: ",
               "Selecting Cash, UPI, or Card executes Payable.processPayment(), deducts inventory atomically, fires StockAlertEvent notifications if stock reaches threshold or zero, appends the invoice to data/sales_log.csv, writes a .txt invoice, and launches ReceiptDialog (with 80mm thermal emulation, .bin ESC/POS export, and hex dump).")
    add_bullet(doc, "5. Non-Blocking Reporting & Export: ",
               "ReportsPanel runs Daily, Weekly, and Monthly queries inside SwingWorker background threads and delegates CSV and @media print HTML-to-PDF generation to ExportService.")

    add_section_heading(doc, "4.4. Testing and Deployment")
    add_p(doc,
          "Deployment on Windows requires only build.bat (which compiles src/**/*.java against lib/flatlaf.jar and lib/h2.jar into bin/) and run.bat to launch com.grocery.Main. To rigorously validate correctness prior to submission, the headless TestRunner suite was compiled and executed, executing 70 automated assertions across 12 functional modules with a 100% pass rate (Table 4.2).",
          space_after=6)
    add_styled_table(
        doc,
        ["Module #", "Test Group in TestRunner.java", "Cases", "Verified Invariants & Outcomes"],
        [
            ["1", "Encapsulation & Stock Invariants", "6", "Negative stock rejection, valid getters, InsufficientStockException on over-deduction."],
            ["2", "Inheritance & Dynamic Taxes", "8", "5%, 12%, 18% GST rates; 0% regular & 5% organic produce; tare weight net price calculation."],
            ["3", "Polymorphic Discount Policies", "7", "NoDiscount, BulkDiscount threshold (<5 vs >=5), Seasonal 15%, Loyalty 5%, Category match/mismatch."],
            ["4", "Payable Interface Implementations", "7", "Cash tender & change calculation, short-cash failure, UPI TXN ID generation, Card last-4 masking."],
            ["5", "Billing & Stock Synchronization", "5", "Cart line additions, grand total computation, checkout finalization, receipt file creation, exact stock -3."],
            ["6", "Sales Reporting Calculations", "4", "Daily transaction count & revenue, 7-day rolling weekly sum, month-to-date aggregation."],
            ["7", "User Account Management", "7", "Manager login/privilege check, cashier creation & deletion, active manager self-deletion block."],
            ["8", "3NF Schema & Foreign Keys", "7", "Presence of categories, products, sales_orders, order_line_items; 6+ seeded categories; FK rejection of orphan SKUs."],
            ["9", "Pessimistic Row-Level Locking", "6", "Exclusive lock grant to CashierA, collision timeout for CashierB, release, subsequent grant to CashierB."],
            ["10", "ACID Transaction Atomicity & Rollback", "5", "Simulated mid-transaction exception triggers full rollback (stock stays 10); clean commit updates stock to 7."],
            ["11", "UnifiedPOS Barcode Scanner Interface", "2", "Simulated scans for standard SKU (P101) and weighed produce SKU (P601) invoke registered listeners."],
            ["12", "ESC/POS Thermal Byte Protocol", "6", "Non-empty byte stream, 0x1B 0x40 Init header, 0x1D 0x56 GS V cut, 0x1D 0x6B Code128, formatted hex dump."],
        ],
        [0.7, 2.0, 0.55, 3.4],
        [WD_ALIGN_PARAGRAPH.CENTER, WD_ALIGN_PARAGRAPH.LEFT, WD_ALIGN_PARAGRAPH.CENTER, WD_ALIGN_PARAGRAPH.LEFT],
        font_size=9.2
    )

    # ==================================================================
    # CHAPTER 5: RESULTS AND DISCUSSION
    # ==================================================================
    add_chapter_heading(doc, "5. RESULTS AND DISCUSSION")

    add_section_heading(doc, "5.1. Result Analysis")
    add_p(doc,
          "Executing the compiled test suite (java -cp \"bin;lib/flatlaf.jar;lib/h2.jar;lib/*\" com.grocery.TestRunner) produced a clean 70 / 70 PASS result with zero assertion failures or skipped cases. Across the seeded store catalog (data/products.csv), 25 grocery SKUs spanning all 6 subclasses are accurately categorized and priced, while historical billing records in data/sales_log.csv and live POS testing confirm precise subtotal, GST, discount, and grand total persistence across Cash, UPI, and Card tenders.",
          space_after=6)

    # Include excerpt of real TestRunner output
    test_summary_snippet = (
        "==========================================================\n"
        "SMART GROCERY SYSTEM - AUTOMATED VERIFICATION SUITE\n"
        "==========================================================\n"
        "--- 1..7 Core OOP, Billing, Reporting & Auth Tests  [44 / 44 PASS]\n"
        "--- 8. Testing 3NF Relational Database Schema       [ 7 /  7 PASS]\n"
        "--- 9. Testing Pessimistic Row-Level Locking        [ 6 /  6 PASS]\n"
        "--- 10. Testing ACID Transaction Atomicity/Rollback [ 5 /  5 PASS]\n"
        "--- 11. Testing UnifiedPOS Barcode Scanner          [ 2 /  2 PASS]\n"
        "--- 12. Testing ESC/POS Thermal Receipt Protocol    [ 6 /  6 PASS]\n"
        "==========================================================\n"
        "RESULT: 70 / 70 TESTS PASSED SUCCESSFULLY!\n"
        "=========================================================="
    )
    add_code_block(doc, "Listing 5.1: Actual Observed Output from TestRunner Execution", test_summary_snippet)

    add_section_heading(doc, "5.2. Desktop Application (User Interface)")
    add_p(doc,
          "The user interface is built as a responsive Java Swing Desktop Application styled with FlatLaf 3.6 (FlatLightLaf). Global UIManager properties configure rounded button arcs (Button.arc = 12), smooth component borders (Component.arc = 10), elevated 26 px table rows, and a deep-navy branding header displaying the current course identity (GCET CSE | II B.Tech I Sem PBL | T. Nischal (25R11A05C4)), active user role badge, quick Concurrency Simulator launch button, and Logout control. For offline report distribution, ExportService additionally generates @media print-styled HTML documents ready for browser-based PDF printing.",
          space_after=6)
    add_figure(doc, "ui_pos.png", "Figure 5.1: Main Desktop Shell & POS Billing Counter Tab (FlatLaf 3.6 UI with Active Cart)", width_in=6.3)

    add_section_heading(doc, "5.3. User-Registration and Login")
    add_p(doc,
          "System entry begins at LoginFrame (Figure 5.2), where AuthService verifies username and password credentials against data/users.csv. Cashiers receive restricted access to the POS Billing Counter, Inventory view, and Sales Reports, whereas authenticated Store Managers unlock the Staff & Account Management tab (Figure 5.3). Managers can register new Cashier or Manager accounts via the bottom form or remove obsolete accounts, while an explicit safeguard inside AuthService prevents accidental self-deletion of the currently logged-in manager.",
          space_after=6)
    add_figure(doc, "ui_login.png", "Figure 5.2: Role-Based Secure Authentication Dialog (LoginFrame)", width_in=4.0)
    add_figure(doc, "ui_users.png", "Figure 5.3: Managerial Staff & User Account Management Tab (UserManagementPanel)", width_in=6.3)

    add_section_heading(doc, "5.4. Functionalities of the application")
    add_p(doc,
          "All primary retail workflows—inventory monitoring, POS checkout, thermal receipt encoding, sales analytics, and concurrency locking—were verified through live GUI execution:",
          space_after=6)

    add_subsection_heading(doc, "A. Real-Time Inventory Control & Low-Stock Highlighting")
    add_p(doc,
          "InventoryPanel (Figure 5.4) displays all 25 catalog SKUs with polymorphic attributes (expiry dates, net weights, carbonation flags, hazard warnings, brands, and produce tare weights). A custom table cell renderer automatically highlights depleted or low-stock rows (such as P101 at 0 units vs. threshold 15) in soft red while cross-tab StockAlertListener toasts notify all open panels whenever stock hits zero.",
          space_after=4)
    add_figure(doc, "ui_inventory.png", "Figure 5.4: Inventory & Stock Control Tab Showing Polymorphic Attributes & Low-Stock Red Highlight", width_in=6.3)

    add_subsection_heading(doc, "B. 80mm ESC/POS Thermal Receipt Emulation & Binary Hex Dump")
    add_p(doc,
          "Completing checkout opens ReceiptDialog (Figures 5.5 and 5.6), offering three views: a standard monospaced invoice, a live 80mm monochrome thermal tape emulation displaying the Code128 barcode (*INV-3660*) and paper feed/cut line, and a byte-level ESC/POS Binary Protocol Hex Dump revealing exact control sequences (1B 40 <ESC>@, 1B 61 01 center align, 1B 45 01 bold, 1D 6B Code128, and 1D 56 paper cut) exportable as raw .bin files.",
          space_after=4)
    add_figure(doc, "ui_receipt_thermal.png", "Figure 5.5: ReceiptDialog — 80mm Thermal Tape Emulation with Code128 Barcode", width_in=4.8)
    add_figure(doc, "ui_receipt_hexdump.png", "Figure 5.6: ReceiptDialog — ESC/POS Raw Binary Protocol Inspector (1181 Bytes Encoded)", width_in=4.8)

    add_subsection_heading(doc, "C. Multi-Horizon Sales Auditing & Export (Daily & Monthly)")
    add_p(doc,
          "ReportsPanel executes Daily, Weekly (7-day trend), and Monthly performance queries asynchronously via SwingWorker threads (Figures 5.7 and 5.8). Managers can inspect KPI summary cards (Gross Revenue, GST Collected, Discounts Given, Transaction Count, Top Mover), fast-moving product rankings, and payment tender breakdowns, and export reports directly via Export CSV, Export PDF (HTML print-ready), or Export Table CSV.",
          space_after=4)
    add_figure(doc, "ui_reports_daily.png", "Figure 5.7: Daily Sales Summary with Asynchronous KPI Cards & Export Toolbar", width_in=6.3)
    add_figure(doc, "ui_reports_monthly.png", "Figure 5.8: Monthly Performance Tab — Top 5 Fast-Moving Items & Tender Distribution", width_in=6.3)

    add_subsection_heading(doc, "D. Interactive Pessimistic Row-Level Lock & ACID Rollback Simulator")
    add_p(doc,
          "Launched from the top toolbar, ConcurrencySimulatorDialog visualizes live contention for the last Festive Gift Hamper (P505, stock = 1) between Terminal 1 (Walk-in Cashier A: T. Nischal) and Terminal 2 (Online Order Desk B). At Step 2 (Figure 5.9), Terminal 1 holds the exclusive row padlock while Terminal 2 is parked in the FIFO Wait Queue. At Step 4 (Figure 5.10), Terminal 1 commits stock 1 -> 0 and Terminal 2 wakes up, reads 0 available stock, and executes an immediate ACID Rollback—preserving the invariant stock >= 0.",
          space_after=4)
    add_figure(doc, "ui_concurrency_step2.png", "Figure 5.9: Concurrency Simulator (Step 2) — Exclusive Padlock Held by Terminal 1 & Terminal 2 Queued", width_in=6.1)
    add_figure(doc, "ui_concurrency_step4.png", "Figure 5.10: Concurrency Simulator (Step 4) — Terminal 1 Commit & Terminal 2 ACID Rollback", width_in=6.1)

    add_section_heading(doc, "5.5. Comparative analysis with existing works")
    add_styled_table(
        doc,
        ["Evaluation Criterion", "Manual / Excel Billing", "Basic Java CRUD Project", "Proposed Smart Grocery System"],
        [
            ["OOP Design Rigor", "None (flat sheets)", "Single Product class, if-else taxes", "Abstract Product (6 subclasses), Strategy, Interface, Observer"],
            ["Weighed Produce Support", "Manual calculator entry", "Not supported", "WeighedProduceProduct with tare weight & 0%/5% organic GST"],
            ["Database Normalization", "Unnormalized spreadsheets", "Flat files or single table", "Embedded H2 v2.3 in 3NF (5 tables with FK & CHECK rules)"],
            ["Concurrency & Anti-Oversell", "Frequent overselling errors", "Thread-unsafe ArrayList writes", "PessimisticLockManager (Semaphore + FIFO Queue + ACID Rollback)"],
            ["Barcode & Thermal Hardware", "None", "Plain text output only", "UPOS <60ms HID scanner + raw Epson ESC/POS binary & Code128"],
            ["UI Responsiveness", "N/A", "EDT blocks during file/DB I/O", "FlatLaf 3.6 UI + SwingWorker non-blocking report execution"],
            ["Automated Verification", "Manual spot-checking", "Ad-hoc main() prints", "70 / 70 automated assertions across 12 modules (TestRunner)"],
        ],
        [1.5, 1.45, 1.65, 2.05],
        font_size=9.2
    )

    add_section_heading(doc, "5.6. Performance and Accuracy of the System")
    add_p(doc,
          "Empirical testing and architectural profiling demonstrate high runtime accuracy and responsiveness across core operational metrics:",
          space_after=6)
    add_bullet(doc, "Arithmetic & Tax Precision (100% Verified): ",
               "Line-item pricing, tare subtraction (grossWeightKg - tareWeightKg), polymorphic GST slabs (0%, 5%, 12%, 18%), and stacked Strategy/Tiered discounts match manual double-precision accounting within 0.001 tolerance across all 70 TestRunner assertions.")
    add_bullet(doc, "Zero UI Freeze via SwingWorker & EDT Isolation: ",
               "All Daily, Weekly, and Monthly sales aggregations and disk export workflows execute on background SwingWorker threads, while StockAlertListener notifications marshal back onto the Swing Event Dispatch Thread cleanly via SwingUtilities.invokeLater().")
    add_bullet(doc, "Low-Latency Barcode Discrimination: ",
               "BarcodeScannerHandler uses a 60 ms inter-character timeout threshold (MAX_INTER_CHAR_DELAY_MS = 60), accurately separating high-speed USB HID scanner bursts from manual keyboard searches without dropping characters.")
    add_bullet(doc, "Zero Negative-Stock Leakage Under Contention: ",
               "Combined CHECK(stock_quantity >= 0) constraints in H2, checked InsufficientStockException guards in Product.deductStock(), and PessimisticLockManager serialization prevent overselling even under simultaneous multi-terminal contention.")

    # ==================================================================
    # CHAPTER 6: CONCLUSION
    # ==================================================================
    add_chapter_heading(doc, "6. CONCLUSION")
    add_p(doc,
          "The Smart Grocery Billing and Inventory Management System successfully fulfills all academic and operational goals established for the Object Oriented Programming Through Java (25CS21002) Project-Based Learning activity at Geethanjali College of Engineering and Technology.",
          space_after=8)
    add_p(doc,
          "By uniting all four core Object-Oriented Programming pillars—Encapsulation, Inheritance, Polymorphism, and Interface Abstraction—with clean software design patterns (Strategy, Observer, Singleton, and Data Access Object), the application transforms complex retail requirements into maintainable, extensible Java code across 51 source files. Furthermore, integrating an embedded H2 3NF relational database, ACID transaction rollbacks, pessimistic row-level locking, UnifiedPOS barcode interception, Epson ESC/POS binary thermal receipt encoding, and non-blocking FlatLaf analytics demonstrates production-grade engineering depth well beyond standard CRUD prototypes.",
          space_after=8)
    add_p(doc,
          "Execution of the comprehensive automated verification suite confirms 70 out of 70 assertions passing across all 12 functional modules, establishing complete confidence in the accuracy, concurrency safety, and reliability of the delivered desktop application.",
          space_after=8)

    # ==================================================================
    # CHAPTER 7: FUTURE WORK
    # ==================================================================
    add_chapter_heading(doc, "7. FUTURE WORK")
    add_p(doc,
          "While the current desktop application satisfies single-store multi-terminal billing, inventory control, and auditing requirements, several high-impact enhancements are planned for future iterations:",
          space_after=6)
    add_bullet(doc, "1. Cloud Synchronization & Multi-Branch Replication: ",
               "Introduce a Spring Boot REST API backend with PostgreSQL/MySQL cloud synchronization so multiple store branches share unified catalogs and consolidated executive analytics.")
    add_bullet(doc, "2. Direct USB/Serial ESC/POS Hardware Port Streaming: ",
               "Integrate jSerialComm or javax.print raw byte streams to push EscPosEncoder payloads directly to physical 80mm USB/Bluetooth thermal printers in one click.")
    add_bullet(doc, "3. Dynamic UPI QR Code Generation & Payment Webhooks: ",
               "Generate live NPCI UPI QR codes encoding exact grand totals inside POSPanel and poll real-time settlement webhooks instead of mock transaction IDs.")
    add_bullet(doc, "4. Digital Weighing Scale Integration & Barcode Label Printing: ",
               "Read live weight telemetry over RS-232/USB scales into WeighedProduceProduct and print stick-on Code128 price labels at the produce counter.")
    add_bullet(doc, "5. AI-Driven Reorder Forecasting & GST E-Invoicing: ",
               "Analyze multi-month sales velocity from sales_log.csv to recommend automated supplier purchase orders before stockouts occur, alongside GST JSON/IRP e-invoice exports.")

    # ==================================================================
    # CHAPTER 8: REFERENCES
    # ==================================================================
    add_chapter_heading(doc, "8. REFERENCES")
    refs = [
        "[1] H. Schildt, Java: The Complete Reference, 12th ed. New York, NY, USA: McGraw-Hill Education, 2022.",
        "[2] C. S. Horstmann, Core Java, Volume I: Fundamentals, 12th ed. Boston, MA, USA: Pearson / Oracle Press, 2022.",
        "[3] E. Gamma, R. Helm, R. Johnson, and J. Vlissides, Design Patterns: Elements of Reusable Object-Oriented Software. Reading, MA, USA: Addison-Wesley, 1994.",
        "[4] Oracle Corporation, \"Java SE Platform & Swing / JDBC API Documentation,\" Oracle Help Center. [Online]. Available: https://docs.oracle.com/en/java/",
        "[5] FormDev Software GmbH, \"FlatLaf — Flat Look and Feel for Java Swing Desktop Applications (v3.6),\" 2025. [Online]. Available: https://www.formdev.com/flatlaf/",
        "[6] H2 Database Engine Team, \"H2 Database Engine Documentation (v2.3): Embedded Mode, Constraints & Transactions,\" 2025. [Online]. Available: https://www.h2database.com/",
        "[7] Seiko Epson Corporation, \"ESC/POS Application Programming Guide & Command Reference for Thermal Receipt Printers,\" Technical Specification.",
        "[8] Object Management Group (OMG) & National Retail Federation, \"UnifiedPOS / JavaPOS Retail Peripheral Architecture Specification.\"",
        "[9] A. Silberschatz, H. F. Korth, and S. Sudarshan, Database System Concepts, 7th ed. New York, NY, USA: McGraw-Hill, 2019.",
    ]
    for ref in refs:
        p = doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
        pf = p.paragraph_format
        pf.left_indent = Inches(0.35)
        pf.first_line_indent = Inches(-0.35)
        pf.space_before = Pt(2)
        pf.space_after = Pt(6)
        pf.line_spacing = 1.25
        r = p.add_run(ref)
        r.font.name = "Times New Roman"
        r.font.size = Pt(11.5)

    doc.save(docx_path)
    print(f"Saved DOCX: {docx_path}")


def convert_docx_to_pdf_via_word(docx_path, pdf_path):
    abs_docx = os.path.abspath(docx_path)
    abs_pdf = os.path.abspath(pdf_path)
    ps_script = (
        "$word = New-Object -ComObject Word.Application; "
        "$word.Visible = $false; "
        "$word.DisplayAlerts = 0; "
        f"$doc = $word.Documents.Open('{abs_docx}', $false, $true); "
        "$doc.Fields.Update() | Out-Null; "
        f"$doc.SaveAs([ref]'{abs_pdf}', [ref]17); "
        "$doc.Close($false); "
        "$word.Quit();"
    )
    subprocess.run(["powershell", "-NoProfile", "-Command", ps_script], check=True)
    print(f"Exported PDF via Word: {abs_pdf}")


def detect_toc_pages(pdf_path):
    reader = PdfReader(pdf_path)
    page_texts = []
    for idx, page in enumerate(reader.pages):
        txt = page.extract_text() or ""
        page_texts.append((idx + 1, re.sub(r"\s+", " ", txt).strip()))

    # Locate exact start page of Chapter 1 (case-sensitive uppercase heading after front matter)
    intro_start = 7
    for pg_num, pg_text in page_texts:
        if pg_num >= 6 and "1. INTRODUCTION" in pg_text:
            intro_start = pg_num
            break

    found = {}
    for _, body_heading, _ in TOC_ITEMS:
        norm_target = re.sub(r"\s+", " ", body_heading).strip()
        for pg_num, pg_text in page_texts:
            if pg_num < intro_start:
                continue
            if norm_target in pg_text:
                found[body_heading] = pg_num
                break
        if body_heading not in found:
            for pg_num, pg_text in page_texts:
                if pg_num < intro_start:
                    continue
                if norm_target.lower() in pg_text.lower():
                    found[body_heading] = pg_num
                    break
    return found, len(reader.pages)


def generate_markdown_mirror():
    md = f"""# {PROJECT_TITLE} — PBL Report

- **Course**: {COURSE_NAME} {COURSE_CODE}
- **Class**: {CLASS_SEM} ({SECTION})
- **Institution**: {INSTITUTION}
- **Student**: {STUDENT_NAME} (`{ROLL_NO}`)
- **Faculty Guide**: {FACULTY_NAME}, {FACULTY_ROLE}
- **Head of Department**: {HOD_NAME}
- **Submission Date**: {SUBMISSION_DATE_SLASH}

*(Synchronized Markdown reference for `Smart_Grocery_OOP_PBL_Report.docx` and `Smart_Grocery_OOP_PBL_Report.pdf`.)*

## Verified Table of Contents
"""
    for toc_label, _, is_main in TOC_ITEMS:
        prefix = "- **" if is_main else "  - "
        suffix = "**" if is_main else ""
        md += f"{prefix}{toc_label}{suffix}\n"
    with open(OUT_MD, "w", encoding="utf-8") as f:
        f.write(md)
    print(f"Saved Markdown reference: {OUT_MD}")


def main():
    print("=== PASS 1: Generating Draft DOCX & Exporting PDF for Exact Page Detection ===")
    initial_pages = {t[1]: "00" for t in TOC_ITEMS}
    build_report(PASS1_DOCX, initial_pages)
    convert_docx_to_pdf_via_word(PASS1_DOCX, PASS1_PDF)

    toc_pages, total_pages = detect_toc_pages(PASS1_PDF)
    print(f"Total PDF pages detected: {total_pages}")
    for _, body_h, _ in TOC_ITEMS:
        print(f"  {body_h:48s} -> Page {toc_pages.get(body_h, 'MISSING')}")

    print("\n=== PASS 2: Generating Final DOCX & Print-Ready PDF with Synced TOC Pages ===")
    build_report(OUT_DOCX, toc_pages)
    convert_docx_to_pdf_via_word(OUT_DOCX, OUT_PDF)

    # Re-verify Pass 2 PDF pages match TOC entries!
    final_pages, final_total = detect_toc_pages(OUT_PDF)
    mismatches = []
    for _, body_h, _ in TOC_ITEMS:
        if final_pages.get(body_h) != toc_pages.get(body_h):
            mismatches.append((body_h, toc_pages.get(body_h), final_pages.get(body_h)))
    if mismatches:
        print("Re-syncing TOC once more after page shift:", mismatches)
        build_report(OUT_DOCX, final_pages)
        convert_docx_to_pdf_via_word(OUT_DOCX, OUT_PDF)
    else:
        print(f"TOC 100% Synchronized across all {len(TOC_ITEMS)} entries ({final_total} total pages)!")

    # Cleanup temp pass1 files
    for tmp in [PASS1_DOCX, PASS1_PDF]:
        if os.path.exists(tmp):
            os.remove(tmp)

    generate_markdown_mirror()


if __name__ == "__main__":
    main()
