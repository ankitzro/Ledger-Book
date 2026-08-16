# PRODUCT REQUIREMENTS DOCUMENT (PRD)
## Typography & Text Size System Architecture

**Project:** Ledger & Expense Management Android App  
**Document Type:** Design System & Typography Specification  
**Version:** 2.0 (Optimized Compact Typography)  
**Date:** August 2026  

---

## 1. Executive Summary & Design Principles

The typography architecture in this application follows a strict 7-level hierarchical scale designed for high information density, fast visual scanning, and optimal touch target ergonomics on Android mobile displays.

### Key Principles:
1. **Information Density:** Typography is scaled down (11sp - 18sp) to fit comprehensive financial records without awkward line wrapping.
2. **Visual Hierarchy:** Distinct font weights (`Bold`, `ExtraBold`, `SemiBold`, `Medium`, `Regular`) create instant visual separation between screen titles, card labels, metadata, and amounts.
3. **Accessibility & Clarity:** Touch targets remain standard (min 48dp) while text sizes strictly maintain minimum legibility guidelines across device display densities.

---

## 2. Global Typography Hierarchy (7-Tier Scale)

```
===================================================================================
TIER   NAME                   FONT SIZE   FONT WEIGHT     COLOR ROLE / FUNCTION
===================================================================================
Tier 1 Hero / Big Totals       22sp - 28sp  ExtraBold       Primary Net Balance, Dash Hero
Tier 2 Modal & Screen Titles   18sp        ExtraBold / Bold Primary Content / Dialog Headings
Tier 3 Primary Amounts         16sp - 18sp  Bold            Financial Figures (+₹ / -₹)
Tier 4 Section Headings        15sp        ExtraBold       Category / Bank Section Headers
Tier 5 Form Input Values       15sp        Medium          Typed User Entry Text
Tier 6 Card Titles / Items     13sp - 14sp  Bold / SemiBold Party Name, Bank Name, Notes
Tier 7 Labels / Caption / Meta 12sp        Regular / Bold  Dates, Pay Modes, Subtext, Labels
Tier 8 Navigation Bar          11sp        Bold / Medium   Bottom Navigation Labels
===================================================================================
```

---

## 3. Core Typography Design Tokens (`Type.kt`)

| Token Name | Font Size | Font Weight | Line Height | Application Scope |
| :--- | :--- | :--- | :--- | :--- |
| `heroDisplay` | **28.sp** | `FontWeight.ExtraBold` | 34.sp | Dashboard Net Balance Hero Card |
| `summaryValue` | **20.sp** | `FontWeight.ExtraBold` | 24.sp | Cash In / Cash Out Summary Cards |
| `dialogTitle` | **18.sp** | `FontWeight.ExtraBold` | 22.sp | Modal Headers (Add Txn, Business Profile, Bank) |
| `sectionTitle` | **15.sp** | `FontWeight.ExtraBold` | 18.sp | Section Headers ("YOUR BANKS", "ALL BANK ACTIVITY") |
| `inputValue` | **15.sp** | `FontWeight.Medium` | 18.sp | Text typed inside OutlinedTextFields |
| `cardTitle` | **14.sp** | `FontWeight.Bold` | 17.sp | Party Card Name, Expense Category Name |
| `itemNote` | **13.sp** | `FontWeight.SemiBold` | 16.sp | Transaction Reason, Description, Sub-titles |
| `captionMeta` | **12.sp** | `FontWeight.Regular` | 14.sp | Dates (DD/MM/YYYY), Pay Mode, Bank Subtext |
| `fieldLabel` | **12.sp** | `FontWeight.Bold` | 14.sp | OutlinedTextField Floating Labels |
| `bottomNavLabel` | **11.sp** | `FontWeight.Bold` / `Medium` | 13.sp | Bottom Navigation Bar Labels |

---

## 4. Screen-by-Screen Typography Matrix

### A. Navigation Architecture (`MainActivity.kt`)
* **Active Navigation Item**: `11.sp` | `FontWeight.Bold` | `#1D4ED8` | Icon: `20.dp`
* **Inactive Navigation Item**: `11.sp` | `FontWeight.Medium` | `#64748B` | Icon: `18.dp`
* **Container Spec**: Compact vertical padding (`2.dp`) to conserve screen space.

### B. Dashboard Screen (`DashboardScreen.kt`)
* **Net Balance Heading**: `28.sp` | ExtraBold
* **Summary Cards (Total In / Total Out)**: `20.sp` | ExtraBold
* **Recent Activity Section Header**: `15.sp` | ExtraBold
* **Recent Transaction Title**: `14.sp` | Bold
* **Date & Pay Mode Metadata**: `12.sp` | Regular
* **Transaction Amount Display**: `16.sp` | Bold (Income Green / Expense Red)

### C. Parties & Expenses Screens (`PartiesScreen.kt`, `ExpensesScreen.kt`)
* **Party / Category Name**: `14.sp` | Bold
* **Contact Phone Number**: `12.sp` | Regular
* **Party Balance / Category Expense Amount**: `16.sp` | ExtraBold

### D. Detail Screens (`PartyDetailScreen.kt`, `ExpenseDetailScreen.kt`)
* **Header Summary Amount**: `20.sp` | ExtraBold
* **Transaction Description / Remark**: `13.sp` | SemiBold
* **Transaction Metadata** (`Date • Mode • Bank`): `12.sp` | Regular
* **Transaction Amount**: `15.sp` | Medium

### E. Banking & Cash Screens (`BankingScreen.kt`, `BankDetailScreen.kt`, `CashHistoryScreen.kt`)
* **Bank Card Title**: `15.sp` | Bold
* **Account Type Subtext**: `12.sp` | Regular
* **Section Title** ("YOUR BANKS" / "ALL BANK ACTIVITY"): `15.sp` | ExtraBold
* **Activity Item Title**: `14.sp` | SemiBold
* **Cash Adjustment Reason**: `13.sp` | SemiBold
* **Adjustment Amount**: `15.sp` | Medium

### F. Reports Screen (`ReportScreen.kt`)
* **Summary Boxes (In / Out / Net)**: `16.sp` | ExtraBold
* **Filter Dropdown Field Label**: `12.sp` | Regular
* **Filter Selected Value Text**: `14.sp` | SemiBold
* **Report Transaction Title**: `13.sp` | SemiBold
* **Date & Category Subtext**: `12.sp` | Regular

---

## 5. Modal Dialogs & Input Forms (`Dialogs.kt`)

```
+-------------------------------------------------------------------------+
| Dialog Title Header                 18sp | ExtraBold                    |
+-------------------------------------------------------------------------+
| [ Floating Field Label              12sp | Bold / Regular            ]  |
| [ User Input Value                  15sp | Medium                    ]  |
+-------------------------------------------------------------------------+
| [ Amount Field Label                12sp | Bold                      ]  |
| [ Amount Value Entry                18sp - 20sp | Bold               ]  |
+-------------------------------------------------------------------------+
| [ Contact Picker Action Button      13sp | Bold                      ]  |
| [ Primary Action Button (Save)      14sp | Bold                      ]  |
+-------------------------------------------------------------------------+
```

---

## 6. Color Coding & Typography Pairing

| Role | Text Color (Hex / Theme) | Associated Typography |
| :--- | :--- | :--- |
| **Income / Cash In / Add** | `#16A34A` (Green) | `16sp` / `18sp` ExtraBold |
| **Expense / Cash Out / Remove** | `#DC2626` (Red) | `16sp` / `18sp` ExtraBold |
| **Primary Text** | `#0F172A` (Slate 900) / Surface On-Surface | `14sp` / `15sp` Bold / Medium |
| **Secondary / Subtext** | `#64748B` (Slate 500) / On-Surface Variant | `12sp` Regular |
| **Active Nav Icon & Text** | `#1D4ED8` (Blue 700) | `11sp` Bold |

---

## 7. File Distribution & Export Details

This document is saved as a structured project artifact at:
- **File Path:** `/TYPOGRAPHY_PRD.md` (Root Directory)
- **Format:** Standard Markdown (`.md`) - fully formatted with tables, ASCII diagrams, and structured code blocks.
- **Export Availability:** Included in project ZIP export and GitHub synchronization.

---
*End of Document.*
