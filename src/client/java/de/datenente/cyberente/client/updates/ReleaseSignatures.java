/*
 * MIT License
 *
 * Copyright (c) 2025 - 2026 KeksGauner, CyberEnte
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package de.datenente.cyberente.client.updates;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Checks the Ed25519 signatures of our releases, as the class of the same name in Core does. The release workflow signs
 * the repository, the tag and the whole {@code SHA256SUMS.txt}, so the files of an old release or of another repository
 * do not fit.
 */
final class ReleaseSignatures {

    /** First line of what is signed; a new format gets a new number. */
    private static final String FORMAT = "CyberEnte release 1";

    private static final String ALGORITHM = "Ed25519";
    private static final int ID_LENGTH = 16;

    private final Map<String, PublicKey> keys = new HashMap<>();

    /** @param trusted public keys as in {@link ReleaseKeys#TRUSTED} */
    ReleaseSignatures(List<String> trusted) {
        for (String key : trusted) {
            byte[] encoded = Base64.getDecoder().decode(key);
            try {
                this.keys.put(
                        id(encoded), KeyFactory.getInstance(ALGORITHM).generatePublic(new X509EncodedKeySpec(encoded)));
            } catch (GeneralSecurityException e) {
                throw new IllegalArgumentException("Not an Ed25519 public key: " + key, e);
            }
        }
    }

    /** The id of a public key: the start of its SHA-256. */
    static String id(byte[] encoded) throws GeneralSecurityException {
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(encoded);
        return HexFormat.of().formatHex(hash).substring(0, ID_LENGTH);
    }

    /**
     * @param sums the content of {@code SHA256SUMS.txt}
     * @param signatures the content of {@code SHA256SUMS.txt.sig}: lines of key id and base64 signature, one is enough
     */
    boolean isSigned(String repository, String tag, byte[] sums, String signatures) {
        byte[] statement = statement(repository, tag, sums);
        return signatures.lines().map(line -> line.strip().split("\\s+")).anyMatch(parts -> {
            PublicKey key = parts.length == 2 ? this.keys.get(parts[0]) : null;
            return key != null && verifies(key, statement, parts[1]);
        });
    }

    /** What is signed, the same bytes as in {@code release.yaml}. */
    static byte[] statement(String repository, String tag, byte[] sums) {
        byte[] head = (FORMAT + "\n" + repository.toLowerCase(Locale.ROOT) + "\n" + tag + "\n")
                .getBytes(StandardCharsets.UTF_8);
        byte[] all = new byte[head.length + sums.length];
        System.arraycopy(head, 0, all, 0, head.length);
        System.arraycopy(sums, 0, all, head.length, sums.length);
        return all;
    }

    private static boolean verifies(PublicKey key, byte[] statement, String signature) {
        try {
            Signature verifier = Signature.getInstance(ALGORITHM);
            verifier.initVerify(key);
            verifier.update(statement);
            return verifier.verify(Base64.getDecoder().decode(signature));
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            // Not base64 or not the form of a signature: as wrong as any other
            return false;
        }
    }
}
