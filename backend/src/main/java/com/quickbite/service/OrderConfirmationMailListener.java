package com.quickbite.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;

/**
 * Sends transactional order confirmation emails ONLY after the order commit succeeds.
 * SMTP errors are logged cleanly and never roll back committed customer orders.
 */
@Component
public class OrderConfirmationMailListener {

    private static final Logger logger = LoggerFactory.getLogger(OrderConfirmationMailListener.class);

    private final JavaMailSender mailSender;
    private final boolean mailEnabled;
    private final String mailFrom;

    public OrderConfirmationMailListener(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${quickbite.mail.enabled:false}") boolean mailEnabled,
            @Value("${quickbite.mail.from:no-reply@quickbite.local}") String mailFrom) {

        this.mailSender = mailSenderProvider.getIfAvailable();
        this.mailEnabled = mailEnabled;
        this.mailFrom = (mailFrom == null || mailFrom.isBlank()) ? "no-reply@quickbite.local" : mailFrom.strip();
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderConfirmed(OrderConfirmedEmailEvent event) {
        if (event == null || !mailEnabled || mailSender == null) {
            return;
        }

        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setFrom(mailFrom);
        msg.setTo(event.recipientEmail());
        msg.setSubject("QuickBite Order Confirmed — #" + event.orderId() + " (" + event.restaurantName() + ")");
        msg.setText("""
                Hello %s,

                Your QuickBite order #%d from %s has been placed successfully!

                Payment Method: %s (%s)
                Delivery PIN: %s
                Total Amount: ₹%s

                Thank you for ordering with QuickBite.
                """.formatted(
                event.recipientName(),
                event.orderId(),
                event.restaurantName(),
                event.paymentMethod(),
                event.paymentStatus(),
                event.deliveryPinCode(),
                event.totalAmount().toPlainString()
        ));

        try {
            mailSender.send(msg);
        } catch (MailException ex) {
            logger.warn("Post-commit order confirmation email failed for orderId={}: {}",
                    event.orderId(), ex.getMessage());
        }
    }

    public record OrderConfirmedEmailEvent(
            Long orderId,
            String recipientEmail,
            String recipientName,
            String restaurantName,
            String paymentMethod,
            String paymentStatus,
            String deliveryPinCode,
            BigDecimal totalAmount
    ) {}
}
