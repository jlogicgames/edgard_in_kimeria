package com.jlogicsoftware.kimeria.input;

import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.ControllerMapping;
import com.badlogic.gdx.controllers.Controllers;

/**
 * Generic gamepad polling, matching the Rust version's README: left
 * stick/D-pad move, South (A) jump, West/East (X/B) Action, North (Y) shoot, Start pause.
 * Up picks up or uses a mechanism; Down puts down (D126).
 * Up/Down/Left/Right or the stick navigate menus,
 * A confirms, B goes back. Uses {@link ControllerMapping}'s generic
 * Xbox-style button indices, which gdx-controllers resolves per-OS/per-pad,
 * so this isn't tied to one specific controller brand.
 *
 * <p>In left-handed mode the <em>gameplay</em> layout is mirrored, southpaw style: the right
 * stick moves, and the face buttons trade places with the D-pad (Down jump, Left/Right
 * attack or interact, Up shoot). Start still pauses, and menu navigation is the same in both
 * modes.
 *
 * <p>One instance polls edges (just-pressed) across frames; call
 * {@link #update(boolean)} once per frame before reading edge getters.
 */
public class GamepadInput {
    private static final float AXIS_DEADZONE = 0.4f;
    /** A held stick direction lets go only below this, so a stick resting near the line never flips every frame (each flip would be a fresh press). */
    private static final float AXIS_RELEASE = 0.3f;
    private boolean stickUp, stickDown;
    private static final float AXIS_MENU_DEADZONE = 0.6f;

    private boolean prevConfirm, prevBack, prevPause, prevAction, prevShoot;
    private boolean prevUp, prevDown, prevLeft, prevRight;

    private boolean confirmEdge, backEdge, pauseEdge, actionEdge, shootEdge;
    private boolean upEdge, downEdge, leftEdge, rightEdge;

    private Controller buttonController;
    private boolean[] heldButtons = new boolean[0];
    /** How many entries of {@link #heldButtons} the current controller uses; the array only grows, so a reconnect of the same pad allocates nothing. */
    private int heldCount;
    private boolean anyButtonEdge;

    private float horizontal;
    /** {@link #horizontal} from the D-pad, or from a stick that points clearly sideways, else 0: what lets go of a ladder (D179). */
    private float sideways;
    private boolean gameplayUp, gameplayDown, actionHeld, shootHeld;
    private boolean jumpHeld;
    // A also confirms menu buttons; a press that a menu consumed must not
    // count as a jump once play starts, so jump stays off until A is released.
    private boolean jumpSuppressed;

    /** Whether a controller is currently connected (on the web, only after its first button press). */
    public boolean isConnected() {
        return controller() != null;
    }

    protected Controller controller() {
        var list = Controllers.getControllers();
        return list.size == 0 ? null : list.first();
    }

    private static boolean button(Controller c, ControllerMapping m, int index) {
        return c != null && index != ControllerMapping.UNDEFINED && c.getButton(index);
    }

    /** Runs only when the controller changes (connect, disconnect, swap), never per frame. */
    private void resetHeldButtons(int count) {
        if (heldButtons.length < count) heldButtons = new boolean[count];
        else java.util.Arrays.fill(heldButtons, false);
        heldCount = count;
    }

    /** @param leftHanded selects the mirrored gameplay layout; menu input is unaffected. */
    public void update(boolean leftHanded) {
        Controller c = controller();
        ControllerMapping m = c == null ? null : c.getMapping();
        anyButtonEdge = false;
        if (c != buttonController) {
            buttonController = c;
            resetHeldButtons(c == null ? 0 : c.getMaxButtonIndex() + 1);
        }
        if (c != null) {
            for (int i = c.getMinButtonIndex(); i < heldCount; i++) {
                boolean down = c.getButton(i);
                anyButtonEdge |= down && !heldButtons[i];
                heldButtons[i] = down;
            }
        }

        boolean confirm = button(c, m, m == null ? -1 : m.buttonA);
        boolean back = button(c, m, m == null ? -1 : m.buttonB);
        boolean pause = button(c, m, m == null ? -1 : m.buttonStart);

        float axisX = c == null ? 0f : safeAxis(c, m.axisLeftX);
        float axisY = c == null ? 0f : safeAxis(c, m.axisLeftY);
        boolean dpadUp = button(c, m, m == null ? -1 : m.buttonDpadUp);
        boolean dpadDown = button(c, m, m == null ? -1 : m.buttonDpadDown);
        boolean dpadLeft = button(c, m, m == null ? -1 : m.buttonDpadLeft);
        boolean dpadRight = button(c, m, m == null ? -1 : m.buttonDpadRight);

        // Gameplay buttons: the face buttons, or in left-handed mode the D-pad in their place.
        boolean jumpButton = leftHanded ? dpadDown : confirm;
        boolean action = leftHanded
            ? dpadLeft || dpadRight
            : button(c, m, m == null ? -1 : m.buttonX) || button(c, m, m == null ? -1 : m.buttonB);
        boolean shoot = leftHanded ? dpadUp : button(c, m, m == null ? -1 : m.buttonY);

        actionHeld = action;
        shootHeld = shoot;
        float moveY = leftHanded && c != null ? safeAxis(c, m.axisRightY) : axisY;
        stickUp = moveY < (stickUp ? -AXIS_RELEASE : -AXIS_DEADZONE);
        stickDown = moveY > (stickDown ? AXIS_RELEASE : AXIS_DEADZONE);
        gameplayUp = (!leftHanded && dpadUp) || stickUp;
        gameplayDown = (!leftHanded && dpadDown) || stickDown;

        boolean up = dpadUp || axisY < -AXIS_MENU_DEADZONE;
        boolean down = dpadDown || axisY > AXIS_MENU_DEADZONE;
        boolean left = dpadLeft || axisX < -AXIS_MENU_DEADZONE;
        boolean right = dpadRight || axisX > AXIS_MENU_DEADZONE;

        confirmEdge = confirm && !prevConfirm;
        backEdge = back && !prevBack;
        pauseEdge = pause && !prevPause;
        actionEdge = action && !prevAction;
        shootEdge = shoot && !prevShoot;
        upEdge = up && !prevUp;
        downEdge = down && !prevDown;
        leftEdge = left && !prevLeft;
        rightEdge = right && !prevRight;

        prevConfirm = confirm;
        prevBack = back;
        prevPause = pause;
        prevAction = action;
        prevShoot = shoot;
        prevUp = up;
        prevDown = down;
        prevLeft = left;
        prevRight = right;

        if (leftHanded) {
            float moveX = c == null ? 0f : safeAxis(c, m.axisRightX);
            horizontal = Math.abs(moveX) > AXIS_DEADZONE ? Math.signum(moveX) : 0f;
            sideways = GameplayInput.pointsSideways(moveX, moveY) ? horizontal : 0f;
        } else {
            horizontal = (dpadLeft ? -1f : 0f) + (dpadRight ? 1f : 0f);
            sideways = horizontal;
            if (horizontal == 0f && Math.abs(axisX) > AXIS_DEADZONE) {
                horizontal = Math.signum(axisX);
                sideways = GameplayInput.pointsSideways(axisX, axisY) ? horizontal : 0f;
            }
        }
        if (!jumpButton) jumpSuppressed = false;
        jumpHeld = jumpButton && !jumpSuppressed;
    }

    /** Ignores the A button for jumping until it is released (call when a menu used the press). */
    public void suppressJumpUntilRelease() {
        jumpSuppressed = true;
        jumpHeld = false;
    }

    private static float safeAxis(Controller c, int index) {
        if (index == ControllerMapping.UNDEFINED) return 0f;
        try {
            return c.getAxis(index);
        } catch (Exception e) {
            return 0f;
        }
    }

    public boolean menuUp() {
        return upEdge;
    }

    public boolean menuDown() {
        return downEdge;
    }

    public boolean menuLeft() {
        return leftEdge;
    }

    public boolean menuRight() {
        return rightEdge;
    }

    public boolean anyButtonPressed() {
        return anyButtonEdge;
    }

    public boolean confirm() {
        return confirmEdge;
    }

    public boolean back() {
        return backEdge;
    }

    public boolean pausePressed() {
        return pauseEdge;
    }

    /** The B button as it is now held, in both hand modes: {@link SystemBack} drops a system Back that is this button. */
    public boolean backHeld() { return prevBack; }

    public boolean upHeld() { return gameplayUp; }
    public boolean downHeld() { return gameplayDown; }
    public boolean actionHeld() { return actionHeld; }
    public boolean shootHeld() { return shootHeld; }

    public float horizontal() {
        return horizontal;
    }

    /** -1, 0 or 1: the horizontal of the D-pad or of a clearly sideways stick, which also lets go of a ladder (D179). */
    public float sideways() {
        return sideways;
    }

    public boolean jumpHeld() {
        return jumpHeld;
    }

    /** The directional Action button (West or East; D-pad Left or Right when left-handed). */
    public boolean actionPressed() {
        return actionEdge;
    }

    /** The Shoot button (North; D-pad Up when left-handed). */
    public boolean shootPressed() {
        return shootEdge;
    }
}
