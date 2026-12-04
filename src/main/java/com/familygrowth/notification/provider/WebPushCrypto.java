package com.familygrowth.notification.provider;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.interfaces.ECPublicKey;
import java.security.spec.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import java.util.*;
/** RFC 8291 aes128gcm framing using JCA P-256/ECDH/HMAC/AES-GCM primitives. */
public final class WebPushCrypto {
 private WebPushCrypto(){}
 public static byte[] decode(String value){return Base64.getUrlDecoder().decode(value);}
 public static String encode(byte[] value){return Base64.getUrlEncoder().withoutPadding().encodeToString(value);}
 public static ECParameterSpec parameters() throws GeneralSecurityException {var p=AlgorithmParameters.getInstance("EC");p.init(new ECGenParameterSpec("secp256r1"));return p.getParameterSpec(ECParameterSpec.class);}
 public static PublicKey publicKey(byte[] value)throws GeneralSecurityException{if(value.length!=65||value[0]!=4)throw new InvalidKeyException("Invalid P-256 key");var parameters=parameters();var x=new BigInteger(1,Arrays.copyOfRange(value,1,33));var y=new BigInteger(1,Arrays.copyOfRange(value,33,65));var prime=((ECFieldFp)parameters.getCurve().getField()).getP();if(x.compareTo(prime)>=0||y.compareTo(prime)>=0||!y.multiply(y).mod(prime).equals(x.pow(3).add(parameters.getCurve().getA().multiply(x)).add(parameters.getCurve().getB()).mod(prime)))throw new InvalidKeyException("Invalid P-256 point");return KeyFactory.getInstance("EC").generatePublic(new ECPublicKeySpec(new ECPoint(x,y),parameters));}
 public static PrivateKey privateKey(byte[] value)throws GeneralSecurityException{var p=parameters();var s=new BigInteger(1,value);if(value.length!=32||s.signum()==0||s.compareTo(p.getOrder())>=0)throw new InvalidKeyException("Invalid private key");return KeyFactory.getInstance("EC").generatePrivate(new ECPrivateKeySpec(s,p));}
 public static byte[] publicBytes(PublicKey key){var point=((ECPublicKey)key).getW();return concat(new byte[]{4},unsigned(point.getAffineX()),unsigned(point.getAffineY()));}
 private static byte[] unsigned(BigInteger number){var source=number.toByteArray();byte[] result=new byte[32];System.arraycopy(source,Math.max(0,source.length-32),result,Math.max(0,32-source.length),Math.min(32,source.length));return result;}
 public static byte[] encrypt(byte[] payload,byte[] userPublic,byte[] auth)throws GeneralSecurityException{var generator=KeyPairGenerator.getInstance("EC");generator.initialize(new ECGenParameterSpec("secp256r1"));var pair=generator.generateKeyPair();byte[] salt=new byte[16];new SecureRandom().nextBytes(salt);return encrypt(payload,userPublic,auth,pair,salt);}
 public static byte[] encrypt(byte[] payload,byte[] userPublic,byte[] auth,KeyPair pair,byte[] salt)throws GeneralSecurityException{
  if(payload.length>3993||auth.length!=16||salt.length!=16)throw new InvalidKeyException("Invalid push input length");byte[] serverPublic=publicBytes(pair.getPublic());var agreement=KeyAgreement.getInstance("ECDH");agreement.init(pair.getPrivate());agreement.doPhase(publicKey(userPublic),true);
  byte[] prkKey=hmac(auth,agreement.generateSecret());byte[] ikm=expand(prkKey,concat(ascii("WebPush: info\0"),userPublic,serverPublic),32);byte[] prk=hmac(salt,ikm);
  byte[] key=expand(prk,ascii("Content-Encoding: aes128gcm\0"),16),nonce=expand(prk,ascii("Content-Encoding: nonce\0"),12);
  var cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,nonce));
  return concat(salt,ByteBuffer.allocate(4).putInt(4096).array(),new byte[]{65},serverPublic,cipher.doFinal(concat(payload,new byte[]{2})));
 }
 private static byte[] ascii(String text){return text.getBytes(StandardCharsets.US_ASCII);}
 private static byte[] hmac(byte[] key,byte[] data)throws GeneralSecurityException{var mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(key,"HmacSHA256"));return mac.doFinal(data);}
 private static byte[] expand(byte[] key,byte[] info,int length)throws GeneralSecurityException{return Arrays.copyOf(hmac(key,concat(info,new byte[]{1})),length);}
 private static byte[] concat(byte[]...arrays){int size=Arrays.stream(arrays).mapToInt(a->a.length).sum();var result=ByteBuffer.allocate(size);for(byte[] a:arrays)result.put(a);return result.array();}
}
