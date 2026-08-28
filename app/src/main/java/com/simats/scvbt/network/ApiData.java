package com.simats.scvbt.network;

import com.simats.scvbt.models.BlockchainBlock;
import com.simats.scvbt.models.BlockchainNetworkConfig;
import com.simats.scvbt.models.Certificate;
import com.simats.scvbt.models.CertificateTimelineEvent;
import com.simats.scvbt.models.NotificationItem;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ApiData {
    private ApiData() {}

    public static String enc(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    public static List<Certificate> certificates(JSONArray items) {
        List<Certificate> result = new ArrayList<>();
        if (items == null) return result;
        for (int i = 0; i < items.length(); i++) result.add(certificate(items.optJSONObject(i)));
        return result;
    }

    public static Certificate certificate(JSONObject item) {
        if (item == null) return null;
        JSONObject university = item.optJSONObject("university");
        String issuer = text(item, "universityName", text(item, "university_name", text(item, "institutionName", text(item, "institution_name", null))));
        if (issuer == null && university != null) {
            issuer = text(university, "name", text(university, "fullName", text(university, "full_name", text(university, "institutionName", null))));
        }
        if (issuer == null) {
            String rawU = text(item, "university", null);
            if (rawU != null && !rawU.trim().startsWith("{")) {
                issuer = rawU;
            }
        }
        if (issuer == null || issuer.isEmpty() || issuer.trim().startsWith("{")) {
            issuer = "Saveetha University";
        }
        String certHash = text(item, "certificateHash", text(item, "certificate_hash", text(item, "hash", text(item, "certHash", text(item, "cert_hash", "")))));
        return new Certificate(
                text(item, "degree", "Certificate"),
                text(item, "certificateType", text(item, "certificate_type", "Degree Certificate")),
                issuer,
                text(item, "studentName", text(item, "student_name", "Student")),
                text(item, "rollNumber", text(item, "roll_number", "")),
                text(item, "grade", ""),
                String.valueOf(item.optInt("passingYear", item.optInt("passing_year", parseYear(text(item, "year", "0"))))),
                certHash,
                status(text(item, "status", text(item, "verificationStatus", ""))),
                text(item, "id", text(item, "uuid", "")),
                text(item, "issuedAt", text(item, "issued_at", "")),
                item.optLong("blockNumber", 0) == 0 ? "" : "#" + item.optLong("blockNumber"),
                text(item, "transactionHash", text(item, "transaction_hash", "")));
    }

    public static Certificate.Status status(String value) {
        String normalized = value == null ? "" : value.toUpperCase(Locale.ROOT);
        if ("VALID".equals(normalized) || "CONFIRMED".equals(normalized) || "VERIFIED".equals(normalized) || "REGISTERED".equals(normalized)) return Certificate.Status.VERIFIED;
        if ("REVOKED".equals(normalized)) return Certificate.Status.REVOKED;
        if ("PENDING".equals(normalized) || "BROADCAST".equals(normalized) || "CONFIRMING".equals(normalized)) return Certificate.Status.PENDING;
        return Certificate.Status.INVALID;
    }

    public static List<String> certificateRows(JSONArray items) {
        List<String> rows = new ArrayList<>();
        if (items == null) return rows;
        for (Certificate c : certificates(items)) {
            if (c == null) continue;
            String rollStr = (c.roll == null || c.roll.isEmpty()) ? "" : " (Roll: " + c.roll + ")";
            String namePrefix = (c.student == null || c.student.isEmpty() || "Student".equalsIgnoreCase(c.student)) ? "" : c.student + " • ";
            String type = (c.certificateType == null || c.certificateType.isEmpty()) ? "Degree Certificate" : c.certificateType;
            String title = (c.title == null || c.title.isEmpty() || "Certificate".equalsIgnoreCase(c.title)) ? type : (c.title.equalsIgnoreCase(type) ? c.title : type + " (" + c.title + ")");
            List<String> subParts = new ArrayList<>();
            if (c.issuer != null && !c.issuer.isEmpty()) subParts.add(c.issuer + rollStr);
            String dateStr = cleanDate(c.issuedAt, c.year);
            if (!dateStr.isEmpty() && !"0".equals(dateStr)) subParts.add(dateStr);
            rows.add(namePrefix + title + "|" + String.join("  •  ", subParts) + "|" + c.status.name() + "|" + c.id);
        }
        return rows;
    }

    public static List<String> issuanceRows(JSONArray items) {
        List<String> rows = new ArrayList<>();
        if (items == null) return rows;
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item == null) continue;
            rows.add(text(item, "studentName", "Student") + "|" + text(item, "degree", "Certificate") + " / " + text(item, "passingYear", "") + "|" + text(item, "rollNumber", "READY"));
        }
        return rows;
    }

    public static List<NotificationItem> notifications(JSONArray items) {
        List<NotificationItem> result = new ArrayList<>();
        if (items == null) return result;
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item == null) continue;
            result.add(new NotificationItem(
                    type(text(item, "type", "")),
                    text(item, "title", "Notification"),
                    text(item, "message", ""),
                    cleanDate(text(item, "createdAt", ""), ""),
                    text(item, "group", "Recent"),
                    item.optString("readAt", null) != null && !"null".equals(item.optString("readAt")),
                    destination(text(item, "relatedEntityType", "")),
                    text(item, "relatedEntityUuid", "")));
        }
        return result;
    }

    public static List<CertificateTimelineEvent> timeline(JSONArray items) {
        List<CertificateTimelineEvent> result = new ArrayList<>();
        if (items == null) return result;
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item == null) continue;
            result.add(new CertificateTimelineEvent(
                    text(item, "type", text(item, "eventType", text(item, "title", "Event"))).replace('_', ' '),
                    text(item, "message", text(item, "publicMessage", text(item, "description", ""))),
                    cleanDate(text(item, "occurredAt", text(item, "createdAt", text(item, "date", ""))), ""),
                    text(item, "status", "RECORDED"),
                    text(item, "reference", text(item, "transactionHash", ""))));
        }
        return result;
    }

    public static List<String> activityRows(JSONArray items) {
        List<String> rows = new ArrayList<>();
        if (items == null) return rows;
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item == null) continue;
            String title = text(item, "degree", text(item, "type", text(item, "eventType", "Credential event"))).replace('_', ' ');
            String message = text(item, "publicMessage", text(item, "message", ""));
            String date = cleanDate(text(item, "occurredAt", text(item, "createdAt", "")), "");
            String status = text(item, "eventType", text(item, "type", "RECORDED")).replace('_', ' ');
            rows.add(title + "|" + message + (date.isEmpty() ? "" : " / " + date) + "|" + status + "|" + text(item, "certificateUuid", ""));
        }
        return rows;
    }

    public static BlockchainNetworkConfig network(JSONObject data) {
        return new BlockchainNetworkConfig(
                text(data, "network", text(data, "networkName", "Polygon Amoy")),
                String.valueOf(data.optInt("chainId", 80002)),
                text(data, "currencySymbol", "POL"),
                text(data, "contractAddress", ""),
                text(data, "explorerLabel", "PolygonScan"),
                text(data, "gasUnit", "gwei"),
                text(data, "gasPriceGwei", text(data, "gasPrice", "0")),
                true);
    }

    public static List<BlockchainBlock> blocks(JSONArray items) {
        List<BlockchainBlock> result = new ArrayList<>();
        if (items == null) return result;
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item == null) continue;
            String number = String.valueOf(item.optLong("number", item.optLong("blockNumber", 0)));
            result.add(new BlockchainBlock(
                    "#" + number,
                    cleanDate(text(item, "timestamp", ""), ""),
                    item.optInt("transactionCount", item.optInt("transactions", 0)),
                    item.optInt("credentialTransactionCount", item.optInt("certificates", 0)),
                    text(item, "validator", "Polygon validator"),
                    text(item, "gasUsed", "")));
        }
        return result;
    }

    public static String text(JSONObject object, String key, String fallback) {
        if (object == null || object.isNull(key)) return fallback;
        String value = object.optString(key, fallback);
        return value == null || value.isEmpty() ? fallback : value;
    }

    private static NotificationItem.Type type(String value) {
        String normalized = value == null ? "" : value.toUpperCase(Locale.ROOT);
        if (normalized.contains("ISSUED")) return NotificationItem.Type.ISSUED;
        if (normalized.contains("VERIFIED")) return NotificationItem.Type.VERIFIED;
        if (normalized.contains("CONFIRMED") || normalized.contains("NETWORK")) return NotificationItem.Type.CONFIRMED;
        if (normalized.contains("AUTHORIZED")) return NotificationItem.Type.AUTHORIZED;
        return NotificationItem.Type.PENDING;
    }

    private static String destination(String entity) {
        return entity != null && entity.toUpperCase(Locale.ROOT).contains("CERTIFICATE") ? "detail" : "notifications";
    }

    private static int parseYear(String value) {
        try { return Integer.parseInt(value); } catch (Exception ignored) { return 0; }
    }

    private static String cleanDate(String iso, String fallback) {
        if (iso == null || iso.isEmpty()) return fallback;
        int t = iso.indexOf('T');
        return t > 0 ? iso.substring(0, t) : iso;
    }
}
