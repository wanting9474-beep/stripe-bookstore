package com.example.bookstore.controller;

import com.example.bookstore.model.Book;
import com.example.bookstore.service.PaymentService;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

@Controller
public class BookController {

    private final PaymentService paymentService;
    private final String currency;

    public BookController(PaymentService paymentService, @Value("${stripe.default.currency}") String currency) {
        this.paymentService = paymentService;
        this.currency = currency;
    }

    @RequestMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/checkout")
    public String checkout(@RequestParam(defaultValue = "") String item, Model model) {
        Book selectedBook = getSelectedBook(item);

        if (selectedBook == null) {
            model.addAttribute("errorMsg", "Invalid item selected");
        } else {
            model.addAttribute("title", selectedBook.getTitle());
            model.addAttribute("amount", selectedBook.getAmount());
        }
        return "checkout";
    }

    @PostMapping("/calculate-order")
    public ResponseEntity<Map<String, Object>> calculateOrderWithoutIntent(@RequestParam(defaultValue = "") String item) {
        Book selectedBook = getSelectedBook(item);
        if (selectedBook == null) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(Map.of("amount", selectedBook.getAmount(), "currency", currency));
    }

    @PostMapping("/create-payment-intent")
    public ResponseEntity<Map<String, Object>> createPaymentIntent(@RequestParam(defaultValue = "") String item, @RequestParam(defaultValue = "") String email) throws StripeException {
        Book selectedBook = getSelectedBook(item);

        if (selectedBook == null) {
            return ResponseEntity.badRequest().build();
        }

        PaymentIntent paymentIntent = paymentService.createPaymentIntent(selectedBook, email, currency);
        return ResponseEntity.ok(Map.of("clientSecret", paymentIntent.getClientSecret(), "id", paymentIntent.getId()));
    }

    @GetMapping("/success")
    public String success(@RequestParam(name = "payment_intent", defaultValue = "") String paymentIntentId, Model model) throws StripeException {
        if (paymentIntentId.isBlank()) {
            model.addAttribute("errorMsg", "Invalid Payment Intent ID");
        } else {
            PaymentIntent retrieved = paymentService.retrievePaymentIntentById(paymentIntentId);
            model.addAttribute("id", retrieved.getId());
            model.addAttribute("amount", retrieved.getAmount());
        }
        return "success";
    }

    //hardcoded data
    static Book getSelectedBook(String item) {
        return switch (item) {
            case "1" -> new Book("The Art of Doing Science and Engineering", 2300L);
            case "2" -> new Book("The Making of Prince of Persia: Journals 1985-1993", 2500L);
            case "3"-> new Book("Working in Public: The Making and Maintenance of Open Source", 2800L);
            default -> null;
        };
    }
}
