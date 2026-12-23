package com.vinfast.domain.payment;

import com.vinfast.common.enums.InvoiceStatus;
import com.vinfast.common.enums.PaymentMethod;
import com.vinfast.common.exception.ResourceNotFoundException;
import com.vinfast.domain.financial.Invoice;
import com.vinfast.domain.financial.InvoiceRepository;
import com.vinfast.domain.preorder.PreOrder;
import com.vinfast.domain.preorder.PreOrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@Transactional
public class PaymentGatewayService {

    private static final Logger log = LoggerFactory.getLogger(PaymentGatewayService.class);
    private static final DateTimeFormatter VNP_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final PaymentTransactionRepository txnRepo;
    private final InvoiceRepository invoiceRepo;
    private final PreOrderRepository preOrderRepo;

    @Value("${app.frontend.url:${FRONTEND_URL:http://localhost:3000}}")
    private String frontendUrl = "http://localhost:3000";

    @Value("${app.payment.sandbox-mode:true}")
    private boolean sandboxMode = true;

    @Value("${app.payment.vnpay.tmn-code:}")
    private String vnpTmnCode = "";

    @Value("${app.payment.vnpay.hash-secret:}")
    private String vnpHashSecret = "";

    @Value("${app.payment.vnpay.pay-url:https://sandbox.vnpayment.vn/paymentv2/vpcpay.html}")
    private String vnpPayUrl = "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html";

    @Value("${app.payment.momo.partner-code:}")
    private String momoPartnerCode = "";

    @Value("${app.payment.momo.secret-key:}")
    private String momoSecretKey = "";

    @Value("${app.payment.stripe.secret-key:}")
    private String stripeSecretKey = "";

    @Value("${app.payment.stripe.webhook-secret:}")
    private String stripeWebhookSecret = "";

    public PaymentGatewayService(PaymentTransactionRepository txnRepo,
                                 InvoiceRepository invoiceRepo,
                                 PreOrderRepository preOrderRepo) {
        this.txnRepo = txnRepo;
        this.invoiceRepo = invoiceRepo;
        this.preOrderRepo = preOrderRepo;
    }

    public Map<String, Object> getPublicConfig() {
        Map<String, Object> cfg = new LinkedHashMap<>();
        cfg.put("sandboxMode", sandboxMode);
        cfg.put("vnpayConfigured", isConfigured(vnpTmnCode) && isConfigured(vnpHashSecret));
        cfg.put("momoConfigured", isConfigured(momoPartnerCode) && isConfigured(momoSecretKey));
        cfg.put("stripeConfigured", isConfigured(stripeSecretKey) && isConfigured(stripeWebhookSecret));
        return cfg;
    }

    public PaymentTransaction createCheckout(String gatewayRaw, String targetTypeRaw, Long targetId, String actor) {
        String gateway = normalizeGateway(gatewayRaw);
        String targetType = targetTypeRaw == null ? "INVOICE" : targetTypeRaw.trim().toUpperCase();

        BigDecimal amount;
        String targetCode;
        if ("PREORDER".equals(targetType)) {
            PreOrder po = preOrderRepo.findById(targetId)
                    .orElseThrow(() -> new ResourceNotFoundException("PreOrder not found: " + targetId));
            amount = po.getDepositAmount() != null ? po.getDepositAmount() : BigDecimal.valueOf(2000000);
            targetCode = po.getPreorderCode() != null ? po.getPreorderCode() : ("PO-" + po.getId());
        } else {
            targetType = "INVOICE";
            Invoice inv = invoiceRepo.findById(targetId)
                    .orElseThrow(() -> new ResourceNotFoundException("Invoice not found: " + targetId));
            if (inv.getStatus() == InvoiceStatus.COMPLETED) {
                throw new IllegalStateException("Hóa đơn " + inv.getInvoiceNumber() + " đã được thanh toán.");
            }
            amount = inv.getAmount() != null ? inv.getAmount() : BigDecimal.ZERO;
            targetCode = inv.getInvoiceNumber();
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Số tiền thanh toán phải lớn hơn 0.");
        }

        String txnRef = "VF" + System.currentTimeMillis() + String.format("%03d", new Random().nextInt(1000));
        boolean useSandbox = sandboxMode || !isGatewayConfigured(gateway);
        String checkoutUrl;

        if (!useSandbox && "VNPAY".equals(gateway)) {
            checkoutUrl = buildVnPaySignedUrl(txnRef, amount, targetCode, "127.0.0.1");
        } else {
            String base = cleanBaseUrl(frontendUrl);
            checkoutUrl = base + "/payments/sandbox-checkout?txnRef=" + URLEncoder.encode(txnRef, StandardCharsets.UTF_8);
        }

        PaymentTransaction txn = PaymentTransaction.builder()
                .txnRef(txnRef)
                .gateway(gateway)
                .targetType(targetType)
                .targetId(targetId)
                .targetCode(targetCode)
                .amount(amount)
                .currency("VND")
                .status("PENDING")
                .paymentUrl(checkoutUrl)
                .sandboxMode(useSandbox)
                .createdBy(actor)
                .build();

        return txnRepo.save(txn);
    }

    public PaymentTransaction createPreOrderPublicCheckout(String gatewayRaw, String preorderCode, String email) {
        PreOrder po = preOrderRepo.findByPreorderCode(preorderCode.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn đặt cọc: " + preorderCode));
        if (po.getEmail() == null || !po.getEmail().equalsIgnoreCase(email.trim())) {
            throw new IllegalArgumentException("Email không khớp với mã đơn đặt cọc.");
        }
        return createCheckout(gatewayRaw, "PREORDER", po.getId(), email.trim());
    }

    @Transactional(readOnly = true)
    public PaymentTransaction getSandboxTransaction(String txnRef) {
        PaymentTransaction txn = txnRepo.findByTxnRef(txnRef)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found: " + txnRef));
        if (!Boolean.TRUE.equals(txn.getSandboxMode())) {
            throw new IllegalStateException("Sandbox lookup is disabled for live gateway transactions.");
        }
        return txn;
    }

    @Transactional(readOnly = true)
    public List<PaymentTransaction> listRecentTransactions() {
        return txnRepo.findTop50ByOrderByCreatedAtDesc();
    }

    public PaymentTransaction confirmSandbox(String txnRef, String outcomeRaw) {
        if (!sandboxMode) {
            throw new IllegalStateException("Sandbox payment confirmation is disabled in production mode.");
        }
        PaymentTransaction txn = txnRepo.findByTxnRef(txnRef)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found: " + txnRef));
        if (!Boolean.TRUE.equals(txn.getSandboxMode())) {
            throw new IllegalStateException("Transaction is not in sandbox mode.");
        }
        String outcome = outcomeRaw == null ? "SUCCEEDED" : outcomeRaw.trim().toUpperCase();
        if (!Set.of("SUCCEEDED", "FAILED", "CANCELLED").contains(outcome)) {
            throw new IllegalArgumentException("Invalid outcome: " + outcome);
        }
        String syntheticGatewayId = "SBX-" + txn.getGateway() + "-" + System.currentTimeMillis();
        String payload = "txnRef=" + txnRef + "&outcome=" + outcome + "&gatewayTxnId=" + syntheticGatewayId;
        String sig = hmacHex("HmacSHA512", payload, effectiveSecret("SANDBOX"));
        boolean valid = verifyHmac("HmacSHA512", payload, effectiveSecret("SANDBOX"), sig);
        return settleTransaction(txn, outcome, syntheticGatewayId, valid, payload);
    }

    public Map<String, String> handleVnPayIpn(Map<String, String> params) {
        String receivedHash = params.getOrDefault("vnp_SecureHash", "");
        String txnRef = params.get("vnp_TxnRef");
        if (txnRef == null || !isConfigured(vnpHashSecret)) {
            return Map.of("RspCode", "97", "Message", "Invalid checksum or unconfigured secret");
        }
        TreeMap<String, String> sorted = new TreeMap<>();
        for (Map.Entry<String, String> e : params.entrySet()) {
            if (!e.getKey().equals("vnp_SecureHash") && !e.getKey().equals("vnp_SecureHashType")
                    && e.getValue() != null && !e.getValue().isEmpty()) {
                sorted.put(e.getKey(), e.getValue());
            }
        }
        String canonical = buildQueryString(sorted);
        boolean valid = verifyHmac("HmacSHA512", canonical, vnpHashSecret, receivedHash);
        if (!valid) {
            return Map.of("RspCode", "97", "Message", "Invalid checksum");
        }
        Optional<PaymentTransaction> opt = txnRepo.findByTxnRef(txnRef);
        if (opt.isEmpty()) {
            return Map.of("RspCode", "01", "Message", "Order not found");
        }
        PaymentTransaction txn = opt.get();
        if ("SUCCEEDED".equals(txn.getStatus())) {
            return Map.of("RspCode", "02", "Message", "Order already confirmed");
        }
        String rspCode = params.getOrDefault("vnp_ResponseCode", "99");
        String outcome = "00".equals(rspCode) ? "SUCCEEDED" : ("24".equals(rspCode) ? "CANCELLED" : "FAILED");
        settleTransaction(txn, outcome, params.get("vnp_TransactionNo"), true, canonical);
        return Map.of("RspCode", "00", "Message", "Confirm Success");
    }

    public PaymentTransaction handleMoMoIpn(Map<String, String> body) {
        String receivedSig = body.getOrDefault("signature", "");
        if (!isConfigured(momoSecretKey)) {
            throw new IllegalStateException("MoMo secret key is not configured.");
        }
        String raw = String.format("accessKey=%s&amount=%s&extraData=%s&message=%s&orderId=%s&orderInfo=%s&orderType=%s&partnerCode=%s&payType=%s&requestId=%s&responseTime=%s&resultCode=%s&transId=%s",
                body.getOrDefault("accessKey", ""),
                body.getOrDefault("amount", ""),
                body.getOrDefault("extraData", ""),
                body.getOrDefault("message", ""),
                body.getOrDefault("orderId", ""),
                body.getOrDefault("orderInfo", ""),
                body.getOrDefault("orderType", ""),
                body.getOrDefault("partnerCode", ""),
                body.getOrDefault("payType", ""),
                body.getOrDefault("requestId", ""),
                body.getOrDefault("responseTime", ""),
                body.getOrDefault("resultCode", ""),
                body.getOrDefault("transId", ""));
        if (!verifyHmac("HmacSHA256", raw, momoSecretKey, receivedSig)) {
            throw new SecurityException("Invalid MoMo HMAC-SHA256 signature");
        }
        PaymentTransaction txn = txnRepo.findByTxnRef(body.getOrDefault("orderId", ""))
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found"));
        String outcome = "0".equals(body.get("resultCode")) ? "SUCCEEDED" : "FAILED";
        return settleTransaction(txn, outcome, body.get("transId"), true, raw);
    }

    public PaymentTransaction handleStripeWebhook(String payload, String stripeSignatureHeader) {
        if (!isConfigured(stripeWebhookSecret)) {
            throw new IllegalStateException("Stripe webhook secret is not configured.");
        }
        if (stripeSignatureHeader == null || !verifyStripeSignature(payload, stripeSignatureHeader, stripeWebhookSecret)) {
            throw new SecurityException("Invalid Stripe webhook signature");
        }
        String txnRef = extractJsonValue(payload, "txnRef");
        if (txnRef == null) {
            throw new IllegalArgumentException("Missing txnRef metadata in Stripe webhook payload");
        }
        PaymentTransaction txn = txnRepo.findByTxnRef(txnRef)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found: " + txnRef));
        String eventType = extractJsonValue(payload, "type");
        String outcome = "payment_intent.succeeded".equals(eventType) || "checkout.session.completed".equals(eventType)
                ? "SUCCEEDED" : "FAILED";
        return settleTransaction(txn, outcome, extractJsonValue(payload, "id"), true, payload);
    }

    public String buildVnPaySignedUrl(String txnRef, BigDecimal amountVnd, String orderInfo, String clientIp) {
        TreeMap<String, String> params = new TreeMap<>();
        params.put("vnp_Version", "2.1.0");
        params.put("vnp_Command", "pay");
        params.put("vnp_TmnCode", vnpTmnCode);
        params.put("vnp_Amount", String.valueOf(amountVnd.multiply(BigDecimal.valueOf(100)).longValue()));
        params.put("vnp_CurrCode", "VND");
        params.put("vnp_TxnRef", txnRef);
        params.put("vnp_OrderInfo", "Thanh toan VinFast " + orderInfo);
        params.put("vnp_OrderType", "other");
        params.put("vnp_Locale", "vn");
        params.put("vnp_ReturnUrl", cleanBaseUrl(frontendUrl) + "/payments/sandbox-checkout?txnRef=" + txnRef);
        params.put("vnp_IpAddr", clientIp);
        params.put("vnp_CreateDate", LocalDateTime.now().format(VNP_DATE_FMT));
        String query = buildQueryString(params);
        String secureHash = hmacHex("HmacSHA512", query, vnpHashSecret);
        return vnpPayUrl + "?" + query + "&vnp_SecureHash=" + secureHash;
    }

    public static String hmacHex(String algorithm, String data, String secret) {
        try {
            Mac mac = Mac.getInstance(algorithm);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), algorithm));
            byte[] bytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("HMAC computation failed", e);
        }
    }

    public static boolean verifyHmac(String algorithm, String data, String secret, String receivedHex) {
        if (receivedHex == null || receivedHex.isBlank()) return false;
        String computed = hmacHex(algorithm, data, secret);
        return MessageDigest.isEqual(
                computed.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8),
                receivedHex.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8)
        );
    }

    private boolean verifyStripeSignature(String payload, String header, String secret) {
        String ts = null;
        String v1 = null;
        for (String part : header.split(",")) {
            String[] kv = part.trim().split("=", 2);
            if (kv.length == 2) {
                if ("t".equals(kv[0])) ts = kv[1];
                if ("v1".equals(kv[0])) v1 = kv[1];
            }
        }
        if (ts == null || v1 == null) return false;
        return verifyHmac("HmacSHA256", ts + "." + payload, secret, v1);
    }

    private PaymentTransaction settleTransaction(PaymentTransaction txn, String outcome, String gatewayTxnId,
                                                 boolean signatureValid, String rawCallback) {
        if ("SUCCEEDED".equals(txn.getStatus())) {
            return txn; // Idempotent webhook handling
        }
        txn.setStatus(outcome);
        txn.setGatewayTxnId(gatewayTxnId);
        txn.setSignatureValid(signatureValid);
        txn.setRawCallback(rawCallback);

        if ("SUCCEEDED".equals(outcome)) {
            txn.setPaidAt(LocalDateTime.now());
            if ("INVOICE".equals(txn.getTargetType())) {
                invoiceRepo.findById(txn.getTargetId()).ifPresent(inv -> {
                    inv.setStatus(InvoiceStatus.COMPLETED);
                    inv.setPaidDate(LocalDate.now());
                    try {
                        inv.setPaymentMethod(PaymentMethod.valueOf(txn.getGateway()));
                    } catch (IllegalArgumentException ignored) { }
                    invoiceRepo.save(inv);
                });
            } else if ("PREORDER".equals(txn.getTargetType())) {
                preOrderRepo.findById(txn.getTargetId()).ifPresent(po -> {
                    po.setStatus("DEPOSIT_PAID");
                    preOrderRepo.save(po);
                });
            }
            log.info(">> [PAYMENT SETTLED] txnRef={} target={}:{} amount={} VND via {} (sandbox={})",
                    txn.getTxnRef(), txn.getTargetType(), txn.getTargetId(), txn.getAmount(), txn.getGateway(), txn.getSandboxMode());
        }
        return txnRepo.save(txn);
    }

    private boolean isGatewayConfigured(String gateway) {
        return switch (gateway) {
            case "VNPAY" -> isConfigured(vnpTmnCode) && isConfigured(vnpHashSecret);
            case "MOMO" -> isConfigured(momoPartnerCode) && isConfigured(momoSecretKey);
            case "STRIPE" -> isConfigured(stripeSecretKey) && isConfigured(stripeWebhookSecret);
            default -> false;
        };
    }

    private String normalizeGateway(String raw) {
        String gw = raw == null ? "VNPAY" : raw.trim().toUpperCase();
        if (!Set.of("VNPAY", "MOMO", "STRIPE").contains(gw)) {
            throw new IllegalArgumentException("Unsupported payment gateway: " + gw);
        }
        return gw;
    }

    private String effectiveSecret(String fallback) {
        return isConfigured(vnpHashSecret) ? vnpHashSecret : fallback + "-LOCAL-KEY";
    }

    private boolean isConfigured(String val) {
        return val != null && !val.isBlank();
    }

    private String cleanBaseUrl(String base) {
        return (base == null || base.isBlank()) ? "http://localhost:3000" : base.replaceAll("/+$", "");
    }

    private String buildQueryString(TreeMap<String, String> params) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : params.entrySet()) {
            if (!sb.isEmpty()) sb.append('&');
            sb.append(URLEncoder.encode(e.getKey(), StandardCharsets.US_ASCII))
                    .append('=')
                    .append(URLEncoder.encode(e.getValue(), StandardCharsets.US_ASCII));
        }
        return sb.toString();
    }

    private String extractJsonValue(String json, String key) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("\"" + java.util.regex.Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]+)\"")
                .matcher(json);
        return m.find() ? m.group(1) : null;
    }
}
