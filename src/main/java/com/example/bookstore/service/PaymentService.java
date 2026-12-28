package com.example.bookstore.service;

import com.example.bookstore.model.Book;
import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.PaymentMethod;
import com.stripe.param.PaymentIntentCreateParams;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class PaymentService {

    private final StripeClient client;

    public PaymentService(StripeClient client) {
        this.client = client;
    }

    public PaymentIntent createPaymentIntent(Book selectedBook, String email, String currency) throws StripeException {

        PaymentIntentCreateParams paymentIntentCreateParams = PaymentIntentCreateParams.builder()
                .setAmount(selectedBook.getAmount())
                .setCurrency(currency)
                .setReceiptEmail(email)
                .build();

        PaymentIntent paymentIntent = client.v1().paymentIntents().create(paymentIntentCreateParams);
        log.info("created Payment intent of ID {}, status is {}.", paymentIntent.getId(), paymentIntent.getStatus());
        return paymentIntent;
    }

    public PaymentIntent retrievePaymentIntentById(String paymentIntentId) throws StripeException {
        PaymentIntent retrieved = client.v1().paymentIntents().retrieve(paymentIntentId);
        log.info("retrieved paymentIntent, ID: {}, amount charged: {}, status: {}", retrieved.getId(), retrieved.getAmount(), retrieved.getStatus());
        log.info("retrieved paymentIntent full details: {}", retrieved);
        PaymentMethod paymentMethod = client.v1().paymentMethods().retrieve(retrieved.getPaymentMethod());
        log.info("payment method used is {}", paymentMethod.getType());

        return retrieved;
    }
}
