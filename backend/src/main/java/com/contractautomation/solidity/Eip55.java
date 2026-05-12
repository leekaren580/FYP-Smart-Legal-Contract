package com.contractautomation.solidity;

import org.bouncycastle.jcajce.provider.digest.Keccak;

import java.nio.charset.StandardCharsets;

public class Eip55 {

    public static String toChecksumAddress(String address) {
        if (address == null) {
            throw new IllegalArgumentException("address is null");
        }

        String trimmed = address.trim();
        if (trimmed.startsWith("0x") || trimmed.startsWith("0X")) {
            trimmed = trimmed.substring(2);
        }
        if (trimmed.length() != 40) {
            throw new IllegalArgumentException("address must be 40 hex chars");
        }

        String lower = trimmed.toLowerCase();
        byte[] hash = new Keccak.Digest256().digest(lower.getBytes(StandardCharsets.US_ASCII));
        String hashHex = toHex(hash);

        StringBuilder out = new StringBuilder(42);
        out.append("0x");

        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            int hashNibble = Character.digit(hashHex.charAt(i), 16);
            if (hashNibble >= 8 && c >= 'a' && c <= 'f') {
                out.append((char) (c - 32));
            } else {
                out.append(c);
            }
        }

        return out.toString();
    }

    private static String toHex(byte[] bytes) {
        char[] hexArray = "0123456789abcdef".toCharArray();
        char[] hexChars = new char[bytes.length * 2];
        for (int j = 0; j < bytes.length; j++) {
            int v = bytes[j] & 0xFF;
            hexChars[j * 2] = hexArray[v >>> 4];
            hexChars[j * 2 + 1] = hexArray[v & 0x0F];
        }
        return new String(hexChars);
    }
}

