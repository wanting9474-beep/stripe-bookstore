// Initialize stripe.js with your publishable API key.
const stripe = Stripe("YOUR_STRIPE_PUBLISHABLE_KEY");
const selectedBook = new URLSearchParams(window.location.search).get("item");
const paymentForm = document.getElementById("payment-form");

let elements;
let clientSecret = null;

// Keep the form disabled until Elements has initialized.
setLoading(true);
initialize().catch((error) => showMessage(error.message));

document.querySelector("#payment-form").addEventListener("submit", handleSubmit);

async function initialize() {
  // Fetch the server-calculated total without creating a PaymentIntent.
  const response = await fetch("/calculate-order?item=" + encodeURIComponent(selectedBook), { method: "POST" });
  if (!response.ok) throw new Error("Unable to load the order.");
  const order = await response.json();

  const appearance = {
    theme: 'stripe',
  };

  /*create elements*/
  elements = stripe.elements({
    mode: "payment",
    amount: order.amount,
    currency: order.currency,
    appearance,
  });

  /*create payment element*/
  const paymentElement = elements.create("payment", { layout: "accordion" });
  paymentElement.mount("#payment-element");

  setLoading(false);
}

async function handleSubmit(e) {
  e.preventDefault();
  if (!elements || document.querySelector("#submit").disabled || !paymentForm.reportValidity()) return;
  setLoading(true);

  try {
    const { error: submitError } = await elements.submit();
    if (submitError) {
      showMessage(submitError.message);
      return;
    }

    // reuse existing paymentIntent when retrying payment method
    if (!clientSecret) {
        const email = document.getElementById("email").value.trim();

        const response = await fetch("/create-payment-intent", {
            method: "POST",
            body: new URLSearchParams({item: selectedBook, email})
        });

        if (!response.ok) throw new Error("Unable to start the payment. Try again.");
        const paymentIntentRes = await response.json();
        clientSecret = paymentIntentRes.clientSecret;
    }

    const { error } = await stripe.confirmPayment({
      elements,
      clientSecret,
      confirmParams: {
        return_url: "http://localhost:8080/success",
      },
    });

    // Successful payments redirect to the return_url. Display immediate errors.
    if (error) showMessage(error.message);
  } catch (error) {
    showMessage(error.message);
  } finally {
    setLoading(false);
  }
}

// ------- UI helpers -------

function showMessage(messageText) {
  const messageContainer = document.querySelector("#payment-message");

  messageContainer.classList.remove("hidden");
  messageContainer.textContent = messageText;
}

// Show a spinner on payment submission
function setLoading(isLoading) {
  if (isLoading) {
    // Disable the button and show a spinner
    document.querySelector("#submit").disabled = true;
    document.querySelector("#spinner").classList.remove("hidden");
    document.querySelector("#button-text").classList.add("hidden");
  } else {
    document.querySelector("#submit").disabled = false;
    document.querySelector("#spinner").classList.add("hidden");
    document.querySelector("#button-text").classList.remove("hidden");
  }
}