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
package de.datenente.cyberente.start;

import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** A program of its own, see {@link FabricApiCheck}: only Java is there, neither Minecraft nor Fabric. */
public final class MissingApiWindow {

    private static final int TEXT_WIDTH = 400;
    private static final int SPACE = 16;

    private MissingApiWindow() {}

    /** @param args the version of Minecraft and the folder of the mods */
    public static void main(String[] args) throws Exception {
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        SwingUtilities.invokeLater(() -> show(args[0], Path.of(args[1])));
    }

    private static void show(String minecraft, Path mods) {
        MissingApiText text = MissingApiText.of(Locale.getDefault(), minecraft);
        JFrame window = new JFrame("CyberEnte");
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setContentPane(content(
                text,
                () -> open(window, MissingApiText.download(minecraft), true),
                () -> open(window, mods.toString(), false),
                window::dispose));
        window.pack();
        window.setResizable(false);
        window.setLocationRelativeTo(null);
        window.setVisible(true);
        window.toFront();
    }

    static JPanel content(MissingApiText text, Runnable download, Runnable folder, Runnable quit) {
        JLabel title = new JLabel(text.title());
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        JLabel message =
                new JLabel("<html><body style='width:" + TEXT_WIDTH + "px'>" + text.message() + "</body></html>");

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING, SPACE / 2, 0));
        buttons.add(button(text.download(), download));
        buttons.add(button(text.folder(), folder));
        buttons.add(button(text.quit(), quit));

        JPanel content = new JPanel(new BorderLayout(SPACE, SPACE));
        content.setBorder(BorderFactory.createEmptyBorder(SPACE, SPACE, SPACE, SPACE));
        content.add(title, BorderLayout.NORTH);
        content.add(message, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);
        return content;
    }

    private static JButton button(String label, Runnable action) {
        JButton button = new JButton(label);
        button.addActionListener(event -> action.run());
        return button;
    }

    /** Where the desktop cannot open it, the address is at least there to copy. */
    private static void open(JFrame window, String target, boolean isPage) {
        try {
            if (isPage) Desktop.getDesktop().browse(URI.create(target));
            else Desktop.getDesktop().open(Path.of(target).toFile());
        } catch (IOException | UnsupportedOperationException | IllegalArgumentException e) {
            JOptionPane.showInputDialog(window, null, "CyberEnte", JOptionPane.PLAIN_MESSAGE, null, null, target);
        }
    }
}
