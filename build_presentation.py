import os
import pptx
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN
from pptx.enum.shapes import MSO_SHAPE

def create_deck(output_path):
    prs = pptx.Presentation()
    prs.slide_width = Inches(13.333)
    prs.slide_height = Inches(7.5)
    blank_layout = prs.slide_layouts[6]

    # Color Palette Constants
    BG_DARK = RGBColor(15, 23, 42)        # Slate 900
    CARD_DARK = RGBColor(30, 41, 59)      # Slate 800
    BG_LIGHT = RGBColor(248, 250, 252)    # Slate 50
    CARD_LIGHT = RGBColor(255, 255, 255)  # Pure White
    BORDER_LIGHT = RGBColor(226, 232, 240)# Slate 200
    
    PRIMARY_BLUE = RGBColor(37, 99, 235)  # Electric Blue #2563EB
    ACCENT_CYAN = RGBColor(14, 165, 233)  # Sky Cyan #0EA5E9
    ACCENT_GREEN = RGBColor(16, 185, 129) # Emerald #10B981
    ACCENT_AMBER = RGBColor(245, 158, 11) # Amber #F59E0B
    ACCENT_RED = RGBColor(239, 68, 68)    # Rose Red #EF4444

    TEXT_DARK = RGBColor(15, 23, 42)      # Deep Navy
    TEXT_MUTED = RGBColor(100, 116, 139)  # Slate 500
    TEXT_BODY = RGBColor(51, 65, 85)      # Slate 700
    TEXT_WHITE = RGBColor(255, 255, 255)  # White
    TEXT_LIGHT_MUTED = RGBColor(148, 163, 184) # Slate 400

    def add_bg(slide, color):
        bg = slide.shapes.add_shape(MSO_SHAPE.RECTANGLE, 0, 0, Inches(13.333), Inches(7.5))
        bg.fill.solid()
        bg.fill.fore_color.rgb = color
        bg.line.fill.background()
        return bg

    def add_slide_header(slide, badge_text, title_text, subtitle_text):
        # Badge Pill
        badge = slide.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, Inches(0.8), Inches(0.45), Inches(2.8), Inches(0.36))
        badge.fill.solid()
        badge.fill.fore_color.rgb = RGBColor(238, 242, 255) # Indigo 50
        badge.line.color.rgb = RGBColor(199, 210, 254)      # Indigo 200
        badge.line.width = Pt(1)
        tf_b = badge.text_frame
        tf_b.word_wrap = True
        tf_b.margin_left = tf_b.margin_right = tf_b.margin_top = tf_b.margin_bottom = 0
        p_b = tf_b.paragraphs[0]
        p_b.text = badge_text.upper()
        p_b.font.size = Pt(10)
        p_b.font.bold = True
        p_b.font.color.rgb = PRIMARY_BLUE
        p_b.alignment = PP_ALIGN.CENTER

        # Title and Subtitle Box
        header_box = slide.shapes.add_textbox(Inches(0.8), Inches(0.85), Inches(11.733), Inches(1.1))
        tf_h = header_box.text_frame
        tf_h.word_wrap = True
        tf_h.margin_left = tf_h.margin_right = tf_h.margin_top = tf_h.margin_bottom = 0
        
        p_title = tf_h.paragraphs[0]
        p_title.text = title_text
        p_title.font.size = Pt(26)
        p_title.font.bold = True
        p_title.font.color.rgb = TEXT_DARK
        
        p_sub = tf_h.add_paragraph()
        p_sub.text = subtitle_text
        p_sub.font.size = Pt(13)
        p_sub.font.color.rgb = TEXT_MUTED
        p_sub.space_before = Pt(4)

    # =========================================================================
    # SLIDE 1: TITLE & OVERVIEW (Hero Dark Theme)
    # =========================================================================
    s1 = prs.slides.add_slide(blank_layout)
    add_bg(s1, BG_DARK)

    # Accent decorative top bar
    top_bar = s1.shapes.add_shape(MSO_SHAPE.RECTANGLE, 0, 0, Inches(13.333), Inches(0.12))
    top_bar.fill.solid()
    top_bar.fill.fore_color.rgb = PRIMARY_BLUE
    top_bar.line.fill.background()

    # Category Pill
    pill1 = s1.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, Inches(1.0), Inches(1.2), Inches(3.6), Inches(0.42))
    pill1.fill.solid()
    pill1.fill.fore_color.rgb = CARD_DARK
    pill1.line.color.rgb = PRIMARY_BLUE
    pill1.line.width = Pt(1.5)
    tf_p1 = pill1.text_frame
    p_p1 = tf_p1.paragraphs[0]
    p_p1.text = "ACADEMIC INTELLIGENCE PLATFORM"
    p_p1.font.size = Pt(11)
    p_p1.font.bold = True
    p_p1.font.color.rgb = ACCENT_CYAN
    p_p1.alignment = PP_ALIGN.CENTER

    # Main Title
    t_box = s1.shapes.add_textbox(Inches(1.0), Inches(1.85), Inches(11.3), Inches(2.2))
    tf_t = t_box.text_frame
    tf_t.word_wrap = True
    tf_t.margin_left = tf_t.margin_right = tf_t.margin_top = tf_t.margin_bottom = 0

    p_t1 = tf_t.paragraphs[0]
    p_t1.text = "UNNATI AI"
    p_t1.font.size = Pt(50)
    p_t1.font.bold = True
    p_t1.font.color.rgb = TEXT_WHITE

    p_t2 = tf_t.add_paragraph()
    p_t2.text = "AI-Powered Academic Intelligence & Coaching Management System"
    p_t2.font.size = Pt(22)
    p_t2.font.color.rgb = ACCENT_CYAN
    p_t2.font.bold = True
    p_t2.space_before = Pt(6)

    # Description Card
    desc_card = s1.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, Inches(1.0), Inches(4.2), Inches(11.333), Inches(1.4))
    desc_card.fill.solid()
    desc_card.fill.fore_color.rgb = CARD_DARK
    desc_card.line.color.rgb = RGBColor(51, 65, 85)
    desc_card.line.width = Pt(1)
    tf_desc = desc_card.text_frame
    tf_desc.word_wrap = True
    tf_desc.margin_left = tf_desc.margin_right = Inches(0.3)
    tf_desc.margin_top = Inches(0.2)
    p_d = tf_desc.paragraphs[0]
    p_d.text = "A next-generation native Android system designed to transform coaching centers into data-driven academic ecosystems. Integrates high-volume operations (CSV bulk onboarding, attendance, fee ledgers) with intelligent academic diagnostics, automated learning recovery roadmaps, and instant AI-generated question papers."
    p_d.font.size = Pt(14)
    p_d.font.color.rgb = TEXT_LIGHT_MUTED
    p_d.line_spacing = 1.3

    # 3 Bottom Feature Capsules
    caps = [
        ("OFFLINE-FIRST FIRESTORE", "Zero latency local SQLite caching with seamless background cloud sync", PRIMARY_BLUE),
        ("AI LEARNING RECOVERY", "Automated diagnostics linking attendance drops to conceptual score deficits", ACCENT_CYAN),
        ("TOPIC TEST ENGINE", "Curriculum-aligned question paper generation with one-click PDF export", ACCENT_GREEN)
    ]
    card_w = Inches(3.6)
    spacing = Inches(0.26)
    left_start = Inches(1.0)

    for i, (head, sub, clr) in enumerate(caps):
        c_left = left_start + i * (card_w + spacing)
        box = s1.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, c_left, Inches(5.85), card_w, Inches(1.05))
        box.fill.solid()
        box.fill.fore_color.rgb = RGBColor(24, 33, 47)
        box.line.color.rgb = clr
        box.line.width = Pt(1.5)
        tf = box.text_frame
        tf.word_wrap = True
        tf.margin_left = tf.margin_right = Inches(0.2)
        tf.margin_top = Inches(0.12)
        p1 = tf.paragraphs[0]
        p1.text = head
        p1.font.size = Pt(11)
        p1.font.bold = True
        p1.font.color.rgb = clr
        p2 = tf.add_paragraph()
        p2.text = sub
        p2.font.size = Pt(10)
        p2.font.color.rgb = TEXT_LIGHT_MUTED
        p2.space_before = Pt(3)

    # =========================================================================
    # SLIDE 2: PROBLEM STATEMENT (Light Theme)
    # =========================================================================
    s2 = prs.slides.add_slide(blank_layout)
    add_bg(s2, BG_LIGHT)
    add_slide_header(s2, "Challenge & Context", "The Problem", "Operational Inefficiencies & Unaddressed Learning Gaps in Academic Coaching")

    prob_cards = [
        (
            "1. Fragmented Operations & Manual Burden",
            ACCENT_RED,
            [
                "Manual Student Registration: Single-entry student intake consumes massive administrative hours during batch admissions.",
                "Disjointed Attendance Logs: Paper records or basic spreadsheets fail to trigger proactive alerts when absenteeism patterns emerge.",
                "Disconnected Fee Tracking: Coaching owners struggle with real-time fee reconciliation across diverse batches and active sessions."
            ]
        ),
        (
            "2. Invisible Academic Deficits",
            ACCENT_AMBER,
            [
                "Superficial Marks Tracking: Aggregate percentages conceal specific conceptual weaknesses across syllabus topics.",
                "Missing Correlation: Instructors lack tools to correlate specific missed classes with subsequent test topic failure.",
                "Delayed Interventions: Academic decline is discovered only after terminal exam failure, making remedial help too late."
            ]
        ),
        (
            "3. Lack of Personalized Remediation",
            ACCENT_CYAN,
            [
                "One-Size-Fits-All Teaching: Struggling students fall further behind as uniform curriculum pacing advances.",
                "Time-Prohibitive Test Creation: Drafting customized assessment papers tailored to batch weakness requires hours of educator effort.",
                "No Structured Recovery: Absence of measurable, milestone-driven recovery tasks leaves student progress to guesswork."
            ]
        )
    ]

    p_w = Inches(3.64)
    p_gap = Inches(0.4)
    p_left = Inches(0.8)
    for i, (title, accent, bullets) in enumerate(prob_cards):
        c_left = p_left + i * (p_w + p_gap)
        card = s2.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, c_left, Inches(2.2), p_w, Inches(4.7))
        card.fill.solid()
        card.fill.fore_color.rgb = CARD_LIGHT
        card.line.color.rgb = BORDER_LIGHT
        card.line.width = Pt(1)

        # Top Accent Ribbon
        ribbon = s2.shapes.add_shape(MSO_SHAPE.RECTANGLE, c_left, Inches(2.2), p_w, Inches(0.1))
        ribbon.fill.solid()
        ribbon.fill.fore_color.rgb = accent
        ribbon.line.fill.background()

        # Text Frame
        tf = card.text_frame
        tf.word_wrap = True
        tf.margin_left = tf.margin_right = Inches(0.28)
        tf.margin_top = Inches(0.3)

        p0 = tf.paragraphs[0]
        p0.text = title
        p0.font.size = Pt(15)
        p0.font.bold = True
        p0.font.color.rgb = TEXT_DARK

        for b in bullets:
            parts = b.split(":", 1)
            p = tf.add_paragraph()
            p.space_before = Pt(14)
            p.font.size = Pt(11.5)
            p.line_spacing = 1.2
            
            run_head = p.add_run()
            run_head.text = "• " + parts[0] + ":"
            run_head.font.bold = True
            run_head.font.color.rgb = TEXT_DARK
            
            if len(parts) > 1:
                run_body = p.add_run()
                run_body.text = parts[1]
                run_body.font.color.rgb = TEXT_BODY

    # =========================================================================
    # SLIDE 3: THE PROPOSED SOLUTION (Light Theme)
    # =========================================================================
    s3 = prs.slides.add_slide(blank_layout)
    add_bg(s3, BG_LIGHT)
    add_slide_header(s3, "Comprehensive Innovation", "The Solution: UNNATI AI", "A Unified Ecosystem for High-Speed Coaching Operations & AI-Driven Academic Recovery")

    sol_cards = [
        (
            "Intelligent Coaching Operations",
            "High-Throughput Administration",
            PRIMARY_BLUE,
            [
                "Bulk CSV Student Onboarding: Full RFC 4180 compliant parser imports hundreds of student profiles in seconds with auto-column matching & preview.",
                "4-Way Daily Attendance: Multi-state tracking (Present, Absent, Late, Excused) with monthly batch ratios and instantaneous date switching.",
                "Financial Ledger: Real-time fee status tracking (Paid/Unpaid/Partial), monthly collection analytics, and batch-wise financial metrics."
            ]
        ),
        (
            "Academic Intelligence Engine",
            "Deep Diagnostic Analytics",
            ACCENT_CYAN,
            [
                "Multi-Topic Assessments: Evaluation categorized by syllabus topics (Algebra, Mechanics, Grammar) rather than generic lump-sum marks.",
                "Performance Correlation Matrix: Real-time correlation linking attendance gaps to topic score deficits per student.",
                "Early Warning Heatmap: Automated tagging of students into High-Risk, Moderate, and On-Track categories before exams."
            ]
        ),
        (
            "AI Learning Recovery Engine",
            "Generative Remediation & Testing",
            ACCENT_GREEN,
            [
                "Personalized Recovery Plans: Gemini AI analyzes low-scoring topics to generate custom 7-to-14 day remedial milestones.",
                "AI Question Paper Generator: Generates balanced multi-topic question papers with difficulty tiers (Easy, Medium, Hard).",
                "Instant PDF Document Export: Generates professional, printable PDF test papers directly from the mobile app for immediate classroom testing."
            ]
        )
    ]

    for i, (title, subtitle, accent, bullets) in enumerate(sol_cards):
        c_left = p_left + i * (p_w + p_gap)
        card = s3.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, c_left, Inches(2.2), p_w, Inches(4.7))
        card.fill.solid()
        card.fill.fore_color.rgb = CARD_LIGHT
        card.line.color.rgb = BORDER_LIGHT
        card.line.width = Pt(1)

        ribbon = s3.shapes.add_shape(MSO_SHAPE.RECTANGLE, c_left, Inches(2.2), p_w, Inches(0.1))
        ribbon.fill.solid()
        ribbon.fill.fore_color.rgb = accent
        ribbon.line.fill.background()

        tf = card.text_frame
        tf.word_wrap = True
        tf.margin_left = tf.margin_right = Inches(0.28)
        tf.margin_top = Inches(0.3)

        p0 = tf.paragraphs[0]
        p0.text = title
        p0.font.size = Pt(15)
        p0.font.bold = True
        p0.font.color.rgb = TEXT_DARK

        p_sub = tf.add_paragraph()
        p_sub.text = subtitle
        p_sub.font.size = Pt(10)
        p_sub.font.bold = True
        p_sub.font.color.rgb = accent
        p_sub.space_before = Pt(2)

        for b in bullets:
            parts = b.split(":", 1)
            p = tf.add_paragraph()
            p.space_before = Pt(14)
            p.font.size = Pt(11.5)
            p.line_spacing = 1.2
            
            run_head = p.add_run()
            run_head.text = "• " + parts[0] + ":"
            run_head.font.bold = True
            run_head.font.color.rgb = TEXT_DARK
            
            if len(parts) > 1:
                run_body = p.add_run()
                run_body.text = parts[1]
                run_body.font.color.rgb = TEXT_BODY

    # =========================================================================
    # SLIDE 4: TECH STACK & ARCHITECTURE (Light Theme)
    # =========================================================================
    s4 = prs.slides.add_slide(blank_layout)
    add_bg(s4, BG_LIGHT)
    add_slide_header(s4, "Engineering & Infrastructure", "Technology Stack & Architecture", "Modern Native Android Architecture Built for 60fps Performance & Offline Resilience")

    grid_items = [
        (
            "UI & Presentation Layer",
            PRIMARY_BLUE,
            [
                "100% Native Jetpack Compose: Declarative reactive UI eliminating legacy XML layouts.",
                "Material 3 Expressive System: Semantic color schemes supporting dynamic Light & Dark themes.",
                "Unidirectional Data Flow (UDF): Sealed UI states and StateFlow producing predictable, testable 60fps animations.",
                "Animated Transitions: Smooth horizontal tab transitions and animated FAB visibility."
            ]
        ),
        (
            "Clean Architecture & DI",
            ACCENT_CYAN,
            [
                "MVVM + Clean Architecture: Strict separation into Presentation, Domain (Business Rules), and Data Layers.",
                "Dagger-Hilt Dependency Injection: Centralized module provisioning across repositories, engines, and viewmodels.",
                "Domain Rule Engines: Dedicated AcademicIntelligenceEngine, AiLearningRecoveryEngine, and AiQuestionEngine."
            ]
        ),
        (
            "Database & Security Layer",
            ACCENT_GREEN,
            [
                "Firebase Cloud Firestore: Real-time snapshot listeners for instant multi-device data synchronization.",
                "Offline-First Architecture: Automatic SQLite local caching ensures zero interruption during network loss.",
                "Chunked Batch Writes: Executes high-volume batch commits (up to 450 items/batch) for atomic reliability.",
                "Enterprise Security: AndroidX Biometrics + Device PIN fallback + Google Credential Manager (zero hardcoded secrets)."
            ]
        ),
        (
            "AI Integration & PDF Services",
            ACCENT_AMBER,
            [
                "Gemini AI REST Integration: Structured prompts with JSON response schema enforcement for deterministic parsing.",
                "Server-Mediated Proxy: All AI API keys reside on a secure cloud endpoint, protecting client APK integrity.",
                "Native Android PDF Graphics: Custom Android PdfDocument engine rendering clean printable test sheets with school headers."
            ]
        )
    ]

    gw = Inches(5.66)
    gh = Inches(2.25)
    gx0 = Inches(0.8)
    gy0 = Inches(2.2)
    g_gap_x = Inches(0.4)
    g_gap_y = Inches(0.25)

    coords = [
        (gx0, gy0),
        (gx0 + gw + g_gap_x, gy0),
        (gx0, gy0 + gh + g_gap_y),
        (gx0 + gw + g_gap_x, gy0 + gh + g_gap_y)
    ]

    for (x, y), (title, accent, bullets) in zip(coords, grid_items):
        card = s4.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, x, y, gw, gh)
        card.fill.solid()
        card.fill.fore_color.rgb = CARD_LIGHT
        card.line.color.rgb = BORDER_LIGHT
        card.line.width = Pt(1)

        # Left Accent Border
        l_bar = s4.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, x, y, Inches(0.08), gh)
        l_bar.fill.solid()
        l_bar.fill.fore_color.rgb = accent
        l_bar.line.fill.background()

        tf = card.text_frame
        tf.word_wrap = True
        tf.margin_left = Inches(0.25)
        tf.margin_right = Inches(0.2)
        tf.margin_top = Inches(0.18)

        p0 = tf.paragraphs[0]
        p0.text = title
        p0.font.size = Pt(14)
        p0.font.bold = True
        p0.font.color.rgb = TEXT_DARK

        for b in bullets:
            parts = b.split(":", 1)
            p = tf.add_paragraph()
            p.space_before = Pt(4)
            p.font.size = Pt(10.5)
            p.line_spacing = 1.15

            run_head = p.add_run()
            run_head.text = "• " + parts[0] + ":"
            run_head.font.bold = True
            run_head.font.color.rgb = TEXT_DARK
            
            if len(parts) > 1:
                run_body = p.add_run()
                run_body.text = parts[1]
                run_body.font.color.rgb = TEXT_BODY

    # =========================================================================
    # SLIDE 5: CORE FEATURES & WORKING FLOW (Light Theme)
    # =========================================================================
    s5 = prs.slides.add_slide(blank_layout)
    add_bg(s5, BG_LIGHT)
    add_slide_header(s5, "System Operation", "Core Features & End-to-End Workflow", "How Data Flows from Batch Intake to Personalized Academic Recovery")

    steps = [
        (
            "STEP 01",
            "Data Ingestion & Attendance",
            PRIMARY_BLUE,
            [
                "CSV Bulk Import: Upload student call-sheets in 1 click with delimiter auto-detection.",
                "Daily 4-State Register: Fast swipe recording (P / A / L / E) with instant date switcher.",
                "Offline Local Sync: Data cached locally on device before background cloud commit."
            ]
        ),
        (
            "STEP 02",
            "Topic-Wise Assessments",
            ACCENT_CYAN,
            [
                "Custom Assessment Creation: Define multi-topic tests with allocated maximum marks.",
                "Granular Marks Recording: Enter student scores per subject topic rather than generic marks.",
                "Real-Time Class Aggregation: Instantly computes topic-wise averages and standard deviations."
            ]
        ),
        (
            "STEP 03",
            "AI Gap Diagnostics",
            ACCENT_AMBER,
            [
                "Correlation Analysis: Links attendance drops to specific topic score deficits.",
                "Deficit Flagging: Identifies specific sub-concepts where the student scored < 50%.",
                "Automated Triage: Segregates batches into High Risk, Moderate, and High Performer tiers."
            ]
        ),
        (
            "STEP 04",
            "Recovery & Test Export",
            ACCENT_GREEN,
            [
                "Milestone Roadmaps: Gemini AI synthesizes custom recovery targets per student.",
                "AI Question Generator: Creates balanced test papers targeting identified weak areas.",
                "Classroom PDF Export: Instant compilation of printable question papers on device."
            ]
        )
    ]

    step_w = Inches(2.7)
    step_gap = Inches(0.24)
    step_left = Inches(0.8)

    for i, (tag, title, accent, bullets) in enumerate(steps):
        c_left = step_left + i * (step_w + step_gap)
        card = s5.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, c_left, Inches(2.2), step_w, Inches(4.7))
        card.fill.solid()
        card.fill.fore_color.rgb = CARD_LIGHT
        card.line.color.rgb = BORDER_LIGHT
        card.line.width = Pt(1)

        # Top Accent Ribbon
        ribbon = s5.shapes.add_shape(MSO_SHAPE.RECTANGLE, c_left, Inches(2.2), step_w, Inches(0.1))
        ribbon.fill.solid()
        ribbon.fill.fore_color.rgb = accent
        ribbon.line.fill.background()

        tf = card.text_frame
        tf.word_wrap = True
        tf.margin_left = tf.margin_right = Inches(0.22)
        tf.margin_top = Inches(0.3)

        # Step Pill
        p_tag = tf.paragraphs[0]
        p_tag.text = tag
        p_tag.font.size = Pt(11)
        p_tag.font.bold = True
        p_tag.font.color.rgb = accent

        p0 = tf.add_paragraph()
        p0.text = title
        p0.font.size = Pt(14)
        p0.font.bold = True
        p0.font.color.rgb = TEXT_DARK
        p0.space_before = Pt(4)

        for b in bullets:
            parts = b.split(":", 1)
            p = tf.add_paragraph()
            p.space_before = Pt(12)
            p.font.size = Pt(11)
            p.line_spacing = 1.2

            run_head = p.add_run()
            run_head.text = "• " + parts[0] + ":"
            run_head.font.bold = True
            run_head.font.color.rgb = TEXT_DARK
            
            if len(parts) > 1:
                run_body = p.add_run()
                run_body.text = parts[1]
                run_body.font.color.rgb = TEXT_BODY

    # =========================================================================
    # SLIDE 6: RESULTS & FUTURE SCOPE (Light Theme)
    # =========================================================================
    s6 = prs.slides.add_slide(blank_layout)
    add_bg(s6, BG_LIGHT)
    add_slide_header(s6, "Impact & Horizon", "Results & Future Scope", "Quantified System Impact, Project Deliverables, and Long-Term Scalability")

    col_w = Inches(5.66)
    c1_left = Inches(0.8)
    c2_left = Inches(6.86)

    # Column 1: Delivered Results & Impact
    card_res = s6.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, c1_left, Inches(2.2), col_w, Inches(4.7))
    card_res.fill.solid()
    card_res.fill.fore_color.rgb = CARD_LIGHT
    card_res.line.color.rgb = BORDER_LIGHT
    card_res.line.width = Pt(1)

    ribbon1 = s6.shapes.add_shape(MSO_SHAPE.RECTANGLE, c1_left, Inches(2.2), col_w, Inches(0.1))
    ribbon1.fill.solid()
    ribbon1.fill.fore_color.rgb = ACCENT_GREEN
    ribbon1.line.fill.background()

    tf1 = card_res.text_frame
    tf1.word_wrap = True
    tf1.margin_left = tf1.margin_right = Inches(0.3)
    tf1.margin_top = Inches(0.3)

    p_r0 = tf1.paragraphs[0]
    p_r0.text = "Project Results & Current Deliverables"
    p_r0.font.size = Pt(16)
    p_r0.font.bold = True
    p_r0.font.color.rgb = TEXT_DARK

    res_items = [
        "90% Administrative Time Reduction: Instant bulk CSV student onboarding and one-click PDF question paper generation replace hours of manual data entry and drafting.",
        "Proactive Academic Intervention: The AI Learning Recovery Engine identifies conceptual gaps weeks before terminal exams, enabling timely remedial tutoring.",
        "100% Offline Resilience: Zero data loss during network dropouts; Firestore SQLite caching guarantees continuous operation in low-connectivity classrooms.",
        "Enterprise-Grade Security: Complete biometric authentication, encrypted credential storage, and zero API secret exposure in the APK binary."
    ]

    for item in res_items:
        parts = item.split(":", 1)
        p = tf1.add_paragraph()
        p.space_before = Pt(12)
        p.font.size = Pt(11.5)
        p.line_spacing = 1.25

        run_head = p.add_run()
        run_head.text = "✔ " + parts[0] + ":"
        run_head.font.bold = True
        run_head.font.color.rgb = RGBColor(22, 101, 52) # Dark Green
        
        if len(parts) > 1:
            run_body = p.add_run()
            run_body.text = parts[1]
            run_body.font.color.rgb = TEXT_BODY

    # Column 2: Future Scope & Roadmap
    card_fut = s6.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE, c2_left, Inches(2.2), col_w, Inches(4.7))
    card_fut.fill.solid()
    card_fut.fill.fore_color.rgb = CARD_LIGHT
    card_fut.line.color.rgb = BORDER_LIGHT
    card_fut.line.width = Pt(1)

    ribbon2 = s6.shapes.add_shape(MSO_SHAPE.RECTANGLE, c2_left, Inches(2.2), col_w, Inches(0.1))
    ribbon2.fill.solid()
    ribbon2.fill.fore_color.rgb = PRIMARY_BLUE
    ribbon2.line.fill.background()

    tf2 = card_fut.text_frame
    tf2.word_wrap = True
    tf2.margin_left = tf2.margin_right = Inches(0.3)
    tf2.margin_top = Inches(0.3)

    p_f0 = tf2.paragraphs[0]
    p_f0.text = "Future Scope & Expansion Roadmap"
    p_f0.font.size = Pt(16)
    p_f0.font.bold = True
    p_f0.font.color.rgb = TEXT_DARK

    fut_items = [
        "Multimodal Answer Sheet OCR: Incorporating Gemini Vision to automatically grade physical handwritten student test papers from camera scans.",
        "Automated Parent-Guardian Bridge: Integration of SMS / WhatsApp Business API for instant attendance alerts, fee receipts, and bi-weekly recovery cards.",
        "Multi-Branch Central Analytics: Role-based hierarchy allowing coaching franchises to benchmark comparative performance across multiple regional branches.",
        "Adaptive Student Self-Study Portal: Direct student-facing module offering interactive quiz practice matching their specific recovery plan topics."
    ]

    for item in fut_items:
        parts = item.split(":", 1)
        p = tf2.add_paragraph()
        p.space_before = Pt(12)
        p.font.size = Pt(11.5)
        p.line_spacing = 1.25

        run_head = p.add_run()
        run_head.text = "➔ " + parts[0] + ":"
        run_head.font.bold = True
        run_head.font.color.rgb = PRIMARY_BLUE
        
        if len(parts) > 1:
            run_body = p.add_run()
            run_body.text = parts[1]
            run_body.font.color.rgb = TEXT_BODY

    # Save presentation
    prs.save(output_path)
    print(f"Presentation successfully created at: {output_path}")

if __name__ == "__main__":
    out_file = os.path.abspath("UNNATI_Academic_Intelligence_Presentation.pptx")
    create_deck(out_file)
