package dev.codex.minihudstructures;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Box3Test
{
    @Test
    void encompassesAllComponentBounds()
    {
        final Box3 result = Box3.encompass(List.of(
                new Box3(10, 20, 30, 15, 25, 35),
                new Box3(-5, 5, 40, 12, 18, 48)
        ));

        assertEquals(new Box3(-5, 5, 30, 15, 25, 48), result);
    }

    @Test
    void expandsOnEveryAxis()
    {
        assertEquals(
                new Box3(-2, -1, -2, 4, 5, 4),
                new Box3(0, 1, 0, 2, 3, 2).expand(2)
        );
    }

    @Test
    void detectsIntersectionsIncludingTouchingFaces()
    {
        final Box3 first = new Box3(0, 0, 0, 2, 2, 2);

        assertTrue(first.intersects(new Box3(2, 1, 1, 4, 3, 3)));
        assertFalse(first.intersects(new Box3(3, 1, 1, 4, 3, 3)));
    }

    @Test
    void rejectsMalformedBounds()
    {
        assertThrows(
                IllegalArgumentException.class,
                () -> new Box3(2, 0, 0, 1, 2, 2)
        );
    }
}
