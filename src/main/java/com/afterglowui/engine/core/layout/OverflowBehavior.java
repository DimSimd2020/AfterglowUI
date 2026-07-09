package com.afterglowui.engine.core.layout;

/**
 * What a Column/Row does when its children's total main-axis size exceeds the
 * available space. CLIP just lets children overflow (parent may scissor);
 * SHRINK proportionally scales children down to fit.
 */
public enum OverflowBehavior {
    /** Allow children to exceed bounds (clip handled by a clip modifier). */
    CLIP,
    /** Scale children's main-axis sizes proportionally so they fit. */
    SHRINK
}
