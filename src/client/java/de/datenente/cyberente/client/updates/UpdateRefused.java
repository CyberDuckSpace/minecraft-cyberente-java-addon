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

/** Nothing is installed, and why. */
final class UpdateRefused extends Exception {

    private static final long serialVersionUID = 1L;

    enum Reason {
        NOT_SIGNED("not_signed", false),
        WRONG_SIGNATURE("wrong_signature", false),
        WRONG_CHECKSUM("wrong_checksum", false),
        /** The release has another file than it says. */
        WRONG_FILE("wrong_file", false),
        NOT_NEWER("not_newer", false),
        WRONG_MINECRAFT("wrong_minecraft", false),
        /** It needs a newer Fabric or Java. */
        NEEDS_MORE("needs_more", true),
        NO_CONNECTION("no_connection", true),
        NOT_SAVED("not_saved", true);

        private final String key;
        private final boolean canDownload;

        Reason(String key, boolean canDownload) {
            this.key = "cyberente_addon.update.refused." + key;
            this.canDownload = canDownload;
        }

        String key() {
            return this.key;
        }

        /** Whether it makes sense that the player downloads the file himself. */
        boolean canDownload() {
            return this.canDownload;
        }
    }

    private final Reason reason;

    UpdateRefused(Reason reason, String details) {
        super(reason + ": " + details);
        this.reason = reason;
    }

    UpdateRefused(Reason reason, Exception cause) {
        super(reason + ": " + cause.getMessage(), cause);
        this.reason = reason;
    }

    Reason reason() {
        return this.reason;
    }
}
