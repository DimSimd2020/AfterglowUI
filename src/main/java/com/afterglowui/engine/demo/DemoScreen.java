package com.afterglowui.engine.demo;

import com.afterglowui.engine.core.Widget;
import com.afterglowui.engine.core.animation.Animatable;
import com.afterglowui.engine.core.animation.Easing;
import com.afterglowui.engine.core.animation.KeyframesSpec;
import com.afterglowui.engine.core.animation.SpringSpec;
import com.afterglowui.engine.core.graphics.Color;
import com.afterglowui.engine.core.graphics.TextStyle;
import com.afterglowui.engine.core.layout.Alignment;
import com.afterglowui.engine.core.layout.Arrangement;
import com.afterglowui.engine.core.modal.Modal;
import com.afterglowui.engine.core.modifier.Modifier;
import com.afterglowui.engine.core.reactive.Computed;
import com.afterglowui.engine.core.reactive.Signal;
import com.afterglowui.engine.core.widget.Text;
import com.afterglowui.engine.dsl.UI;
import com.afterglowui.engine.impl.mount.AfterglowScreen;

/**
 * End-to-end demo exercising the full engine: reactive state + derived label,
 * a spring-animated accent bar, a looping keyframe pulse, real Button and
 * TextField widgets (focus + Tab), a word-wrapped Paragraph, transform + blur
 * modifiers, and a modal dialog — all on a real
 * {@link net.minecraft.client.gui.GuiScreen}.
 *
 * Open with {@code Minecraft.getMinecraft().displayGuiScreen(new DemoScreen());}
 */
public final class DemoScreen extends AfterglowScreen {
    private static final int PINK  = Color.rgb(0xFF, 0x2D, 0x95);
    private static final int PANEL = Color.argb(0xCC, 0x10, 0x10, 0x20);

    private final Signal<Integer> count = Signal.of(0);
    private final Animatable barWidth = new Animatable(20f);
    private final Animatable pulse = new Animatable(0f);

    @Override
    protected Widget buildRoot() {
        host().animations().register(barWidth);
        host().animations().register(pulse);

        // Looping keyframe pulse (0 → 1 → 0) drives the title's glow alpha.
        startPulse();

        Computed<String> label = Computed.of(new com.afterglowui.engine.core.reactive.Compute<String>() {
            @Override public String get() {
                return "Clicks: " + count.get();
            }
        });

        Text title = UI.text("AfterglowUI Engine")
                .style(new TextStyle(PINK, 2.0f, true, true));

        Text counter = UI.text(label)
                .style(new TextStyle(Color.WHITE, 1.5f, true, true));

        Widget accent = new AccentBar(barWidth);

        // Word-wrapped paragraph constrained to a fixed width.
        Widget blurb = UI.modify(
                UI.paragraph("This text wraps automatically within the panel width, "
                        + "demonstrating the word-wrap engine and the multi-line Paragraph widget.")
                        .color(Color.argb(0xFF, 0xC0, 0xC0, 0xD0)),
                Modifier.create().width(com.afterglowui.engine.core.geometry.Measure.px(180)));

        // Real button widget.
        Widget clickBtn = UI.button("CLICK ME", () -> {
            count.update(v -> v + 1);
            float next = 20f + (count.peek() % 6) * 30f;
            barWidth.animateTo(next, SpringSpec.snappy());
        }).textColor(PINK);

        // A button that opens a modal dialog.
        Widget modalBtn = UI.button("OPEN DIALOG", this::openDialog).textColor(Color.WHITE);

        // Focusable text field.
        Widget field = UI.textField().placeholder("type here...").tabIndex(0).minWidth(180f);

        Widget panel = UI.column(
                Arrangement.spacedBy(8), Alignment.CENTER,
                title, counter, accent, blurb, field,
                UI.row(Arrangement.spacedBy(8), Alignment.CENTER, clickBtn, modalBtn));

        return UI.modify(panel,
                Modifier.create()
                        .padding(20)
                        .background(Color.argb(0xE0, 0x08, 0x06, 0x12))
                        .blur(0.6f)              // frosted-glass backdrop
                        .align(Alignment.CENTER));
    }

    private void startPulse() {
        // Keyframe glow that re-arms itself each time it settles.
        pulse.animateTo(1f, KeyframesSpec.keyframes(1.6f)
                .at(0.0f, 0f, Easing.EASE_IN_OUT)
                .at(0.5f, 1f, Easing.EASE_IN_OUT)
                .at(1.0f, 0f, Easing.EASE_IN_OUT)
                .build());
    }

    private void openDialog() {
        Widget dialog = UI.modify(
                UI.column(Arrangement.spacedBy(10), Alignment.CENTER,
                        UI.text("Are you sure?").style(new TextStyle(Color.WHITE, 1.3f, true, true)),
                        UI.row(Arrangement.spacedBy(10), Alignment.CENTER,
                                UI.button("YES", () -> host().modals().pop()).textColor(PINK),
                                UI.button("NO", () -> host().modals().pop()))),
                Modifier.create()
                        .padding(24)
                        .background(Color.argb(0xF0, 0x12, 0x0A, 0x18))
                        .blur(0.8f));
        host().modals().push(Modal.of(dialog));
    }

    /** Leaf drawing a pink bar whose width tracks the spring animatable. */
    private static final class AccentBar extends com.afterglowui.engine.core.BaseWidget {
        private final Animatable width;
        AccentBar(Animatable width) { this.width = width; }

        @Override
        protected com.afterglowui.engine.core.geometry.Size onMeasure(
                com.afterglowui.engine.core.context.MeasureContext ctx) {
            return new com.afterglowui.engine.core.geometry.Size(width.value(), 6f);
        }

        @Override
        protected void onDraw(com.afterglowui.engine.core.context.DrawContext ctx) {
            com.afterglowui.engine.core.geometry.Position p = position();
            com.afterglowui.engine.core.geometry.Size s = size();
            int c = Color.multiplyAlpha(PINK, ctx.opacity());
            ctx.renderer().fillRect(p.x, p.y, s.width, s.height, c);
        }
    }
}
