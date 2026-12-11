package com.jlogicsoftware.kimeria;

import com.jlogicsoftware.kimeria.entity.objects.Snare;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

/** The snare's pictures agree with its constants (#956, D251): the cord's tip is drawn where {@code tipHeight} says, at the loop's centre columns. */
class SnareArtTest {
    private static final int CENTRE_LEFT = 19, CENTRE_RIGHT = 20, CORD_LIT = 0xe6dcb8, LEAF_TUFT = 5, ALPHA_SHIFT = 24;

    private static BufferedImage sheet(String name) throws IOException {
        return ImageIO.read(RoomCardsTest.root().resolve("assets/images/objects/" + name + ".png").toFile());
    }

    /** The height over the frame's bottom (the floor line) of the cord's top, its first lit pixel `e6dcb8`, in the two centre columns of the frame at {@code frameX}; the cord hangs from the tip, 1 px under it. */
    private static int tipHeight(BufferedImage image, int frameX) {
        for (int y = 0; y < image.getHeight(); y++)
            for (int x = frameX + CENTRE_LEFT; x <= frameX + CENTRE_RIGHT; x++)
                if ((image.getRGB(x, y) & 0xffffff) == CORD_LIT) return image.getHeight() - y;
        return -1;
    }

    /** The height of the first opaque pixel in the centre columns of the frame at {@code frameX}. */
    private static int boughTop(BufferedImage image, int frameX) {
        for (int y = 0; y < image.getHeight(); y++)
            for (int x = frameX + CENTRE_LEFT; x <= frameX + CENTRE_RIGHT; x++)
                if ((image.getRGB(x, y) >>> ALPHA_SHIFT) != 0) return image.getHeight() - y;
        return -1;
    }

    @Test void theTipIsDrawnWhereTheConstantsSay() throws IOException {
        assertEquals((int) Snare.REST_HEIGHT, sheet("trap-snare").getHeight());
        assertEquals(Snare.TIP_REST - 1, tipHeight(sheet("trap-snare"), 0), 0, "at rest");
        BufferedImage tree = sheet("trap-snare-tree");
        assertEquals((int) Snare.TREE_HEIGHT, tree.getHeight());
        // The tree frames carry no cord (it is drawn from the tip), so the bough's top, a leaf tuft, stands a few pixels over the tip.
        int whip = boughTop(tree, 0), up = boughTop(tree, (int) Snare.TREE_WIDTH);
        assertTrue(whip - Snare.TIP_WHIP >= 0 && whip - Snare.TIP_WHIP <= LEAF_TUFT, "whipping: bough top " + whip);
        assertTrue(up - Snare.TIP_UP >= 0 && up - Snare.TIP_UP <= LEAF_TUFT, "sprung: bough top " + up);
    }

    @Test void theSizesMatchTheSheets() throws IOException {
        assertEquals((int) Snare.REST_WIDTH, sheet("trap-snare").getWidth());
        assertEquals(2 * (int) Snare.TREE_WIDTH, sheet("trap-snare-tree").getWidth());
        assertEquals((int) Snare.RING_WIDTH, sheet("trap-snare-ring").getWidth());
        assertEquals((int) Snare.RING_HEIGHT, sheet("trap-snare-ring").getHeight());
        assertEquals(2 * (int) Snare.STUB_WIDTH, sheet("trap-snare-stub").getWidth());
        assertEquals((int) Snare.STUB_HEIGHT, sheet("trap-snare-stub").getHeight());
        assertEquals(2 * (int) Snare.CORD_WIDTH, sheet("trap-snare-cord").getWidth());
    }
}
