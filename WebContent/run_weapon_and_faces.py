"""
SafeCity360 - Integrated Weapon Detection & Face Recognition Worker

Security remediations applied:
- Removed hardcoded Roboflow API key, SMTP App Password, personal email
  addresses, and empty-password MySQL root credentials.
- Loads all configuration strictly from environment variables (optional .env
  support via python-dotenv if installed).
- Preserves the original Roboflow model identifier (weapon-detection-f1lih/1).
- Handles missing API keys, missing dependencies, and unavailable cameras safely.
- Loads face galleries from UPLOAD_BASE_DIR outside public WebContent/.
"""

import os
import smtplib
import sys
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
    recipient = _get_env("ALERT_RECIPIENT")
    if not (host and username and password and sender and recipient):
        return None
    return {
        "host": host,
        "port": int(_get_env("SMTP_PORT", "587")),
        "username": username,
        "password": password,
        "from_addr": sender,
        "to_addr": recipient,
    }


def get_face_directories():
    base = _get_env("UPLOAD_BASE_DIR")
    root = Path(base) if base else (Path.cwd() / "runtime_uploads")
    return [
        root / "missingpeopleimg",
        root / "criminalpeopleimg",
    ]


LOCATION = _get_env("CAMERA_LOCATION", "CBS")
DETECTED_BY = _get_env("CAMERA_ID", "CCTV_CAM_01")
TOLERANCE = float(_get_env("FACE_TOLERANCE", "0.6"))
CAMERA_INDEX = int(_get_env("CAMERA_INDEX", "0"))
ROBOFLOW_MODEL_ID = _get_env("ROBOFLOW_MODEL_ID", "weapon-detection-f1lih/1")


def insert_weapon_detection(mysql_connector, db_config, name, wtype, confidence):
    conn = None
    cursor = None
    try:
        conn = mysql_connector.connect(**db_config)
        cursor = conn.cursor()
        now = datetime.now()
        sql = """
            INSERT INTO detected_weapons
            (weapon_name, weapon_type, confidence, location, detected_by, detected_date, detected_time)
            VALUES (%s, %s, %s, %s, %s, %s, %s)
        """
        values = (
            name,
            wtype,
            float(confidence),
            LOCATION,
            DETECTED_BY,
            now.date(),
            now.time(),
        )
        cursor.execute(sql, values)
        conn.commit()
        print(f"[INFO] Logged weapon detection: {name} ({confidence:.2f})")
    except Exception as exc:
        print(f"[ERROR] Failed to insert weapon detection: {type(exc).__name__}")
    finally:
        if cursor is not None:
            cursor.close()
        if conn is not None:
            conn.close()


def send_email_alert(smtp_config, message):
    if smtp_config is None:
        print("[INFO] SMTP is not configured; skipping email alert.")
        return
    subject = "SafeCity360 Alert: Detection Event"
    msg = (
        f"From: {smtp_config['from_addr']}\n"
        f"To: {smtp_config['to_addr']}\n"
        f"Subject: {subject}\n\n"
        f"{message}"
    )
    try:
        with smtplib.SMTP(smtp_config["host"], smtp_config["port"], timeout=15) as server:
            server.ehlo()
            server.starttls()
            server.login(smtp_config["username"], smtp_config["password"])
            server.sendmail(smtp_config["from_addr"], smtp_config["to_addr"], msg)
        print("[INFO] Email alert sent.")
    except Exception as exc:
        print(f"[ERROR] Email alert failed: {type(exc).__name__}")


def main():
    try:
        db_config = load_db_config()
    except RuntimeError as exc:
        print(f"[CONFIG ERROR] {exc}")
        return 1

    roboflow_api_key = _get_env("ROBOFLOW_API_KEY")
    if not roboflow_api_key:
        print("[CONFIG WARNING] ROBOFLOW_API_KEY is not set; weapon detection model will not be loaded.")

    smtp_config = load_smtp_config()

    try:
        import cv2
        import face_recognition
        import mysql.connector
        import supervision as sv
        from inference import get_model
    except ImportError as exc:
        print(f"[DEPENDENCY ERROR] Missing required package: {exc.name}")
        return 1

    weapon_model = None
    if roboflow_api_key:
        try:
            weapon_model = get_model(
                model_id=ROBOFLOW_MODEL_ID,
                api_key=roboflow_api_key,
            )
            print(f"[INFO] Loaded Roboflow model: {ROBOFLOW_MODEL_ID}")
        except Exception as exc:
            print(f"[WARNING] Could not load Roboflow weapon model: {type(exc).__name__}")

    box_annotator = sv.BoxAnnotator(thickness=2)
    label_annotator = sv.LabelAnnotator(text_thickness=2, text_scale=0.6)

    known_faces = []
    known_names = []
    for base_dir in get_face_directories():
        base_dir.mkdir(parents=True, exist_ok=True)
        for person_dir in sorted(base_dir.iterdir()):
            if not person_dir.is_dir():
                continue
            for img_path in sorted(person_dir.iterdir()):
                if not img_path.is_file() or img_path.name.startswith("."):
                    continue
                try:
                    image = face_recognition.load_image_file(str(img_path))
                    enc = face_recognition.face_encodings(image)
                    if enc:
                        known_faces.append(enc[0])
                        known_names.append(person_dir.name)
                except Exception as exc:
                    print(f"[WARNING] Could not load image file: {type(exc).__name__}")

    print(f"[INFO] Reference faces loaded: {len(known_names)}")

    cap = cv2.VideoCapture(CAMERA_INDEX)
    if not cap.isOpened():
        print(f"[CAMERA ERROR] Unable to open camera source: {CAMERA_INDEX}")
        return 1

    last_logged = {"face": None, "weapon": None}
    print("[INFO] Starting surveillance camera. Press 'q' to quit.")

    try:
        while True:
            ret, frame = cap.read()
            if not ret or frame is None:
                print("[ERROR] Failed to read frame from camera.")
                break

            face_locations = face_recognition.face_locations(frame, model="hog")
            face_encodings = face_recognition.face_encodings(frame, face_locations)

            for enc, loc in zip(face_encodings, face_locations):
                matches = face_recognition.compare_faces(known_faces, enc, TOLERANCE)
                name = "Unknown"
                if True in matches:
                    name = known_names[matches.index(True)]
                    if last_logged["face"] != name:
                        msg = f"Record {name} detected at {LOCATION} on {datetime.now()}"
                        print("[ALERT] Matched reference face detected.")
                        send_email_alert(smtp_config, msg)
                        last_logged["face"] = name

                cv2.rectangle(frame, (loc[3], loc[0]), (loc[1], loc[2]), (0, 255, 0), 2)
                cv2.putText(
                    frame,
                    name,
                    (loc[3], loc[2] + 20),
                    cv2.FONT_HERSHEY_SIMPLEX,
                    0.8,
                    (0, 255, 0),
                    2,
                )

            if weapon_model is not None:
                try:
                    results = weapon_model.infer(frame)[0]
                    detections = sv.Detections.from_inference(results)
                    if len(detections) > 0:
                        for cls, conf in zip(detections.class_name, detections.confidence):
                            if last_logged["weapon"] != cls:
                                insert_weapon_detection(
                                    mysql.connector,
                                    db_config,
                                    name=cls,
                                    wtype="Firearm / Sharp Object",
                                    confidence=conf,
                                )
                                send_email_alert(
                                    smtp_config,
                                    f"Weapon Detected: {cls} ({conf:.2f}) at {LOCATION}",
                                )
                                last_logged["weapon"] = cls

                        frame = box_annotator.annotate(frame, detections)
                        frame = label_annotator.annotate(frame, detections)
                except Exception as exc:
                    print(f"[WARNING] Weapon inference failed: {type(exc).__name__}")

            cv2.imshow("SafeCity360 - Integrated Surveillance", frame)
            if cv2.waitKey(1) & 0xFF == ord("q"):
                break
    finally:
        cap.release()
        cv2.destroyAllWindows()
        print("[INFO] System shutdown cleanly.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
