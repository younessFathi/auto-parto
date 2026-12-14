package auto.parto.dto.mobile;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import java.io.IOException;
import java.util.Set;
import java.util.UUID;
import java.math.BigDecimal;

final class StrictMobileInput {
    private StrictMobileInput() {}
    static JsonNode read(JsonParser parser, Set<String> allowed) throws IOException {
        JsonNode node = parser.getCodec().readTree(parser);
        if (!node.isObject()) throw invalid(parser);
        var fields = node.fieldNames();
        while (fields.hasNext()) if (!allowed.contains(fields.next())) throw invalid(parser);
        return node;
    }
    static String text(JsonParser parser, JsonNode node, String field) throws IOException {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) return null;
        if (!value.isTextual()) throw invalid(parser);
        return value.textValue();
    }
    static Boolean bool(JsonParser parser, JsonNode node, String field) throws IOException {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) return null;
        if (!value.isBoolean()) throw invalid(parser);
        return value.booleanValue();
    }
    static BigDecimal decimal(JsonParser parser, JsonNode node, String field) throws IOException {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) return null;
        if (!value.isNumber()) throw invalid(parser);
        return value.decimalValue();
    }
    static Long version(JsonParser parser, JsonNode node) throws IOException {
        JsonNode value = node.get("expectedVersion");
        if (value == null || value.isNull()) return null;
        if (!value.isIntegralNumber() || !value.canConvertToLong()) throw invalid(parser);
        return value.longValue();
    }
    static UUID uuid(JsonParser parser, JsonNode node, String field) throws IOException {
        String value = text(parser,node,field);
        if (value == null) return null;
        try {
            UUID result = UUID.fromString(value);
            if (!result.toString().equalsIgnoreCase(value)) throw invalid(parser);
            return result;
        } catch (IllegalArgumentException invalid) { throw invalid(parser); }
    }
    private static MismatchedInputException invalid(JsonParser parser) {
        return MismatchedInputException.from(parser,Object.class,"Invalid or unsupported mobile profile fields");
    }
}
