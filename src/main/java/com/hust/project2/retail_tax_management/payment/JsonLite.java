package com.hust.project2.retail_tax_management.payment;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.TreeMap;

/**
 * Bộ đọc/ghi JSON tối giản, không phụ thuộc thư viện ngoài (tránh lệ thuộc phiên bản Jackson).
 *
 * Dùng cho 2 việc:
 *  1. parse body webhook của Casso thành Map / List / String / BigDecimal / Boolean / null
 *  2. sinh lại chuỗi JSON "chuẩn hóa" (key sắp xếp A→Z, không khoảng trắng) để kiểm tra
 *     chữ ký số HMAC-SHA512 của Casso Webhook V2.
 */
public final class JsonLite {

    private final String s;
    private int i = 0;

    private JsonLite(String s) {
        this.s = s;
    }

    // ---------------------------------------------------------------- parse

    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String text) {
        Object v = new JsonLite(text).parseDocument();
        if (!(v instanceof Map)) {
            throw new IllegalArgumentException("JSON gốc phải là object");
        }
        return (Map<String, Object>) v;
    }

    private Object parseDocument() {
        Object v = value();
        ws();
        if (i != s.length()) throw err("Dữ liệu thừa sau JSON");
        return v;
    }

    private Object value() {
        ws();
        if (i >= s.length()) throw err("JSON kết thúc đột ngột");
        char c = s.charAt(i);
        switch (c) {
            case '{': return object();
            case '[': return array();
            case '"': return string();
            case 't': expect("true");  return Boolean.TRUE;
            case 'f': expect("false"); return Boolean.FALSE;
            case 'n': expect("null");  return null;
            default:  return number();
        }
    }

    private Map<String, Object> object() {
        Map<String, Object> m = new LinkedHashMap<>();
        i++; // {
        ws();
        if (peek() == '}') { i++; return m; }
        while (true) {
            ws();
            if (peek() != '"') throw err("Thiếu tên khóa");
            String k = string();
            ws();
            if (peek() != ':') throw err("Thiếu dấu ':'");
            i++;
            m.put(k, value());
            ws();
            char c = peek();
            i++;
            if (c == '}') return m;
            if (c != ',') throw err("Thiếu dấu ',' hoặc '}'");
        }
    }

    private List<Object> array() {
        List<Object> l = new ArrayList<>();
        i++; // [
        ws();
        if (peek() == ']') { i++; return l; }
        while (true) {
            l.add(value());
            ws();
            char c = peek();
            i++;
            if (c == ']') return l;
            if (c != ',') throw err("Thiếu dấu ',' hoặc ']'");
        }
    }

    private String string() {
        StringBuilder sb = new StringBuilder();
        i++; // "
        while (true) {
            if (i >= s.length()) throw err("Chuỗi không đóng");
            char c = s.charAt(i++);
            if (c == '"') return sb.toString();
            if (c != '\\') { sb.append(c); continue; }
            char e = s.charAt(i++);
            switch (e) {
                case 'b': sb.append('\b'); break;
                case 'f': sb.append('\f'); break;
                case 'n': sb.append('\n'); break;
                case 'r': sb.append('\r'); break;
                case 't': sb.append('\t'); break;
                case 'u':
                    sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                    i += 4;
                    break;
                default: sb.append(e); // \" \\ \/
            }
        }
    }

    private BigDecimal number() {
        int st = i;
        while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) i++;
        if (st == i) throw err("Ký tự không hợp lệ");
        return new BigDecimal(s.substring(st, i));
    }

    private void expect(String w) {
        if (!s.startsWith(w, i)) throw err("Mong đợi '" + w + "'");
        i += w.length();
    }

    private char peek() {
        if (i >= s.length()) throw err("JSON kết thúc đột ngột");
        return s.charAt(i);
    }

    private void ws() {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
    }

    private IllegalArgumentException err(String m) {
        return new IllegalArgumentException(m + " (vị trí " + i + ")");
    }

    // ------------------------------------------------------------ canonical

    /** Sinh chuỗi JSON gọn, các key của object được sắp xếp tăng dần (đệ quy). */
    public static String canonical(Object v) {
        StringBuilder sb = new StringBuilder();
        write(v, sb);
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private static void write(Object v, StringBuilder sb) {
        if (v == null) {
            sb.append("null");
        } else if (v instanceof Map) {
            sb.append('{');
            boolean first = true;
            for (Map.Entry<String, Object> e : new TreeMap<>((Map<String, Object>) v).entrySet()) {
                if (!first) sb.append(',');
                first = false;
                quote(e.getKey(), sb);
                sb.append(':');
                write(e.getValue(), sb);
            }
            sb.append('}');
        } else if (v instanceof List) {
            sb.append('[');
            boolean first = true;
            for (Object o : (List<Object>) v) {
                if (!first) sb.append(',');
                first = false;
                write(o, sb);
            }
            sb.append(']');
        } else if (v instanceof BigDecimal) {
            BigDecimal b = (BigDecimal) v;
            sb.append(b.scale() > 0 ? b.stripTrailingZeros().toPlainString() : b.toPlainString());
        } else if (v instanceof String) {
            quote((String) v, sb);
        } else {
            sb.append(v); // Boolean
        }
    }

    /** Escape giống JSON.stringify của JavaScript (Casso ký trên chuỗi này). */
    private static void quote(String str, StringBuilder sb) {
        sb.append('"');
        for (int k = 0; k < str.length(); k++) {
            char c = str.charAt(k);
            switch (c) {
                case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b");  break;
                case '\f': sb.append("\\f");  break;
                case '\n': sb.append("\\n");  break;
                case '\r': sb.append("\\r");  break;
                case '\t': sb.append("\\t");  break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        sb.append('"');
    }
}
