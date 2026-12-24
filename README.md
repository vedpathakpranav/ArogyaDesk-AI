# ArogyDesk AI – Alisha Clinic Management System

**ArogyDesk AI** is a full-stack AI-powered clinic and medical laboratory report management system built for **Alisha Clinic** (Consulting Physician: **Dr. Alisha**). It combines role-based clinic workflows with OCR + Google Gemini AI medical report analysis, multilingual patient assistance (**Arogya AI Assistant** in English & Marathi), health trend tracking, and automatic Alisha Clinic preliminary medical PDF generation.

---

## 1. Key Features

- **Three Role-Based Portals**:
  - **Doctor (`DOCTOR` – Dr. Alisha)**: Clinic KPIs, today's appointments, patient directory, uploaded report review, AI summary inspection, clinical remarks (`REVIEWED`, `NEEDS_FURTHER_INVESTIGATION`, `FOLLOW_UP_REQUIRED`), and official PDF downloads.
  - **Receptionist (`RECEPTIONIST`)**: Patient registration, patient search, appointment booking/editing/cancellation, and daily schedules (strictly blocked from confidential medical reports and AI analyses).
  - **Patient (`PATIENT`)**: Self-registration, appointment booking, multi-format lab report upload, single & consolidated AI medical summaries, **Arogya AI Assistant** chatbot, **My Health Trends** charts, and downloadable Alisha Clinic summary PDFs.
- **AI Medical Report Analysis (PDFBox + Tesseract OCR + Gemini API)**:
  - Supports **PDF, JPG, JPEG, PNG** laboratory reports (CBC, Hemoglobin, Blood Sugar/FBS, HbA1c, Lipid Profile, LFT, KFT, Urine Routine, etc.).
  - Automatically extracts text directly from text-based PDFs via **Apache PDFBox**, and uses **Tesseract OCR** for scanned PDFs and report images.
  - Analyzes **single reports** or produces a **consolidated summary across multiple reports**, comparing only medically comparable tests and units.
  - Enforces non-diagnostic, non-prescriptive educational wording, flags urgent values, marks unreadable items for manual verification, and attaches a mandatory medical disclaimer.
- **Arogya AI Assistant**:
  - Patient-specific report-aware chatbot supporting **English** and **Marathi (मराठी)** with persisted conversation history and suggested questions.
- **My Health Trends**:
  - Compares previous vs. latest comparable laboratory values with matching units, displays numerical differences and interactive **Recharts** trend visualizations.
- **Official Alisha Clinic Medical PDFs**:
  - Generated on the backend via **OpenPDF** from actual saved MySQL analysis data, including unique Report IDs, test tables, doctor review status, remarks, and disclaimers.
- **30 Demo Patient Accounts & Excel Export**:
  - Automatically seeds 1 Doctor, 1 Receptionist, and 30 fictional demo patients (`PAT-1001` to `PAT-1030`) with BCrypt-hashed passwords and exports credentials to `documents/ArogyDesk_Patient_Login_Credentials.xlsx`.

---

## 2. Technology Stack

- **Frontend**: React 18, Vite 5, React Router, Axios, Recharts, Lucide Icons, Custom CSS (`#774D78`, `#AF8EB1`, `#B7D0CC`, `#F1E3C4`)
- **Backend**: Java 21, Spring Boot 3.3.5, Spring Web, Spring Data JPA, Spring Security (JWT + BCrypt), SpringDoc OpenAPI (Swagger)
- **Database**: MySQL 8 (`arogyadesk_ai_db`)
- **OCR & Document Processing**: Apache PDFBox 3.0.3, Tesseract OCR 5.x, OpenPDF 2.0.3, Apache POI 5.3.0
- **AI Provider**: Google Gemini REST API (`gemini-3.8-flash` primary with verified automatic fallback `gemini-3.5-flash-lite`, configurable via `GEMINI_MODEL` and `GEMINI_FALLBACK_MODEL`)

---

## 3. Project Structure

```text
ArogyDesk/
├── backend/                  # Spring Boot 3.3.5 + Java 21 REST API
├── frontend/                 # React + Vite web application
├── database/
│   └── schema.sql            # MySQL 8 database schema
├── documents/
│   └── ArogyDesk_Patient_Login_Credentials.xlsx  # Generated on backend startup
├── .env.example              # Environment variable template
├── .gitignore
└── README.md
```

---

## 4. Prerequisites & Software Installation

1. **Java 21 (JDK 21)** – Download Eclipse Temurin / Oracle JDK 21 and set `JAVA_HOME`.
2. **Apache Maven 3.9+** – Required to build and run the Spring Boot backend.
3. **Node.js 20+ & npm** – Required for the React + Vite frontend.
4. **MySQL Server 8.0** – Running locally on port `3306`.
5. **Tesseract OCR** (for scanned PDFs and JPG/PNG lab reports):
   - **Windows**: Install Tesseract OCR (`C:\Program Files\Tesseract-OCR\tesseract.exe`) or use Anaconda's `tesseract.exe`, and ensure `eng.traineddata` is present in `tessdata`.
   - Set `TESSERACT_PATH` and `TESSDATA_PREFIX` if Tesseract is not on your system `PATH`.
6. **Google Gemini API Key**:
   - Create an API key in [Google AI Studio](https://aistudio.google.com/).

---

## 5. MySQL Database Setup

1. Ensure MySQL 8 is running.
2. Execute the schema script (or let Spring Boot auto-create `arogyadesk_ai_db` via `createDatabaseIfNotExist=true`):
   ```bash
   mysql -u root -p < database/schema.sql
   ```

---

## 6. Environment Configuration

Copy `.env.example` or export the following environment variables before starting the backend:

| Variable | Description | Example |
|---|---|---|
| `DB_URL` | MySQL JDBC URL | `jdbc:mysql://localhost:3306/arogyadesk_ai_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` |
| `DB_USERNAME` | MySQL username | `root` |
| `DB_PASSWORD` | MySQL password | `your_mysql_password` |
| `GEMINI_API_KEY` | Google Gemini API Key | `AIza...` |
| `GEMINI_MODEL` | Primary Gemini model | `gemini-3.8-flash` |
| `GEMINI_FALLBACK_MODEL` | Fallback Gemini model (verified via Gemini API before use) | `gemini-3.5-flash-lite` |
| `GEMINI_RETRY_MAX_ATTEMPTS` | Retry attempts on temporary 503/429 errors | `3` |
| `GEMINI_RETRY_INITIAL_DELAY_MS` | Initial exponential backoff delay (ms) | `1000` |
| `JWT_SECRET` | 32+ char JWT signing secret | `ArogyDeskAISecureJwtSecretKeyForAlishaClinic2026!` |
| `TESSERACT_PATH` | Path to `tesseract.exe` (optional if on PATH) | `C:\Program Files\Tesseract-OCR\tesseract.exe` |
| `TESSDATA_PREFIX` | Path to `tessdata` folder (optional) | `C:\Program Files\Tesseract-OCR\tessdata` |

---

## 7. Running the Backend (Spring Boot)

In PowerShell from `backend/`:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.10"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "YOUR_MYSQL_PASSWORD"
$env:GEMINI_API_KEY = "YOUR_GEMINI_API_KEY"
mvn spring-boot:run
```

- Backend API runs at: `http://localhost:8080`
- Swagger UI runs at: `http://localhost:8080/swagger-ui.html`
- On startup, `StartupDataSeeder` creates the Doctor, Receptionist, and 30 Patient accounts in MySQL (idempotently) and generates:
  `documents/ArogyDesk_Patient_Login_Credentials.xlsx`

---

## 8. Running the Frontend (React + Vite)

In a second terminal from `frontend/`:

```bash
npm install
npm run dev
```

- Frontend runs at: `http://localhost:5173`
- Production build command: `npm run build`

---

## 9. Demo Login Credentials

### Staff Accounts
| Role | Name | Username | Password |
|---|---|---|---|
| **Doctor (Main Admin)** | Dr. Alisha | `dr_alisha` | `AlishaDoc@2026!` |
| **Receptionist** | Priya Kulkarni | `receptionist` | `ClinicRec@2026!` |

### 30 Demo Patient Accounts
All 30 patient accounts (`patient01` through `patient30`, Patient IDs `PAT-1001` through `PAT-1030`) are stored with BCrypt-hashed passwords in MySQL and documented with their temporary passwords in:

`documents/ArogyDesk_Patient_Login_Credentials.xlsx`

Example patient login:
- **Username**: `patient01`
- **Password**: `ArogyaP01_Xk9#2`
- **Role**: `PATIENT`

---

## 10. How to Test End-to-End AI Report Analysis

1. Log in as `patient01` (or register a new patient).
2. Navigate to **AI Report Analysis** (`/patient/reports`).
3. Drag & drop or browse a single PDF/JPG/PNG lab report (or multiple blood + urine reports).
4. Click **Upload & Extract** — verify PDFBox direct text extraction or Tesseract OCR extraction status.
5. Select 1 report for individual analysis or 2+ reports for consolidated analysis, then click **Analyze Selected Report(s)**.
6. View the 10-section AI summary and download/print the generated **Alisha Clinic Medical Summary PDF**.
7. Open **Arogya AI Assistant** to ask questions in English or Marathi using your report context.
8. Upload a newer report with matching test names/units and view **My Health Trends** for comparison charts.
9. Log in as **Dr. Alisha** (`dr_alisha`), open **AI Report Reviews**, review the summary, add doctor remarks, and mark it **Reviewed**.
