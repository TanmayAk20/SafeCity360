package security;

import DBConnection.AppConfig;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import jakarta.servlet.http.Part;

/**
 * Safe file upload and canonical path-resolution utilities.
 *
 * Mitigations:
 * - Strict extension allowlists (blocks JSP, HTML, JS, executables, scripts).
 * - Magic-byte content inspection for images and PDFs.
 * - Maximum file-size enforcement.
 * - Randomized UUID server-side filenames (prevents collisions and traversal).
 * - Storage outside executable WebContent/ via AppConfig.getUploadBaseDir().
 * - Canonical path containment checks to prevent directory traversal.
 */
public final class FileUploadUtil {

    public static final long MAX_IMAGE_BYTES = 5L * 1024L * 1024L; // 5 MB
    public static final long MAX_DOC_BYTES = 10L * 1024L * 1024L;  // 10 MB

    public static final Set<String> IMAGE_EXTENSIONS = Collections.unmodifiableSet(
        new HashSet<String>(Arrays.asList("jpg", "jpeg", "png", "gif", "webp", "avif"))
    );

    public static final Set<String> DOC_EXTENSIONS = Collections.unmodifiableSet(
        new HashSet<String>(Arrays.asList("pdf", "jpg", "jpeg", "png"))
    );

    public static final Set<String> ALLOWED_CATEGORIES = Collections.unmodifiableSet(
        new HashSet<String>(Arrays.asList("missingpeopleimg", "missingpeopledocs", "locations", "city_news"))
    );

    private FileUploadUtil() {
    }

    public static String extractOriginalFilename(Part part) {
        if (part == null) {
            return null;
        }
        String header = part.getHeader("content-disposition");
        if (header == null) {
            return null;
        }
        for (String cd : header.split(";")) {
            String trimmed = cd.trim();
            if (trimmed.startsWith("filename")) {
                int eq = trimmed.indexOf('=');
                if (eq < 0) {
                    return null;
                }
                String name = trimmed.substring(eq + 1).trim().replace("\"", "");
                name = name.replace('\\', '/');
                int slash = name.lastIndexOf('/');
                if (slash >= 0) {
                    name = name.substring(slash + 1);
                }
                return name;
            }
        }
        return null;
    }

    public static String extractExtension(String filename) {
        if (filename == null || filename.indexOf('\0') >= 0) {
            return null;
        }
        int dot = filename.lastIndexOf('.');
        if (dot <= 0 || dot == filename.length() - 1) {
            return null;
        }
        String ext = filename.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!ext.matches("[a-z0-9]{2,5}")) {
            return null;
        }
        return ext;
    }

    public static String sanitizeFolderSegment(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        String cleaned = value.trim().replaceAll("[^a-zA-Z0-9._-]", "_");
        if (cleaned.isEmpty() || cleaned.equals(".") || cleaned.equals("..") || cleaned.contains("..")) {
            return null;
        }
        return cleaned;
    }

    public static File getCategoryDir(String category) {
        if (category == null || !ALLOWED_CATEGORIES.contains(category)) {
            throw new IllegalArgumentException("Unsupported upload category.");
        }
        File dir = new File(AppConfig.getUploadBaseDir(), category);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return dir;
    }

    public static File resolveSafeChild(File baseDir, String... segments) throws IOException {
        if (baseDir == null) {
            return null;
        }
        String canonicalBase = baseDir.getCanonicalPath();
        File current = baseDir;
        for (String seg : segments) {
            if (seg == null || seg.trim().isEmpty() || seg.indexOf('\0') >= 0) {
                return null;
            }
            if (seg.contains("..") || seg.contains("/") || seg.contains("\\")) {
                return null;
            }
            current = new File(current, seg);
        }
        String canonicalTarget = current.getCanonicalPath();
        if (!canonicalTarget.startsWith(canonicalBase + File.separator)) {
            return null;
        }
        return current;
    }

    public static String saveValidatedUpload(
            Part part,
            String category,
            String subFolder,
            Set<String> allowedExtensions,
            long maxBytes
    ) throws IOException {
        if (part == null || part.getSize() <= 0) {
            return null;
        }
        if (part.getSize() > maxBytes) {
            throw new IllegalArgumentException("Uploaded file exceeds maximum allowed size.");
        }
        String original = extractOriginalFilename(part);
        String ext = extractExtension(original);
        if (ext == null || !allowedExtensions.contains(ext)) {
            throw new IllegalArgumentException("Disallowed file type.");
        }

        File targetDir = getCategoryDir(category);
        if (subFolder != null && !subFolder.trim().isEmpty()) {
            String safeFolder = sanitizeFolderSegment(subFolder);
            if (safeFolder == null) {
                throw new IllegalArgumentException("Invalid target folder name.");
            }
            targetDir = resolveSafeChild(targetDir, safeFolder);
            if (targetDir == null) {
                throw new IllegalArgumentException("Invalid target path.");
            }
            if (!targetDir.exists()) {
                targetDir.mkdirs();
            }
        }

        String storedName = UUID.randomUUID().toString() + "." + ext;
        File destination = resolveSafeChild(targetDir, storedName);
        if (destination == null) {
            throw new IllegalArgumentException("Invalid destination path.");
        }

        try (InputStream raw = part.getInputStream();
             BufferedInputStream in = new BufferedInputStream(raw)) {
            in.mark(16);
            byte[] header = new byte[12];
            int read = in.read(header);
            in.reset();

            if (!matchesMagicBytes(ext, header, read)) {
                throw new IllegalArgumentException("File content does not match declared file type.");
            }

            long total = 0;
            byte[] buffer = new byte[8192];
            int len;
            try (FileOutputStream out = new FileOutputStream(destination)) {
                while ((len = in.read(buffer)) != -1) {
                    total += len;
                    if (total > maxBytes) {
                        out.close();
                        destination.delete();
                        throw new IllegalArgumentException("Uploaded file exceeds maximum allowed size.");
                    }
                    out.write(buffer, 0, len);
                }
            }
        }

        return storedName;
    }

    private static boolean matchesMagicBytes(String ext, byte[] h, int n) {
        if (n < 4) {
            return false;
        }
        switch (ext) {
            case "jpg":
            case "jpeg":
                return (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF;
            case "png":
                return n >= 8
                    && (h[0] & 0xFF) == 0x89 && h[1] == 0x50 && h[2] == 0x4E && h[3] == 0x47
                    && h[4] == 0x0D && h[5] == 0x0A && h[6] == 0x1A && h[7] == 0x0A;
            case "gif":
                return h[0] == 'G' && h[1] == 'I' && h[2] == 'F' && h[3] == '8';
            case "pdf":
                return h[0] == '%' && h[1] == 'P' && h[2] == 'D' && h[3] == 'F';
            case "webp":
                return n >= 12
                    && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                    && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P';
            case "avif":
                return n >= 12 && h[4] == 'f' && h[5] == 't' && h[6] == 'y' && h[7] == 'p';
            default:
                return false;
        }
    }

    public static String guessContentType(String filename) {
        String ext = extractExtension(filename);
        if (ext == null) {
            return "application/octet-stream";
        }
        switch (ext) {
            case "jpg":
            case "jpeg":
                return "image/jpeg";
            case "png":
                return "image/png";
            case "gif":
                return "image/gif";
            case "webp":
                return "image/webp";
            case "avif":
                return "image/avif";
            case "pdf":
                return "application/pdf";
            default:
                return "application/octet-stream";
        }
    }
}
