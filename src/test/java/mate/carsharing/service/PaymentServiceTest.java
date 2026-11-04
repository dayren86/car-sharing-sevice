package mate.carsharing.service;

import com.stripe.model.checkout.Session;
import mate.carsharing.dto.payment.PaymentDto;
import mate.carsharing.exception.RentalCompletedException;
import mate.carsharing.mapper.PaymentMapper;
import mate.carsharing.model.Payment;
import mate.carsharing.model.Rental;
import mate.carsharing.model.User;
import mate.carsharing.repository.PaymentRepository;
import mate.carsharing.telegram.TelegramNotificationService;
import mate.carsharing.testdata.PaymentTestData;
import mate.carsharing.testdata.RentalTestData;
import mate.carsharing.testdata.UserTestData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PaymentServiceTest {
    private static final Long RENTAL_ID = 1L;

    @Mock
    private StripeService stripeService;
    @Mock
    private RentalService rentalService;
    @Mock
    private PaymentMapper paymentMapper;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private TelegramNotificationService telegramNotificationService;
    @InjectMocks
    private PaymentServiceImpl paymentService;

    private Rental rental;
    private Payment payment;
    private PaymentDto paymentDto;
    private List<Payment> payments;
    private User user;

    @BeforeEach
    void setUp() {
        rental = RentalTestData.getRental();
        payment = PaymentTestData.getPayment();
        paymentDto = PaymentTestData.getPaymentDto();
        payments = PaymentTestData.getPaymentList();
        user = UserTestData.getUser();
    }

    @Test
    @DisplayName("Verify createPayment() successfully creates a new payment")
    public void createPayment_ValidRental_ReturnsPaymentDto() {
        when(rentalService.findRentalById(RENTAL_ID)).thenReturn(rental);
        Session session = new Session();
        session.setExpiresAt(2000000000L);
        when(stripeService.createSession(eq(rental), any())).thenReturn(session);
        when(paymentMapper.createNewPayment(
                eq(rental),
                eq(Payment.PaymentStatus.PENDING),
                eq(Payment.PaymentType.PAYMENT),
                any(),
                eq(session),
                any(LocalDateTime.class)
        )).thenReturn(payment);
        when(paymentMapper.paymentToDto(payment)).thenReturn(paymentDto);

        PaymentDto actualDto = paymentService.createPayment(RENTAL_ID);

        assertNotNull(actualDto);

        verify(rentalService).findRentalById(RENTAL_ID);
        verify(stripeService).createSession(eq(rental), any());
        verify(paymentRepository).save(payment);
        verify(paymentMapper).paymentToDto(payment);
        verifyNoMoreInteractions(stripeService, rentalService, paymentRepository);
    }

    @Test
    @DisplayName("Should throw RentalCompletedException when car is not yet returned")
    public void createPayment_CarNotReturned_ThrowsRentalCompletedException() {
        rental.setActualReturnDate(null);
        when(rentalService.findRentalById(RENTAL_ID)).thenReturn(rental);

        RentalCompletedException exception = assertThrows(RentalCompletedException.class, () -> {
            paymentService.createPayment(RENTAL_ID);
        });

        String expected = "The car is not returned";

        assertEquals(expected, exception.getMessage());

        verify(rentalService).findRentalById(RENTAL_ID);
        verifyNoInteractions(stripeService, paymentRepository, paymentMapper);
    }

    @Test
    @DisplayName("Should return existing payment DTO if payment already exists for this rental")
    public void createPayment_PaymentAlreadyExists_ReturnsExistingPaymentDto() {
        rental.setPayment(payment);
        when(rentalService.findRentalById(RENTAL_ID)).thenReturn(rental);
        when(paymentMapper.paymentToDto(payment)).thenReturn(paymentDto);

        PaymentDto actualDto = paymentService.createPayment(RENTAL_ID);

        assertNotNull(actualDto);

        verify(rentalService).findRentalById(RENTAL_ID);
        verify(paymentMapper).paymentToDto(payment);
        verifyNoInteractions(stripeService, paymentRepository);
    }

    @Test
    @DisplayName("Verify getPaymentByUser() returns list")
    public void getPaymentByUser_ValidUser_ReturnsListOfPaymentDto() {
        when(paymentRepository.findByRentalUser(user)).thenReturn(payments);

        when(paymentMapper.paymentToDto(any(Payment.class)))
                .thenReturn(paymentDto)
                .thenReturn(paymentDto);

        List<PaymentDto> actualPayments = paymentService.getPaymentByUser(user);

        assertNotNull(actualPayments);
        assertEquals(2, actualPayments.size());
        assertEquals(paymentDto, actualPayments.get(0));
        assertEquals(paymentDto, actualPayments.get(1));

        verify(paymentRepository).findByRentalUser(user);
        verify(paymentMapper, times(2)).paymentToDto(any(Payment.class));
    }

    @Test
    @DisplayName("Verify paymentStatus() updates status")
    public void paymentStatus_ValidId_UpdatesStatusAndSendsNotification() {
        when(paymentRepository.findByRentalId(RENTAL_ID)).thenReturn(Optional.ofNullable(payment));

        paymentService.paymentStatus(String.valueOf(RENTAL_ID), Payment.PaymentStatus.PAID);

        String expectedMessage = "Payment for car Karoq changed to PAID";

        assertEquals(Payment.PaymentStatus.PAID, payment.getPaymentStatus());
        verify(paymentRepository).save(payment);
        verify(telegramNotificationService).sendNotification(eq(1112L), eq(expectedMessage));
    }

    @Test
    @DisplayName("Verify checkOverduePayments() expires old pending payments and sends notifications")
    public void checkOverduePayments_ExpiredFound_UpdatesStatusAndSendsNotifications() {
        when(paymentRepository.findByPaymentStatus(Payment.PaymentStatus.PENDING))
                .thenReturn(payments);

        when(paymentMapper.paymentToDto(any(Payment.class)))
                .thenReturn(paymentDto)
                .thenReturn(paymentDto);

        paymentService.checkOverduePayments();

        assertEquals(Payment.PaymentStatus.EXPIRED, payments.get(0).getPaymentStatus());
        assertEquals(Payment.PaymentStatus.EXPIRED, payments.get(1).getPaymentStatus());

        verify(paymentRepository).saveAll(payments);

        verify(telegramNotificationService, times(2))
                .sendNotification(eq(1112L), any(String.class));


        verify(paymentMapper, times(2)).paymentToDto(any(Payment.class));
    }


}
