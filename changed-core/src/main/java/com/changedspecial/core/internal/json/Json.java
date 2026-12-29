package com.changedspecial.core.internal.json;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 极简 JSON 解析器，仅供模组元数据读取使用。
 *
 * <p>核心约束是“不引入第三方依赖、行为可预期”：只支持标准 JSON 子集（对象、数组、字符串、
 * 数字、布尔、null），不保留键顺序之外的信息，不处理注释与尾随逗号。解析失败一律抛
 * {@link JsonException}，由调用方转换成 {@code ModLoadException}。
 *
 * <p>本类属于核心内部实现，不属于模组 API。
 */
public final class Json {

    private final String text;
    private int pos;

    private Json(String text) {
        this.text = text;
    }

    /**
     * 解析任意 JSON 值。
     *
     * @param text JSON 文本
     * @return {@code Map<String,Object>}、{@code List<Object>}、{@code String}、{@code Double}、
     *         {@code Boolean} 或 {@code null}
     * @throws JsonException 语法错误或存在多余内容时抛出
     */
    public static Object parse(String text) {
        if (text == null) {
            throw new JsonException("json text must not be null");
        }
        Json parser = new Json(text);
        parser.skipWhitespace();
        Object value = parser.parseValue();
        parser.skipWhitespace();
        if (!parser.atEnd()) {
            throw parser.error("unexpected trailing content");
        }
        return value;
    }

    /**
     * 解析并要求顶层是对象。
     *
     * @param text JSON 文本
     * @return 键值映射，保持出现顺序
     * @throws JsonException 顶层不是对象或语法错误时抛出
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String text) {
        Object value = parse(text);
        if (!(value instanceof Map<?, ?> map)) {
            throw new JsonException("json root must be an object");
        }
        return (Map<String, Object>) map;
    }

    private Object parseValue() {
        if (atEnd()) {
            throw error("unexpected end of input");
        }
        char c = text.charAt(pos);
        switch (c) {
            case '{':
                return parseObjectValue();
            case '[':
                return parseArray();
            case '"':
                return parseString();
            case 't':
                expectLiteral("true");
                return Boolean.TRUE;
            case 'f':
                expectLiteral("false");
                return Boolean.FALSE;
            case 'n':
                expectLiteral("null");
                return null;
            default:
                return parseNumber();
        }
    }

    private Map<String, Object> parseObjectValue() {
        Map<String, Object> map = new LinkedHashMap<>();
        pos++; // '{'
        skipWhitespace();
        if (!atEnd() && text.charAt(pos) == '}') {
            pos++;
            return map;
        }
        while (true) {
            skipWhitespace();
            if (atEnd() || text.charAt(pos) != '"') {
                throw error("expected object key");
            }
            String key = parseString();
            skipWhitespace();
            if (atEnd() || text.charAt(pos) != ':') {
                throw error("expected ':' after key '" + key + "'");
            }
            pos++;
            skipWhitespace();
            map.put(key, parseValue());
            skipWhitespace();
            if (atEnd()) {
                throw error("unterminated object");
            }
            char c = text.charAt(pos);
            if (c == ',') {
                pos++;
                continue;
            }
            if (c == '}') {
                pos++;
                return map;
            }
            throw error("expected ',' or '}'");
        }
    }

    private List<Object> parseArray() {
        List<Object> list = new ArrayList<>();
        pos++; // '['
        skipWhitespace();
        if (!atEnd() && text.charAt(pos) == ']') {
            pos++;
            return list;
        }
        while (true) {
            skipWhitespace();
            list.add(parseValue());
            skipWhitespace();
            if (atEnd()) {
                throw error("unterminated array");
            }
            char c = text.charAt(pos);
            if (c == ',') {
                pos++;
                continue;
            }
            if (c == ']') {
                pos++;
                return list;
            }
            throw error("expected ',' or ']'");
        }
    }

    private String parseString() {
        pos++; // opening quote
        StringBuilder builder = new StringBuilder();
        while (true) {
            if (atEnd()) {
                throw error("unterminated string");
            }
            char c = text.charAt(pos++);
            if (c == '"') {
                return builder.toString();
            }
            if (c != '\\') {
                builder.append(c);
                continue;
            }
            if (atEnd()) {
                throw error("unterminated escape sequence");
            }
            char escape = text.charAt(pos++);
            switch (escape) {
                case '"' -> builder.append('"');
                case '\\' -> builder.append('\\');
                case '/' -> builder.append('/');
                case 'b' -> builder.append('\b');
                case 'f' -> builder.append('\f');
                case 'n' -> builder.append('\n');
                case 'r' -> builder.append('\r');
                case 't' -> builder.append('\t');
                case 'u' -> {
                    if (pos + 4 > text.length()) {
                        throw error("truncated unicode escape");
                    }
                    String hex = text.substring(pos, pos + 4);
                    try {
                        builder.append((char) Integer.parseInt(hex, 16));
                    } catch (NumberFormatException e) {
                        throw error("invalid unicode escape '\\u" + hex + "'");
                    }
                    pos += 4;
                }
                default -> throw error("invalid escape '\\" + escape + "'");
            }
        }
    }

    private Double parseNumber() {
        int start = pos;
        if (!atEnd() && (text.charAt(pos) == '-' || text.charAt(pos) == '+')) {
            pos++;
        }
        boolean digits = false;
        while (!atEnd()) {
            char c = text.charAt(pos);
            if (c >= '0' && c <= '9') {
                digits = true;
                pos++;
            } else if (c == '.' || c == 'e' || c == 'E' || c == '+' || c == '-') {
                pos++;
            } else {
                break;
            }
        }
        if (!digits) {
            throw error("expected value");
        }
        String raw = text.substring(start, pos);
        try {
            return Double.valueOf(raw);
        } catch (NumberFormatException e) {
            throw error("invalid number '" + raw + "'");
        }
    }

    private void expectLiteral(String literal) {
        if (!text.startsWith(literal, pos)) {
            throw error("expected '" + literal + "'");
        }
        pos += literal.length();
    }

    private void skipWhitespace() {
        while (!atEnd()) {
            char c = text.charAt(pos);
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r') {
                pos++;
            } else {
                break;
            }
        }
    }

    private boolean atEnd() {
        return pos >= text.length();
    }

    private JsonException error(String message) {
        return new JsonException(message + " at offset " + pos);
    }

    /** JSON 语法错误。 */
    public static final class JsonException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        /**
         * 构造异常。
         *
         * @param message 错误描述
         */
        public JsonException(String message) {
            super(message);
        }
    }
}
