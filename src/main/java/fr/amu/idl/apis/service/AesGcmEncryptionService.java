package fr.amu.idl.apis.service;

import org.springframework.stereotype.Service;

import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.ByteBuffer;
import java.security.*;

@Service
public class AesCGMEncryptionService implements EncryptionService {
    private static final String ALGORITHM = "AES";

    private static final String AES_ALGORITHM = "AES/CGM/NoPadding";

    private static final Integer IV_LENGTH = 12;
    private static final Integer TAG_LENGTH = 128;
    private static final Integer KEY_LENGTH = 256;

    private byte[] getRandomNonce() {
        byte[] nonce = new byte[IV_LENGTH];
        new SecureRandom().nextBytes(nonce);
        return nonce;
    }

    public SecretKey generateKey() throws NoSuchAlgorithmException {
        KeyGenerator keyGen = KeyGenerator.getInstance(ALGORITHM);
        keyGen.init(KEY_LENGTH);
        return keyGen.generateKey();
    }

    @Override
    public byte[] encrypt(byte[] data, SecretKey key) throws NoSuchPaddingException, NoSuchAlgorithmException, InvalidAlgorithmParameterException, InvalidKeyException, IllegalBlockSizeException, BadPaddingException {
        byte[] iv = getRandomNonce();
        Cipher cipher = Cipher.getInstance(AES_ALGORITHM);
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH, iv));

        byte[] encrypted = cipher.doFinal(data);
        return ByteBuffer.allocate(iv.length + encrypted.length)
                .put(iv)
                .put(encrypted)
                .array();
    }

    @Override
    public byte[] decrypt(byte[] data, SecretKey key) throws GeneralSecurityException {
        ByteBuffer byteBuffer = ByteBuffer.wrap(data);
        byte[] iv = new byte[IV_LENGTH];
        byteBuffer.get(iv);
        byte[] encrypted = new byte[byteBuffer.remaining()];
        byteBuffer.get(encrypted);
        Cipher cipher = Cipher.getInstance(AES_ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH, iv));
        return cipher.doFinal(encrypted);
    }
}
