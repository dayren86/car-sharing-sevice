package mate.carsharing.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import mate.carsharing.dto.rental.RentalCreteDto;
import mate.carsharing.dto.rental.RentalDto;
import mate.carsharing.exception.RentalCompletedException;
import mate.carsharing.model.User;
import mate.carsharing.service.RentalServiceImpl;
import mate.carsharing.testdata.RentalTestData;
import mate.carsharing.testdata.UserTestData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import java.util.List;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class RentalControllerTest {
    protected static MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;
    @MockitoBean
    private RentalServiceImpl rentalService;

    private RentalDto rentalDto;
    private RentalCreteDto rentalCreteDto;
    private User userModel;
    private User userIsActiveRental;

    @BeforeEach
    void setUp() {
        rentalDto = RentalTestData.getRentalDto();
        rentalCreteDto = RentalTestData.getRentalCreateDto();
        userModel = UserTestData.getUser();
        userIsActiveRental = UserTestData.getUserIsActiveRental();
    }

    @BeforeAll
    static void beforeAll(@Autowired WebApplicationContext applicationContext) {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(applicationContext)
                .apply(springSecurity())
                .build();
    }

    @Test
    @DisplayName("Creating a lease with a valid DTO")
    void createNewRental_ValidDto_ReturnsCreated() throws Exception {
        when(rentalService.createNewRental(any(User.class), any(RentalCreteDto.class)))
                .thenReturn(rentalDto);

        String jsonNewRental = objectMapper.writeValueAsString(rentalCreteDto);

        MvcResult mvcResult = mockMvc.perform(
                        post("/rentals")
                                .content(jsonNewRental)
                                .contentType(MediaType.APPLICATION_JSON)
                                .with(user(userModel)))
                .andExpect(status().isCreated())
                .andReturn();

        RentalDto actualRentalDto = objectMapper.readValue(mvcResult.getResponse().getContentAsString(), RentalDto.class);

        assertNotNull(actualRentalDto);
        assertEquals(rentalDto.getId(), actualRentalDto.getId());
        assertEquals(rentalCreteDto.getCarId(), actualRentalDto.getCar().getId());
    }

    @Test
    @DisplayName("Creating a lease for a user with an active lease, exception")
    @WithMockUser(authorities = {"CUSTOMER"})
    void createNewRental_ActiveRental_ReturnException() throws Exception {
        String message = "You already have an active rental. You can rent only 1 car at a time";
        when(rentalService.createNewRental(any(User.class), any(RentalCreteDto.class)))
                .thenThrow(new RentalCompletedException(message));

        String jsonNewRental = objectMapper.writeValueAsString(rentalCreteDto);

        MvcResult mvcResult = mockMvc.perform(
                        post("/rentals")
                                .content(jsonNewRental)
                                .contentType(MediaType.APPLICATION_JSON)
                                .with(user(userIsActiveRental)))
                .andExpect(status().isConflict())
                .andReturn();

        String exception = mvcResult.getResponse().getContentAsString();

        assertTrue(exception.contains(message));
    }


    @Test
    @DisplayName("Returns a list of rentals for the current user")
    @WithMockUser(authorities = {"CUSTOMER"})
    void getRentalSpecific_ReturnsUserRentals() throws Exception {
        when(rentalService.getAllRentalsByUser(any(User.class)))
                .thenReturn(List.of(rentalDto));

        MvcResult mvcResult = mockMvc.perform(
                        get("/rentals")
                                .contentType(MediaType.APPLICATION_JSON)
                                .with(user(userModel)))
                .andExpect(status().isOk())
                .andReturn();

        String contentAsString = mvcResult.getResponse().getContentAsString();
        List<RentalDto> rentals = objectMapper.readValue(contentAsString, new TypeReference<>() {});

        assertEquals(1, rentals.size());
        assertEquals(rentalDto.getId(), rentals.get(0).getId());
    }

    @Test
    @DisplayName("MANAGER may close the lease")
    @WithMockUser(authorities = {"MANAGER"})
    void setActualReturnDate_AsManager_ReturnsOk() throws Exception {
        when(rentalService.setReturnDate(eq(1L))).thenReturn(rentalDto);

        MvcResult mvcResult = mockMvc.perform(
                        post("/rentals/{id}/return", 1L)
                                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        RentalDto actualRentalDto = objectMapper.readValue(
                mvcResult.getResponse().getContentAsString(), RentalDto.class);

        assertEquals(rentalDto.getId(), actualRentalDto.getId());
    }
}
