"""
SafeCity360 - Crowd Monitoring & Face Recognition Worker

Security remediations applied:
- Removed all hardcoded Gmail SMTP App Passwords, personal email addresses, and
  empty-password MySQL root credentials.
- Loads all configuration strictly from environment variables (optional .env
  support via python-dotenv if installed).
- Fails safely with clear messages when required config, camera, or optional
  dependencies are missing.
- Never prints secrets or personal email addresses in logs.
- Loads face galleries from UPLOAD_BASE_DIR outside public WebContent/.
"""

import os
import smtplib
import sys
import threading
import time
from datetime import datetime
from pathlib import Path

try:
    from dotenv import load_dotenv
    load_dotenv()
except ImportError:
    pass


def _get_env(key, default=None):
    val = os.getenv(key)
    if val is None or not val.strip():
        return default
    return val.strip()


def _require_env(key):
    val = _get_env(key)
    if val is None:
        raise RuntimeError(f"Missing required environment variable: {key}")
    return val


def load_db_config():
    return {
        "host": _require_env("DB_HOST"),
        "port": int(_get_env("DB_PORT", "3306")),
        "database": _require_env("DB_NAME"),
        "user": _require_env("DB_USERNAME"),
        "password": _require_env("DB_PASSWORD"),
    }


def load_smtp_config():
    host = _get_env("SMTP_HOST")
    username = _get_env("SMTP_USERNAME")
    password = _get_env("SMTP_PASSWORD")
    sender = _get_env("SMTP_FROM") or username
    if not (host and username and password and sender):
        return None
    return {
        "host": host,
        "port": int(_get_env("SMTP_PORT", "587")),
        "username": username,
        "password": password,
        "from_addr": sender,
    }


def get_face_directories():
    base = _get_env("UPLOAD_BASE_DIR")
    if base:
        root = Path(base)
    else:
        root = Path.cwd() / "runtime_uploads"
    return [
        root / "missingpeopleimg",
        root / "criminalpeopleimg",
    ]


MODEL = _get_env("FACE_MODEL", "hog")
TOLERANCE = float(_get_env("FACE_TOLERANCE", "0.5"))
DETECT_EVERY_N_FRAMES = int(_get_env("DETECT_EVERY_N_FRAMES", "10"))
LOCATION = _get_env("CAMERA_LOCATION", "Lab1")
CAMERA_INDEX = int(_get_env("CAMERA_INDEX", "0"))
RELOAD_INTERVAL = 30

known_faces = []
known_names = []


def get_db_connection(mysql_connector, db_config):
    return mysql_connector.connect(**db_config)


def update_crowd_status(mysql_connector, db_config, people_count, crowd_level):
    conn = None
    cursor = None
    try:
        conn = get_db_connection(mysql_connector, db_config)
        cursor = conn.cursor()
        now = datetime.now().strftime("%Y-%m-%d %H:%M:%S")
        sql = """
            INSERT INTO crowd_status (location, people_count, density, last_updated)
            VALUES (%s, %s, %s, %s)
            ON DUPLICATE KEY UPDATE
                people_count = VALUES(people_count),
                density = VALUES(density),
                last_updated = VALUES(last_updated)
        """
        cursor.execute(sql, (LOCATION, people_count, crowd_level, now))
        conn.commit()
        print(f"[INFO] Crowd status updated - People: {people_count}, Level: {crowd_level}")
    except Exception as exc:
        print(f"[ERROR] Failed to update crowd_status: {type(exc).__name__}")
    finally:
        if cursor is not None:
            cursor.close()
        if conn is not None:
            conn.close()


def log_detection(mysql_connector, db_config, person_label):
    conn = None
    cursor = None
    try:
        conn = get_db_connection(mysql_connector, db_config)
        cursor = conn.cursor()
        now = datetime.now()
        sql = """
            INSERT INTO findlog (name, location, typee, datee, timee)
            VALUES (%s, %s, %s, %s, %s)
        """
        cursor.execute(
            sql,
            (
                person_label,
                LOCATION,
                "Detected",
                now.strftime("%Y-%m-%d"),
                now.strftime("%H:%M:%S"),
            ),
        )
        conn.commit()
        print("[INFO] Detection event logged to database.")
    except Exception as exc:
        print(f"[ERROR] Failed to insert findlog entry: {type(exc).__name__}")
    finally:
        if cursor is not None:
            cursor.close()
        if conn is not None:
            conn.close()


def has_new_faces(mysql_connector, db_config):
    conn = None
    cursor = None
    try:
        conn = get_db_connection(mysql_connector, db_config)
        cursor = conn.cursor()
        cursor.execute("SELECT COUNT(*) FROM missingpeople")
        count = cursor.fetchone()[0]
        return count != len(known_names)
    except Exception:
        return False
    finally:
        if cursor is not None:
            cursor.close()
        if conn is not None:
            conn.close()


def send_email_alert(mysql_connector, db_config, smtp_config, person_label):
    if smtp_config is None:
        print("[INFO] SMTP is not configured; skipping email alert.")
        return

    now = datetime.now()
    date_str = now.strftime("%d/%m/%Y")
    time_str = now.strftime("%H:%M:%S")
    subj = "SafeCity360 Alert: Person Detection"
    message_text = (
        f"Record {person_label} detected at {LOCATION} on {date_str} at {time_str}."
    )

    recipients = []
    fallback_recipient = _get_env("ALERT_RECIPIENT")
    conn = None
    cursor = None
    try:
        conn = get_db_connection(mysql_connector, db_config)
        cursor = conn.cursor()
        cursor.execute(
            "SELECT email FROM police_helpline WHERE location = %s LIMIT 1",
            (LOCATION,),
        )
        row = cursor.fetchone()
        if row and row[0]:
            recipients.append(row[0])

        cursor.execute(
            "SELECT added_by_email FROM missingpeople WHERE CONCAT(First_Name, ' ', Last_Name) = %s LIMIT 1",
            (person_label,),
        )
        row = cursor.fetchone()
        if row and row[0]:
            recipients.append(row[0])
    except Exception as exc:
        print(f"[ERROR] Database error while fetching alert recipients: {type(exc).__name__}")
    finally:
        if cursor is not None:
            cursor.close()
        if conn is not None:
            conn.close()

    if not recipients and fallback_recipient:
        recipients.append(fallback_recipient)
    if not recipients:
        print("[INFO] No alert recipients configured; skipping email alert.")
        return

    msg = (
        f"From: {smtp_config['from_addr']}\n"
        f"To: {', '.join(recipients)}\n"
        f"Subject: {subj}\n"
        f"Date: {date_str}\n\n"
        f"{message_text}"
    )

    try:
        with smtplib.SMTP(smtp_config["host"], smtp_config["port"], timeout=15) as server:
            server.ehlo()
            server.starttls()
            server.login(smtp_config["username"], smtp_config["password"])
            server.sendmail(smtp_config["from_addr"], recipients, msg)
        print(f"[INFO] Email alert sent to {len(recipients)} recipient(s).")
    except Exception as exc:
        print(f"[ERROR] Could not send email alert: {type(exc).__name__}")


def load_faces(face_recognition, directory):
    directory.mkdir(parents=True, exist_ok=True)
    for person_dir in sorted(directory.iterdir()):
        if not person_dir.is_dir():
            continue
        for file_path in sorted(person_dir.iterdir()):
            if not file_path.is_file() or file_path.name.startswith("."):
                continue
            try:
                image = face_recognition.load_image_file(str(file_path))
                encodings = face_recognition.face_encodings(image)
                if encodings:
                    known_faces.append(encodings[0])
                    known_names.append(person_dir.name)
            except Exception as exc:
                print(f"[WARNING] Could not encode image file: {type(exc).__name__}")


class VideoStream:
    def __init__(self, cv2, src=0, width=640, height=480):
        self.cap = cv2.VideoCapture(src)
        if not self.cap.isOpened():
            raise RuntimeError(f"Unable to open camera source: {src}")
        self.cap.set(cv2.CAP_PROP_FRAME_WIDTH, width)
        self.cap.set(cv2.CAP_PROP_FRAME_HEIGHT, height)
        self.ret, self.frame = self.cap.read()
        self.stopped = False
        threading.Thread(target=self.update, daemon=True).start()

    def update(self):
        while not self.stopped:
            self.ret, self.frame = self.cap.read()

    def read(self):
        return self.ret, self.frame

    def stop(self):
        self.stopped = True
        self.cap.release()


def main():
    try:
        db_config = load_db_config()
    except RuntimeError as exc:
        print(f"[CONFIG ERROR] {exc}")
        return 1

    smtp_config = load_smtp_config()

    try:
        import cv2
        import face_recognition
        import mysql.connector
    except ImportError as exc:
        print(f"[DEPENDENCY ERROR] Missing required package: {exc.name}")
        return 1

    face_dirs = get_face_directories()
    print("[INFO] Loading reference faces from configured upload storage...")
    for d in face_dirs:
        load_faces(face_recognition, d)
    print(f"[INFO] Total reference faces loaded: {len(known_faces)}")

    try:
        video = VideoStream(cv2, CAMERA_INDEX)
    except RuntimeError as exc:
        print(f"[CAMERA ERROR] {exc}")
        return 1

    last_reload = time.time()
    last_crowd_update = time.time()
    last_seen = ""
    frame_count = 0
    trackers = []
    tracker_names = []

    print("[INFO] Crowd monitoring started. Press 'q' to quit.")
    try:
        while True:
            ret, frame = video.read()
            if not ret or frame is None:
                time.sleep(0.05)
                continue

            frame_count += 1
            if time.time() - last_reload > RELOAD_INTERVAL and has_new_faces(mysql.connector, db_config):
                known_faces.clear()
                known_names.clear()
                for d in face_dirs:
                    load_faces(face_recognition, d)
                print(f"[INFO] Reference faces reloaded: {len(known_faces)}")
                last_reload = time.time()

            if frame_count % DETECT_EVERY_N_FRAMES == 0:
                trackers.clear()
                tracker_names.clear()

                small = cv2.resize(frame, (0, 0), fx=0.5, fy=0.5)
                rgb = cv2.cvtColor(small, cv2.COLOR_BGR2RGB)
                locations = face_recognition.face_locations(
                    rgb, number_of_times_to_upsample=1, model=MODEL
                )
                encodings = face_recognition.face_encodings(rgb, locations)

                for (top, right, bottom, left), encoding in zip(locations, encodings):
                    name = "Unknown"
                    matches = face_recognition.compare_faces(known_faces, encoding, TOLERANCE)
                    if True in matches:
                        name = known_names[matches.index(True)]
                        if last_seen != name:
                            log_detection(mysql.connector, db_config, name)
                            send_email_alert(mysql.connector, db_config, smtp_config, name)
                            last_seen = name

                    top, right, bottom, left = top * 2, right * 2, bottom * 2, left * 2
                    w, h = right - left, bottom - top
                    try:
                        tracker = cv2.legacy.TrackerCSRT_create()
                        tracker.init(frame, (left, top, w, h))
                        trackers.append(tracker)
                        tracker_names.append(name)
                    except Exception:
                        pass

            people_count = 0
            for tracker, name in zip(trackers, tracker_names):
                try:
                    success, box = tracker.update(frame)
                    if success:
                        people_count += 1
                        x, y, w, h = map(int, box)
                        cv2.rectangle(frame, (x, y), (x + w, y + h), (0, 255, 0), 2)
                        cv2.putText(frame, name, (x, y - 10), cv2.FONT_HERSHEY_SIMPLEX, 0.8, (0, 255, 0), 2)
                except Exception:
                    pass

            if people_count < 3:
                crowd_level, color = "LOW", (0, 255, 0)
            elif people_count <= 5:
                crowd_level, color = "MEDIUM", (0, 255, 255)
            else:
                crowd_level, color = "HIGH", (0, 0, 255)

            if time.time() - last_crowd_update > 5:
                update_crowd_status(mysql.connector, db_config, people_count, crowd_level)
                last_crowd_update = time.time()

            cv2.putText(frame, f"People: {people_count}", (20, 40), cv2.FONT_HERSHEY_SIMPLEX, 1, color, 2)
            cv2.putText(frame, f"Level: {crowd_level}", (20, 80), cv2.FONT_HERSHEY_SIMPLEX, 1, color, 2)
            cv2.imshow("SafeCity360 - Crowd Monitoring", frame)
            if cv2.waitKey(1) & 0xFF == ord("q"):
                break
    finally:
        video.stop()
        cv2.destroyAllWindows()
        print("[INFO] Cleanup done.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
