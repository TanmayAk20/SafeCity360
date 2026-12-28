# SafeCity360

**Smart Public Safety & Crowd Monitoring System**

SafeCity360 is a hybrid Java Servlet/JSP web portal with standalone Python computer vision workers for monitoring public-space crowd density, logging missing-person detections, managing police helpline branches, publishing city news, and browsing monitored locations.

> **Maintainer / Customization:** Tanmay Shewale – Project Customization and GitHub Preparation  
> *Note: Original upstream authorship of portions of the base project and template assets is unverified. All observed third-party library notices are preserved in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).*

> **Independent User Configuration Notice:**  
> **Each downloader owns and configures their own database, Admin account, Gmail credentials, and Roboflow API key. No original developer credentials are shared.**

---

## Implemented Features

### Web Portal (`src/`, `WebContent/*.jsp`)
- **Role-Based Access (`ADMIN`, `POLICE`, `USER`):**
  - Centralized server-side authorization via `security.AuthFilter` (`@WebFilter("/*")`, Jakarta Servlet 6.0) with session-based role enforcement and security headers.
  - Salted `PBKDF2WithHmacSHA256` password hashing (`security.PasswordUtil`, 120,000 iterations, constant-time comparison).
  - One-time local CLI admin bootstrap (`security.AdminBootstrap`) that accepts no CLI password arguments and locks automatically once an admin row exists.
- **Admin Dashboard:** Manage police helpline branches, monitored locations, city news, missing-person records, crowd density views, and detection logs.
- **Police Branch Dashboard:** Report, view, and delete missing-person records; view crowd density, detection logs, locations, and city news.
- **Public User Portal:** Register, sign in, manage profile, submit/view missing-person reports, check crowd density, view locations, and read city news.
- **Safe File Handling:** Uploads validated by extension allowlist, magic-byte inspection, and size caps, saved with UUID filenames outside `WebContent/` via `UPLOAD_BASE_DIR`, and served safely through `ImageDisplayServlet` and `FileDownloadServlet`.

### Computer Vision Workers (`WebContent/*.py`, run standalone)
- **`run_crowd_monitoring.py`**: Reads a webcam feed with OpenCV, encodes reference faces with `face_recognition` (HOG model), tracks faces via CSRT trackers, classifies crowd density (`LOW` / `MEDIUM` / `HIGH`), updates `crowd_status` and `findlog` in MariaDB, and optionally sends SMTP alerts.
- **`run_weapon_and_faces.py`**: Reads a webcam feed with OpenCV, runs `face_recognition` matching and Roboflow inference (`weapon-detection-f1lih/1`), logs detections to `detected_weapons`, and optionally sends SMTP alerts.

Direct HTTP access to `.py`, `.ipynb`, `.sql`, `.env`, dotfiles, and upload directories inside `WebContent/` is blocked by `AuthFilter`.

---

## Technology Stack

- **Backend:** Java 11+ (compiled with `--release 11`), Jakarta Servlet 6.0 (`jakarta.servlet.*`), Jakarta Pages 3.1 (JSP)
- **Target Servlet Container:** Apache Tomcat 10.1.x (verified on Tomcat 10.1.63)
- **Database:** MariaDB 10.11.x (`tracion_tech` default DB name) via `mariadb-java-client-3.5.11.jar` (`org.mariadb.jdbc.Driver`, `jdbc:mariadb://`)
- **File Uploads:** Standard Jakarta Servlet 6 `@MultipartConfig` & `jakarta.servlet.http.Part` (no Commons FileUpload dependency)
- **Frontend:** HTML/CSS, Bootstrap 4.0.0 (local) & 4.6.2 (CDN on selected pages), Font Awesome 4.7.0 / 5.0.6, jQuery 2.2.3 (local) & 3.6.0 (CDN)
- **Computer Vision:** Python (originally 3.11.0 per notebook metadata), OpenCV (`opencv-contrib-python`), `face_recognition`, `dlib`, `mysql-connector-python` (wire-compatible with MariaDB 10.11), Roboflow `inference`, `supervision`

---

## Repository Structure

```text
SafeCity360/
├── src/
│   ├── DBConnection/          # AppConfig, DbClass, DbConnectionTest, deprecated GetSet
│   ├── security/              # AuthFilter, AdminBootstrap, PasswordUtil, FileUploadUtil, HtmlEscape
│   └── servlets/              # 27 Servlet endpoints + deprecated Getvalues
├── WebContent/
│   ├── WEB-INF/
│   │   ├── lib/               # Runtime JARs (see THIRD_PARTY_NOTICES.md)
│   │   └── web.xml            # Jakarta Servlet 6.0 descriptor (welcome: welcome.jsp)
│   ├── css/, js/, fonts/, webfonts/, images/
│   ├── *.jsp                  # Admin, Police Branch, User, and CRUD views
│   ├── run_crowd_monitoring.py
│   └── run_weapon_and_faces.py
├── database/
│   └── schema.sql             # Reconstructed MariaDB schema (schema only, no personal data)
├── .env.example               # Placeholder environment variables only
├── .gitignore
├── requirements.txt           # Python CV dependencies (unpinned)
├── THIRD_PARTY_NOTICES.md     # Third-party library & dependency review notes
└── README.md
```

---

## Complete Windows Local Installation Guide

> **Important:** Java / Tomcat does **not** automatically read a `.env` file. Set environment variables in Windows PowerShell (or in Tomcat's `setenv.bat`) before starting the app. Never commit a real `.env` file.

### 1. Download the Repository
Clone or extract the repository to a local folder (for example, `C:\Projects\SafeCity360`).

### 2. Install Java
Install **JDK 11 or later** (LTS recommended; tested with Eclipse Temurin OpenJDK 25.0.5 LTS using `--release 11`) and ensure `java` and `javac` are on `PATH`:
```powershell
java -version
javac -version
```

### 3. Configure Apache Tomcat 10.1.x
Install **Apache Tomcat 10.1.x** (Jakarta EE 10 — Servlet 6.0 / JSP 3.1; verified with **Tomcat 10.1.63**).  
Do **not** use Tomcat 9 or older (`javax.servlet`), and do **not** bundle `jakarta.servlet-api.jar` inside `WEB-INF/lib/`.

### 4. Install MariaDB 10.11.x (e.g., via XAMPP)
Start MariaDB (for example, from the XAMPP Control Panel — target verified syntax: **MariaDB 10.11.16**) and verify `mysql.exe` / `mariadb.exe` is reachable.

### 5–7. Create Your Local Database, Dedicated User, and Import Schema
Connect as your local MariaDB admin account and create an isolated database and least-privilege user (never use `root` with an empty password):

```sql
CREATE DATABASE tracion_tech CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'tracion_app'@'localhost' IDENTIFIED BY '<YOUR_STRONG_RANDOM_PASSWORD>';
GRANT SELECT, INSERT, UPDATE, DELETE ON tracion_tech.* TO 'tracion_app'@'localhost';
FLUSH PRIVILEGES;
```

Import the reconstructed schema:
```powershell
mysql -u tracion_app -p tracion_tech < database\schema.sql
```

*(Schema note: No original `.sql` dump existed. Columns marked `[INFERRED]` in [database/schema.sql](database/schema.sql) were inferred from SQL queries in the source code and should be verified against any live database dump you maintain.)*

### 8. Configure Database & Storage Environment Variables (PowerShell)
```powershell
$env:DB_HOST = "127.0.0.1"
$env:DB_PORT = "3306"
$env:DB_NAME = "tracion_tech"            # optional; defaults to tracion_tech
$env:DB_USERNAME = "tracion_app"
$env:DB_PASSWORD = "<YOUR_STRONG_RANDOM_PASSWORD>"
$env:UPLOAD_BASE_DIR = "C:\TracionTechData\uploads"   # outside WebContent/
$env:ALLOW_LEGACY_PLAINTEXT_LOGIN = "false"
```

Compile the Java source into a build directory (e.g., `build\classes`) using Tomcat 10.1's `servlet-api.jar` and `jsp-api.jar`, then run the built-in connection and table test:
```powershell
$tomcat = "C:\path\to\apache-tomcat-10.1.63"
$cp = "$tomcat\lib\servlet-api.jar;$tomcat\lib\jsp-api.jar;WebContent\WEB-INF\lib\*"
New-Item -ItemType Directory -Force -Path build\classes | Out-Null
$srcs = Get-ChildItem -Recurse -Path src -Filter *.java | ForEach-Object { $_.FullName }
javac --release 11 -encoding UTF-8 -cp $cp -d build\classes $srcs

java -cp "build\classes;$cp" DBConnection.DbConnectionTest
```

### 9. Create Your First Admin Account Securely
There is **no** default admin account and **no** public admin registration page. Run the local-only interactive bootstrap tool with **no** command-line arguments:

```powershell
java -cp "build\classes;$cp" security.AdminBootstrap
```
- Prompts interactively for display name, email, and masked password (minimum 10 characters) + confirmation.
- Refuses passwords passed as CLI arguments.
- Stores only a salted `PBKDF2WithHmacSHA256` hash in `admins`.
- Locks automatically once the first row exists in `admins`.

### 10. Configure Optional Gmail SMTP (Your Own Account)
Email alerts in the Python CV workers are **optional**. If omitted, the scripts log `[INFO] SMTP is not configured; skipping email alert.` and continue running normally.

To enable alerts with your own Gmail account:
1. Enable **2-Step Verification** on your Google Account.
2. Open Google Account → Security → **App passwords** and generate a dedicated 16-character App Password.
3. Set these variables in your local PowerShell session (or private `.env` loaded by `python-dotenv`):
   ```powershell
   $env:SMTP_HOST = "smtp.gmail.com"
   $env:SMTP_PORT = "587"
   $env:SMTP_USERNAME = "<your-email@gmail.com>"
   $env:SMTP_PASSWORD = "<your-16-char-app-password>"
   $env:SMTP_FROM = "<your-email@gmail.com>"
   $env:ALERT_RECIPIENT = "<recipient-email@example.com>"
   ```

### 11. Configure Optional Roboflow API Key (Your Own Account)
Weapon detection uses the public Roboflow Universe model `weapon-detection-f1lih/1` (CC BY 4.0: https://universe.roboflow.com/test-7awfy/weapon-detection-f1lih).
If `ROBOFLOW_API_KEY` is omitted, only weapon detection is disabled; face recognition and crowd monitoring continue running.

1. Create your own Roboflow account and copy your authorized API key.
2. Set locally:
   ```powershell
   $env:ROBOFLOW_API_KEY = "<YOUR_ROBOFLOW_API_KEY>"
   $env:ROBOFLOW_MODEL_ID = "weapon-detection-f1lih/1"
   ```

### 12. Install Python Dependencies (Recommended: Python 3.11)
Original notebook metadata used **Python 3.11.0**. `dlib` and `face_recognition` require CMake and C++ Build Tools (or compatible prebuilt wheels) on Windows and may not have wheels for Python 3.15+.
```powershell
py -3.11 -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
```

### 13. Start the Java/JSP Web Application
Copy the same `DB_*` and `UPLOAD_BASE_DIR` variables into Tomcat's `bin\setenv.bat`:
```bat
set "DB_HOST=127.0.0.1"
set "DB_PORT=3306"
set "DB_NAME=tracion_tech"
set "DB_USERNAME=tracion_app"
set "DB_PASSWORD=<YOUR_STRONG_RANDOM_PASSWORD>"
set "UPLOAD_BASE_DIR=C:\TracionTechData\uploads"
```
Deploy `WebContent/` (with compiled `build\classes` placed in `WEB-INF\classes`) as `TracionTech` in Tomcat, start Tomcat, and open:
`http://localhost:8080/TracionTech/welcome.jsp`

### 14. Start the Python Computer Vision Workers (Standalone)
With `DB_*`, `UPLOAD_BASE_DIR`, and optional `SMTP_*` / `ROBOFLOW_API_KEY` set:
```powershell
python WebContent\run_crowd_monitoring.py
python WebContent\run_weapon_and_faces.py
```

### 15. Troubleshooting
- **`Missing required configuration environment variable`**: Ensure `DB_HOST`, `DB_USERNAME`, and `DB_PASSWORD` are set in the same terminal or Tomcat `setenv.bat`. Java does not auto-read `.env`.
- **`SQLState=28000` / Access denied**: Verify your MariaDB user name, password, and `GRANT` permissions on `tracion_tech`.
- **`Unable to open camera source`**: Confirm a webcam is connected and not in use by another app, or adjust `CAMERA_INDEX`.
- **`Missing required package: cv2 / face_recognition / dlib`**: Activate your Python 3.11 virtual environment and install `requirements.txt`.
- **Upgrading legacy JARs:** Legacy `commons-fileupload-1.2.2.jar`, `commons-io-2.4.jar`, `mysql-connector-java-5.1.23-bin.jar`, and `mysql-connector-j-26.10.0.jar` have already been removed/archived; only `mariadb-java-client-3.5.11.jar` is bundled in `WebContent/WEB-INF/lib/`. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

---

## Known Limitations & Incomplete Features

- **`recognize.py` Missing (HTTP 501):** `FindMissingPersonServlet` and `FindMissingPersonPoliceServlet` safely return HTTP `501 Not Implemented` JSON because `recognize.py` was not present in the original source.
- **Simulated Crowd Fallback:** `CrowdDensityServlet` generates a random count only if no `people_count` parameter is posted.
- **Reconstructed Schema:** Verify `[INFERRED]` columns in `database/schema.sql` against your own database dump.
- **No Personal Data or Unverified Stock Assets Included:** All real missing-person photos, identity documents, raw notebooks, unverified JS scripts, W3layouts-derived CSS files, and unverified static images were archived privately outside this repository.

---

## Security: Optional External Integrations & Credential Handling

No original or third-party credentials are stored in or used by this repository:

1. **Gmail SMTP (`SMTP_*`) — Optional & Disabled by Default:** Email alerts in the Python CV workers are skipped cleanly whenever `SMTP_*` variables are not set. Users who want email alerts should supply their own SMTP credentials (for example, a dedicated Gmail App Password generated via Google Account → *Security* → *2-Step Verification* → *App passwords*).
2. **Roboflow (`ROBOFLOW_API_KEY`) — Optional & Disabled by Default:** Weapon detection is disabled cleanly when `ROBOFLOW_API_KEY` is omitted; face recognition and crowd monitoring continue running without it. Users who want weapon detection should supply their own authorized Roboflow API key.
3. **MariaDB `root` Password (Local XAMPP / phpMyAdmin):**
   - Back up `C:\xampp\phpMyAdmin\config.inc.php` outside XAMPP first.
   - Set a strong password for `'root'@'localhost'`, `'root'@'127.0.0.1'`, and `'root'@'::1'` in MariaDB (`ALTER USER ... IDENTIFIED BY '<STRONG_PASSWORD>'; FLUSH PRIVILEGES;`).
   - Edit `C:\xampp\phpMyAdmin\config.inc.php` to change `$cfg['Servers'][$i]['auth_type'] = 'config';` to `'cookie'`, set `AllowNoPassword = false`, configure a 32-character random `blowfish_secret`, and preserve the `pma` controluser settings.
   - Always run SafeCity360 with a dedicated least-privilege user (`tracion_app`), never `root`.

> *Note: Any legacy external credentials that existed in earlier archived copies of the project are no longer referenced anywhere in this repository.*

---

## Credits & Licensing

- **Maintainer / Customization:** Tanmay Shewale – Project Customization and GitHub Preparation
- **Third-Party Libraries & Template Review:** See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
- No root `LICENSE` file has been applied automatically pending review of unverified upstream authorship of portions of the base project and mixed third-party licenses (`MIT`, `BSD`, `SIL OFL`, `CC BY 4.0`, `WTFPL`, `LGPL-2.1-or-later`).
