package net.micode.notes.feature.security;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * {@link PinHashHelper} 单元测试。
 */
public class PinHashHelperTest {

    @Test
    public void isValidPin_accepts4To6DigitsAndRejectsOthers() {
        assertTrue(PinHashHelper.isValidPin("1234"));
        assertTrue(PinHashHelper.isValidPin("000000"));
        assertFalse(PinHashHelper.isValidPin("123"));
        assertFalse(PinHashHelper.isValidPin("1234567"));
        assertFalse(PinHashHelper.isValidPin("12ab"));
        assertFalse(PinHashHelper.isValidPin(null));
    }

    @Test
    public void hashAndVerifyPin_matchesCorrectPinAndRejectsWrongPin() {
        String salt = PinHashHelper.generateSalt();
        String hash = PinHashHelper.hashPin("2468", salt);

        assertNotEquals("2468", hash);
        assertTrue(PinHashHelper.verifyPin("2468", salt, hash));
        assertFalse(PinHashHelper.verifyPin("2469", salt, hash));
        assertFalse(PinHashHelper.verifyPin("bad", salt, hash));
    }

    @Test
    public void generateSalt_producesUniqueSaltsForSamePin() {
        String salt1 = PinHashHelper.generateSalt();
        String salt2 = PinHashHelper.generateSalt();
        assertNotEquals(salt1, salt2);
        assertNotEquals(
                PinHashHelper.hashPin("1357", salt1),
                PinHashHelper.hashPin("1357", salt2));
    }

    @Test(expected = IllegalArgumentException.class)
    public void hashPin_invalidPin_throwsException() {
        PinHashHelper.hashPin("12", "abc");
    }
}
