package org.example.domain.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link FidoCredentialRepository} helper methods.
 */
class FidoCredentialRepositoryTest {

    @Test
    void longToBytes_and_bytesToLong_roundtrip() {
        long[] values = { 0L, 1L, 255L, 256L, Long.MAX_VALUE, 12345678L };
        for (long v : values) {
            byte[] bytes = FidoCredentialRepository.longToBytes(v);
            assertEquals(8, bytes.length, "should produce 8 bytes");
            long restored = FidoCredentialRepository.bytesToLong(bytes);
            assertEquals(v, restored, "roundtrip failed for value " + v);
        }
    }

    @Test
    void bytesToLong_handlesShortArray() {
        byte[] shortBytes = { 0x00, 0x01 };
        long result = FidoCredentialRepository.bytesToLong(shortBytes);
        // 0x0001 = 1
        assertEquals(1L, result);
    }
}
