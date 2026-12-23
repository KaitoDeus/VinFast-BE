package com.vinfast.domain.payment;

import com.vinfast.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/payments")
@Tag(name = "Online Payments & Webhooks", description = "Thanh toán trực tuyến VNPay / MoMo / Stripe + Sandbox Webhook HMAC")
public class PaymentController {

    private final PaymentGatewayService paymentService;

    public PaymentController(PaymentGatewayService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/config")
    @Operation(summary = "Trạng thái cấu hình cổng thanh toán (không lộ secret)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getConfig() {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getPublicConfig()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN', 'FINANCE_OFFICER', 'DISPATCHER', 'FLEET_MANAGER')")
    @Operation(summary = "Lịch sử giao dịch cổng thanh toán")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> listTransactions() {
        return ResponseEntity.ok(ApiResponse.success(
                paymentService.listRecentTransactions().stream().map(this::toDto).toList()));
    }

    @PostMapping("/checkout")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Tạo phiên thanh toán trực tuyến cho hóa đơn hoặc đơn đặt cọc")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createCheckout(
            @Valid @RequestBody CheckoutRequest req,
            Authentication auth) {
        PaymentTransaction txn = paymentService.createCheckout(
                req.getGateway(),
                req.getTargetType(),
                req.getTargetId(),
                auth != null ? auth.getName() : "user");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Đã khởi tạo giao dịch thanh toán", toDto(txn)));
    }

    @PostMapping("/preorder-checkout")
    @Operation(summary = "Khách hàng thanh toán tiền cọc B2C bằng mã đơn + email")
    public ResponseEntity<ApiResponse<Map<String, Object>>> createPreOrderCheckout(
            @Valid @RequestBody PreOrderCheckoutRequest req) {
        PaymentTransaction txn = paymentService.createPreOrderPublicCheckout(
                req.getGateway(), req.getPreorderCode(), req.getEmail());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Đã khởi tạo phiên đặt cọc", toDto(txn)));
    }

    @GetMapping("/sandbox/{txnRef}")
    @Operation(summary = "Lấy thông tin giao dịch sandbox cục bộ")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getSandboxTxn(@PathVariable String txnRef) {
        return ResponseEntity.ok(ApiResponse.success(toDto(paymentService.getSandboxTransaction(txnRef))));
    }

    @PostMapping("/sandbox/confirm")
    @Operation(summary = "Xác nhận kết quả thanh toán sandbox (chỉ bật khi PAYMENT_SANDBOX_MODE=true)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> confirmSandbox(@Valid @RequestBody SandboxConfirmRequest req) {
        PaymentTransaction txn = paymentService.confirmSandbox(req.getTxnRef(), req.getOutcome());
        return ResponseEntity.ok(ApiResponse.success("Đã cập nhật kết quả thanh toán sandbox", toDto(txn)));
    }

    @GetMapping("/vnpay/ipn")
    @Operation(summary = "Webhook IPN VNPay v2.1.0 (xác thực HMAC-SHA512)")
    public ResponseEntity<Map<String, String>> vnPayIpn(@RequestParam Map<String, String> params) {
        return ResponseEntity.ok(paymentService.handleVnPayIpn(params));
    }

    @PostMapping("/momo/ipn")
    @Operation(summary = "Webhook IPN MoMo (xác thực HMAC-SHA256)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> momoIpn(@RequestBody Map<String, String> body) {
        return ResponseEntity.ok(ApiResponse.success(toDto(paymentService.handleMoMoIpn(body))));
    }

    @PostMapping("/stripe/webhook")
    @Operation(summary = "Webhook Stripe (xác thực Stripe-Signature HMAC-SHA256)")
    public ResponseEntity<ApiResponse<Map<String, Object>>> stripeWebhook(
            @RequestBody String payload,
            @RequestHeader(value = "Stripe-Signature", required = false) String sigHeader) {
        return ResponseEntity.ok(ApiResponse.success(toDto(paymentService.handleStripeWebhook(payload, sigHeader))));
    }

    private Map<String, Object> toDto(PaymentTransaction t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("txnRef", t.getTxnRef());
        m.put("gateway", t.getGateway());
        m.put("targetType", t.getTargetType());
        m.put("targetId", t.getTargetId());
        m.put("targetCode", t.getTargetCode());
        m.put("amount", t.getAmount());
        m.put("currency", t.getCurrency());
        m.put("status", t.getStatus());
        m.put("gatewayTxnId", t.getGatewayTxnId());
        m.put("paymentUrl", t.getPaymentUrl());
        m.put("sandboxMode", t.getSandboxMode());
        m.put("signatureValid", t.getSignatureValid());
        m.put("createdAt", t.getCreatedAt() != null ? t.getCreatedAt().toString() : null);
        m.put("paidAt", t.getPaidAt() != null ? t.getPaidAt().toString() : null);
        return m;
    }

    @Data
    public static class CheckoutRequest {
        @NotBlank
        private String gateway;
        @NotBlank
        private String targetType;
        @NotNull
        private Long targetId;
    }

    @Data
    public static class PreOrderCheckoutRequest {
        @NotBlank
        private String gateway;
        @NotBlank
        private String preorderCode;
        @NotBlank
        private String email;
    }

    @Data
    public static class SandboxConfirmRequest {
        @NotBlank
        private String txnRef;
        @NotBlank
        private String outcome;
    }
}
