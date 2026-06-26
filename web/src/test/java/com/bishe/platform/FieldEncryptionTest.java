package com.bishe.platform;

import com.bishe.platform.common.FieldEncryption;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FieldEncryptionTest {
    @Test
    void supportsGeneratedBase64Key() {
        FieldEncryption encryption = new FieldEncryption(FieldEncryption.generateKey());

        String ciphertext = encryption.encrypt("13800138000");

        assertNotEquals("13800138000", ciphertext);
        assertEquals("13800138000", encryption.decrypt(ciphertext));
    }

    @Test
    void supportsAes256HexKey() {
        String hexKey = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
        FieldEncryption encryption = new FieldEncryption(hexKey);

        String ciphertext = encryption.encrypt("student@example.com");

        assertNotEquals("student@example.com", ciphertext);
        assertEquals("student@example.com", encryption.decrypt(ciphertext));
        assertTrue(FieldEncryption.isValidAes256Key(hexKey));
    }

    @Test
    void rejectsInvalidKeyFormat() {
        assertFalse(FieldEncryption.isValidKey("not-a-valid-key"));
        assertThrows(IllegalArgumentException.class, () -> new FieldEncryption("not-a-valid-key"));
    }
}
