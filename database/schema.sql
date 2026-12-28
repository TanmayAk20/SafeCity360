-- ============================================================================
-- SafeCity360 - Reconstructed MariaDB / MySQL-Compatible Database Schema
-- ============================================================================
-- Target tested syntax: MariaDB 10.11.x (InnoDB, utf8mb4).
-- NOTE: No original .sql dump was present in the source project.
-- This schema is reconstructed strictly from SQL queries found in the
-- Java servlets, JSP pages, and Python computer vision scripts.
-- No real user data, personal records, or credentials are included.
-- Columns or constraints whose exact original types/lengths could not be
-- proven from source code are marked with: [INFERRED].
--
-- Recommended least-privilege DB user (run as DB admin, replace placeholders):
--   CREATE DATABASE tracion_tech CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
--   CREATE USER 'tracion_app'@'localhost' IDENTIFIED BY '<STRONG_RANDOM_PASSWORD>';
--   GRANT SELECT, INSERT, UPDATE, DELETE ON tracion_tech.* TO 'tracion_app'@'localhost';
--   FLUSH PRIVILEGES;
-- ============================================================================

CREATE DATABASE IF NOT EXISTS tracion_tech
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE tracion_tech;

-- ----------------------------------------------------------------------------
-- 1. admins (NEW - replaces original hardcoded AdminLogin credentials)
-- ----------------------------------------------------------------------------
-- Create your first admin account interactively (never via CLI args):
--   java -cp "<classes>;<mariadb-connector-jar>" security.AdminBootstrap
-- AdminBootstrap locks automatically once the first admin row exists.
CREATE TABLE IF NOT EXISTS admins (
    id INT NOT NULL AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(191) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_admins_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ----------------------------------------------------------------------------
-- 2. users (referenced by UserLoginServlet, UserRegisterServlet,
--           UpdateProfileServlet, myProfile.jsp)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id INT NOT NULL AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,                      -- [INFERRED length]
    email VARCHAR(191) NOT NULL,
    phone VARCHAR(30) NOT NULL,                      -- [INFERRED length]
    city VARCHAR(100) NOT NULL,                      -- [INFERRED length]
    password VARCHAR(255) NOT NULL,                  -- stores PBKDF2WithHmacSHA256 hash
    PRIMARY KEY (id),
    UNIQUE KEY uq_users_email (email),
    UNIQUE KEY uq_users_phone (phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ----------------------------------------------------------------------------
-- 3. police_helpline (referenced by BranchLogin, Add/Edit/Update/Delete
--                     PoliceHelpline, viewPoliceHelpline.jsp, run_crowd_monitoring.py)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS police_helpline (
    id INT NOT NULL AUTO_INCREMENT,
    station_name VARCHAR(150) NOT NULL,              -- [INFERRED length]
    officer_name VARCHAR(150) NOT NULL,              -- [INFERRED length]
    helpline_no VARCHAR(40) NOT NULL,                -- [INFERRED length]
    emergency_no VARCHAR(40) DEFAULT NULL,           -- [INFERRED length]
    email VARCHAR(191) NOT NULL,
    password VARCHAR(255) NOT NULL,                  -- stores PBKDF2WithHmacSHA256 hash
    address TEXT,                                    -- [INFERRED type]
    location VARCHAR(150) DEFAULT NULL,              -- [INFERRED length]
    state VARCHAR(100) DEFAULT NULL,                 -- [INFERRED length]
    city VARCHAR(100) DEFAULT NULL,                  -- [INFERRED length]
    pincode VARCHAR(20) DEFAULT NULL,                -- [INFERRED length]
    PRIMARY KEY (id),
    UNIQUE KEY uq_police_helpline_no (helpline_no),
    UNIQUE KEY uq_police_helpline_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ----------------------------------------------------------------------------
-- 4. missingpeople (referenced by AddMissingPeople, UserAddMissingPeople,
--                   Uploaddoc, Uploadimg, FileDownloadServlet,
--                   viewmissingpeople*.jsp, run_crowd_monitoring.py)
-- Note: Original FileDownloadServlet referenced a `file_data` BLOB column
-- while upload handlers stored `file_name` on disk. Reconciled to disk storage
-- using `file_name` (served safely via FileDownloadServlet).
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS missingpeople (
    id INT NOT NULL AUTO_INCREMENT,
    added_by_email VARCHAR(191) DEFAULT NULL,
    First_Name VARCHAR(100) NOT NULL,                -- [INFERRED length]
    Last_Name VARCHAR(100) NOT NULL,                 -- [INFERRED length]
    Father_Full_Name VARCHAR(150) DEFAULT NULL,      -- [INFERRED length]
    Mother_Full_Name VARCHAR(150) DEFAULT NULL,      -- [INFERRED length]
    Relative_Full_Name VARCHAR(150) DEFAULT NULL,    -- [INFERRED length]
    Age INT DEFAULT NULL,
    Gender VARCHAR(30) DEFAULT NULL,                 -- [INFERRED length]
    Eye_Colour VARCHAR(50) DEFAULT NULL,             -- [INFERRED length]
    Hair_Colour VARCHAR(50) DEFAULT NULL,            -- [INFERRED length]
    Height_IN_CM INT DEFAULT NULL,
    Weight_IN_KG INT DEFAULT NULL,
    Blood_Group VARCHAR(10) DEFAULT NULL,            -- [INFERRED length]
    Birth_Mark VARCHAR(255) DEFAULT NULL,            -- [INFERRED length]
    Phone_Number VARCHAR(30) DEFAULT NULL,           -- [INFERRED length]
    Address TEXT,                                    -- [INFERRED type]
    City VARCHAR(100) DEFAULT NULL,                  -- [INFERRED length]
    State VARCHAR(100) DEFAULT NULL,                 -- [INFERRED length]
    Nationality VARCHAR(100) DEFAULT NULL,           -- [INFERRED length]
    Occupation VARCHAR(100) DEFAULT NULL,            -- [INFERRED length]
    Last_Seen_Location VARCHAR(255) DEFAULT NULL,    -- [INFERRED length]
    Date_Of_Missing VARCHAR(50) DEFAULT NULL,        -- [INFERRED: JSP form posts date string]
    Image_Filename VARCHAR(255) DEFAULT NULL,
    file_name VARCHAR(255) DEFAULT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ----------------------------------------------------------------------------
-- 5. locations (referenced by AddLocation, UpdateLocation, DeleteLocation,
--               editLocation.jsp, *ViewLocations.jsp)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS locations (
    id INT NOT NULL AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,                      -- [INFERRED length]
    description TEXT,                                -- [INFERRED type]
    image_url VARCHAR(255) DEFAULT NULL,
    latitude VARCHAR(50) DEFAULT NULL,               -- [INFERRED type: servlet uses setString]
    longitude VARCHAR(50) DEFAULT NULL,              -- [INFERRED type: servlet uses setString]
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ----------------------------------------------------------------------------
-- 6. notifications (referenced by AddLocation.java)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS notifications (
    id INT NOT NULL AUTO_INCREMENT,                  -- [INFERRED]
    type VARCHAR(80) NOT NULL,                       -- [INFERRED length]
    reference_id INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, -- [INFERRED]
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ----------------------------------------------------------------------------
-- 7. city_news (referenced by AddNewsServlet, UpdateNewsServlet,
--               DeleteNewsServlet, editNews.jsp, viewNews*.jsp)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS city_news (
    id INT NOT NULL AUTO_INCREMENT,
    title VARCHAR(255) NOT NULL,                     -- [INFERRED length]
    description TEXT,                                -- [INFERRED type]
    city VARCHAR(100) DEFAULT NULL,                  -- [INFERRED length]
    image VARCHAR(255) DEFAULT NULL,
    publish_date DATE DEFAULT NULL,                  -- editNews.jsp uses getDate()
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ----------------------------------------------------------------------------
-- 8. crowd_status (referenced by CrowdDensityServlet, CrowdReadServlet,
--                  *CrowdView.jsp, run_crowd_monitoring.py)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS crowd_status (
    id INT NOT NULL AUTO_INCREMENT,                  -- [INFERRED]
    location VARCHAR(150) NOT NULL,
    people_count INT NOT NULL DEFAULT 0,
    density VARCHAR(20) NOT NULL,                    -- LOW / MEDIUM / HIGH
    last_updated TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_crowd_status_location (location)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ----------------------------------------------------------------------------
-- 9. camera_status (referenced by CameraStatusServlet)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS camera_status (
    id INT NOT NULL AUTO_INCREMENT,                  -- [INFERRED]
    location VARCHAR(150) NOT NULL,
    is_active TINYINT(1) NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uq_camera_status_location (location)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ----------------------------------------------------------------------------
-- 10. findlog (referenced by findLogAdmin.jsp, findLogBranch.jsp,
--              run_crowd_monitoring.py)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS findlog (
    id INT NOT NULL AUTO_INCREMENT,                  -- [INFERRED]
    name VARCHAR(150) DEFAULT NULL,
    location VARCHAR(150) DEFAULT NULL,
    typee VARCHAR(50) DEFAULT NULL,                  -- e.g. 'Detected'
    datee DATE DEFAULT NULL,                         -- Python inserts YYYY-MM-DD
    timee TIME DEFAULT NULL,                         -- Python inserts HH:MM:SS
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ----------------------------------------------------------------------------
-- 11. detected_weapons (referenced by run_weapon_and_faces.py)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS detected_weapons (
    id INT NOT NULL AUTO_INCREMENT,                  -- [INFERRED]
    weapon_name VARCHAR(100) NOT NULL,
    weapon_type VARCHAR(100) NOT NULL,
    confidence DECIMAL(6, 4) DEFAULT NULL,           -- [INFERRED precision]
    location VARCHAR(150) DEFAULT NULL,
    detected_by VARCHAR(100) DEFAULT NULL,
    detected_date DATE DEFAULT NULL,
    detected_time TIME DEFAULT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============================================================================
-- LEGACY NOTE: Original deleteBranch.jsp queried `DELETE FROM police WHERE id=?`.
-- No `police` table was referenced anywhere else (all login/management code
-- uses `police_helpline`). deleteBranch.jsp was updated to use `police_helpline`.
-- If your original database contains a separate `police` table, review and
-- export its exact definition before deploying.
-- ============================================================================
