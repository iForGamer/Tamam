package com.tamam.app.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

public class PinHasherTest {

    @Test
    public void sameSaltGivesTheSameHash() {
        assertEquals(PinHasher.hash("1234", "salt"), PinHasher.hash("1234", "salt"));
    }

    @Test
    public void saltChangesTheHash() {
        assertNotEquals(PinHasher.hash("1234", PinHasher.newSalt()),
                PinHasher.hash("1234", PinHasher.newSalt()));
    }

    @Test
    public void hashIsSha256AndDoesNotContainThePin() {
        String hash = PinHasher.hash("9731", "abc");

        assertEquals(64, hash.length());
        assertFalse(hash.contains("9731"));
    }
}
