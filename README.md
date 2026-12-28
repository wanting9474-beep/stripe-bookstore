# Getting Started

### 1. Build, Configuration & Setup
#### Prerequisites:
* Java 21
* Maven 3.6.3
* Stripe account [for API keys](https://dashboard.stripe.com/apikeys)

#### Cloning and initial setup:
1. ```git clone [https://github.com/wanting9474-beep/stripe-bookstore.git]```
2. Update the values listed in `application-example.properties` under *src/main/resource* file and rename it to `application.properties`
3. Update the Publishable API key in `checkout.js`
4. Configure the [acceptable payment methods](https://dashboard.stripe.com/settings/payment_methods)


#### Build and run the application:
1. Run the following command at the project root directory `mvn clean install`
2. Start the Spring Boot application `mvn spring-boot:run`
3. Access the application through browser at http://localhost:8080

<br>

### 2. Solution Overview & Architecture
This a simple web-based e-commerce application built using Java Spring Boot and Stripe that a customer can use to purchase a book and make a payment through Stripe's Payment Element in sandbox. 

This application demonstrates the capability to
* select a book to purchase
* checkout and complete the payment using Stripe Payment Element
* display a confirmation of purchase with the amount charged and Stripe Payment Intent ID (starts with pi_) of the payment.

#### High Level Architecture Diagram:

![Stripe Simple Chart](Stripe%20Diagram%202.drawio.png)
1. *checkout.js ---> BookController*: Sends HTTP requests to backend endpoints to 
   - retrieve selected book's details (hardcoded data to simulate DB)
   - populate the values required for Elements
   - create PaymentIntent
2. *BookController ---> PaymentService*: Passes the HTTP requests to respective business logic handling
3. *Service ---> Stripe Java SDK*: Connects with Stripe Payment Gateway to create PaymentIntent and retrieve the created PaymentIntent after confirmation
4. *checkout.js ---> Stripe.js*: 
   - initialize Stripe Elements, create Payment Element, and confirm PaymentIntent with its client secret
   - render Payment Element UI
5. *Stripe.js ---> Stripe Payment Gateway*: Sends the payment details directly to Stripe without routing through backend

#### Stripe APIs
[Stripe Java SDK](https://docs.stripe.com/sdks/server-side#installation-setup) (in pom.xml) and [Stripe Javascript](https://docs.stripe.com/js/including) (in main.html) are used for integration of server end and client end in this application.

1. To create PaymentIntent - [POST /v1/payment_intents](https://docs.stripe.com/api/payment_intents/create)
2. To retrieve the pi_ and amount charged of the PaymentIntent for display - [GET /v1/payment_intents/:id](https://docs.stripe.com/api/payment_intents/retrieve)
3. To retrieve payment method details of the associated PaymentIntent - [GET /v1/payment_methods/:id](https://docs.stripe.com/api/payment_methods/retrieve)
4. To initialize Stripe.js - [Stripe(publishableKey,options?)](https://docs.stripe.com/js/initializing)
5. To create Elements without a Payment Intent - [stripe.elements(options?)](https://docs.stripe.com/js/elements_object/create_without_intent)
6. To mount Payment Element - [element.mount(domElement)](https://docs.stripe.com/js/element/mount)
7. To confirm a Payment Intent - [stripe.confirmPayment(options)](https://docs.stripe.com/js/payment_intents/confirm_payment)

<br>

### 3. Implementation Approach & References
I approached the problem by reviewing the boilerplate application provided to understand the existing application structure, identify the TODOs and the missing parts of the payment feature. 

Then I referred to this [quick start](https://docs.stripe.com/payments/quickstart-payment-intents) to understand how the frontend, backend, and Stripe interact. 

By listing the involved endpoints in controller file, I used them as a guide to complete the business logic in the service layer. Then I processed the responses into required data to be passed back to the client side.
1. `/checkout`: retrieve the title and amount of the book selected in *index.html* and render them onto *checkout.html*
2. `/calculate-order`: return the amount and currency of the selected book. These values are used for client-side to render the Payment Element [without creating a PaymentIntent](https://docs.stripe.com/payments/accept-a-payment-deferred) 
   to avoid creating unnecessary PaymentIntent. 
3. `/create-payment-intent`: 
   - create payment intent through Stripe API when Submit button is triggered
   - on the client-side, complete/confirm the payment using details (eg: card details) collected in the Payment Element and provide the `return_url` for redirection after payment succeed 
4. `/success`: retrieve the payment amount, id, and payment status. Values are rendered onto *success.html* page

Lastly, for testing, I tested the application using Stripe [test cards](https://docs.stripe.com/testing#testing-interactively) to test successful and failed card scenarios.
Besides, I used a valid card but simulated to [fail the card authentication](https://docs.stripe.com/payments/accept-a-payment?payment-ui=elements&api-integration=checkout#test-the-integration) 
to verify that no multiple PaymentIntents were created. Successful payments displayed correct Amount and pi_ on the success page.  

<br>

### 4. Challenges Encountered
1. Choosing the integration flow: In the Stripe's Payment Element best practise integration checklist, one the earlier decisions is whether to create a payment intent before or after collecting payment details. 
   So I had to understand the differences between these 2 approaches and how that would affect business logic handling. 
   Ultimately, I decided to go with the Deferred Intent route to avoid creating unnecessary payment intent just by visiting checkout page and there isn't a need for purchase funnel tracking in this project. 
   
2. During initial testing, I realised every declined card resulted in a new PaymentIntent even though I was actually trying different payment methods for the same payment. 
   These duplicates could potentially mislead the Customers when identifying the actual outages/failures. 
   So, I implemented client side handling to reuse existing client-secret (before browser is refreshed) to avoid creating multiples payment intent created when a payment attempt failed.   


### 5. Future Improvements & Scalability 
1. Webhook implementation: Handle the payment status through events fired to webhook, rather than relying on success page, which depends on users' behaviour. 
2. PaymentIntent saved into DB: Currently, refreshing the browser will reset the client-secret, so a new PaymentIntent is created on every new attempt. Saving the PaymentIntent into database (PaymentIntent ID, items, amount, status of PaymentIntent)
   will allow users to retry payment using the same PaymentIntent created during the first attempt, similar to the "To Pay" section in Shopee. This would require account management system in place for associating the PaymentIntents with respective Users.
3. Idempotency key implementation: While current solution reusing client-secret already covers payment attempt with declined card, retrying due to connection error could still create multiple PaymentIntent, so including idempotency key avoid such scenario. 
   Since API v1 idempotency keys [expire after 24 hours](https://docs.stripe.com/error-low-level#idempotency), unpaid PaymentIntent should be cancelled after that time too.
4. More complete checkout: Add the Address Element to collect shipping and billing address, make the checkout experience closer to real online stores




