package com.isdow.apps.ultranoti;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AdRemovalBillingTest {
    @Test
    public void verifiesOnlyTheOriginalPurchaseFromTheConfiguredKey() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair playKey = generator.generateKeyPair();
        KeyPair anotherKey = generator.generateKeyPair();
        String purchase = "{\"productId\":\"remove_ads\",\"purchaseState\":0}";

        Signature signer = Signature.getInstance("SHA1withRSA");
        signer.initSign(playKey.getPrivate());
        signer.update(purchase.getBytes(StandardCharsets.UTF_8));
        byte[] signature = signer.sign();

        assertTrue(AdRemovalBilling.verifySignature(playKey.getPublic(), purchase, signature));
        assertFalse(AdRemovalBilling.verifySignature(playKey.getPublic(), purchase.replace(":0", ":2"), signature));
        assertFalse(AdRemovalBilling.verifySignature(anotherKey.getPublic(), purchase, signature));
    }
}
