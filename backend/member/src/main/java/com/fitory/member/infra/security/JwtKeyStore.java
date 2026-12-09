package com.fitory.member.infra.security;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/** 처음 시작할 때 RSA 키 쌍을 만들어 폴더에 저장하고, 이후에는 저장된 키를 쓴다. */
public class JwtKeyStore {

    private final KeyPair keyPair;
    private final String publicKeyPem;

    public JwtKeyStore(Path dir) {
        try {
            Path privateFile = dir.resolve("private.pem");
            Path publicFile = dir.resolve("public.pem");
            if (!Files.exists(privateFile) || !Files.exists(publicFile)) {
                KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
                generator.initialize(2048);
                KeyPair created = generator.generateKeyPair();
                Files.createDirectories(dir);
                Files.writeString(privateFile, pem("PRIVATE KEY", created.getPrivate().getEncoded()));
                Files.writeString(publicFile, pem("PUBLIC KEY", created.getPublic().getEncoded()));
            }
            KeyFactory factory = KeyFactory.getInstance("RSA");
            this.publicKeyPem = Files.readString(publicFile);
            this.keyPair = new KeyPair(
                    factory.generatePublic(new X509EncodedKeySpec(der(publicKeyPem))),
                    factory.generatePrivate(new PKCS8EncodedKeySpec(der(Files.readString(privateFile)))));
        } catch (IOException | GeneralSecurityException e) {
            throw new IllegalStateException("JWT 키를 준비하지 못했습니다: " + dir, e);
        }
    }

    public RSAPrivateKey privateKey() { return (RSAPrivateKey) keyPair.getPrivate(); }
    public RSAPublicKey publicKey() { return (RSAPublicKey) keyPair.getPublic(); }
    public String publicKeyPem() { return publicKeyPem; }

    private static String pem(String type, byte[] der) {
        String body = Base64.getMimeEncoder(64, new byte[] {'\n'}).encodeToString(der);
        return "-----BEGIN " + type + "-----\n" + body + "\n-----END " + type + "-----\n";
    }

    private static byte[] der(String pem) {
        return Base64.getMimeDecoder().decode(pem.replaceAll("-----[A-Z ]+-----", ""));
    }
}
