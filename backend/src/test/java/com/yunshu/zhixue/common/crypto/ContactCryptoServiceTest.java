package com.yunshu.zhixue.common.crypto;

import com.yunshu.zhixue.config.AppProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ContactCryptoServiceTest {

    private ContactCryptoService crypto;

    @BeforeEach
    void setUp() {
        AppProperties properties = new AppProperties();
        properties.getCrypto().setAesKey("MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=");
        properties.getCrypto().setHmacKey("unit-test-hmac-key");
        crypto = new ContactCryptoService(properties);
        crypto.init();
    }

    @Test
    void encryptAndDecrypt() {
        byte[] encrypted = crypto.encrypt("13800000000");

        assertEquals("13800000000", crypto.decrypt(encrypted));
    }

    @Test
    void encryptionUsesRandomIv() {
        byte[] first = crypto.encrypt("13800000000");
        byte[] second = crypto.encrypt("13800000000");

        assertNotEquals(new String(first, StandardCharsets.UTF_8), new String(second, StandardCharsets.UTF_8));
    }

    @Test
    void hmacIsDeterministic() {
        assertArrayEquals(crypto.hmac("a@example.com").getBytes(StandardCharsets.UTF_8),
                crypto.hmac("a@example.com").getBytes(StandardCharsets.UTF_8));
        assertEquals(64, crypto.hmac("a@example.com").length());
    }

    @Test
    void masksContacts() {
        assertEquals("138****0000", crypto.maskPhone("13800000000"));
        assertEquals("a***@example.com", crypto.maskEmail("abc@example.com"));
    }
}