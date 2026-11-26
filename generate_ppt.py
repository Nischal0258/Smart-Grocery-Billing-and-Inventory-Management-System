"""
Smart Grocery Billing and Inventory Management System — PBL Presentation Generator
Generates a 53-slide Light Academic PowerPoint presentation blending the faculty's
mandatory PBL template with complete technical coverage (OOP pillars, Java APIs,
Design Patterns, H2 3NF RDBMS, Pessimistic Locking, Hardware Protocols, UML Diagrams,
Live UI Screenshots, and 70/70 Automated Verification Results).
"""

import os
from PIL import Image
from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN, MSO_ANCHOR
from pptx.enum.shapes import MSO_SHAPE

# ==============================================================================
# PATHS & METADATA
# ==============================================================================
BASE_DIR = r"c:\Users\Dell\Desktop\PBL"
ASSETS_DIR = os.path.join(BASE_DIR, "docs", "report_assets")
OUT_PPTX = os.path.join(BASE_DIR, "Smart_Grocery_PBL_Presentation.pptx")

# ==============================================================================
# LIGHT ACADEMIC COLOR PALETTE (High contrast, clean classroom projector theme)
# ==============================================================================
WHITE = RGBColor(0xFF, 0xFF, 0xFF)
BG_LIGHT = RGBColor(0xF8, 0xFA, 0xFC)       # Soft academic off-white
NAVY = RGBColor(0x1E, 0x3A, 0x8A)           # Primary GCET Academic Royal Navy
NAVY_DARK = RGBColor(0x0F, 0x23, 0x57)      # Deep navy for emphasis
TEAL = RGBColor(0x0F, 0x76, 0x6E)           # Academic Teal secondary accent
GOLD = RGBColor(0xB4, 0x53, 0x09)           # Warm academic amber/gold
TEXT_DARK = RGBColor(0x1E, 0x29, 0x3B)      # Primary dark slate text
TEXT_MUTED = RGBColor(0x47, 0x55, 0x69)     # Muted slate captions
BORDER_GRAY = RGBColor(0xCB, 0xD5, 0xE1)    # Crisp card border
DIVIDER_GRAY = RGBColor(0xE2, 0xE8, 0xF0)   # Subtle divider line

# Code block (Light IDE style)
CODE_BG = RGBColor(0xF1, 0xF5, 0xF9)
CODE_HEADER_BG = RGBColor(0xE2, 0xE8, 0xF0)
CODE_TEXT = RGBColor(0x0F, 0x17, 0x2A)

# Semantic cards
PRO_BG = RGBColor(0xEC, 0xFD, 0xF5)
PRO_BORDER = RGBColor(0x10, 0xB9, 0x81)
PRO_TITLE = RGBColor(0x06, 0x5F, 0x46)

CON_BG = RGBColor(0xFE, 0xF2, 0xF2)
CON_BORDER = RGBColor(0xEF, 0x44, 0x44)
CON_TITLE = RGBColor(0x99, 0x1B, 0x1B)

OUT_BG = RGBColor(0xEF, 0xF6, 0xFF)
OUT_BORDER = RGBColor(0x3B, 0x82, 0xF6)
OUT_TITLE = RGBColor(0x1E, 0x40, 0xAF)

BADGE_BG = RGBColor(0xDB, 0xEA, 0xFE)

FONT_MAIN = "Calibri"
FONT_CODE = "Consolas"

TOTAL_SLIDES = 53


def img_path(name):
    path = os.path.join(ASSETS_DIR, name)
    if not os.path.exists(path):
        raise FileNotFoundError(f"Missing required asset: {path}")
    return path


def new_presentation():
    prs = Presentation()
    prs.slide_width = Inches(13.333)
    prs.slide_height = Inches(7.5)
    return prs


def set_bg(slide, color=BG_LIGHT):
    bg = slide.background
    fill = bg.fill
    fill.solid()
    fill.fore_color.rgb = color


def add_rect(slide, x, y, w, h, fill_color=WHITE, border_color=None, border_pt=1.0, rounded=False):
    shape_type = MSO_SHAPE.ROUNDED_RECTANGLE if rounded else MSO_SHAPE.RECTANGLE
    shape = slide.shapes.add_shape(shape_type, Inches(x), Inches(y), Inches(w), Inches(h))
    if rounded:
        shape.adjustments[0] = 0.04
    if fill_color is not None:
        shape.fill.solid()
        shape.fill.fore_color.rgb = fill_color
    else:
        shape.fill.background()
    if border_color is not None:
        shape.line.color.rgb = border_color
        shape.line.width = Pt(border_pt)
    else:
        shape.line.fill.background()
    return shape


def add_textbox(slide, x, y, w, h, text="", font_size=14, bold=False, italic=False,
                color=TEXT_DARK, align=PP_ALIGN.LEFT, font_name=FONT_MAIN,
                valign=MSO_ANCHOR.TOP, line_spacing=1.15):
    tb = slide.shapes.add_textbox(Inches(x), Inches(y), Inches(w), Inches(h))
    tf = tb.text_frame
    tf.word_wrap = True
    tf.vertical_anchor = valign
    tf.margin_left = Inches(0.06)
    tf.margin_right = Inches(0.06)
    tf.margin_top = Inches(0.04)
    tf.margin_bottom = Inches(0.04)
    if text:
        p = tf.paragraphs[0]
        p.alignment = align
        p.line_spacing = line_spacing
        run = p.add_run()
        run.text = text
        run.font.name = font_name
        run.font.size = Pt(font_size)
        run.font.bold = bold
        run.font.italic = italic
        run.font.color.rgb = color
    return tb


def add_bullets(slide, x, y, w, h, items, font_size=13.5, color=TEXT_DARK,
                bullet_char="• ", space_after=6, line_spacing=1.15):
    tb = slide.shapes.add_textbox(Inches(x), Inches(y), Inches(w), Inches(h))
    tf = tb.text_frame
    tf.word_wrap = True
    tf.margin_left = Inches(0.06)
    tf.margin_right = Inches(0.06)
    tf.margin_top = Inches(0.04)
    tf.margin_bottom = Inches(0.04)

    for idx, item in enumerate(items):
        p = tf.paragraphs[0] if idx == 0 else tf.add_paragraph()
        p.space_after = Pt(space_after)
        p.line_spacing = line_spacing
        if isinstance(item, tuple):
            lead, body = item
            r0 = p.add_run()
            r0.text = bullet_char + lead
            r0.font.name = FONT_MAIN
            r0.font.size = Pt(font_size)
            r0.font.bold = True
            r0.font.color.rgb = NAVY_DARK

            r1 = p.add_run()
            r1.text = body
            r1.font.name = FONT_MAIN
            r1.font.size = Pt(font_size)
            r1.font.bold = False
            r1.font.color.rgb = color
        else:
            r0 = p.add_run()
            r0.text = bullet_char + item
            r0.font.name = FONT_MAIN
            r0.font.size = Pt(font_size)
            r0.font.color.rgb = color
    return tb


def add_code_card(slide, x, y, w, h, header_label, code_text, font_size=10.5):
    # Outer card
    add_rect(slide, x, y, w, h, fill_color=CODE_BG, border_color=BORDER_GRAY, border_pt=1.0, rounded=False)
    # Header strip
    add_rect(slide, x, y, w, 0.34, fill_color=CODE_HEADER_BG, border_color=BORDER_GRAY, border_pt=0.75)
    add_textbox(slide, x + 0.12, y + 0.03, w - 0.24, 0.28, text=header_label,
                font_size=10.5, bold=True, color=NAVY, font_name=FONT_CODE, valign=MSO_ANCHOR.MIDDLE)

    # Auto-fit code font_size so long snippets never overflow the card height
    clean_code = code_text.strip("\n")
    lines = clean_code.split("\n")
    avail_h_pt = (h - 0.48) * 72.0
    avail_w_pt = (w - 0.32) * 72.0
    fs = font_size
    while fs > 7.5:
        chars_per_line = max(20, int(avail_w_pt / (fs * 0.56)))
        total_visual_lines = sum(max(1, (len(ln) + chars_per_line - 1) // chars_per_line) for ln in lines)
        needed_h_pt = total_visual_lines * (fs * 1.24)
        if needed_h_pt <= avail_h_pt:
            break
        fs -= 0.5

    # Code body
    add_textbox(slide, x + 0.12, y + 0.38, w - 0.24, h - 0.44, text=clean_code,
                font_size=fs, bold=False, color=CODE_TEXT, font_name=FONT_CODE,
                line_spacing=1.10)


def add_image_framed(slide, filename, x, y, w, h, caption=None):
    path = img_path(filename)
    # Card frame
    add_rect(slide, x, y, w, h, fill_color=WHITE, border_color=BORDER_GRAY, border_pt=1.0)
    pad = 0.10
    cap_h = 0.32 if caption else 0.0
    avail_w = w - 2 * pad
    avail_h = h - 2 * pad - cap_h

    with Image.open(path) as im:
        iw, ih = im.size
    ratio = iw / ih
    box_ratio = avail_w / avail_h

    if ratio > box_ratio:
        disp_w = avail_w
        disp_h = avail_w / ratio
    else:
        disp_h = avail_h
        disp_w = avail_h * ratio

    px = x + pad + (avail_w - disp_w) / 2.0
    py = y + pad + (avail_h - disp_h) / 2.0
    slide.shapes.add_picture(path, Inches(px), Inches(py), width=Inches(disp_w), height=Inches(disp_h))

    if caption:
        add_textbox(slide, x + 0.08, y + h - cap_h - 0.02, w - 0.16, cap_h,
                    text=caption, font_size=10.5, italic=True, color=TEXT_MUTED,
                    align=PP_ALIGN.CENTER, valign=MSO_ANCHOR.MIDDLE)


def add_chrome(slide, slide_num, section_tag, title_text, subtitle_text=None):
    set_bg(slide, BG_LIGHT)
    # Top navy bar
    add_rect(slide, 0, 0, 13.333, 0.08, fill_color=NAVY)
    # White header area
    add_rect(slide, 0, 0.08, 13.333, 0.92, fill_color=WHITE)
    # Divider below header
    add_rect(slide, 0.55, 1.00, 12.23, 0.02, fill_color=DIVIDER_GRAY)

    # Clean Main Title only (no section pill, no top subtitle, no footer/page numbers)
    add_textbox(slide, 0.55, 0.16, 12.23, 0.76, text=title_text,
                font_size=22, bold=True, color=NAVY_DARK, valign=MSO_ANCHOR.MIDDLE)


def blank_slide(prs):
    return prs.slides.add_slide(prs.slide_layouts[6])


# ==============================================================================
# SLIDE BUILDERS FOR REPEATING FACULTY TEMPLATE SECTIONS
# ==============================================================================
def build_title_slide(prs):
    slide = blank_slide(prs)
    set_bg(slide, WHITE)

    # Top & bottom academic border strips
    add_rect(slide, 0, 0, 13.333, 0.18, fill_color=NAVY)
    add_rect(slide, 0, 0.18, 13.333, 0.05, fill_color=GOLD)
    add_rect(slide, 0, 7.32, 13.333, 0.18, fill_color=NAVY)

    # GCET Logo centered
    logo = img_path("gcet_logo.jpeg")
    with Image.open(logo) as im:
        lw, lh = im.size
    disp_h = 1.25
    disp_w = disp_h * (lw / lh)
    slide.shapes.add_picture(logo, Inches((13.333 - disp_w) / 2), Inches(0.75),
                             width=Inches(disp_w), height=Inches(disp_h))

    add_textbox(slide, 0.8, 2.15, 11.73, 0.45,
                text="GEETHANJALI COLLEGE OF ENGINEERING AND TECHNOLOGY (UGC AUTONOMOUS)",
                font_size=16.5, bold=True, color=NAVY, align=PP_ALIGN.CENTER)

    # Main Project Title Card
    add_rect(slide, 0.95, 2.90, 11.43, 1.65, fill_color=BG_LIGHT, border_color=NAVY, border_pt=1.75, rounded=True)
    add_textbox(slide, 1.15, 3.04, 11.03, 0.34, text="PROJECT TITLE",
                font_size=11.5, bold=True, color=TEAL, align=PP_ALIGN.CENTER)
    add_textbox(slide, 1.15, 3.40, 11.03, 1.00,
                text="SMART GROCERY BILLING AND INVENTORY MANAGEMENT SYSTEM",
                font_size=26, bold=True, color=NAVY_DARK, align=PP_ALIGN.CENTER, valign=MSO_ANCHOR.MIDDLE)

    # Faculty Template Required Table: TEAM No | NAME | ROLLNO
    table_shape = slide.shapes.add_table(2, 3, Inches(1.55), Inches(5.00), Inches(10.23), Inches(1.15))
    table = table_shape.table
    table.columns[0].width = Inches(2.50)
    table.columns[1].width = Inches(4.73)
    table.columns[2].width = Inches(3.00)

    headers = ["TEAM NO", "STUDENT NAME", "ROLL NO"]
    values = ["25", "THOTAKADI NISCHAL", "25R11A05C4"]
    for col_idx in range(3):
        c0 = table.cell(0, col_idx)
        c0.fill.solid()
        c0.fill.fore_color.rgb = NAVY
        c0.vertical_anchor = MSO_ANCHOR.MIDDLE
        p0 = c0.text_frame.paragraphs[0]
        p0.alignment = PP_ALIGN.CENTER
        r0 = p0.add_run()
        r0.text = headers[col_idx]
        r0.font.name = FONT_MAIN
        r0.font.size = Pt(12.5)
        r0.font.bold = True
        r0.font.color.rgb = WHITE

        c1 = table.cell(1, col_idx)
        c1.fill.solid()
        c1.fill.fore_color.rgb = WHITE
        c1.vertical_anchor = MSO_ANCHOR.MIDDLE
        p1 = c1.text_frame.paragraphs[0]
        p1.alignment = PP_ALIGN.CENTER
        r1 = p1.add_run()
        r1.text = values[col_idx]
        r1.font.name = FONT_MAIN
        r1.font.size = Pt(15)
        r1.font.bold = True
        r1.font.color.rgb = NAVY_DARK


def build_abstract_slide(prs):
    slide = blank_slide(prs)
    add_chrome(slide, 2, "Faculty Template: Abstract", "ABSTRACT", "Project Motivation & High-Level Summary")

    add_rect(slide, 0.55, 1.22, 12.23, 3.25, fill_color=WHITE, border_color=NAVY, border_pt=1.25, rounded=True)
    add_rect(slide, 0.55, 1.22, 0.12, 3.25, fill_color=NAVY)
    add_textbox(slide, 0.85, 1.35, 11.65, 0.36, text="PROJECT ABSTRACT", font_size=14, bold=True, color=NAVY)

    abstract_p1 = (
        "Retail grocery operations frequently face operational bottlenecks that degrade customer experience and "
        "erode profit margins: slow checkout queues, manual calculation mistakes in pricing, statutory GST slabs, "
        "and discounts, unrecorded stock depletion leading to overselling or expired goods, and lack of real-time "
        "sales auditing for store managers."
    )
    abstract_p2 = (
        "The Smart Grocery Billing and Inventory Management System is a desktop application engineered in Java "
        "using Object-Oriented Programming (OOP) principles. It unifies a high-speed Point-of-Sale (POS) billing "
        "counter, synchronous real-time inventory control, 6 specialized product category classes, 6 polymorphic "
        "discount strategies, multi-channel tender processing (Cash, UPI, Card), Observer-based cross-tab stock "
        "alerts, multi-horizon reporting with CSV/HTML-to-PDF export, embedded H2 3NF relational ACID transactions, "
        "pessimistic row-level locking, and retail hardware integration (UPOS Barcode & ESC/POS Thermal Printing)."
    )
    add_textbox(slide, 0.85, 1.75, 11.65, 1.05, text=abstract_p1, font_size=14, color=TEXT_DARK, line_spacing=1.25)
    add_textbox(slide, 0.85, 2.82, 11.65, 1.50, text=abstract_p2, font_size=14, color=TEXT_DARK, line_spacing=1.25)

    # 4 Key Metric Cards at Bottom
    cards = [
        ("50 Java Files", "Clean 8-package layered architecture (model, discount, payment, dao, database, service, hardware, ui)", NAVY),
        ("6 OOP Categories", "Perishable, Packaged, Beverage, Household, Personal Care & Weighed Produce (0%–18% GST)", TEAL),
        ("Dual Persistence", "Portable CSV Repositories + Embedded H2 3NF RDBMS with ACID & Pessimistic Locking", GOLD),
        ("70 / 70 Tests", "100% pass rate verified by automated TestRunner across 12 functional & hardware suites", PRO_TITLE),
    ]
    cw = 2.88
    gap = 0.23
    for i, (head, desc, col) in enumerate(cards):
        cx = 0.55 + i * (cw + gap)
        add_rect(slide, cx, 4.72, cw, 2.05, fill_color=WHITE, border_color=BORDER_GRAY, border_pt=1.0, rounded=True)
        add_rect(slide, cx, 4.72, cw, 0.08, fill_color=col)
        add_textbox(slide, cx + 0.14, 4.90, cw - 0.28, 0.42, text=head, font_size=17, bold=True, color=col)
        add_textbox(slide, cx + 0.14, 5.36, cw - 0.28, 1.25, text=desc, font_size=12, color=TEXT_MUTED, line_spacing=1.2)


def build_description_problem_slide(prs):
    slide = blank_slide(prs)
    add_chrome(slide, 3, "Faculty Template: Description", "DESCRIPTION — PROBLEM STATEMENT, SOLUTION & TECH STACK")

    # Left Card: Problem Statement
    add_rect(slide, 0.55, 1.18, 5.95, 3.65, fill_color=CON_BG, border_color=CON_BORDER, border_pt=1.0, rounded=True)
    add_textbox(slide, 0.75, 1.28, 5.55, 0.38, text="EXISTING CHALLENGES (PROBLEM STATEMENT)",
                font_size=13.5, bold=True, color=CON_TITLE)
    add_bullets(slide, 0.75, 1.72, 5.55, 3.00, [
        ("Slow Manual Checkout: ", "Manual item lookup and price entry cause long queues at peak hours."),
        ("Tax & Discount Errors: ", "Hardcoded or mental math fails across 0%, 5%, 12%, 18% GST slabs and promo rules."),
        ("Inventory Corruption: ", "Concurrent cashiers billing the last stock unit risk negative stock or overselling."),
        ("Missing Audit Trail: ", "No automated Daily/Weekly/Monthly KPI summaries, receipts, or low-stock alerts."),
    ], font_size=12.5, space_after=8)

    # Right Card: Proposed Solution
    add_rect(slide, 6.83, 1.18, 5.95, 3.65, fill_color=PRO_BG, border_color=PRO_BORDER, border_pt=1.0, rounded=True)
    add_textbox(slide, 7.03, 1.28, 5.55, 0.38, text="PROPOSED SYSTEM (KEY CAPABILITIES)",
                font_size=13.5, bold=True, color=PRO_TITLE)
    add_bullets(slide, 7.03, 1.72, 5.55, 3.00, [
        ("Fast POS + Barcode Wedge: ", "Live search & <60ms USB HID scanner burst interception with instant GST totals."),
        ("Polymorphic Tax & Discounts: ", "Dynamic dispatch across 6 Product subclasses and 6 Strategy discount policies."),
        ("ACID & Pessimistic Locking: ", "H2 3NF transactions + Semaphore wait queue eliminate concurrent overselling."),
        ("Real-Time Alerts & Reports: ", "Cross-tab Observer toasts, 80mm ESC/POS receipts, and CSV/HTML-PDF exports."),
    ], font_size=12.5, space_after=8)

    # Bottom Card: Technology Stack
    add_rect(slide, 0.55, 5.02, 12.23, 1.80, fill_color=WHITE, border_color=NAVY, border_pt=1.0, rounded=True)
    add_textbox(slide, 0.75, 5.10, 11.83, 0.34, text="TECHNOLOGY STACK & RUNTIME LIBRARIES",
                font_size=13, bold=True, color=NAVY)
    stack_items = [
        ("Language & Core: ", "Java SE (OOP, Generics, Streams, java.time, AWT/Swing, JDBC, Concurrency)"),
        ("Desktop UI Theme: ", "Java Swing + FlatLaf v3.6 (flatlaf.jar) for modern rounded cards & non-blocking SwingWorker"),
        ("Persistence & DB: ", "CSV DAOs (data/*.csv) + Embedded H2 Database v2.3 (h2.jar) in 3rd Normal Form (3NF)"),
        ("Hardware & Output: ", "UPOS Keystroke Wedge, Epson ESC/POS Binary Protocol, Graphics2D Code128, PrinterJob"),
    ]
    add_bullets(slide, 0.75, 5.46, 11.83, 1.30, stack_items, font_size=12, space_after=4)


def build_description_arch_slide(prs):
    slide = blank_slide(prs)
    add_chrome(slide, 4, "Faculty Template: Description", "DESCRIPTION — LAYERED SYSTEM ARCHITECTURE")

    add_image_framed(slide, "diag_architecture.png", 0.55, 1.18, 7.45, 5.65,
                     caption="Figure 1: Layered Architecture (UI → Service → DAO / H2 Database → Hardware & File System)")

    add_rect(slide, 8.20, 1.18, 4.58, 5.65, fill_color=WHITE, border_color=BORDER_GRAY, border_pt=1.0, rounded=True)
    add_textbox(slide, 8.38, 1.30, 4.22, 0.38, text="ARCHITECTURAL LAYERS", font_size=14, bold=True, color=NAVY)
    add_bullets(slide, 8.38, 1.75, 4.22, 4.95, [
        ("1. Presentation Layer (ui): ", "FlatLaf Swing panels (POS, Inventory, Reports, Users, ReceiptDialog, ConcurrencySimulator) running safely on EDT via SwingWorker."),
        ("2. Business Service Layer (service): ", "BillingService (Facade), InventoryService (Observer subject), AuthService (RBAC), ReportService, AlertService, ExportService."),
        ("3. Domain & Rules (model, discount, payment): ", "Abstract Product + 6 subclasses, Bill state machine, 6 DiscountPolicy strategies, Payable payment contract."),
        ("4. Persistence & Locking (dao, database): ", "CSV DAOs for portable storage + H2 3NF DatabaseManager (ACID) & PessimisticLockManager."),
        ("5. Retail Hardware (hardware): ", "BarcodeScannerHandler (AWTEventListener) & EscPosEncoder (binary thermal printer stream)."),
    ], font_size=12, space_after=8)


def build_concepts_toc_slide(prs, concepts_list):
    slide = blank_slide(prs)
    add_chrome(slide, 5, "Faculty Template: Concepts Index", "CONCEPTS — NUMBERED LIST OF CONCEPTS USED IN PBL",
               "Agenda & Topic Index (Each Concept Detailed in Dedicated Slides)")

    # Split 14 concepts cleanly into two numbered columns (1-7 left, 8-14 right)
    left = concepts_list[:7]
    right = concepts_list[7:]

    for col_idx, group in enumerate([left, right]):
        cx = 0.55 + col_idx * 6.22
        add_rect(slide, cx, 1.18, 6.00, 5.65, fill_color=WHITE, border_color=BORDER_GRAY, border_pt=1.0, rounded=True)
        header_txt = "CORE OOP & JAVA LANGUAGE CONCEPTS (1 – 7)" if col_idx == 0 else "PATTERNS, PERSISTENCE, CONCURRENCY & HARDWARE (8 – 14)"
        add_rect(slide, cx, 1.18, 6.00, 0.40, fill_color=NAVY if col_idx == 0 else TEAL)
        add_textbox(slide, cx + 0.14, 1.21, 5.72, 0.34, text=header_txt,
                    font_size=11.5, bold=True, color=WHITE, valign=MSO_ANCHOR.MIDDLE)

        for row_idx, c in enumerate(group):
            ry = 1.70 + row_idx * 0.72
            # Number badge
            add_rect(slide, cx + 0.16, ry + 0.04, 0.44, 0.44, fill_color=BADGE_BG, rounded=True)
            add_textbox(slide, cx + 0.16, ry + 0.04, 0.44, 0.44, text=str(c["num"]),
                        font_size=13, bold=True, color=NAVY_DARK, align=PP_ALIGN.CENTER, valign=MSO_ANCHOR.MIDDLE)
            # Title & where used
            add_textbox(slide, cx + 0.70, ry, 5.15, 0.28, text=c["title"],
                        font_size=12.5, bold=True, color=TEXT_DARK)
            add_textbox(slide, cx + 0.70, ry + 0.27, 5.15, 0.26, text=f"Used in: {c['where']}",
                        font_size=10.5, color=TEXT_MUTED)


def build_concept_about_slide(prs, slide_num, c):
    slide = blank_slide(prs)
    add_chrome(slide, slide_num, f"Concept {c['num']} of 14",
               f"{c['num']}. {c['title'].upper()} — ABOUT TOPIC, SYNTAX & PROS/CONS",
               f"Applied in: {c['where']}")

    # Top Left: About Topic
    add_rect(slide, 0.55, 1.18, 6.45, 2.70, fill_color=WHITE, border_color=NAVY, border_pt=1.0, rounded=True)
    add_textbox(slide, 0.72, 1.26, 6.10, 0.32, text="ABOUT THE TOPIC", font_size=12.5, bold=True, color=NAVY)
    add_bullets(slide, 0.72, 1.62, 6.10, 2.15, c["about"], font_size=12.5, space_after=6)

    # Top Right: Syntax
    add_code_card(slide, 7.18, 1.18, 5.60, 2.70, "GENERAL JAVA SYNTAX", c["syntax"], font_size=10.5)

    # Bottom Left: Advantages
    add_rect(slide, 0.55, 4.06, 5.95, 2.76, fill_color=PRO_BG, border_color=PRO_BORDER, border_pt=1.0, rounded=True)
    add_textbox(slide, 0.72, 4.14, 5.60, 0.34, text="ADVANTAGES", font_size=12.5, bold=True, color=PRO_TITLE)
    add_bullets(slide, 0.72, 4.52, 5.60, 2.20, c["pros"], font_size=12, space_after=6)

    # Bottom Right: Disadvantages / Considerations
    add_rect(slide, 6.83, 4.06, 5.95, 2.76, fill_color=CON_BG, border_color=CON_BORDER, border_pt=1.0, rounded=True)
    add_textbox(slide, 7.00, 4.14, 5.60, 0.34, text="DISADVANTAGES / TRADE-OFFS", font_size=12.5, bold=True, color=CON_TITLE)
    add_bullets(slide, 7.00, 4.52, 5.60, 2.20, c["cons"], font_size=12, space_after=6)


def build_concept_program_slide(prs, slide_num, c):
    slide = blank_slide(prs)
    add_chrome(slide, slide_num, f"Concept {c['num']} of 14",
               f"{c['num']}. {c['title'].upper()} — PBL PROGRAM & OUTPUT",
               f"Source File: {c['source_file']}")

    # Left: Actual PBL Code Snippet
    add_code_card(slide, 0.55, 1.18, 7.55, 5.64, f"PROGRAM ON TOPIC  •  {c['source_file']}",
                  c["program"], font_size=10.0)

    # Right Top: How It Works in Our PBL
    add_rect(slide, 8.28, 1.18, 4.50, 2.50, fill_color=WHITE, border_color=BORDER_GRAY, border_pt=1.0, rounded=True)
    add_textbox(slide, 8.44, 1.26, 4.18, 0.32, text="ROLE IN SMART GROCERY PBL", font_size=12.5, bold=True, color=TEAL)
    add_bullets(slide, 8.44, 1.62, 4.18, 1.98, c["role"], font_size=12, space_after=6)

    # Right Bottom: Observed Output
    add_rect(slide, 8.28, 3.84, 4.50, 2.98, fill_color=OUT_BG, border_color=OUT_BORDER, border_pt=1.2, rounded=True)
    add_textbox(slide, 8.44, 3.92, 4.18, 0.32, text="OBSERVED OUTPUT / VERIFICATION", font_size=12.5, bold=True, color=OUT_TITLE)
    add_textbox(slide, 8.44, 4.28, 4.18, 2.44, text=c["output"].strip("\n"),
                font_size=10.5, color=CODE_TEXT, font_name=FONT_CODE, line_spacing=1.15)


def build_modules_toc_slide(prs, modules_all):
    slide = blank_slide(prs)
    add_chrome(slide, 34, "Faculty Template: Modules Index", "MODULES — NUMBERED LIST OF SYSTEM MODULES",
               "9 Packages / Modules Powering the Smart Grocery System")

    for idx, (num, pkg, name, desc, is_main) in enumerate(modules_all):
        col = 0 if idx < 5 else 1
        row = idx if idx < 5 else idx - 5
        cx = 0.55 + col * 6.22
        cy = 1.22 + row * 1.12

        border_c = NAVY if is_main else BORDER_GRAY
        add_rect(slide, cx, cy, 6.00, 0.98, fill_color=WHITE, border_color=border_c, border_pt=1.2 if is_main else 0.8, rounded=True)
        add_rect(slide, cx + 0.14, cy + 0.22, 0.50, 0.50, fill_color=NAVY if is_main else TEAL, rounded=True)
        add_textbox(slide, cx + 0.14, cy + 0.22, 0.50, 0.50, text=str(num),
                    font_size=14, bold=True, color=WHITE, align=PP_ALIGN.CENTER, valign=MSO_ANCHOR.MIDDLE)

        badge = "  [MAIN MODULE]" if is_main else "  [SUPPORTING]"
        add_textbox(slide, cx + 0.74, cy + 0.10, 5.14, 0.30, text=f"{name} ({pkg}){badge}",
                    font_size=12, bold=True, color=NAVY_DARK if is_main else TEAL)
        add_textbox(slide, cx + 0.74, cy + 0.42, 5.14, 0.48, text=desc,
                    font_size=10.8, color=TEXT_MUTED, line_spacing=1.1)


def build_module_desc_slide(prs, slide_num, m):
    slide = blank_slide(prs)
    add_chrome(slide, slide_num, f"Main Module {m['num']} of 5",
               f"MODULE {m['num']}: {m['name'].upper()} — MODULE DESCRIPTION",
               f"Packages: {m['packages']}")

    if m.get("diagram2"):
        # Left description, Right 2 stacked diagrams
        add_rect(slide, 0.55, 1.18, 5.30, 5.64, fill_color=WHITE, border_color=BORDER_GRAY, border_pt=1.0, rounded=True)
        add_textbox(slide, 0.72, 1.28, 4.96, 0.36, text="RESPONSIBILITIES & DESIGN", font_size=13.5, bold=True, color=NAVY)
        add_bullets(slide, 0.72, 1.70, 4.96, 4.95, m["desc"], font_size=12.5, space_after=8)

        add_image_framed(slide, m["diagram"], 6.02, 1.18, 6.76, 2.75, caption=m["diagram_cap"])
        add_image_framed(slide, m["diagram2"], 6.02, 4.06, 6.76, 2.76, caption=m["diagram2_cap"])
    elif m.get("diagram"):
        add_rect(slide, 0.55, 1.18, 5.30, 5.64, fill_color=WHITE, border_color=BORDER_GRAY, border_pt=1.0, rounded=True)
        add_textbox(slide, 0.72, 1.28, 4.96, 0.36, text="RESPONSIBILITIES & DESIGN", font_size=13.5, bold=True, color=NAVY)
        add_bullets(slide, 0.72, 1.70, 4.96, 4.95, m["desc"], font_size=12.5, space_after=8)

        add_image_framed(slide, m["diagram"], 6.02, 1.18, 6.76, 5.64, caption=m["diagram_cap"])
    else:
        # 2-column rich module description for Hardware Module
        add_rect(slide, 0.55, 1.18, 5.95, 5.64, fill_color=WHITE, border_color=NAVY, border_pt=1.0, rounded=True)
        add_textbox(slide, 0.74, 1.30, 5.55, 0.36, text=m["left_title"], font_size=14, bold=True, color=NAVY)
        add_bullets(slide, 0.74, 1.74, 5.55, 4.90, m["desc"], font_size=12.5, space_after=9)

        add_rect(slide, 6.83, 1.18, 5.95, 5.64, fill_color=WHITE, border_color=TEAL, border_pt=1.0, rounded=True)
        add_textbox(slide, 7.02, 1.30, 5.55, 0.36, text=m["right_title"], font_size=14, bold=True, color=TEAL)
        add_bullets(slide, 7.02, 1.74, 5.55, 4.90, m["extra_bullets"], font_size=12.5, space_after=9)


def build_module_code_slide(prs, slide_num, m):
    slide = blank_slide(prs)
    add_chrome(slide, slide_num, f"Main Module {m['num']} of 5",
               f"MODULE {m['num']}: {m['name'].upper()} — SAMPLE CODE",
               f"Key Classes: {m['key_classes']}")

    add_code_card(slide, 0.55, 1.18, 6.00, 5.64, m["code1_title"], m["code1"], font_size=10.0)
    add_code_card(slide, 6.78, 1.18, 6.00, 5.64, m["code2_title"], m["code2"], font_size=10.0)


def build_output_slides(prs):
    # Slide 45: Login & POS
    s45 = blank_slide(prs)
    add_chrome(s45, 45, "Faculty Template: Output", "OUTPUT — ROLE-BASED LOGIN & POS BILLING COUNTER")
    add_image_framed(s45, "ui_login.png", 0.55, 1.18, 4.30, 4.20,
                     caption="LoginFrame: FlatLaf Role-Based Auth (Manager / Cashier)")
    add_rect(s45, 0.55, 5.52, 4.30, 1.30, fill_color=WHITE, border_color=BORDER_GRAY, rounded=True)
    add_bullets(s45, 0.68, 5.60, 4.05, 1.15, [
        ("RBAC Gate: ", "Manager unlocks Inventory, Reports & Staff tabs."),
        ("POS Counter: ", "Barcode scan, 6 discounts, GST & Cash/UPI/Card."),
    ], font_size=11.5, space_after=4)
    add_image_framed(s45, "ui_pos.png", 5.05, 1.18, 7.73, 5.64,
                     caption="POSPanel: Live Product Catalog, Real-Time Cart, Discount Strategy & Payment Panel")

    # Slide 46: Inventory
    s46 = blank_slide(prs)
    add_chrome(s46, 46, "Faculty Template: Output", "OUTPUT — REAL-TIME INVENTORY & LOW-STOCK ALERTS")
    add_image_framed(s46, "ui_inventory.png", 0.55, 1.18, 8.30, 5.64,
                     caption="InventoryPanel: Full CRUD, Category Filter, Soft-Red Low-Stock & Expiry Highlighting")
    add_rect(s46, 9.02, 1.18, 3.76, 5.64, fill_color=WHITE, border_color=TEAL, border_pt=1.0, rounded=True)
    add_textbox(s46, 9.20, 1.30, 3.40, 0.36, text="INVENTORY FEATURES", font_size=13.5, bold=True, color=TEAL)
    add_bullets(s46, 9.20, 1.72, 3.40, 4.95, [
        ("Polymorphic Add: ", "Creates Perishable, Beverage, WeighedProduce, Packaged, Household, or PersonalCare items."),
        ("Custom Cell Renderer: ", "Soft-red row highlighting when stock <= lowStockThreshold or expired."),
        ("Cross-Tab Observer: ", "Selling the last unit triggers red toast + beep + instant table scroll."),
        ("Quick Restock: ", "Fires green RESTOCKED toast across all active panels."),
    ], font_size=12, space_after=10)

    # Slide 47: Daily & Monthly Reports
    s47 = blank_slide(prs)
    add_chrome(s47, 47, "Faculty Template: Output", "OUTPUT — MULTI-HORIZON SALES REPORTS & EXPORT")
    add_image_framed(s47, "ui_reports_daily.png", 0.55, 1.18, 6.00, 4.55,
                     caption="Daily Sales Summary: KPI Cards, GST, AOV, Top Item & Transactions")
    add_image_framed(s47, "ui_reports_monthly.png", 6.78, 1.18, 6.00, 4.55,
                     caption="Monthly Performance: Top-5 Movers & Payment Mode Distribution")
    add_rect(s47, 0.55, 5.88, 12.23, 0.94, fill_color=WHITE, border_color=NAVY, rounded=True)
    add_textbox(s47, 0.75, 5.96, 11.83, 0.78,
                text="Non-Blocking Reports & ExportService: All Daily, Weekly (7-day rolling), and Monthly aggregations execute in SwingWorker background threads. Managers can export full reports or filtered tables directly to CSV or print-ready HTML/PDF (saved in reports/).",
                font_size=12.5, color=TEXT_DARK, valign=MSO_ANCHOR.MIDDLE)

    # Slide 48: Thermal Receipt & Hex Dump
    s48 = blank_slide(prs)
    add_chrome(s48, 48, "Faculty Template: Output", "OUTPUT — 80MM THERMAL RECEIPT & ESC/POS HEX DUMP")
    add_image_framed(s48, "ui_receipt_thermal.png", 0.55, 1.18, 5.30, 5.64,
                     caption="80mm Thermal Paper Emulation with Graphics2D Code128 Barcode")
    add_image_framed(s48, "ui_receipt_hexdump.png", 6.05, 1.18, 6.73, 5.64,
                     caption="Raw ESC/POS Binary Hex Dump (<ESC>@, <ESC>a, <ESC>E, <GS>k, <GS>V)")

    # Slide 49: Concurrency Simulator Steps 2 & 4
    s49 = blank_slide(prs)
    add_chrome(s49, 49, "Faculty Template: Output", "OUTPUT — PESSIMISTIC ROW-LEVEL LOCK SIMULATOR")
    add_image_framed(s49, "ui_concurrency_step2.png", 0.55, 1.18, 6.00, 4.65,
                     caption="Step 2: Cashier A Holds Padlock | Cashier B Parked in FIFO Wait Queue")
    add_image_framed(s49, "ui_concurrency_step4.png", 6.78, 1.18, 6.00, 4.65,
                     caption="Step 4: Cashier A Committed (Stock 1 → 0) | Cashier B Aborted via ACID Rollback")
    add_rect(s49, 0.55, 5.96, 12.23, 0.86, fill_color=OUT_BG, border_color=OUT_BORDER, rounded=True)
    add_textbox(s49, 0.75, 6.02, 11.83, 0.74,
                text="Live Multi-Terminal Concurrency Verification: Executes real JDBC transactions against H2 database using Semaphore(1, true) row locks. Guarantees zero dirty writes and zero negative stock even under simultaneous checkout contention.",
                font_size=12, bold=False, color=OUT_TITLE, valign=MSO_ANCHOR.MIDDLE)

    # Slide 50: User Management & TestRunner 70/70
    s50 = blank_slide(prs)
    add_chrome(s50, 50, "Faculty Template: Output", "OUTPUT — STAFF ACCOUNT MANAGEMENT & 70/70 TEST SUITE")
    add_image_framed(s50, "ui_users.png", 0.55, 1.18, 6.20, 5.64,
                     caption="UserManagementPanel: Create/Delete Staff Accounts & Self-Deletion Guard")
    test_log = """==========================================================
SMART GROCERY SYSTEM - AUTOMATED VERIFICATION SUITE
==========================================================
--- 1. Encapsulation & Stock Invariants .......... [6/6 PASS]
--- 2. Inheritance & Dynamic Taxes (0-18%) ....... [8/8 PASS]
--- 3. Polymorphic Discount Policies ............. [7/7 PASS]
--- 4. Payable Interface (Cash, UPI, Card) ....... [7/7 PASS]
--- 5. Billing & Atomic Stock Deduction .......... [5/5 PASS]
--- 6. Sales Reporting (Daily/Weekly/Monthly) .... [4/4 PASS]
--- 7. User Account Management & RBAC ............ [7/7 PASS]
--- 8. 3NF Relational Schema & Foreign Keys ...... [7/7 PASS]
--- 9. Pessimistic Row Locking & Wait Queue ...... [6/6 PASS]
--- 10. ACID Transaction Atomicity & Rollback .... [5/5 PASS]
--- 11. UnifiedPOS / JavaPOS Barcode Scanner ..... [2/2 PASS]
--- 12. ESC/POS Thermal Raw Byte Protocol ........ [6/6 PASS]
==========================================================
RESULT: 70 / 70 TESTS PASSED SUCCESSFULLY! (100% PASS)
=========================================================="""
    add_code_card(slide=s50, x=6.95, y=1.18, w=5.83, h=5.64,
                  header_label="EXECUTION OUTPUT  •  java com.grocery.TestRunner",
                  code_text=test_log, font_size=10.2)


def build_closing_slides(prs):
    # Slide 51: CONCLUSION
    s51 = blank_slide(prs)
    add_chrome(s51, 51, "Faculty Template: Conclusion", "CONCLUSION", "Summary of Achievements & Learning Outcomes")

    add_rect(slide=s51, x=0.55, y=1.22, w=6.00, h=5.55, fill_color=WHITE, border_color=NAVY, border_pt=1.2, rounded=True)
    add_textbox(s51, 0.75, 1.34, 5.60, 0.38, text="PROJECT ACHIEVEMENTS", font_size=14, bold=True, color=NAVY)
    add_bullets(s51, 0.75, 1.80, 5.60, 4.80, [
        ("Complete OOP Engineering: ", "Applied Encapsulation, Inheritance (6 categories), Polymorphism (GST & Discounts), and Interfaces (Payable) cleanly across 50 Java classes."),
        ("Zero Overselling & ACID Safety: ", "Protected inventory invariants via InsufficientStockException, H2 3NF transactions, and fair-semaphore Pessimistic Row-Level Locking."),
        ("Production-Style Desktop UX: ", "Modern FlatLaf Swing UI with non-blocking SwingWorker tasks, Observer toast alerts, and CSV/HTML-to-PDF exports."),
        ("Retail Hardware Ready: ", "Implemented UPOS keystroke-wedge barcode interception and Epson ESC/POS binary receipt generation with Code128 barcodes."),
        ("100% Automated Verification: ", "Validated all 12 system modules with 70 / 70 passing automated assertions."),
    ], font_size=12.5, space_after=8)

    add_rect(slide=s51, x=6.78, y=1.22, w=6.00, h=5.55, fill_color=PRO_BG, border_color=PRO_BORDER, border_pt=1.2, rounded=True)
    add_textbox(s51, 6.98, 1.34, 5.60, 0.38, text="ACADEMIC LEARNING OUTCOMES", font_size=14, bold=True, color=PRO_TITLE)
    add_bullets(s51, 6.98, 1.80, 5.60, 4.80, [
        ("Clean Architecture: ", "Separated presentation, business services, DAOs, database, and hardware layers for high maintainability."),
        ("GoF Design Patterns: ", "Practically implemented Strategy, Observer, Singleton, Facade, DAO, Null Object, and State Machine patterns."),
        ("Relational Normalization & SQL: ", "Designed a 5-table 3NF schema eliminating update anomalies with foreign keys and CHECK constraints."),
        ("Concurrency Engineering: ", "Learned why pessimistic locking outperforms optimistic locking under high-contention retail checkout."),
        ("Testing Discipline: ", "Built a repeatable headless test suite ensuring regression-free refactoring."),
    ], font_size=12.5, space_after=8)

    # Slide 52: FUTURE ENHANCEMENT
    s52 = blank_slide(prs)
    add_chrome(s52, 52, "Faculty Template: Future Enhancement", "FUTURE ENHANCEMENT", "Roadmap for Industrial & Multi-Branch Scaling")

    enhancements = [
        ("1. Cloud Multi-Branch Synchronization", "Migrate local H2/CSV storage to a Spring Boot REST API + PostgreSQL cloud cluster to sync inventory across multiple supermarket branches in real time.", NAVY),
        ("2. AI Demand Forecasting & Auto-Reorder", "Analyze historical sales_log.csv data using time-series forecasting to predict festive demand spikes and auto-generate supplier purchase orders.", TEAL),
        ("3. Direct USB/Serial ESC/POS & UPI QR", "Stream raw EscPosEncoder byte arrays directly to physical COM/USB thermal printers via jSerialComm and render dynamic NPCI UPI QR codes on checkout.", GOLD),
        ("4. Customer Mobile App & Loyalty Wallet", "Build a companion Android/Flutter customer app for digital e-receipts, reward points redemption, and self-checkout QR scanning.", PRO_TITLE),
        ("5. GST E-Invoicing & Barcode Label Printing", "Add GSTN e-invoice JSON/IRN generation for B2B wholesale billing and batch thermal sticker printing for loose weighed produce.", NAVY_DARK),
        ("6. Role-Based Audit Logs & Biometrics", "Maintain immutable cashier session logs, shift-end cash drawer reconciliation reports, and biometric/RFID cashier tap-in.", TEXT_DARK),
    ]
    cw = 5.95
    ch = 1.72
    for i, (title, desc, col) in enumerate(enhancements):
        col_i = i % 2
        row_i = i // 2
        cx = 0.55 + col_i * 6.28
        cy = 1.22 + row_i * 1.90
        add_rect(s52, cx, cy, cw, ch, fill_color=WHITE, border_color=BORDER_GRAY, border_pt=1.0, rounded=True)
        add_rect(s52, cx, cy, 0.10, ch, fill_color=col)
        add_textbox(s52, cx + 0.22, cy + 0.12, cw - 0.34, 0.34, text=title, font_size=13.5, bold=True, color=col)
        add_textbox(s52, cx + 0.22, cy + 0.48, cw - 0.34, 1.12, text=desc, font_size=12, color=TEXT_DARK, line_spacing=1.18)

    # Slide 53: THANK YOU
    s53 = blank_slide(prs)
    set_bg(s53, WHITE)
    add_rect(s53, 0, 0, 13.333, 0.18, fill_color=NAVY)
    add_rect(s53, 0, 0.18, 13.333, 0.05, fill_color=GOLD)
    add_rect(s53, 0, 7.32, 13.333, 0.18, fill_color=NAVY)

    add_textbox(s53, 1.0, 2.75, 11.33, 2.00, text="THANK YOU",
                font_size=64, bold=True, color=NAVY, align=PP_ALIGN.CENTER, valign=MSO_ANCHOR.MIDDLE)


# ==============================================================================
# CONTENT DEFINITIONS: 14 CONCEPTS + 9 MODULES (5 MAIN MODULES)
# ==============================================================================
CONCEPTS = [
    {
        "num": 1,
        "title": "Encapsulation & Access Modifiers",
        "where": "Product.java, BillItem.java, User.java, StockAlertEvent.java",
        "about": [
            ("Definition: ", "Binds data (fields) and behavior (methods) into a single class while hiding internal state with private access."),
            ("Validation Gate: ", "Public getters/setters enforce business invariants before any field mutation occurs."),
            ("Domain Protection: ", "Prevents external classes from setting negative prices, empty IDs, or negative stock."),
        ],
        "syntax": """public class ClassName {
    private int value; // Hidden state

    public int getValue() {
        return value;
    }

    public void setValue(int value) {
        if (value < 0)
            throw new IllegalArgumentException("Invalid");
        this.value = value;
    }
}""",
        "pros": [
            "Guarantees data integrity (stockQuantity can never become < 0).",
            "Allows internal implementation changes (e.g., BillItem.recalculate()) without breaking callers.",
            "Centralizes validation rules inside domain models.",
        ],
        "cons": [
            "Requires writing getter/setter boilerplate for protected fields.",
            "Slight indirection when accessing attributes compared to public fields.",
        ],
        "source_file": "src/com/grocery/model/Product.java",
        "program": """public abstract class Product {
    private String id;
    private double basePrice;
    private int stockQuantity;

    public void setStockQuantity(int stockQuantity) {
        if (stockQuantity < 0) {
            throw new IllegalArgumentException(
                "Stock quantity cannot be negative.");
        }
        this.stockQuantity = stockQuantity;
    }

    public void deductStock(int qty)
            throws InsufficientStockException {
        if (qty <= 0)
            throw new IllegalArgumentException("Must be > 0");
        if (qty > this.stockQuantity)
            throw new InsufficientStockException(
                this.id, qty, this.stockQuantity);
        this.stockQuantity -= qty;
    }
}""",
        "role": [
            "Every Product field is private; mutations pass through validated setters or deductStock().",
            "BillItem encapsulates tax & lineTotal behind private recalculate().",
            "Bill returns Collections.unmodifiableList(items) to block external tampering.",
        ],
        "output": """TestRunner Verification Output:
--- 1. Encapsulation & Stock Invariants ---
[PASS] Getter returns correct base price
[PASS] Initial stock level correct (10)
milk.setStockQuantity(-5);
-> IllegalArgumentException:
   "Stock quantity cannot be negative."
[PASS] Encapsulation prevents negative stock
milk.deductStock(3);
[PASS] Stock decremented by 3 (now 7)""",
    },
    {
        "num": 2,
        "title": "Abstraction & Abstract Classes",
        "where": "Product.java (model), DiscountPolicy.java (discount)",
        "about": [
            ("Definition: ", "Hides implementation complexity and exposes essential shared contracts via abstract classes and methods."),
            ("Partial Implementation: ", "An abstract class shares common state/methods while forcing subclasses to define specialized behavior."),
            ("Design Safety: ", "Prevents creating an incomplete generic 'Product' or generic 'DiscountPolicy' instance."),
        ],
        "syntax": """public abstract class BaseEntity {
    private String id; // Shared state

    public String getId() { return id; }

    // Abstract contract for subclasses
    public abstract double computeRate();
    public abstract String getLabel();
}""",
        "pros": [
            "Enforces mandatory behavior (getTaxRate(), getCategoryName()) across all subclasses at compile time.",
            "Eliminates duplicate code by keeping shared fields and validation in one parent class.",
            "Models real-world domain accurately (customers buy Milk or Rice, not an abstract Product).",
        ],
        "cons": [
            "Java supports single class inheritance only (a class can extend only one abstract class).",
            "Cannot be instantiated directly with new Product(...).",
        ],
        "source_file": "src/com/grocery/discount/DiscountPolicy.java",
        "program": """public abstract class DiscountPolicy {
    /**
     * Calculates discount amount for a line item.
     */
    public abstract double calculateDiscount(
            Product product, int quantity);

    /** Display name for UI / receipts. */
    public abstract String getPolicyName();

    /** Human-readable criteria. */
    public abstract String getDescription();

    @Override
    public String toString() {
        return getPolicyName(); // Used by JComboBox
    }
}""",
        "role": [
            "Product defines 4 abstract methods: getTaxRate(), getCategoryName(), getCategoryCode(), getSpecificAttributes().",
            "DiscountPolicy defines 3 abstract methods implemented by 6 concrete discount strategies.",
            "UI JComboBox renders DiscountPolicy.toString() seamlessly.",
        ],
        "output": """Compile-Time & Runtime Effect:
1. new Product(...) -> Compile Error:
   "Product is abstract; cannot be instantiated"
2. POSPanel Discount ComboBox renders:
   - Standard Pricing (No Discount)
   - Bulk Saver (10% off for 5+ units)
   - Seasonal Promo (15% off)
   - Club Member Privileges (5% off)
   - Category Promo (15% on Household)""",
    },
    {
        "num": 3,
        "title": "Inheritance (extends & super)",
        "where": "6 Product Subclasses + InsufficientStockException",
        "about": [
            ("Definition: ", "Allows specialized subclasses (IS-A relationship) to inherit attributes and methods from a parent superclass."),
            ("Constructor Chaining: ", "Subclasses call super(...) to initialize inherited fields cleanly."),
            ("6 Grocery Departments: ", "Perishable, PackagedFood, Beverage, Household, PersonalCare, and WeighedProduce."),
        ],
        "syntax": """public class Child extends Parent {
    private ExtraType extraField;

    public Child(String id, ExtraType extraField) {
        super(id); // Calls Parent constructor
        this.extraField = extraField;
    }
}""",
        "pros": [
            "Maximum code reuse across 6 retail departments without duplicating ID, price, or stock logic.",
            "Cleanly models category-specific attributes (expiryDate, volumeMl, tareWeightKg, hazardousWarning).",
            "Easy to extend: adding a FrozenProduct requires only one new subclass.",
        ],
        "cons": [
            "Tightly couples subclasses to parent constructor signature and hierarchy.",
            "Deep hierarchies can become complex if overused (kept shallow at 1 level here).",
        ],
        "source_file": "src/com/grocery/model/PerishableProduct.java & WeighedProduceProduct.java",
        "program": """public class PerishableProduct extends Product {
    private LocalDate expiryDate;

    public PerishableProduct(String id, String name,
            double price, int stock, int thresh,
            LocalDate expiryDate) {
        super(id, name, price, stock, thresh);
        this.expiryDate = expiryDate;
    }

    public boolean isExpired() {
        return LocalDate.now().isAfter(expiryDate);
    }

    @Override public double getTaxRate() { return 0.05; }
    @Override public String getCategoryName() {
        return "Perishable Goods";
    }
}""",
        "role": [
            "PerishableProduct adds expiryDate & daysUntilExpiry() for dairy/bakery.",
            "WeighedProduceProduct adds tareWeightKg, organic flag, originRegion & calculateNetPrice().",
            "BeverageProduct adds volumeMl & carbonated; HouseholdProduct adds hazardousWarning.",
        ],
        "output": """Subclasses & Attributes in Inventory UI:
[P101] Amul Milk       -> Expiry: 2026-11-15 (3d left)
[P201] Maggi Noodles   -> Net Weight: 70g (12% GST)
[P301] Coca Cola 500ml -> Volume: 500ml (Carbonated)
[P401] Surf Excel      -> [HAZARDOUS WARNING] (18% GST)
[P601] Organic Apples  -> Price/Kg: Rs.180 | Tare: 0.05kg""",
    },
    {
        "num": 4,
        "title": "Polymorphism (Dynamic Method Dispatch)",
        "where": "Product.getTaxRate() in BillItem & DiscountPolicy",
        "about": [
            ("Definition: ", "Allows objects of different subclasses to be referenced by a uniform parent type, resolving the overridden method at runtime."),
            ("Zero If-Else Cascades: ", "Billing engine calls product.getTaxRate() without checking instanceof or switch statements."),
            ("Statutory GST Slabs: ", "Dynamically resolves 0% (Produce), 5% (Perishable/Organic), 12% (Packaged/Juice), or 18% (Carbonated/Household)."),
        ],
        "syntax": """Product item = new BeverageProduct(...);
// JVM dynamically dispatches subclass method:
double gst = item.getTaxRate(); // 0.18 or 0.12

@Override
public double getTaxRate() {
    return carbonated ? 0.18 : 0.12;
}""",
        "pros": [
            "Eliminates brittle switch/if-else chains across the billing and cart engines.",
            "Adheres to Open/Closed Principle: new tax categories require zero changes to BillItem.",
            "Supports conditional polymorphism (e.g., BeverageProduct & WeighedProduceProduct).",
        ],
        "cons": [
            "Behavior is spread across multiple subclass files rather than one place.",
            "Negligible virtual method table (vtable) lookup overhead at runtime.",
        ],
        "source_file": "src/com/grocery/model/BeverageProduct.java & BillItem.java",
        "program": """// In BeverageProduct.java:
@Override
public double getTaxRate() {
    return carbonated ? 0.18 : 0.12;
}

// In BillItem.java (uniform superclass reference):
public BillItem(Product product, int quantity,
                double discountAmount) {
    this.product = product;
    this.quantity = quantity;
    this.unitPrice = product.getBasePrice();
    this.taxRate = product.getTaxRate(); // Polymorphic!
    this.discountAmount = Math.max(0.0, discountAmount);
    recalculate();
}""",
        "role": [
            "BillItem holds a Product reference and invokes product.getTaxRate() dynamically.",
            "WeighedProduceProduct returns 5% if organic else 0% tax-exempt.",
            "BeverageProduct returns 18% if carbonated else 12% GST.",
        ],
        "output": """TestRunner Verification Output:
--- 2. Inheritance & Dynamic Taxes ---
[PASS] Perishable tax rate is 5%
[PASS] Packaged food tax rate is 12%
[PASS] Carbonated beverage tax rate is 18%
[PASS] Household tax rate is 18%
[PASS] Personal care tax rate is 18%
[PASS] Regular produce tax rate is 0%
[PASS] Organic produce tax rate is 5%""",
    },
    {
        "num": 5,
        "title": "Interfaces & Dependency Inversion",
        "where": "Payable (Cash, UPI, Card), StockAlertListener, BarcodeListener",
        "about": [
            ("Definition: ", "An interface defines a pure behavioral contract (100% abstraction) that unrelated classes can implement."),
            ("Dependency Inversion: ", "High-level BillingService depends on the Payable interface, not concrete Cash/UPI/Card classes."),
            ("Multiple Implementation: ", "UI classes can extend JPanel and simultaneously implement StockAlertListener."),
        ],
        "syntax": """public interface Payable {
    boolean processPayment(double amount);
    String getPaymentMode();
}

public class UPIPayment implements Payable {
    @Override
    public boolean processPayment(double amount) { ... }
}""",
        "pros": [
            "Complete loose coupling: adding Sodexo or NetBanking requires zero edits to BillingService.checkout().",
            "Overcomes Java's single-inheritance limit (POSPanel extends JPanel implements StockAlertListener).",
            "Makes unit testing and mocking payment channels effortless.",
        ],
        "cons": [
            "Adds extra files/interfaces for small systems.",
            "Cannot hold mutable instance fields inside interfaces.",
        ],
        "source_file": "src/com/grocery/payment/Payable.java & CashPayment.java",
        "program": """public interface Payable {
    boolean processPayment(double amount);
    String getPaymentMode();
    String getTransactionId();
    String getConfirmationMessage();
}

// In CashPayment.java:
@Override
public boolean processPayment(double amount) {
    if (amountTendered < amount) return false;
    this.changeDue = amountTendered - amount;
    this.transactionId = "CSH-" + System.currentTimeMillis();
    this.processed = true;
    return true;
}""",
        "role": [
            "BillingService.checkout(Payable paymentMethod, ...) accepts CashPayment, UPIPayment, or CardPayment uniformly.",
            "CashPayment computes exact changeDue; UPIPayment validates VPA; CardPayment masks card digits.",
        ],
        "output": """TestRunner Verification Output:
--- 4. Payable Interface Implementations ---
[PASS] Cash succeeds when tender >= amount
[PASS] Cash returns change due (Tender 500 - 350 = 150)
[PASS] Cash fails when tender < amount
[PASS] UPI payment settles successfully
[PASS] UPI has valid transaction ID (UPI-...)
[PASS] Card payment settles successfully
[PASS] Card captures last four digits (****-4242)""",
    },
    {
        "num": 6,
        "title": "Custom Checked Exception Handling",
        "where": "InsufficientStockException, AuthService (SecurityException), Product",
        "about": [
            ("Definition: ", "Structured error recovery using try, catch, finally, throw, and throws with domain-specific exception classes."),
            ("Checked vs Unchecked: ", "InsufficientStockException extends Exception (checked) so callers must explicitly handle stock shortage."),
            ("Rich Diagnostics: ", "Captures productId, requested quantity, and available stock inside the exception payload."),
        ],
        "syntax": """public class CustomException extends Exception {
    public CustomException(String msg) { super(msg); }
}

public void execute() throws CustomException {
    if (invalid) throw new CustomException("Error");
}""",
        "pros": [
            "Compile-time enforcement ensures no checkout path forgets to handle stock shortages.",
            "Separates normal billing flow from error-recovery UI dialogs cleanly.",
            "Provides exact contextual telemetry (requested vs available units) to the cashier.",
        ],
        "cons": [
            "Checked exceptions add throws declarations up the call stack.",
            "Overuse for trivial validations can clutter method signatures.",
        ],
        "source_file": "src/com/grocery/model/InsufficientStockException.java",
        "program": """public class InsufficientStockException extends Exception {
    private final String productId;
    private final int requested;
    private final int available;

    public InsufficientStockException(
            String productId, int requested, int available) {
        super(String.format(
            "Insufficient stock for [%s]. Req: %d, Avail: %d",
            productId, requested, available));
        this.productId = productId;
        this.requested = requested;
        this.available = available;
    }
}""",
        "role": [
            "Thrown by Product.deductStock() and BillingService.addItem() when cart qty exceeds inventory.",
            "Caught in POSPanel to display a user-friendly warning without crashing the Swing EDT.",
            "AuthService throws SecurityException to block unauthorized user creation or manager self-deletion.",
        ],
        "output": """TestRunner & UI Output:
milk.deductStock(10); // only 7 available
-> Caught InsufficientStockException:
   "Insufficient stock for [TEST01]. Req: 10, Avail: 7"
[PASS] InsufficientStockException caught successfully
[PASS] Self-deletion blocked successfully (SecurityException)""",
    },
    {
        "num": 7,
        "title": "Collections, Generics & Stream API",
        "where": "ReportService, InventoryService, Bill, DatabaseManager",
        "about": [
            ("Collections Framework: ", "Uses ArrayList, HashMap, LinkedHashMap, TreeMap, ConcurrentHashMap, and CopyOnWriteArrayList."),
            ("Generics & Optional: ", "Type-safe containers (List<Product>, Optional<User>, TransactionOperation<T>) eliminate unsafe casts."),
            ("Java Streams & Lambdas: ", "Declarative filtering, sorting, and top-5 aggregation pipelines for search and reports."),
        ],
        "syntax": """List<Product> matches = products.stream()
    .filter(p -> p.getName().toLowerCase().contains(q))
    .collect(Collectors.toList());

Optional<Product> item = findById(id);""",
        "pros": [
            "Compile-time type safety via Generics prevents ClassCastException.",
            "TreeMap keeps 7-day weekly revenue trends automatically sorted by LocalDate.",
            "ConcurrentHashMap & CopyOnWriteArrayList provide lock-free thread safety for observers.",
        ],
        "cons": [
            "Complex multi-stage Stream pipelines can be harder for beginners to debug step-by-step.",
            "Concurrent collections carry slightly higher memory overhead than plain HashMap.",
        ],
        "source_file": "src/com/grocery/service/InventoryService.java & ReportService.java",
        "program": """// InventoryService.java: Stream Search
return getAllProducts().stream()
    .filter(p -> p.getId().toLowerCase().contains(clean)
              || p.getName().toLowerCase().contains(clean)
              || p.getCategoryName().toLowerCase().contains(clean))
    .collect(Collectors.toList());

// ReportService.java: Top-5 Fast-Moving Items
summary.topFiveItems = itemQuantities.entrySet().stream()
    .sorted(Map.Entry.<String, Integer>comparingByValue()
            .reversed())
    .limit(5)
    .collect(Collectors.toMap(Map.Entry::getKey,
             Map.Entry::getValue, (a,b) -> a, LinkedHashMap::new));""",
        "role": [
            "InventoryService powers instant live search across ID, Name, and Category.",
            "ReportService ranks Top-5 fast-moving items and builds sorted 7-day TreeMap revenue trends.",
            "DatabaseManager defines generic TransactionOperation<T> functional interface.",
        ],
        "output": """Live Search & Report Aggregation Output:
Search("milk") -> [P101] Amul Taaza Milk
Monthly Top 5 Items (LinkedHashMap preserving rank):
  1. P101 (15 units)  2. P201 (12 units)  3. P102 (9 units)
[PASS] Weekly aggregation records revenue
[PASS] Monthly aggregation records transaction""",
    },
    {
        "num": 8,
        "title": "Java Date & Time API (java.time)",
        "where": "PerishableProduct, Bill, ReportService, DateHelper, ExportService",
        "about": [
            ("Modern Immutable API: ", "Replaces legacy java.util.Date with thread-safe LocalDate, LocalDateTime, and YearMonth."),
            ("Temporal Arithmetic: ", "ChronoUnit.DAYS.between() computes exact remaining shelf-life for perishable stock."),
            ("Formatting & Parsing: ", "DateTimeFormatter safely serializes timestamps into CSV logs and thermal receipts."),
        ],
        "syntax": """LocalDate today = LocalDate.now();
long days = ChronoUnit.DAYS.between(today, expiryDate);
DateTimeFormatter fmt =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
String text = LocalDateTime.now().format(fmt);""",
        "pros": [
            "Immutable and inherently thread-safe across SwingWorker and DAO threads.",
            "Clean, human-readable API for 7-day rolling weekly windows (endDate.minusDays(6)).",
            "Eliminates off-by-one month indexing bugs present in legacy java.util.Calendar.",
        ],
        "cons": [
            "Requires explicit formatters when converting to/from SQL Timestamp or CSV strings.",
        ],
        "source_file": "src/com/grocery/model/PerishableProduct.java & DateHelper.java",
        "program": """// PerishableProduct.java
public boolean isExpired() {
    return LocalDate.now().isAfter(expiryDate);
}
public long daysUntilExpiry() {
    return ChronoUnit.DAYS.between(
        LocalDate.now(), expiryDate);
}

// ReportService.java (7-day rolling window)
LocalDate startDate = endDate.minusDays(6);
for (int i = 0; i < 7; i++) {
    summary.dailyRevenueTrend.put(
        startDate.plusDays(i), 0.0);
}""",
        "role": [
            "Tracks shelf-life and triggers near-expiry warnings in InventoryPanel (orange/red badges).",
            "Filters sales_log.csv records accurately for Daily, Weekly (7-day), and YearMonth reports.",
            "Generates timestamped receipt filenames: RECEIPT_INV-56653_20261111_230416.txt.",
        ],
        "output": """Observed Output in Inventory & Reports:
Product [P101] -> Expiry: 2026-11-15 (3d left)
Product [P105] -> Expiry: 2026-11-10 [EXPIRED!]
Daily Report File : Daily_Report_2026-11-12.csv
Weekly Window     : 2026-11-06 to 2026-11-12 (7 days)
Monthly Period    : 2026-11""",
    },
    {
        "num": 9,
        "title": "GoF Design Patterns (Strategy, Singleton, Facade, Null Object)",
        "where": "discount/*, BillingService, DatabaseManager, Bill",
        "about": [
            ("Strategy Pattern: ", "DiscountPolicy encapsulates 6 interchangeable algorithms (Bulk, Seasonal, Loyalty, Category, Tiered, None)."),
            ("Null Object Pattern: ", "NoDiscount returns 0.0 cleanly instead of passing null discount references."),
            ("Singleton & Facade: ", "DatabaseManager/PessimisticLockManager ensure single instances; BillingService coordinates checkout."),
        ],
        "syntax": """// Strategy + Null Object
DiscountPolicy policy = new BulkDiscount(5, 0.10);
double off = policy.calculateDiscount(product, qty);

// Singleton
public static synchronized DatabaseManager getInstance() {
    if (instance == null) instance = new DatabaseManager();
    return instance;
}""",
        "pros": [
            "Hot-swappable discount strategies at runtime via the POS dropdown with zero code changes.",
            "Null Object eliminates NullPointerException checks across cart calculations.",
            "Facade simplifies POSPanel by hiding 5-step checkout orchestration behind one method.",
        ],
        "cons": [
            "Increases total number of classes (e.g., 6 separate discount classes).",
            "Singletons introduce global state that must be reset/managed carefully in tests.",
        ],
        "source_file": "src/com/grocery/discount/BulkDiscount.java & TieredOrderDiscount.java",
        "program": """// BulkDiscount.java (Line-level Strategy)
public double calculateDiscount(Product product, int qty) {
    if (product == null || qty < minimumQuantity) return 0.0;
    return product.getBasePrice() * qty * discountRate;
}

// TieredOrderDiscount.java (Order-level Strategy)
public double calculateOrderDiscount(double cartSubtotal) {
    if (cartSubtotal >= minimumOrderTotal) {
        return flatDiscountAmount; // e.g., Rs.100 off >= Rs.1000
    }
    return 0.0;
}""",
        "role": [
            "Supports both line-item strategies (Bulk 10%, Seasonal 15%, Member 5%, Category 15%) and order-level Tiered discounts.",
            "Bill.finalized flag acts as a State Machine locking invoices after checkout.",
        ],
        "output": """TestRunner Verification Output:
--- 3. Polymorphic Discount Policies ---
[PASS] NoDiscount yields 0
[PASS] Bulk discount not triggered below threshold (<5)
[PASS] Bulk discount triggers 10% on 5 items (500*0.10 = 50)
[PASS] Seasonal discount applies 15% (300*0.15 = 45)
[PASS] Loyalty discount applies 5% (200*0.05 = 10)
[PASS] Category discount matches HOUSEHOLD code""",
    },
    {
        "num": 10,
        "title": "Observer Pattern (Event-Driven Alerts)",
        "where": "StockAlertListener, StockAlertEvent, InventoryService",
        "about": [
            ("Definition: ", "Defines a one-to-many dependency so when InventoryService stock state changes, all registered UI tabs update automatically."),
            ("Centralized Routing: ", "MainDashboardFrame routes events to POSPanel, InventoryPanel, and ReportsPanel."),
            ("EDT Safety & Dedupe: ", "Delivers events via SwingUtilities.invokeLater() with a 5-second per-product deduplication window."),
        ],
        "syntax": """public interface StockAlertListener {
    void onStockDepleted(StockAlertEvent e);
    void onStockLow(StockAlertEvent e);
    void onRestocked(StockAlertEvent e);
}""",
        "pros": [
            "Real-time synchronization across POS, Inventory, and Reports tabs regardless of which tab is open.",
            "InventoryService stays 100% decoupled from Swing UI components.",
            "5-second ConcurrentHashMap deduplication prevents alert spam during rapid scanning.",
        ],
        "cons": [
            "Listeners must be properly registered/unregistered to avoid stale references.",
            "Event cascades can be tricky to trace without structured logging.",
        ],
        "source_file": "src/com/grocery/service/InventoryService.java",
        "program": """int currentStock = p.getStockQuantity();
if (currentStock == 0) {
    fireStockAlert(new StockAlertEvent(p, prev, 0,
        AlertType.OUT_OF_STOCK));
} else if (currentStock <= p.getLowStockThreshold()) {
    fireStockAlert(new StockAlertEvent(p, prev, currentStock,
        AlertType.LOW_STOCK));
}

// Inside fireStockAlert():
SwingUtilities.invokeLater(() -> {
    for (StockAlertListener l : listeners)
        l.onStockDepleted(event);
});""",
        "role": [
            "OUT_OF_STOCK fires a red non-blocking toast on all panels + system beep + Inventory auto-scroll.",
            "LOW_STOCK fires an orange warning toast; RESTOCKED fires a green confirmation toast.",
        ],
        "output": """Real-Time UI Behavior on Last-Unit Sale:
1. Cashier sells last unit of [P101] -> stock becomes 0.
2. POSPanel: Red Toast "OUT OF STOCK: Amul Milk [P101]" + Beep.
3. InventoryPanel: Auto-refreshes JTable, highlights row red,
   and scrolls directly to affected product.
4. ReportsPanel: Displays synchronized alert toast.""",
    },
    {
        "num": 11,
        "title": "File I/O, CSV Persistence & Export (DAO)",
        "where": "ProductDAO, SalesDAO, UserDAO, ReceiptFormatter, ExportService",
        "about": [
            ("DAO Pattern: ", "Abstracts low-level CSV file parsing and serialization behind clean repository methods (findById, updateProduct)."),
            ("Java I/O Streams: ", "Uses BufferedReader, FileReader, PrintWriter, FileWriter, and FileOutputStream."),
            ("Multi-Format Export: ", "Generates .txt receipts, .bin ESC/POS dumps, .csv spreadsheets, and @media print HTML reports for PDF."),
        ],
        "syntax": """try (BufferedReader br = new BufferedReader(new FileReader(file))) {
    String line;
    while ((line = br.readLine()) != null) {
        String[] cols = line.split(",");
        // Map row to Domain Object
    }
}""",
        "pros": [
            "Zero-dependency portable persistence: data/products.csv, users.csv, and sales_log.csv work anywhere.",
            "Try-with-resources guarantees file handles close cleanly without leaks.",
            "ExportService produces styled HTML reports printable to PDF with zero external PDF JAR bloat.",
        ],
        "cons": [
            "CSV files lack native foreign keys and concurrent row locks (solved by our H2 RDBMS module).",
            "Full-file rewrite on product update does not scale to millions of rows.",
        ],
        "source_file": "src/com/grocery/dao/ProductDAO.java & service/ExportService.java",
        "program": """// ExportService.java: Generic JTable -> CSV Export
try (PrintWriter pw = new PrintWriter(
        new FileWriter(outFile, StandardCharsets.UTF_8))) {
    for (int c = 0; c < model.getColumnCount(); c++) {
        pw.print(escapeCsv(model.getColumnName(c)));
        if (c < model.getColumnCount() - 1) pw.print(",");
    }
    pw.println();
    for (int r = 0; r < model.getRowCount(); r++) { ... }
}""",
        "role": [
            "ProductDAO reconstructs the exact Product subclass (Perishable, Beverage, etc.) from CSV category codes.",
            "ReceiptFormatter writes itemized invoices into receipts/RECEIPT_INV-*.txt.",
            "ExportService creates Daily/Weekly/Monthly CSV & HTML reports in reports/ and opens Explorer.",
        ],
        "output": """Generated Disk Artifacts:
data/products.csv   -> 15+ seeded grocery items
data/sales_log.csv  -> Historical transaction audit log
receipts/RECEIPT_INV-56653_20261111_230416.txt
reports/Daily_Report_2026-11-12.csv
reports/Monthly_Report_2026-11.html (Print -> PDF)""",
    },
    {
        "num": 12,
        "title": "JDBC, H2 RDBMS, 3NF Schema & ACID",
        "where": "DatabaseManager.java & ConcurrencySimulatorDialog.java",
        "about": [
            ("Embedded H2 RDBMS: ", "Connected via JDBC (DriverManager, Connection, PreparedStatement, ResultSet) stored in data/grocery_db.mv.db."),
            ("Third Normal Form (3NF): ", "5 normalized tables (categories, products, users, sales_orders, order_line_items) eliminate transitive dependencies."),
            ("ACID Transactions: ", "setAutoCommit(false), commit(), and rollback() enforce All-or-Nothing atomicity."),
        ],
        "syntax": """conn.setAutoCommit(false);
try {
    // Execute SQL updates with PreparedStatement
    conn.commit();
} catch (Exception e) {
    conn.rollback(); // Undo partial writes
}""",
        "pros": [
            "3NF foreign keys prevent orphaned products or duplicate category tax definitions.",
            "CHECK(stock_quantity >= 0) enforces stock invariants at the database engine level.",
            "PreparedStatements prevent SQL injection and improve query plan reuse.",
        ],
        "cons": [
            "Requires managing JDBC connections, transaction boundaries, and SQL exceptions.",
            "More schema setup effort compared to flat CSV files.",
        ],
        "source_file": "src/com/grocery/database/DatabaseManager.java",
        "program": """public interface TransactionOperation<T> {
    T run(Connection conn) throws Exception;
}

public <T> T executeTransaction(
        TransactionOperation<T> operation) throws Exception {
    try (Connection conn = getConnection()) {
        conn.setAutoCommit(false); // Disable auto-commit
        try {
            T result = operation.run(conn);
            conn.commit();         // ACID Unit committed
            return result;
        } catch (Exception e) {
            conn.rollback();       // Full rollback on error
            throw e;
        } finally { conn.setAutoCommit(true); }
    }
}""",
        "role": [
            "categories holds category_code -> tax_rate (eliminating transitive dependency in products).",
            "order_line_items links sales_orders(bill_id) and products(id) via ON DELETE CASCADE foreign keys.",
        ],
        "output": """TestRunner Verification Output:
--- 8. 3NF Relational Schema & Foreign Keys ---
[PASS] Tables categories, products, sales_orders,
       order_line_items exist in 3NF schema
[PASS] Foreign key constraint prevents orphaned products
--- 10. ACID Transaction Atomicity & Rollback ---
[PASS] ACID Rollback preserved original stock (stock=10)
[PASS] ACID Commit updated stock invariant (stock=7)""",
    },
    {
        "num": 13,
        "title": "Multithreading, SwingWorker & Pessimistic Locking",
        "where": "PessimisticLockManager, ConcurrencySimulator, POSPanel",
        "about": [
            ("Pessimistic Row Locking: ", "Uses fair Semaphores (new Semaphore(1, true)) per product ID to emulate SELECT ... FOR UPDATE."),
            ("Collision & Wait Queue: ", "Concurrent checkout threads (Cashier A vs B) queue in FIFO order instead of causing dirty writes."),
            ("Non-Blocking UI: ", "Heavy checkout I/O and report aggregations run in SwingWorker so the Swing EDT never freezes."),
        ],
        "syntax": """Semaphore sem = rowLocks.computeIfAbsent(
    pid, k -> new Semaphore(1, true));
boolean locked = sem.tryAcquire(timeoutMs, TimeUnit.MILLISECONDS);
try {
    // Critical section: read & update row
} finally {
    sem.release();
}""",
        "pros": [
            "Prevents race conditions when two cashiers scan the last stock item simultaneously.",
            "Avoids frustrating optimistic-lock commit failures by serializing access upfront.",
            "SwingWorker keeps the UI responsive during disk I/O, exports, and DB queries.",
        ],
        "cons": [
            "Waiting threads experience brief blocking until the lock holder commits or times out.",
            "Improper lock release (missing finally block) can cause thread starvation.",
        ],
        "source_file": "src/com/grocery/database/PessimisticLockManager.java",
        "program": """public boolean acquireLock(String productId,
        String cashierId, long timeoutMs) throws InterruptedException {
    String pid = productId.toUpperCase();
    Semaphore sem = rowLocks.computeIfAbsent(
        pid, k -> new Semaphore(1, true));
    String holder = activeHolders.get(pid);
    if (holder != null && !holder.equals(cashierId)) {
        notifyCollision(pid, cashierId, holder);
        waitQueues.computeIfAbsent(pid,
            k -> new CopyOnWriteArrayList<>()).add(cashierId);
        notifyWaitQueue(pid, cashierId);
    }
    boolean ok = sem.tryAcquire(timeoutMs, TimeUnit.MILLISECONDS);
    if (ok) { activeHolders.put(pid, cashierId); notifyAcquired(pid, cashierId); }
    return ok;
}""",
        "role": [
            "ConcurrencySimulatorDialog runs Cashier A & Cashier B on ExecutorService threads against real H2 rows.",
            "POSPanel, ReportsPanel, and ExportService run background tasks in SwingWorker<T, Void>.",
        ],
        "output": """TestRunner Verification Output:
--- 9. Pessimistic Row-Level Locking ---
[PASS] Cashier A acquires exclusive row lock
[PASS] Product is reported locked (Holder: Cashier A)
[PASS] Cashier B is blocked and timed out due to lock
[PASS] Product lock released
[PASS] Cashier B now successfully acquires released lock""",
    },
    {
        "num": 14,
        "title": "Java Swing GUI (FlatLaf) & Hardware Protocols",
        "where": "ui/*, BarcodeScannerHandler.java, EscPosEncoder.java",
        "about": [
            ("Modern Swing + FlatLaf: ", "Uses FlatLightLaf v3.6 with rounded buttons/cards, JSplitPane, CardLayout, and custom TableCellRenderer."),
            ("UPOS Barcode Wedge: ", "BarcodeScannerHandler implements AWTEventListener to detect rapid scanner bursts (<60ms inter-char delay)."),
            ("ESC/POS Binary Protocol: ", "EscPosEncoder encodes bills into raw Epson byte commands (ESC @, ESC a, ESC E, GS k Code128, GS V)."),
        ],
        "syntax": """FlatLightLaf.setup();
UIManager.put("Button.arc", 12);

// ESC/POS Initialize & Paper Cut bytes
byte[] CMD_INIT = {0x1B, 0x40};
byte[] CMD_CUT  = {0x1D, 0x56, 0x42, 0x00};""",
        "pros": [
            "Crisp, modern desktop interface out-of-the-box without web browser overhead.",
            "Hardware-ready peripheral layer works with real USB HID scanners and 80mm thermal printers, plus built-in simulation.",
            "Graphics2D renders live 80mm thermal receipt previews and Code128 barcodes directly on screen.",
        ],
        "cons": [
            "Desktop-bound JVM runtime (not directly accessible from mobile browsers without a web backend).",
        ],
        "source_file": "src/com/grocery/hardware/BarcodeScannerHandler.java & EscPosEncoder.java",
        "program": """// BarcodeScannerHandler.java (<60ms burst detection)
if (c == '\\n' || c == '\\r') {
    if (buffer.length() >= 2)
        notifyListeners(buffer.toString().trim());
    buffer.setLength(0);
} else if (!Character.isISOControl(c)) {
    if (buffer.length() > 0 && (now - lastCharTs) > 60)
        buffer.setLength(0); // Ignore slow human typing
    buffer.append(c);
    lastCharTs = now;
}""",
        "role": [
            "Automatically distinguishes USB barcode scanner keystroke bursts from manual cashier typing.",
            "EscPosEncoder generates .bin binary files and formatted hex dumps inside ReceiptDialog.",
        ],
        "output": """TestRunner Verification Output:
--- 11. UnifiedPOS / JavaPOS Barcode Scanner ---
[PASS] Barcode listener intercepted simulated scan
--- 12. ESC/POS Thermal Receipt Raw Byte Protocol ---
[PASS] Starts with ESC @ (0x1B 0x40 Init)
[PASS] Contains GS k Code128 thermal barcode command
[PASS] Contains GS V thermal paper cut sequence
[PASS] Hex dump contains <ESC> token representation""",
    },
]

MODULES_ALL = [
    (1, "com.grocery.model", "Domain Models & Exceptions",
     "Abstract Product, 6 category subclasses, Bill, BillItem, SalesRecord, User, UserRole & InsufficientStockException.", True),
    (2, "com.grocery.discount", "Dynamic Discount Engine",
     "Abstract DiscountPolicy & 6 strategies (NoDiscount, Bulk, Seasonal, MemberLoyalty, Category, TieredOrder).", True),
    (3, "com.grocery.payment", "Payment Abstraction",
     "Payable contract interface with CashPayment (change calc), UPIPayment (VPA), and CardPayment (masked).", True),
    (4, "com.grocery.dao", "CSV Persistence Layer",
     "ProductDAO, SalesDAO, UserDAO reading/writing portable CSV files in data/ with subclass reconstruction.", False),
    (5, "com.grocery.database", "3NF RDBMS & Locking",
     "Embedded H2 DatabaseManager (5 3NF tables, ACID transactions) & PessimisticLockManager (Semaphore queue).", True),
    (6, "com.grocery.service", "Business Logic & Alerts",
     "BillingService facade, InventoryService (Observer alerts), AuthService, ReportService, AlertService, ExportService.", True),
    (7, "com.grocery.hardware", "Retail Peripherals",
     "BarcodeScannerHandler (UPOS keystroke wedge <60ms) & EscPosEncoder (Epson thermal printer binary bytes).", True),
    (8, "com.grocery.ui", "FlatLaf Desktop UI",
     "LoginFrame, MainDashboardFrame, POSPanel, InventoryPanel, ReportsPanel, ReceiptDialog, UserMgmt, ConcurrencySim.", True),
    (9, "com.grocery.util & Test", "Utilities & Test Suite",
     "ReceiptFormatter, DateHelper, Main entry point, and TestRunner executing 70 automated assertions.", False),
]

MAIN_MODULES = [
    {
        "num": 1,
        "name": "Domain, Discounts & Payment",
        "packages": "com.grocery.model  •  com.grocery.discount  •  com.grocery.payment",
        "diagram": "diag_class_oop.png",
        "diagram_cap": "Figure 2: OOP Class Hierarchy — Product Subclasses, DiscountPolicy Strategies & Payable Implementations",
        "desc": [
            ("6 Product Subclasses: ", "PerishableProduct (5%), PackagedFoodProduct (12%), BeverageProduct (12%/18%), HouseholdProduct (18%), PersonalCareProduct (18%), WeighedProduceProduct (0%/5% with tare subtraction)."),
            ("Transaction Aggregate: ", "Bill manages an unmodifiable item list, order-level discounts, GST aggregation, and a finalized state flag preventing post-checkout edits."),
            ("6 Discount Strategies: ", "NoDiscount (Null Object), BulkDiscount, SeasonalDiscount, MemberLoyaltyDiscount, CategoryDiscount, and TieredOrderDiscount."),
            ("Payable Contract: ", "Decouples settlement across CashPayment, UPIPayment, and CardPayment."),
        ],
        "key_classes": "Product.java, Bill.java, DiscountPolicy.java, Payable.java, CashPayment.java",
        "code1_title": "Bill.java — Transaction State Machine",
        "code1": """public void finalizeBill(String paymentMode,
                         String transactionId) {
    if (this.finalized)
        throw new IllegalStateException("Already finalized.");
    if (items.isEmpty())
        throw new IllegalStateException("Empty bill.");
    this.paymentMode = paymentMode;
    this.transactionId = transactionId;
    this.finalized = true; // Locks further mutation
}

public List<BillItem> getItems() {
    return Collections.unmodifiableList(items);
}""",
        "code2_title": "UPIPayment.java & CategoryDiscount.java",
        "code2": """// UPIPayment.java
public boolean processPayment(double amount) {
    if (amount <= 0 || upiVpa == null
            || !upiVpa.contains("@")) return false;
    this.transactionId = "UPI-" + (100000 +
        (int)(Math.random() * 900000));
    this.processed = true;
    return true;
}

// CategoryDiscount.java
public double calculateDiscount(Product p, int qty) {
    if (!p.getCategoryCode().equalsIgnoreCase(targetCode))
        return 0.0;
    return p.getBasePrice() * qty * rate;
}""",
    },
    {
        "num": 2,
        "name": "Business Services & Observer Alerts",
        "packages": "com.grocery.service (BillingService, InventoryService, ReportService, ExportService, AuthService)",
        "diagram": "diag_sequence_checkout.png",
        "diagram_cap": "Figure 3: End-to-End Checkout Sequence (UI → BillingService → Payable → InventoryService → Receipt)",
        "desc": [
            ("BillingService (Facade): ", "Orchestrates stock validation, polymorphic discount computation, Payable settlement, inventory deduction, sales logging, and receipt generation."),
            ("InventoryService (Observer): ", "Tracks stock levels, fires OUT_OF_STOCK / LOW_STOCK / RESTOCKED events on the Swing EDT with a 5-second deduplication guard."),
            ("AuthService (RBAC): ", "Authenticates users against UserDAO and enforces MANAGER vs CASHIER privileges with self-deletion protection."),
            ("ReportService & ExportService: ", "Builds Daily, Weekly, and Monthly summaries and exports CSV or print-ready HTML reports."),
        ],
        "key_classes": "BillingService.java, InventoryService.java, StockAlertListener.java, ReportService.java",
        "code1_title": "BillingService.java — Atomic Checkout Flow",
        "code1": """public synchronized CheckoutResult checkout(
        Payable paymentMethod, String receiptDir,
        String storeName, String addr, String phone)
        throws InsufficientStockException, IOException {
    if (!paymentMethod.processPayment(currentBill.getGrandTotal()))
        throw new IllegalStateException("Payment declined.");
    for (BillItem item : currentBill.getItems()) {
        inventoryService.deductStock(
            item.getProduct().getId(), item.getQuantity());
    }
    currentBill.finalizeBill(paymentMethod.getPaymentMode(),
                             paymentMethod.getTransactionId());
    salesDAO.appendBill(currentBill);
    String txt = ReceiptFormatter.formatReceipt(currentBill, ...);
    File f = ReceiptFormatter.saveReceiptToFile(currentBill, txt, receiptDir);
    return new CheckoutResult(currentBill, txt, f, ...);
}""",
        "code2_title": "InventoryService.java — Deduplicated Alert Dispatch",
        "code2": """private void fireStockAlert(StockAlertEvent event) {
    String key = event.getProduct().getId()
               + ":" + event.getType().name();
    long now = System.currentTimeMillis();
    Long last = lastAlertTime.get(key);
    if (last != null && (now - last) < 5000) return;
    lastAlertTime.put(key, now);

    for (StockAlertListener l : new ArrayList<>(alertListeners)) {
        SwingUtilities.invokeLater(() -> {
            switch (event.getType()) {
                case OUT_OF_STOCK: l.onStockDepleted(event); break;
                case LOW_STOCK:    l.onStockLow(event);      break;
                case RESTOCKED:    l.onRestocked(event);     break;
            }
        });
    }
}""",
    },
    {
        "num": 3,
        "name": "3NF Database & Concurrency Engine",
        "packages": "com.grocery.database (DatabaseManager, PessimisticLockManager)",
        "diagram": "diag_er_3nf.png",
        "diagram_cap": "Figure 4a: Normalized 3NF Relational Schema (5 Tables with Foreign Keys)",
        "diagram2": "diag_concurrency_activity.png",
        "diagram2_cap": "Figure 4b: Pessimistic Lock Contention & ACID Rollback Activity Flow",
        "desc": [
            ("5-Table 3NF Schema: ", "categories, products, users, sales_orders, and order_line_items eliminate update anomalies and transitive dependencies."),
            ("ACID Execution Wrapper: ", "executeTransaction() disables auto-commit, executes PreparedStatements, commits on success, or rolls back completely on failure."),
            ("Pessimistic Row Locking: ", "Maintains fair Semaphores per product row with activeHolder tracking, collision notifications, and a FIFO Wait Queue."),
            ("Dual Persistence Integrity: ", "Demonstrates enterprise concurrency control without slowing normal CSV operations."),
        ],
        "key_classes": "DatabaseManager.java, PessimisticLockManager.java",
        "code1_title": "DatabaseManager.java — 3NF Table Creation",
        "code1": """stmt.execute("CREATE TABLE IF NOT EXISTS products ("
  + "id VARCHAR(32) PRIMARY KEY, "
  + "name VARCHAR(128) NOT NULL, "
  + "category_code VARCHAR(32) NOT NULL "
  + "  REFERENCES categories(category_code), "
  + "base_price DOUBLE NOT NULL, "
  + "stock_quantity INT NOT NULL CHECK(stock_quantity >= 0), "
  + "low_stock_threshold INT NOT NULL);");

stmt.execute("CREATE TABLE IF NOT EXISTS order_line_items ("
  + "line_id IDENTITY PRIMARY KEY, "
  + "bill_id VARCHAR(64) NOT NULL "
  + "  REFERENCES sales_orders(bill_id) ON DELETE CASCADE, "
  + "product_id VARCHAR(32) NOT NULL REFERENCES products(id), "
  + "quantity INT NOT NULL, line_total DOUBLE NOT NULL);");""",
        "code2_title": "PessimisticLockManager.java — Lock Release & State",
        "code2": """public void releaseLock(String productId, String cashierId) {
    String pid = productId.toUpperCase();
    String currentHolder = activeHolders.get(pid);
    if (currentHolder != null && currentHolder.equals(cashierId)) {
        activeHolders.remove(pid);
        Semaphore sem = rowLocks.get(pid);
        if (sem != null) {
            sem.release(); // Wakes next queued cashier
        }
        notifyReleased(pid, cashierId);
    }
}

public List<String> getWaitQueue(String productId) {
    return waitQueues.getOrDefault(
        productId.toUpperCase(), Collections.emptyList());
}""",
    },
    {
        "num": 4,
        "name": "Retail Hardware Integration",
        "packages": "com.grocery.hardware (BarcodeScannerHandler, EscPosEncoder)",
        "left_title": "UPOS / JAVAPOS BARCODE SCANNER",
        "right_title": "ESC/POS THERMAL PRINTER PROTOCOL",
        "desc": [
            ("Global Keystroke Wedge: ", "Registers an AWTEventListener across the entire JVM window hierarchy to listen for barcode bursts without requiring focus in a text box."),
            ("Cadence Discrimination: ", "Measures inter-character delay (<60ms threshold). Slow human typing resets the buffer; rapid USB HID scanner bursts ending in Enter fire BarcodeListener."),
            ("Hardware Simulation Mode: ", "simulateScan(barcode) allows instant live demonstration in the POS UI without a physical scanner attached."),
        ],
        "extra_bullets": [
            ("Raw Epson Binary Protocol: ", "Translates finalized Bill objects into binary control bytes using ByteArrayOutputStream and US_ASCII encoding."),
            ("Implemented Commands: ", "ESC @ (0x1B 0x40 init), ESC a (alignment), ESC E (bold), ESC ! (double size), GS k (Code128 barcode), GS V (auto paper cutter)."),
            ("Diagnostics & Export: ", "Generates formatted hex dumps (<ESC>@, <GS>k, <GS>V) and exports raw .bin streams for thermal hardware."),
        ],
        "key_classes": "BarcodeScannerHandler.java, EscPosEncoder.java",
        "code1_title": "BarcodeScannerHandler.java — Global Listener",
        "code1": """public synchronized void startListening() {
    if (!listening) {
        Toolkit.getDefaultToolkit().addAWTEventListener(
            this, AWTEvent.KEY_EVENT_MASK);
        listening = true;
    }
}

public void simulateScan(String barcode) {
    if (barcode == null || barcode.trim().isEmpty()) return;
    notifyListeners(barcode.trim().toUpperCase());
}""",
        "code2_title": "EscPosEncoder.java — Binary Thermal Encoding",
        "code2": """public static final byte[] CMD_INIT = {0x1B, 0x40};
public static final byte[] CMD_BOLD_ON = {0x1B, 0x45, 0x01};
public static final byte[] CMD_PAPER_CUT = {0x1D, 0x56, 0x42, 0x00};

public byte[] encodeReceipt(Bill bill, String store, ...)
        throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    out.write(CMD_INIT);
    out.write(CMD_ALIGN_CENTER);
    out.write(CMD_DOUBLE_SIZE_ON);
    out.write((store + "\\n").getBytes(StandardCharsets.US_ASCII));
    // ... line items, GST, totals, GS k Code128 barcode ...
    out.write(CMD_PAPER_CUT);
    return out.toByteArray();
}""",
    },
    {
        "num": 5,
        "name": "Desktop POS & Admin UI",
        "packages": "com.grocery.ui (8 Swing Frames, Panels & Dialogs)",
        "diagram": "diag_usecase.png",
        "diagram_cap": "Figure 5: Complete System Use Case Diagram (Cashier & Store Manager Workflows)",
        "desc": [
            ("FlatLaf Modern Styling: ", "Main.java configures FlatLightLaf with 12px button arcs, 26px table rows, and highlighted tab indicators."),
            ("MainDashboardFrame Hub: ", "Hosts tabbed modules with RBAC visibility and routes StockAlertEvents to POSPanel, InventoryPanel, and ReportsPanel."),
            ("POSPanel (690 lines): ", "Split catalog/cart layout, 5+ discount policies, CardLayout payment switcher (Cash/UPI/Card), and non-blocking SwingWorker checkout."),
            ("Specialized Dialogs: ", "ReceiptDialog (text, Graphics2D 80mm thermal tape + Code128, hex dump) & ConcurrencySimulatorDialog (4-step lock demo)."),
        ],
        "key_classes": "Main.java, MainDashboardFrame.java, POSPanel.java, ReceiptDialog.java",
        "code1_title": "Main.java — FlatLaf Setup & Dependency Wiring",
        "code1": """com.formdev.flatlaf.FlatLightLaf.setup();
UIManager.put("Button.arc", 12);
UIManager.put("Component.arc", 10);
UIManager.put("Table.rowHeight", 26);

SwingUtilities.invokeLater(() -> {
    UserDAO userDAO = new UserDAO("data/users.csv");
    ProductDAO productDAO = new ProductDAO("data/products.csv");
    SalesDAO salesDAO = new SalesDAO("data/sales_log.csv");
    InventoryService inv = new InventoryService(productDAO, new AlertService());
    BillingService bill = new BillingService(inv, salesDAO);
    AuthService auth = new AuthService(userDAO);
    new LoginFrame(auth, inv, bill, new ReportService(salesDAO)).setVisible(true);
});""",
        "code2_title": "POSPanel.java — Polymorphic Checkout SwingWorker",
        "code2": """final Payable paymentMethod;
if ("CASH".equals(mode)) {
    paymentMethod = new CashPayment(tendered);
} else if ("UPI".equals(mode)) {
    paymentMethod = new UPIPayment(upiField.getText());
} else {
    paymentMethod = new CardPayment(cardNo, cardType);
}
new SwingWorker<CheckoutResult, Void>() {
    @Override protected CheckoutResult doInBackground() throws Exception {
        return billingService.checkout(paymentMethod, "receipts", ...);
    }
    @Override protected void done() {
        new ReceiptDialog(owner, get()).setVisible(true);
    }
}.execute();""",
    },
]


def main():
    prs = new_presentation()

    # Slides 1–4: Front Matter & Description
    build_title_slide(prs)
    build_abstract_slide(prs)
    build_description_problem_slide(prs)
    build_description_arch_slide(prs)

    # Slide 5: Concepts TOC
    build_concepts_toc_slide(prs, CONCEPTS)

    # Slides 6–33: 14 Concepts × 2 slides each
    slide_idx = 6
    for concept in CONCEPTS:
        build_concept_about_slide(prs, slide_idx, concept)
        slide_idx += 1
        build_concept_program_slide(prs, slide_idx, concept)
        slide_idx += 1

    # Slide 34: Modules TOC
    build_modules_toc_slide(prs, MODULES_ALL)

    # Slides 35–44: 5 Main Modules × 2 slides each
    slide_idx = 35
    for mod in MAIN_MODULES:
        build_module_desc_slide(prs, slide_idx, mod)
        slide_idx += 1
        build_module_code_slide(prs, slide_idx, mod)
        slide_idx += 1

    # Slides 45–50: Output Screenshots & TestRunner
    build_output_slides(prs)

    # Slides 51–53: Conclusion, Future Enhancement, Thank You
    build_closing_slides(prs)

    prs.save(OUT_PPTX)
    print(f"[SUCCESS] Generated {len(prs.slides)} slides -> {OUT_PPTX}")


if __name__ == "__main__":
    main()
