package com.vinfast.domain.payment;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PaymentGatewayServiceTest {

    @Test
    void hmacSha512_ValidAndTamperedDetection() {
        String data = "vnp_Amount=500000000&vnp_TxnRef=VF12345";
        String secret = "TEST_VNP_SECRET";
        String sig = PaymentGatewayService.hmacHex("HmacSHA512", data, secret);

        assertTrue(PaymentGatewayService.verifyHmac("HmacSHA512", data, secret, sig));
        assertFalse(PaymentGatewayService.verifyHmac("HmacSHA512", data + "0", secret, sig));
        assertFalse(PaymentGatewayService.verifyHmac("HmacSHA512", data, "WRONG_SECRET", sig));
        assertFalse(PaymentGatewayService.verifyHmac("HmacSHA512", data, secret, ""));
    }

    @Test
    void hmacSha256_ValidAndTamperedDetection() {
        String data = "orderId=VF999&resultCode=0";
        String secret = "TEST_MOMO_SECRET";
        String sig = PaymentGatewayService.hmacHex("HmacSHA256", data, secret);

        assertTrue(PaymentGatewayService.verifyHmac("HmacSHA256", data, secret, sig));
        assertFalse(PaymentGatewayService.verifyHmac("HmacSHA256", "orderId=VF999&resultCode=99", secret, sig));
    }
}
