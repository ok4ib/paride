package com.ok4ib.paride.fingerprint;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.ok4ib.paride.model.entry.EntryData;

public final class EntryFingerprintService {

    public EntryFingerprint calculate(EntryData entry) {
        Objects.requireNonNull(entry, "entry cannot be null");

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);

            writeString(out, normalizeText(entry.title()));
            writeString(out, normalizeUrl(
                entry.link() == null ? null : entry.link().toString()
            ));
            writeString(out, normalizeText(entry.summary()));
            writeString(out, normalizeText(entry.content()));
            writeString(out, normalizeUrl(entry.contentSrc()));
            writeString(out, entry.publishedAt() == null
                    ? null
                    : entry.publishedAt().toString());

            digest.update(bytes.toByteArray());

            return new EntryFingerprint(
                HexFormat.of().formatHex(digest.digest())
            );

        } catch (NoSuchAlgorithmException | IOException e) {
            throw new IllegalStateException(
                "Unable to calculate entry fingerprint", e
            );
        }
    }
    
    private String normalizeText(String value) {
        if (value == null) {
            return null;
        }
        return value.strip().replaceAll("\\s+", " ");
    }
    
    private String normalizeUrl(String value) {
        if (value == null) {
            return null;
        }

        String raw = value.strip();

        if (raw.isEmpty()) {
            return raw;
        }

        URI uri = URI.create(raw);

        String query = uri.getRawQuery();

        if (query != null) {
            List<String> parameters = new ArrayList<>();

            for (String parameter : query.split("&", -1)) {
                String name = parameter.split("=", 2)[0];

                String decodedName = URLDecoder.decode(
                    name,
                    StandardCharsets.UTF_8
                ).toLowerCase(Locale.ROOT);

                if (!decodedName.startsWith("utm_")
                        && !decodedName.equals("fbclid")
                        && !decodedName.equals("gclid")) {
                    parameters.add(parameter);
                }
            }

            query = parameters.isEmpty()
                    ? null
                    : String.join("&", parameters);
        }

        StringBuilder result = new StringBuilder();

        if (uri.getScheme() != null) {
            result.append(uri.getScheme().toLowerCase(Locale.ROOT))
                  .append(":");
        }

        if (uri.getRawAuthority() != null) {
            result.append("//").append(uri.getRawAuthority());
        }

        if (uri.getRawPath() != null) {
            result.append(uri.getRawPath());
        }

        if (query != null) {
            result.append("?").append(query);
        }

        return result.toString();
    }
    
    private void writeString(DataOutputStream out, String value)
            throws IOException {

        if (value == null) {
            out.writeInt(-1);
            return;
        }

        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);

        out.writeInt(bytes.length);
        out.write(bytes);
    }
}