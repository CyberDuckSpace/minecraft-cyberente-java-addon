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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.datenente.cyberente.client.updates.FakeGitHub.FakeRelease;
import de.datenente.cyberente.client.updates.UpdateRefused.Reason;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The whole way from GitHub to the folder of the mods, and every reason not to go it. */
class UpdaterTest {

    private static final String OLD = "CyberEnte-fabric-2.5.0-mc26.3.jar";
    private static final String NEW = "CyberEnte-fabric-2.6.0-mc26.3.jar";
    private static final byte[] OLD_MOD = {1, 2, 3};

    @TempDir
    private Path mods;

    private FakeGitHub server;
    private GitHub client;
    private Updater updater;

    @BeforeEach
    void start() throws IOException {
        this.server = new FakeGitHub();
        this.client = this.server.client();
        Files.write(this.mods.resolve(OLD), OLD_MOD);
        // The end of the game is played by the tests
        ModFile file = ModFile.of(List.of(this.mods.resolve(OLD)), this.mods, folder -> {})
                .orElseThrow();
        this.updater = updater(new ReleaseSignatures(List.of(this.server.signer.publicKey())), file);
    }

    @AfterEach
    void stop() {
        this.client.close();
        this.server.close();
    }

    private Updater updater(ReleaseSignatures signatures, ModFile file) {
        Map<String, Version> installed =
                Map.of("minecraft", version("26.3"), "fabricloader", version("0.20.1"), "java", version("25"));
        return new Updater(
                new UpdateDownload(
                        this.client, signatures, version("2.5.0"), id -> Optional.ofNullable(installed.get(id))),
                file);
    }

    private static Version version(String text) {
        try {
            return Version.parse(text);
        } catch (VersionParsingException e) {
            throw new IllegalArgumentException(e);
        }
    }

    private List<String> inFolder() throws IOException {
        try (Stream<Path> files = Files.list(this.mods)) {
            return files.map(file -> file.getFileName().toString()).sorted().toList();
        }
    }

    private void refuses(Reason reason) throws IOException {
        Release release = this.updater.newest().orElseThrow();
        UpdateRefused refused = assertThrows(UpdateRefused.class, () -> this.updater.install(release));
        assertEquals(reason, refused.reason(), refused.getMessage());
        ModSwap.swap(this.mods);
        assertEquals(List.of(OLD), inFolder());
        assertArrayEquals(OLD_MOD, Files.readAllBytes(this.mods.resolve(OLD)));
    }

    // region Installs
    @Test
    void installsASignedRelease() throws Exception {
        FakeRelease fake = this.server.release("2.6.0");
        Release release = this.updater.newest().orElseThrow();
        assertEquals(1, this.server.asked.size(), "Nothing is downloaded before the player agrees");

        this.updater.install(release);
        assertEquals(List.of(ModSwap.FOLDER, OLD), inFolder());
        assertArrayEquals(OLD_MOD, Files.readAllBytes(this.mods.resolve(OLD)), "The game still runs");

        ModSwap.swap(this.mods);
        assertEquals(List.of(NEW), inFolder());
        assertArrayEquals(fake.files.get(NEW), Files.readAllBytes(this.mods.resolve(NEW)));
    }

    @Test
    void saysNothingAboutThePlayer() throws Exception {
        this.server.release("2.6.0");
        this.updater.newest();
        assertEquals(
                List.of("CyberEnte-Updater (+https://github.com/" + GitHub.REPOSITORY + ")"),
                this.server.headers.get("User-agent"));
        List<String> others = this.server.headers.keySet().stream()
                .map(String::toLowerCase)
                .filter(header -> !List.of(
                                "user-agent", "host", "content-length", "connection", "upgrade", "http2-settings")
                        .contains(header))
                .toList();
        assertEquals(List.of(), others);
    }

    @Test
    void onlyOffersWhatIsNewAndFits() throws Exception {
        assertTrue(this.updater.newest().isEmpty());
        this.server.release("2.4.0");
        this.server.release("2.5.0");
        this.server.release("3.0.0").prerelease = true;
        assertTrue(this.updater.newest().isEmpty());

        // The newest one is for another Minecraft
        FakeRelease other = this.server.release("2.8.0").without("CyberEnte-fabric-2.8.0-mc26.3.jar");
        other.file(
                "CyberEnte-fabric-2.8.0-mc26.4.jar", FakeGitHub.mod(FakeGitHub.metadata("cyberente", "2.8.0", "26.4")));
        other.sign();
        assertTrue(this.updater.newest().isEmpty());
        this.server.release("2.7.0");
        this.server.release("2.10.0");
        this.server.release("2.9.0");
        assertEquals("v2.10.0", this.updater.newest().orElseThrow().tag());
    }

    @Test
    void waitsWithoutAPlaceForTheFile() throws Exception {
        this.server.release("2.6.0");
        Updater without = updater(new ReleaseSignatures(List.of(this.server.signer.publicKey())), null);
        assertFalse(without.canInstall());
        Release release = without.newest().orElseThrow();
        assertEquals(
                Reason.NOT_SAVED,
                assertThrows(UpdateRefused.class, () -> without.install(release))
                        .reason());
    }
    // endregion

    // region Refuses
    @Test
    void refusesWithoutSignature() throws Exception {
        this.server.release("2.6.0").without(Release.SIGNATURE);
        refuses(Reason.NOT_SIGNED);
    }

    @Test
    void refusesWithoutChecksums() throws Exception {
        this.server.release("2.6.0").without(Release.SUMS);
        refuses(Reason.NOT_SIGNED);
    }

    @Test
    void refusesTheSignatureOfSomebodyElse() throws Exception {
        this.server.release("2.6.0").sign(new TestSigner(), GitHub.REPOSITORY, "v2.6.0");
        refuses(Reason.WRONG_SIGNATURE);
    }

    @Test
    void refusesTheSignatureOfAnotherVersion() throws Exception {
        this.server.release("2.6.0").sign(this.server.signer, GitHub.REPOSITORY, "v2.4.0");
        refuses(Reason.WRONG_SIGNATURE);
    }

    @Test
    void refusesTheSignatureOfAnotherRepository() throws Exception {
        this.server.release("2.6.0").sign(this.server.signer, "CyberDuckSpace/minecraft-cyberente-core", "v2.6.0");
        refuses(Reason.WRONG_SIGNATURE);
    }

    @Test
    void refusesChangedChecksums() throws Exception {
        FakeRelease release = this.server.release("2.6.0");
        byte[] evil = FakeGitHub.mod(FakeGitHub.metadata("cyberente", "2.6.0", "26.3") + "\n");
        release.file(NEW, evil);
        release.file(Release.SUMS, (ModSwap.sha256(evil) + "  " + NEW + "\n").getBytes(StandardCharsets.UTF_8));
        refuses(Reason.WRONG_SIGNATURE);
    }

    @Test
    void refusesNonsenseAsSignature() throws Exception {
        for (String nonsense : List.of("", "x", "a b c", "0000000000000000 !!!", "\n\n")) {
            this.server.release("2.6.0").file(Release.SIGNATURE, nonsense.getBytes(StandardCharsets.UTF_8));
            refuses(Reason.WRONG_SIGNATURE);
        }
    }

    @Test
    void refusesAWrongChecksum() throws Exception {
        this.server.release("2.6.0").file(NEW, FakeGitHub.mod(FakeGitHub.metadata("cyberente", "2.6.0", "26.3") + " "));
        refuses(Reason.WRONG_CHECKSUM);
    }

    @Test
    void refusesAFileThatIsNotSigned() throws Exception {
        FakeRelease release = this.server.release("2.6.0");
        byte[] mod = release.files.get(NEW);
        release.without(NEW).file("another.jar", mod).sign().file(NEW, mod);
        refuses(Reason.WRONG_FILE);
    }

    @Test
    void refusesAnotherMod() throws Exception {
        this.server
                .release("2.6.0")
                .file(NEW, FakeGitHub.mod(FakeGitHub.metadata("other", "2.6.0", "26.3")))
                .sign();
        refuses(Reason.WRONG_FILE);
    }

    @Test
    void refusesAFileThatIsNoMod() throws Exception {
        for (byte[] content : List.of(new byte[] {1, 2}, FakeGitHub.mod("[]"), FakeGitHub.mod("{"), new byte[0])) {
            this.server.release("2.6.0").file(NEW, content).sign();
            refuses(Reason.WRONG_FILE);
        }
    }

    @Test
    void refusesAnOlderVersionWithANewName() throws Exception {
        this.server
                .release("2.6.0")
                .file(NEW, FakeGitHub.mod(FakeGitHub.metadata("cyberente", "2.4.0", "26.3")))
                .sign();
        refuses(Reason.WRONG_FILE);
    }

    @Test
    void refusesAnOlderRelease() throws Exception {
        this.server.release("2.4.0");
        Release older = Release.newest(this.server.json(), version("2.3.0"), version("26.3"))
                .orElseThrow();
        UpdateRefused refused = assertThrows(UpdateRefused.class, () -> this.updater.install(older));
        assertEquals(Reason.NOT_NEWER, refused.reason());
        assertEquals(List.of(OLD), inFolder());
    }

    @Test
    void refusesAnotherMinecraft() throws Exception {
        this.server
                .release("2.6.0")
                .file(NEW, FakeGitHub.mod(FakeGitHub.metadata("cyberente", "2.6.0", "26.4")))
                .sign();
        refuses(Reason.WRONG_MINECRAFT);
    }

    @Test
    void refusesWhatWouldNotStart() throws Exception {
        String needsMore = FakeGitHub.metadata("cyberente", "2.6.0", "26.3").replace(">=0.20.1", ">=0.21");
        this.server.release("2.6.0").file(NEW, FakeGitHub.mod(needsMore)).sign();
        refuses(Reason.NEEDS_MORE);
    }

    @Test
    void refusesWhenTheConnectionBreaks() throws Exception {
        this.server.release("2.6.0");
        Release release = this.updater.newest().orElseThrow();
        this.server.close();
        UpdateRefused refused = assertThrows(UpdateRefused.class, () -> this.updater.install(release));
        assertEquals(Reason.NO_CONNECTION, refused.reason());
        assertEquals(List.of(OLD), inFolder());
    }
    // endregion
}
