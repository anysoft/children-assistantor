package com.familygrowth.notification;
import com.familygrowth.notification.provider.WebPushCrypto;
import org.junit.jupiter.api.Test;
import java.security.KeyPair;
import static org.junit.jupiter.api.Assertions.*;
/** RFC 8291 section 5 / appendix A published test vector, not application secrets. */
class WebPushCryptoTest {
 @Test void matchesRfc8291CiphertextExactly()throws Exception{
  String sender="BP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8wEqKK6PBru3jl7A8";
  String receiver="BCVxsr7N_eNgVRqvHtD0zTZsEc6-VV-JvLexhqUzORcxaOzi6-AYWXvTBHm4bjyPjs7Vd8pZGH6SRpkNtoIAiw4";
  var pair=new KeyPair(WebPushCrypto.publicKey(WebPushCrypto.decode(sender)),WebPushCrypto.privateKey(WebPushCrypto.decode("yfWPiYE-n46HLnH0KqZOF1fJJU3MYrct3AELtAQ-oRw")));
  var actual=WebPushCrypto.encrypt(WebPushCrypto.decode("V2hlbiBJIGdyb3cgdXAsIEkgd2FudCB0byBiZSBhIHdhdGVybWVsb24"),WebPushCrypto.decode(receiver),WebPushCrypto.decode("BTBZMqHH6r4Tts7J_aSIgg"),pair,WebPushCrypto.decode("DGv6ra1nlYgDCS1FRnbzlw"));
  assertEquals("DGv6ra1nlYgDCS1FRnbzlwAAEABBBP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8wEqKK6PBru3jl7A_yl95bQpu6cVPTpK4Mqgkf1CXztLVBSt2Ks3oZwbuwXPXLWyouBWLVWGNWQexSgSxsj_Qulcy4a-fN",WebPushCrypto.encode(actual));
 }
 @Test void rejectsInvalidCurvePoints(){assertThrows(java.security.GeneralSecurityException.class,()->WebPushCrypto.publicKey(new byte[65]));}
}
