# Third-Party Notices and License Review

This repository preserves original copyright and license headers inside every bundled third-party library. All previously flagged unverified third-party JS scripts, W3layouts-derived CSS stylesheets, and unverified static images have been **moved to the private archive outside this repository** and replaced with original CSS styling or verified libraries.

> **Root License Note:** No single blanket MIT `LICENSE` has been applied automatically because the repository combines custom application code, MIT/BSD/OFL/CC-BY/WTFPL frontend assets, and `LGPL-2.1-or-later` MariaDB Connector/J. Original upstream authorship of portions of the base project also remains unverified.

---

## 1. Bundled JavaScript & CSS Libraries (`WebContent/js/`, `WebContent/css/`)

Every remaining third-party library in this repository has a verified license header:

| Library / File | Version | License / Attribution Observed in Header |
|---|---|---|
| Bootstrap (`css/bootstrap.css`, `js/bootstrap.min.js`) | v4.0.0 | MIT License — Copyright 2011–2018 The Bootstrap Authors / Twitter, Inc. |
| Font Awesome (`css/font-awesome.css`, `fonts/`) | 4.7.0 | SIL OFL 1.1 (fonts) / MIT (CSS) — `@davegandy` (`http://fontawesome.io/license`) |
| Font Awesome Free (`css/fontawesome-all.css`, `webfonts/`) | 5.0.6 | CC BY 4.0 (icons) / SIL OFL (fonts) / MIT (CSS) |
| jQuery (`js/jquery-2.2.3.min.js`) | v2.2.3 | MIT License — Copyright jQuery Foundation |
| Kuma Gauge (`js/kuma-gauge.jquery.js`) | v0.2 | MIT License — Sam Bellen for Kunstmaan |
| Modernizr (`js/modernizr.js`) | v2.8.2 | BSD & MIT Licenses — Faruk Ates, Paul Irish, Alex Sexton |
| Moment.js (`js/moment.min.js`) | v2.12.0 | MIT License — Tim Wood, Iskren Chernev, Moment.js contributors |
| PIGNOSE Calender (`js/pignose.calender.js`) | v1.1.4 | MIT License — PIGNOSE (Oct 05, 2016) |
| prettyMaps (`js/prettymaps.js`) | 1.0.0 | WTFPL — Copyright 2014 Jean-Marc Goefpert |
| Raphaël (`js/raphael-min.js`) | 2.1.2 | MIT License — Copyright 2008–2012 Dmitry Baranovskiy / Sencha Labs |
| rumcaJS (`js/rumcaJS.js`) | — | MIT License — Sebastian Musiał (`https://github.com/sebastianmusial/rumcaJS`) |
| SimpleChart (`js/SimpleChart.js`) | — | MIT License — Copyright 2015 Monie Corleone |
| simplyCountdown (`js/simplyCountdown.js`) | v1.0.0 | MIT License — Vincent Loy |

---

## 2. Removed / Archived Unverified Assets (27 files — Not in Public Repo)

To eliminate licensing ambiguity, the following unverified assets were moved outside this repository to the private archive (no files were permanently deleted):

- **9 unheadered/unverified JS files** (0 active references): `amcharts.js`, `chart1.js`, `circle_bar.js`, `example.js`, `index.js`, `jquery.charts.js`, `percentage-circles.js`, `script.js`, `skycons.js`.
- **5 W3layouts-derived / legacy CSS files:** `style.css`, `style1.css`, `style2.css`, `style3.css`, `style4.css`. (`uploaddoc.jsp` was rewritten with original inline CSS + Bootstrap 4 / Font Awesome 5, removing all W3layouts classes.)
- **13 unverified static images (`WebContent/images/`):** `cctv.jpg`, `check.png`, `crime.webp`, `crime1.webp`, `crime3.jpg`, `crime4.png`, `crowd1.png`, `image.jpg`, `img2.jpg`, `img4.jpg`, `police.jpg`, `rime2.webp`, `wel.jpg`. Entry/login pages now use an original layered CSS gradient background.

---

## 3. Bundled Java Libraries (`WebContent/WEB-INF/lib/`)

| Bundled JAR | License | Verification Status |
|---|---|---|
| `mariadb-java-client-3.5.11.jar` | `LGPL-2.1-or-later` | Official MariaDB Connector/J 3.5.x from Maven Central (`org.mariadb.jdbc:mariadb-java-client:3.5.11`), SHA-1 & SHA-256 verified, bytecode major version `52` (Java 8/11+ compatible). |

### Removed Legacy Java Dependencies (Archived Privately)
- `commons-fileupload-1.2.2.jar` — unused (uploads use Jakarta Servlet 6 `@MultipartConfig` & `jakarta.servlet.http.Part`).
- `commons-io-2.4.jar` — unused.
- `mysql-connector-java-5.1.23-bin.jar` — EOL; replaced during earlier migration.
- `mysql-connector-j-26.10.0.jar` — replaced by `mariadb-java-client-3.5.11.jar` for native MariaDB 10.11 compatibility.
- `javax.servlet-3.1.1-sources.jar` — sources-only obsolete Java EE JAR; Jakarta Servlet 6.0 API is supplied by Apache Tomcat 10.1 at runtime.

---

## 4. External Services / Models

- **Roboflow Universe Weapon Detection Model:** `weapon-detection-f1lih/1` (`https://universe.roboflow.com/test-7awfy/weapon-detection-f1lih`) — published under **CC BY 4.0**. Users must supply their own authorized `ROBOFLOW_API_KEY` and comply with Roboflow terms and CC BY 4.0 attribution.
- **Google Fonts** (`Poppins`, `Great Vibes`, `Sekuya`) and **Bootstrap / jQuery CDNs** referenced on select JSP pages.
