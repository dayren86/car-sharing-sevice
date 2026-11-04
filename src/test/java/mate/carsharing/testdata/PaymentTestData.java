package mate.carsharing.testdata;

import mate.carsharing.dto.payment.PaymentDto;
import mate.carsharing.model.Payment;
import java.time.LocalDateTime;
import java.util.List;

public class PaymentTestData {
    public static Payment getPayment() {
        Payment payment = new Payment();
        payment.setRental(RentalTestData.getRental());
        return payment;
    }

    public static PaymentDto getPaymentDto() {
        PaymentDto paymentDto = new PaymentDto();
        return paymentDto;
    }

    public static List<Payment> getPaymentList() {
        Payment payment1 = new Payment();
        payment1.setPaymentStatus(Payment.PaymentStatus.PENDING);
        payment1.setEndSession(LocalDateTime.now().minusHours(1));
        payment1.setRental(RentalTestData.getRental());
        Payment payment2 = new Payment();
        payment2.setPaymentStatus(Payment.PaymentStatus.PENDING);
        payment2.setEndSession(LocalDateTime.now().minusHours(1));
        payment2.setRental(RentalTestData.getRental());
        return List.of(payment1, payment2);
    }
}
