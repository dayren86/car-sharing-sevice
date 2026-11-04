package mate.carsharing.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import mate.carsharing.dto.payment.PaymentDto;
import mate.carsharing.exception.RentalCompletedException;
import mate.carsharing.model.User;
import mate.carsharing.service.PaymentService;
import mate.carsharing.testdata.PaymentTestData;
import mate.carsharing.testdata.UserTestData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PaymentControllerTest {
    private static MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;
    @MockitoBean
    private PaymentService paymentService;

    private PaymentDto paymentDto;
    private User userModel;

    @BeforeAll
    static void beforeAll(@Autowired WebApplicationContext applicationContext) {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(applicationContext)
                .apply(springSecurity())
                .build();
    }

    @BeforeEach
    void setUp() {
        paymentDto = PaymentTestData.getPaymentDto();
        userModel = UserTestData.getUser();
    }

    @Test
    @DisplayName("Returns user payments")
    void getPaymentByUser_ReturnsPayments() throws Exception {
        when(paymentService.getPaymentByUser(any(User.class))).thenReturn(List.of(paymentDto));

        MvcResult result = mockMvc.perform(
                    get("/payments")
                            .with(user(userModel)))
                .andExpect(status().isOk())
                .andReturn();

        List<PaymentDto> payments = objectMapper.readValue(
                result.getResponse().getContentAsString(), new TypeReference<>() {});

        assertEquals(1, payments.size());
    }

    @Test
    @DisplayName("Payment return")
    void createPayment_ValidId_ReturnsCreated() throws Exception {
        when(paymentService.createPayment(1L)).thenReturn(paymentDto);

        MvcResult result = mockMvc.perform(post("/payments/{id}", 1L)
                        .with(user(userModel)))
                .andExpect(status().isCreated())
                .andReturn();

        PaymentDto actual = objectMapper.readValue(
                result.getResponse().getContentAsString(), PaymentDto.class);

        assertEquals(paymentDto.getPaymentStatus(), actual.getPaymentStatus());
        assertEquals(paymentDto.getPaymentType(), actual.getPaymentType());
    }

    @Test
    @DisplayName("The car is not returned, an error is returned")
    void createPayment_CarNotReturned_ReturnsError() throws Exception {
        String message = "The car is not returned";

        when(paymentService.createPayment(1L))
                .thenThrow(new RentalCompletedException(message));

        MvcResult mvcResult = mockMvc.perform(post("/payments/{id}", 1L)
                        .with(user(userModel)))
                .andDo(print())
                .andExpect(status().is4xxClientError())
                .andReturn();

        String exception = mvcResult.getResponse().getContentAsString();

        assertTrue(exception.contains(message));

    }

    @Test
    @DisplayName("Invalid id returns 400")
    void createPayment_InvalidIdType_ReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/payments/{id}", "abc")
                        .with(user(userModel)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(paymentService);
    }
}