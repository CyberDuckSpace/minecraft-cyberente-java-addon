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
package de.datenente.cyberente.client.menus;

import de.datenente.cyberente.client.menus.ServerMenu.Input;
import de.datenente.cyberente.client.menus.ServerMenu.Option;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dialog.input.NumberRangeInput.RangeInfo;

/** What a player fills in, in the look of the window. */
final class MenuInputs {

    static final int HEIGHT = 20;

    private MenuInputs() {}

    /**
     * @param value what is there now
     * @param onChange gets every new value, as it is sent
     */
    static AbstractWidget of(Input input, Object value, Consumer<Object> onChange) {
        return switch (input) {
            case Input.Text text -> new Field(text, value.toString(), onChange);
            case Input.Choice choice -> new Choice(choice, value.toString(), onChange);
            case Input.Range range -> new Slider(range, ((Number) value).floatValue(), onChange);
        };
    }

    /** A line of text. */
    static final class Field extends EditBox {

        private static final int PADDING = 8;

        Field(Input.Text text, String value, Consumer<Object> onChange) {
            super(Minecraft.getInstance().font, 0, HEIGHT, text.label());
            setMaxLength(text.max());
            setValue(value);
            setTextColor(Look.TEXT);
            setTextShadow(false);
            setResponder(onChange::accept);
        }

        /** The frame is ours, the space for one stays. */
        @Override
        public boolean isBordered() {
            return false;
        }

        @Override
        public int getInnerWidth() {
            return getWidth() - PADDING;
        }

        /** The text was cut to the old width. */
        @Override
        public void setWidth(int width) {
            super.setWidth(width);
            setValue(getValue());
        }

        @Override
        public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
            Look.field(graphics, this);
            super.extractWidgetRenderState(graphics, mouseX, mouseY, a);
        }
    }

    /** Each click takes the next option, with shift the one before. */
    private static final class Choice extends AbstractButton {

        private static final int ARROW = 12;

        private final Input.Choice choice;
        private final Consumer<Object> onChange;
        private int index;

        private Choice(Input.Choice choice, String value, Consumer<Object> onChange) {
            super(0, 0, 0, HEIGHT, choice.label());
            this.choice = choice;
            this.onChange = onChange;
            List<String> ids = choice.options().stream().map(Option::id).toList();
            this.index = Math.max(0, ids.indexOf(value));
            updateMessage();
        }

        private void updateMessage() {
            Component option = this.choice.options().get(this.index).label();
            setMessage(CommonComponents.optionNameValue(this.choice.label(), option));
        }

        @Override
        public void onPress(InputWithModifiers input) {
            int size = this.choice.options().size();
            this.index = Math.floorMod(this.index + (input.hasShiftDown() ? -1 : 1), size);
            updateMessage();
            this.onChange.accept(this.choice.options().get(this.index).id());
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
            Look.key(graphics, this, false);
            int y = getY() + (HEIGHT - 7) / 2;
            Look.arrow(graphics, getX() + ARROW / 2, y, true, Look.TURQUOISE);
            Look.arrow(graphics, getRight() - ARROW / 2 - 4, y, false, Look.TURQUOISE);
            graphics.textRenderer(GuiGraphicsExtractor.HoveredTextEffects.NONE)
                    .acceptScrollingWithDefaultCenter(
                            getMessage(), getX() + ARROW + 2, getRight() - ARROW - 2, getY(), getBottom());
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    /** A number; the steps are those of the dialogs of the game. */
    private static final class Slider extends AbstractSliderButton {

        private final Input.Range range;
        private final RangeInfo steps;
        private final Consumer<Object> onChange;

        private Slider(Input.Range range, float value, Consumer<Object> onChange) {
            super(0, 0, 0, HEIGHT, range.label(), part(range, value));
            this.range = range;
            this.steps =
                    new RangeInfo(range.min(), range.max(), Optional.of(range.initial()), Optional.of(range.step()));
            this.onChange = onChange;
            updateMessage();
        }

        private static double part(Input.Range range, float value) {
            return Math.clamp((value - range.min()) / (range.max() - range.min()), 0f, 1f);
        }

        private float number() {
            return this.steps.computeScaledValue((float) this.value);
        }

        @Override
        protected void updateMessage() {
            float number = number();
            String text = number == (int) number ? Integer.toString((int) number) : Float.toString(number);
            setMessage(CommonComponents.optionNameValue(this.range.label(), Component.literal(text)));
        }

        @Override
        protected void applyValue() {
            this.onChange.accept(number());
        }

        /** A key moves by a whole step, not by a pixel. */
        @Override
        public boolean keyPressed(KeyEvent event) {
            if (!this.canChangeValue || !event.isLeft() && !event.isRight()) return super.keyPressed(event);
            float step = event.isLeft() ? -this.range.step() : this.range.step();
            setValue(part(this.range, number() + step));
            return true;
        }

        @Override
        public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
            Look.slider(graphics, this, part(this.range, number()), this.canChangeValue && isFocused());
            Font font = Minecraft.getInstance().font;
            int textBottom = getBottom() - (font.width(getMessage()) > 0 ? 5 : 0);
            graphics.textRenderer(GuiGraphicsExtractor.HoveredTextEffects.NONE)
                    .acceptScrollingWithDefaultCenter(getMessage(), getX() + 4, getRight() - 4, getY(), textBottom);
            handleCursor(graphics);
        }
    }
}
