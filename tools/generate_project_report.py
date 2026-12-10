from __future__ import annotations

from pathlib import Path

from PIL import Image, ImageDraw, ImageFont
from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_CELL_VERTICAL_ALIGNMENT, WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Inches, Pt, RGBColor


ROOT = Path(__file__).resolve().parents[1]
DOCS = ROOT / "docs"
SCREENSHOTS = DOCS / "screenshots"
OUTPUT = DOCS / "FixFlow_Project2_Report_Draft.docx"
ARCHITECTURE = DOCS / "architecture-overview.png"

INK = "16373A"
TEAL = "265253"
AMBER = "E8A63F"
LIGHT = "F2F6F5"
PALE = "EAF2F0"
LINE = "D9D9D9"
HEADER_DARK = "1F3F49"


def set_repeat_table_header(row) -> None:
    tr_pr = row._tr.get_or_add_trPr()
    tbl_header = OxmlElement("w:tblHeader")
    tbl_header.set(qn("w:val"), "true")
    tr_pr.append(tbl_header)


def prevent_row_split(row) -> None:
    tr_pr = row._tr.get_or_add_trPr()
    cant_split = OxmlElement("w:cantSplit")
    tr_pr.append(cant_split)


def shade_cell(cell, fill: str) -> None:
    tc_pr = cell._tc.get_or_add_tcPr()
    shading = tc_pr.find(qn("w:shd"))
    if shading is None:
        shading = OxmlElement("w:shd")
        tc_pr.append(shading)
    shading.set(qn("w:fill"), fill)


def set_cell_margins(cell, top=100, start=105, bottom=100, end=105) -> None:
    tc = cell._tc
    tc_pr = tc.get_or_add_tcPr()
    tc_mar = tc_pr.first_child_found_in("w:tcMar")
    if tc_mar is None:
        tc_mar = OxmlElement("w:tcMar")
        tc_pr.append(tc_mar)
    for margin, value in {
        "top": top,
        "start": start,
        "bottom": bottom,
        "end": end,
    }.items():
        node = tc_mar.find(qn(f"w:{margin}"))
        if node is None:
            node = OxmlElement(f"w:{margin}")
            tc_mar.append(node)
        node.set(qn("w:w"), str(value))
        node.set(qn("w:type"), "dxa")


def set_table_borders(table, color=LINE, size="4") -> None:
    tbl_pr = table._tbl.tblPr
    borders = tbl_pr.first_child_found_in("w:tblBorders")
    if borders is None:
        borders = OxmlElement("w:tblBorders")
        tbl_pr.append(borders)
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        element = borders.find(qn(f"w:{edge}"))
        if element is None:
            element = OxmlElement(f"w:{edge}")
            borders.append(element)
        element.set(qn("w:val"), "single")
        element.set(qn("w:sz"), size)
        element.set(qn("w:space"), "0")
        element.set(qn("w:color"), color)


def set_cell_text(cell, text: str, bold=False, color="000000", size=9) -> None:
    cell.text = ""
    paragraph = cell.paragraphs[0]
    paragraph.paragraph_format.space_after = Pt(0)
    paragraph.paragraph_format.line_spacing = 1.05
    paragraph.alignment = WD_ALIGN_PARAGRAPH.LEFT
    run = paragraph.add_run(text)
    run.font.name = "Aptos"
    run._element.rPr.rFonts.set(qn("w:ascii"), "Aptos")
    run._element.rPr.rFonts.set(qn("w:hAnsi"), "Aptos")
    run.font.size = Pt(size)
    run.font.bold = bold
    run.font.color.rgb = RGBColor.from_string(color)


def add_table(
    doc: Document,
    headers: list[str],
    rows: list[list[str]],
    widths_cm: list[float],
    font_size=9,
) -> object:
    table = doc.add_table(rows=1, cols=len(headers))
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.autofit = False
    set_table_borders(table)
    header_row = table.rows[0]
    set_repeat_table_header(header_row)
    for index, (cell, header) in enumerate(zip(header_row.cells, headers)):
        cell.width = Cm(widths_cm[index])
        shade_cell(cell, HEADER_DARK)
        set_cell_margins(cell)
        set_cell_text(cell, header, bold=True, color="FFFFFF", size=font_size)
        cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
    for row_index, values in enumerate(rows):
        row = table.add_row()
        prevent_row_split(row)
        for cell_index, value in enumerate(values):
            cell = row.cells[cell_index]
            cell.width = Cm(widths_cm[cell_index])
            shade_cell(cell, "FFFFFF" if row_index % 2 == 0 else PALE)
            set_cell_margins(cell)
            set_cell_text(cell, value, size=font_size)
            cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
    doc.add_paragraph().paragraph_format.space_after = Pt(0)
    return table


def add_field(run, instruction: str) -> None:
    fld_char_begin = OxmlElement("w:fldChar")
    fld_char_begin.set(qn("w:fldCharType"), "begin")
    instr_text = OxmlElement("w:instrText")
    instr_text.set(qn("xml:space"), "preserve")
    instr_text.text = instruction
    fld_char_separate = OxmlElement("w:fldChar")
    fld_char_separate.set(qn("w:fldCharType"), "separate")
    text = OxmlElement("w:t")
    text.text = "1"
    fld_char_end = OxmlElement("w:fldChar")
    fld_char_end.set(qn("w:fldCharType"), "end")
    run._r.extend([fld_char_begin, instr_text, fld_char_separate, text, fld_char_end])


def add_page_number(paragraph) -> None:
    paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = paragraph.add_run()
    run.font.name = "Aptos"
    run.font.size = Pt(8)
    run.font.color.rgb = RGBColor(100, 100, 100)
    add_field(run, "PAGE")


def add_author_response(doc: Document, prompt: str) -> None:
    paragraph = doc.add_paragraph()
    paragraph.paragraph_format.space_before = Pt(8)
    paragraph.paragraph_format.space_after = Pt(4)
    lead = paragraph.add_run("Student-authored response required. ")
    lead.bold = True
    lead.font.color.rgb = RGBColor.from_string("8A4B08")
    paragraph.add_run(prompt)
    line = doc.add_paragraph("________________________________________________________________________")
    line.paragraph_format.space_after = Pt(8)
    line.runs[0].font.color.rgb = RGBColor(155, 155, 155)


def add_caption(doc: Document, text: str) -> None:
    paragraph = doc.add_paragraph()
    paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
    paragraph.paragraph_format.space_before = Pt(3)
    paragraph.paragraph_format.space_after = Pt(10)
    run = paragraph.add_run(text)
    run.italic = True
    run.font.size = Pt(8.5)
    run.font.color.rgb = RGBColor(90, 100, 100)


def add_picture(doc: Document, path: Path, caption: str, width=Inches(6.25)) -> None:
    paragraph = doc.add_paragraph()
    paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
    paragraph.paragraph_format.space_before = Pt(3)
    paragraph.paragraph_format.space_after = Pt(0)
    picture = paragraph.add_run().add_picture(str(path), width=width)
    picture._inline.docPr.set("descr", caption)
    picture._inline.docPr.set("title", caption)
    add_caption(doc, caption)


def create_architecture_diagram() -> None:
    width, height = 1700, 940
    image = Image.new("RGB", (width, height), "#F5F7F6")
    draw = ImageDraw.Draw(image)
    regular = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 27)
    small = ImageFont.truetype("C:/Windows/Fonts/segoeui.ttf", 22)
    bold = ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf", 32)
    title = ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf", 42)

    draw.text((80, 55), "FixFlow layered architecture", font=title, fill="#16373A")
    draw.text(
        (82, 110),
        "Swing interaction is separated from business rules, persistence and Derby storage.",
        font=small,
        fill="#667A78",
    )

    boxes = [
        (85, 205, 560, 375, "Swing UI", "MainFrame, task screens, guarded dialogs"),
        (620, 205, 1095, 375, "Service layer", "RepairService, matching and status rules"),
        (1155, 205, 1620, 375, "Domain model", "Jobs, items, visitors, sessions"),
        (620, 525, 1095, 690, "Repository", "Transactional save and consistent reload"),
        (1155, 525, 1620, 690, "DAO factory", "Visitor, repairer, session and job DAOs"),
        (620, 790, 1620, 890, "Apache Derby embedded database", "JDBC  |  schema auto-created  |  local file store"),
    ]
    for x1, y1, x2, y2, heading, subheading in boxes:
        draw.rounded_rectangle(
            (x1, y1, x2, y2),
            radius=22,
            fill="white",
            outline="#B9CDC9",
            width=3,
        )
        draw.rectangle((x1, y1, x1 + 12, y2), fill="#E8A63F")
        draw.text((x1 + 35, y1 + 28), heading, font=bold, fill="#16373A")
        draw.text((x1 + 35, y1 + 80), subheading, font=small, fill="#667A78")

    def arrow(start, end):
        draw.line((start, end), fill="#265253", width=5)
        ex, ey = end
        sx, sy = start
        if ex > sx:
            draw.polygon(
                [(ex, ey), (ex - 18, ey - 10), (ex - 18, ey + 10)],
                fill="#265253",
            )
        elif ey > sy:
            draw.polygon(
                [(ex, ey), (ex - 10, ey - 18), (ex + 10, ey - 18)],
                fill="#265253",
            )

    arrow((560, 290), (620, 290))
    arrow((1095, 290), (1155, 290))
    arrow((930, 375), (930, 525))
    arrow((1095, 608), (1155, 608))
    arrow((1120, 690), (1120, 790))
    image.save(ARCHITECTURE)


def build_document() -> None:
    create_architecture_diagram()
    doc = Document()
    section = doc.sections[0]
    section.different_first_page_header_footer = True
    section.page_width = Cm(21.0)
    section.page_height = Cm(29.7)
    section.top_margin = Cm(1.9)
    section.bottom_margin = Cm(1.8)
    section.left_margin = Cm(2.1)
    section.right_margin = Cm(2.1)
    section.header_distance = Cm(0.8)
    section.footer_distance = Cm(0.8)

    normal = doc.styles["Normal"]
    normal.font.name = "Aptos"
    normal._element.rPr.rFonts.set(qn("w:ascii"), "Aptos")
    normal._element.rPr.rFonts.set(qn("w:hAnsi"), "Aptos")
    normal.font.size = Pt(10.5)
    normal.paragraph_format.space_after = Pt(6)
    normal.paragraph_format.line_spacing = 1.08

    for style_name, size, before, after in (
        ("Title", 26, 0, 10),
        ("Heading 1", 17, 14, 7),
        ("Heading 2", 12.5, 10, 5),
        ("Heading 3", 11, 8, 4),
    ):
        style = doc.styles[style_name]
        style.font.name = "Aptos Display"
        style._element.rPr.rFonts.set(qn("w:ascii"), "Aptos Display")
        style._element.rPr.rFonts.set(qn("w:hAnsi"), "Aptos Display")
        style.font.size = Pt(size)
        style.font.bold = True
        style.font.color.rgb = RGBColor(0, 0, 0)
        style.paragraph_format.space_before = Pt(before)
        style.paragraph_format.space_after = Pt(after)
        style.paragraph_format.keep_with_next = True

    header = section.header.paragraphs[0]
    header.text = "FixFlow Project 2 Technical Report"
    header.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    header.paragraph_format.space_after = Pt(0)
    for run in header.runs:
        run.font.name = "Aptos"
        run.font.size = Pt(8)
        run.font.color.rgb = RGBColor(100, 100, 100)
    add_page_number(section.footer.paragraphs[0])

    p = doc.add_paragraph(style="Title")
    p.add_run("FixFlow Project 2 Technical Report")
    subtitle = doc.add_paragraph()
    subtitle.paragraph_format.space_after = Pt(22)
    run = subtitle.add_run(
        "Swing GUI, embedded Derby persistence and test evidence for the campus repair clinic"
    )
    run.font.name = "Aptos"
    run.font.size = Pt(14)
    run.font.color.rgb = RGBColor(0, 0, 0)

    summary = doc.add_paragraph()
    summary.paragraph_format.space_after = Pt(16)
    summary.add_run(
        "This report documents the extension of the Project 1 FixFlow console "
        "application into a database-backed desktop application. It identifies "
        "the implemented architecture, user workflows, persistence design, "
        "tests and version-control evidence. The report also marks the sections "
        "that the student must write personally before submission."
    )

    metadata = [
        ["Course", "COMP603 / ENSE600 Program Design & Construction"],
        ["Assessment", "Project 2 (60%)"],
        ["Project topic", "FixFlow Campus Repair Clinic"],
        ["Group or student ID", "Add before submission"],
        ["Student name", "Add before submission"],
        ["Repository link", "Add GitHub URL if this is pair work"],
    ]
    meta_table = doc.add_table(rows=0, cols=2)
    meta_table.alignment = WD_TABLE_ALIGNMENT.CENTER
    meta_table.autofit = False
    set_table_borders(meta_table)
    for index, (label, value) in enumerate(metadata):
        row = meta_table.add_row()
        row.cells[0].width = Cm(4.2)
        row.cells[1].width = Cm(11.6)
        shade_cell(row.cells[0], "EAF2F0")
        set_cell_margins(row.cells[0])
        set_cell_margins(row.cells[1])
        set_cell_text(row.cells[0], label, bold=True, size=9)
        set_cell_text(row.cells[1], value, size=9)
    set_repeat_table_header(meta_table.rows[0])

    doc.add_page_break()
    doc.add_heading("1 Project continuation and scope", level=1)
    doc.add_paragraph(
        "FixFlow is a campus repair clinic system with one continuous topic across "
        "both assessments. Project 1 provides the Java console workflow for visitor "
        "registration, repairer skills, clinic sessions, queue and waitlist management, "
        "skill-based assignment, status tracking, search and impact reporting. Project 2 "
        "keeps those business rules and adds a desktop GUI, embedded Derby storage, "
        "transactional persistence, design-pattern evidence and JUnit 4 tests."
    )
    doc.add_paragraph(
        "The resulting scope is deliberately bounded. It handles portable electronics, "
        "textiles and bicycles, but excludes payments, online authentication, spare-parts "
        "procurement, external notification services and remote multi-user hosting. These "
        "features would add infrastructure without improving the assessed HAI collaboration, "
        "software modelling or local database evidence."
    )

    doc.add_heading("1.1 Main user workflow", level=2)
    workflow_rows = [
        ["1", "Register a visitor", "Visitors screen", "A unique visitor record is stored."],
        ["2", "Add repairers and skills", "Repairers screen", "Skills support safe job matching."],
        ["3", "Create a clinic session", "Clinic sessions screen", "Capacity controls queue and waitlist."],
        ["4", "Register a repair job", "Repair jobs screen", "The job is queued or waitlisted."],
        ["5", "Assign and update", "Repair jobs screen", "Only eligible repairers appear; valid status transitions are enforced."],
        ["6", "Review impact", "Dashboard", "Live counts and the impact report are read from Derby."],
    ]
    add_table(
        doc,
        ["Step", "User action", "Screen", "Database-backed outcome"],
        workflow_rows,
        [1.3, 4.0, 3.9, 7.0],
    )

    doc.add_heading("2 System architecture", level=1)
    doc.add_paragraph(
        "The application follows a layered MVC interpretation. Swing panels coordinate "
        "presentation only, RepairService owns business rules and transaction intent, "
        "DerbyRepairRepository coordinates persistence, and focused DAO classes issue JDBC "
        "statements. The domain model remains independent of Swing and JDBC."
    )
    doc.add_page_break()
    add_picture(
        doc,
        ARCHITECTURE,
        "Figure 1. FixFlow layered architecture and dependency direction",
        width=Inches(6.25),
    )

    architecture_rows = [
        ["UI", "MainFrame, DashboardPanel, VisitorsPanel, RepairersPanel, SessionsPanel, JobsPanel", "Navigation, forms, validation feedback and screen refresh."],
        ["Service", "RepairService, RepairerMatcher", "Queueing, waitlists, assignment eligibility and status transitions."],
        ["Repository", "RepairRepository, DerbyRepairRepository", "Atomic save, consistent reload and database-backed counts."],
        ["DAO", "SqlDaoFactory and four DAO interfaces", "Focused JDBC mapping for visitors, repairers, sessions and jobs."],
        ["Database", "DatabaseManager and embedded Derby", "Schema creation, connection lifecycle and local persistence."],
    ]
    add_table(
        doc,
        ["Layer", "Key classes", "Responsibility"],
        architecture_rows,
        [2.3, 7.5, 7.0],
    )

    doc.add_page_break()
    doc.add_heading("3 Graphical user interface", level=1)
    doc.add_paragraph(
        "The interface uses one persistent shell with a dark navigation rail, a light work "
        "surface, consistent typography and task-specific screens. Each write action ends "
        "with a visible status message; errors are shown in a dialog while the application "
        "remains open."
    )
    add_picture(
        doc,
        SCREENSHOTS / "01-dashboard.png",
        "Figure 2. Live operations dashboard and database impact report",
        width=Inches(6.3),
    )
    add_picture(
        doc,
        SCREENSHOTS / "05-jobs.png",
        "Figure 3. Searchable job board with guarded assignment and status actions",
        width=Inches(6.3),
    )

    doc.add_page_break()
    doc.add_heading("3.1 GUI revision record", level=1)
    doc.add_paragraph(
        "The revision record below records changes from the first generated interaction "
        "model to the implemented workflow. The right-hand column is reserved for the "
        "student-authored reason, which must be written personally."
    )
    revision_rows = [
        [
            "R1",
            "Initial generated flow placed registration and tracking in one long form.",
            "Task-oriented navigation now separates visitors, repairers, sessions, jobs and the dashboard.",
            "Author response required: explain why task separation improves the real clinic workflow.",
        ],
        [
            "R2",
            "Initial status action displayed every enum value.",
            "The UI now displays only getAllowedNextStatuses() and asks for an outcome note before final states.",
            "Author response required: explain how this prevents invalid actions and improves usability.",
        ],
        [
            "R3",
            "Initial assignment surface listed all repairers.",
            "The implemented dialog lists only available repairers with the required skill and excludes actively occupied repairers.",
            "Author response required: explain why unsafe or confusing choices should be removed.",
        ],
    ]
    add_table(
        doc,
        ["ID", "AI-generated starting point", "Implemented revision", "Student-authored reason"],
        revision_rows,
        [1.1, 5.0, 5.8, 4.9],
        font_size=8.7,
    )
    add_author_response(
        doc,
        "Replace this section with your own detailed explanation of why revisions R1-R3 were needed. "
        "Include one limitation or poor assumption in the generated interface that you personally identified.",
    )

    doc.add_heading("4 Design patterns and separation of concerns", level=1)
    pattern_rows = [
        ["Singleton", "DatabaseManager.INSTANCE", "One process-wide database lifecycle and schema initializer."],
        ["Factory", "SqlDaoFactory", "Creates DAOs that share one transactional connection."],
        ["DAO", "VisitorDao, RepairerDao, RepairSessionDao, RepairJobDao", "Keeps SQL mapping outside UI and business rules."],
        ["Observer", "ApplicationEventBus", "Refreshes dashboard and list screens after data changes."],
        ["Strategy", "RepairerMatcher / SkillBasedRepairerMatcher", "Allows matching policy to change without rewriting RepairService."],
        ["Facade", "RepairRepository / DerbyRepairRepository", "Offers one transaction boundary to the service layer."],
    ]
    add_table(
        doc,
        ["Pattern", "Implementation", "Why it is appropriate"],
        pattern_rows,
        [3.2, 6.1, 7.5],
    )
    doc.add_paragraph(
        "The repository executes save operations in one JDBC transaction. If any insert or "
        "foreign-key constraint fails, the transaction rolls back and RepairService reloads the "
        "last consistent database state. This provides stronger persistence guarantees than the "
        "Project 1 CSV save sequence."
    )
    add_author_response(
        doc,
        "Write your own evaluation of the pattern choices. Identify a generated design proposal "
        "that you rejected or corrected, and explain the concrete trade-off in your final architecture.",
    )

    doc.add_page_break()
    doc.add_heading("5 Database design", level=1)
    schema_rows = [
        ["visitors", "visitor_id (PK), name, email, phone", "Visitor directory."],
        ["repairers", "repairer_id (PK), name, contact, skills, available", "Volunteer skills and current availability."],
        ["repair_sessions", "session_id (PK), session_date, start_time, end_time, location, capacity, is_open", "Clinic schedule and queue limit."],
        ["jobs", "job_id (PK), visitor_id (FK), session_id (FK), item fields, status, repairer_id (FK), outcome_note", "Complete repair lifecycle and domain relationships."],
    ]
    add_table(
        doc,
        ["Table", "Columns and keys", "Purpose"],
        schema_rows,
        [3.3, 9.0, 5.2],
    )
    doc.add_paragraph(
        "Derby runs in embedded mode using the JDBC URL created by DatabaseManager. The schema "
        "is created automatically on first launch; the only local artifact is the Derby database "
        "directory under data/fixflow. No server process, SQL setup script or manual JAR loading "
        "is required."
    )

    doc.add_heading("6 Functional evidence", level=1)
    function_rows = [
        ["Visitor registration", "VisitorsPanel.addVisitor", "DerbyVisitorDao.replaceAll"],
        ["Repairer skills and availability", "RepairersPanel.addRepairer / toggleAvailability", "DerbyRepairerDao"],
        ["Session capacity and close", "SessionsPanel.addSession / closeSession", "DerbyRepairSessionDao"],
        ["Queue and waitlist", "RepairService.registerRepairJob", "DerbyRepairJobDao"],
        ["Skill matching and assignment", "RepairService.findEligibleRepairers", "Strategy plus service rules"],
        ["Lifecycle enforcement", "RepairJob.changeStatus", "Status and outcome columns"],
        ["Search and dashboard", "JobsPanel and DashboardPanel", "In-memory service view plus SQL count query"],
    ]
    add_table(
        doc,
        ["Feature", "Primary UI or business method", "Persistence evidence"],
        function_rows,
        [4.0, 7.0, 5.7],
    )

    doc.add_page_break()
    doc.add_heading("7 JUnit 4 test design", level=1)
    doc.add_paragraph(
        "The Maven build executes 11 JUnit 4 tests. Database integration tests use a unique "
        "in-memory Derby database for each test, while domain tests run without persistence."
    )
    test_rows = [
        ["Persists all item types", "RepairPersistenceTest.savesAndReloadsAllItemTypesAndRelationships", "Database round trip", "Normal"],
        ["Queries jobs and counts", "RepairPersistenceTest.daoSearchAndStatusCountsQueryTheDatabase", "DAO search and aggregate", "Normal"],
        ["Searches by visitor name", "RepairPersistenceTest.daoSearchFindsJobsByVisitorName", "Cross-table query", "Normal"],
        ["Rolls back an invalid save", "RepairPersistenceTest.repositorySaveIsAtomicWhenForeignKeyIsInvalid", "Transaction boundary", "Invalid"],
        ["Queues then waitlists", "RepairServiceRulesTest.queuesFirstJobAndWaitlistsSecondWhenSessionIsFull", "Capacity boundary", "Boundary"],
        ["Blocks unsafe assignment", "RepairServiceRulesTest.skillMatchingPreventsUnsafeAssignment", "Skill and availability", "Invalid"],
        ["Blocks double booking", "RepairServiceRulesTest.activeRepairerCannotBeAssignedToTwoJobs", "Active assignment rule", "Boundary"],
        ["Persists status changes", "RepairServiceRulesTest.statusChangesPersistAcrossServiceRestart", "Persistence and reporting", "Normal"],
        ["Exposes bicycle safety data", "RepairServiceRulesTest.bicycleJobExposesSafetyFlagAndRequiredSkill", "Polymorphic item model", "Normal"],
        ["Rejects skipped transition", "RepairLifecycleTest.rejectsTransitionThatSkipsRepairAssignment", "Lifecycle rule", "Invalid"],
        ["Requires outcome note", "RepairLifecycleTest.finalOutcomeRequiresAnOutcomeNote", "Completion rule", "Invalid"],
    ]
    add_table(
        doc,
        ["Test case", "JUnit method", "Feature tested", "Case type"],
        test_rows,
        [3.4, 7.2, 4.1, 2.0],
        font_size=8.5,
    )
    build = doc.add_paragraph()
    build.paragraph_format.space_before = Pt(8)
    build.add_run("Verified build result: ").bold = True
    build.add_run(
        "11 tests run, 0 failures, 0 errors, 0 skipped. "
        "Command: mvnw.cmd clean test"
    )

    doc.add_page_break()
    doc.add_heading("8 Version control evidence", level=1)
    commit_rows = [
        ["b6eed35", "2026-12-11 03:37:37 +08:00", "auberginee", "Establish FixFlow domain and Derby persistence architecture"],
        ["0399cbe", "2026-12-11 03:37:41 +08:00", "auberginee", "Add task-oriented Swing GUI and live operations dashboard"],
        ["139fe7b", "2026-12-11 03:37:43 +08:00", "auberginee", "Verify Derby workflows with tests and document GUI screens"],
        ["4ed4f19", "2026-12-11 03:41:25 +08:00", "auberginee", "Fix DAO job search to include visitor names"],
    ]
    add_table(
        doc,
        ["Hash", "Date", "Author", "Message"],
        commit_rows,
        [2.2, 4.3, 3.2, 7.0],
        font_size=8.6,
    )
    doc.add_paragraph(
        "The .git directory is inside the project folder. This local history is genuine and "
        "contains separate commits for the architecture, GUI and verification work. A GitHub "
        "link must be added if the final submission is pair work."
    )
    doc.add_heading("8.1 AI-generated defect found and fixed", level=2)
    doc.add_paragraph(
        "The generated DAO search matched job IDs, visitor IDs, item descriptions, faults and "
        "statuses, but it omitted the visitor name even though service-level search included that "
        "field. A regression test reproduced the defect: searching for visitor Mei returned zero "
        "jobs when one matching job existed. Commit 4ed4f19 joined jobs to visitors and searched "
        "the visitor name as well. The regression test and the full 11-test suite now pass."
    )

    doc.add_page_break()
    doc.add_heading("Appendix A AI usage log", level=1)
    doc.add_paragraph(
        "This log records the development session that produced the Project 2 technical "
        "scaffold. Verify and extend it with any prompts used in your own conversations so "
        "that the final log reflects the complete team process."
    )
    ai_rows = [
        [
            "Requirements",
            "Extract Project 2 requirements and marking evidence from the attached 16-page assessment brief.",
            "Scope summary, evidence checklist and continuation assumption based on existing FixFlow Project 1.",
            "Academic judgement on topic, expected assessment outcome and final feature priorities remains with the student.",
        ],
        [
            "Architecture",
            "Design a layered Java GUI extension with Derby, DAO, repository, design patterns and tests.",
            "Generated package structure, interfaces, transactions and responsibility boundaries.",
            "Student must personally evaluate pattern choices and identify any AI design limitation.",
        ],
        [
            "Implementation",
            "Create complete Swing screens for visitors, repairers, sessions, jobs and a live dashboard.",
            "GUI and persistence code, error handling, matching rules and event refresh.",
            "Student should review the final code, understand each class and identify human-selected business rules.",
        ],
        [
            "Testing",
            "Create meaningful JUnit 4 tests for database operations and key business logic.",
            "Eleven tests covering normal, boundary and invalid cases.",
            "Student should personally explain why each test case matters to the clinic workflow.",
        ],
        [
            "Debugging",
            "Build, run GUI screenshots and correct generated defects.",
            "Fixed test compilation ambiguity and a screenshot-runner EDT deadlock; verified transactional rollback.",
            "Student must record any additional AI-generated defects found in their own later work.",
        ],
    ]
    add_table(
        doc,
        ["Development area", "Representative prompt", "AI-assisted output", "Human judgement"],
        ai_rows,
        [2.7, 5.2, 5.2, 5.1],
        font_size=8.2,
    )
    add_author_response(
        doc,
        "Confirm which parts you personally directed, changed or rejected. Add missing prompts "
        "or remove any row that does not accurately describe your final development process.",
    )

    doc.add_page_break()
    doc.add_heading("Appendix B Contribution report", level=1)
    contribution_rows = [
        ["Student 1", "Add name and ID", "Add percentage", "Add concrete design, implementation, testing and video tasks."],
        ["Student 2", "Add name and ID or remove row", "Add percentage", "Add concrete contribution evidence."],
    ]
    add_table(
        doc,
        ["Member", "Identification", "Contribution", "Evidence"],
        contribution_rows,
        [2.6, 4.0, 2.7, 9.0],
        font_size=8.8,
    )

    doc.add_heading("Appendix C Demonstration video checklist", level=1)
    video_items = [
        "Show the working GUI from visitor registration through queue, assignment and status update.",
        "Show that Derby data is still present after restarting the application.",
        "Outline the UI, service, repository, DAO and domain packages at a high level.",
        "Explain how GenAI was used, including one generated design or code issue that you corrected.",
        "For Project 2, show one AI-generated defect with its corrective commit and test.",
        "Keep the video within 10 minutes and ensure every group member speaks if the work is shared.",
    ]
    for item in video_items:
        paragraph = doc.add_paragraph(style="List Bullet")
        paragraph.add_run(item)

    doc.core_properties.title = "FixFlow Project 2 Technical Report Draft"
    doc.core_properties.subject = "Swing, Derby and test evidence for the FixFlow campus repair clinic"
    doc.core_properties.author = "auberginee"
    doc.core_properties.keywords = "FixFlow, Java, Swing, Derby, JUnit 4, Project 2"
    doc.save(OUTPUT)
    print(OUTPUT)


if __name__ == "__main__":
    build_document()
