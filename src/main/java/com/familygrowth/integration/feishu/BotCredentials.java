package com.familygrowth.integration.feishu;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.encrypt.Encryptors;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.stereotype.Component;

@Component
class BotCredentials {
    private final TextEncryptor cipher;

    BotCredentials(@Value("${children-assistantor.feishu.settings-key:${children-assistantor.auth.jwt-secret}}") String key) {
        this.cipher = Encryptors.delux(key, "6368696c642d67726f75702d626f7473");
    }

    String encrypt(String value) { return cipher.encrypt(value); }

    String decrypt(String ciphertext) {
        return ciphertext == null ? null : cipher.decrypt(ciphertext);
    }

}
