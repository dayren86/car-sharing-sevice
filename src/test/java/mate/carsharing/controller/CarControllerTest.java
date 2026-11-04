package mate.carsharing.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import mate.carsharing.testdata.CarTestData;
import mate.carsharing.dto.car.CarDto;
import mate.carsharing.dto.car.CreateNewCarDto;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class CarControllerTest {
    private static final Long CAR_ID = 1L;
    private static final Long INCORRECT_CAR_ID = -1L;
    private static final Integer NEW_INVENTORY = 10;
    private static final Integer NEGATIVE_INVENTORY = -1000;

    protected static MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private CarDto carDtoFromDb;
    private CreateNewCarDto newCarDto;

    @BeforeEach
    void setUp() {
        newCarDto = CarTestData.getNewCarDto();
        carDtoFromDb = CarTestData.getCarDtoFromDb();
    }

    @BeforeAll
    static void beforeAll(@Autowired WebApplicationContext applicationContext) {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(applicationContext)
                .apply(springSecurity())
                .build();
    }

    @Test
    @DisplayName("Get all cars from the database")
    @WithMockUser(authorities = {"CUSTOMER"})
    void getAllCars_GetAllCarsFromDB_ReturnListCarDto() throws Exception {
        MvcResult mvcResult = mockMvc.perform(
                        get("/cars")
                                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode jsonNode = objectMapper.readTree(mvcResult.getResponse().getContentAsString());

        List<CarDto> carsDto = objectMapper.readValue(jsonNode.get("content").toString(), new TypeReference<>() {
        });

        assertEquals(4, carsDto.size());
        assertEquals(carDtoFromDb.getBrand(), carsDto.get(0).getBrand());
        assertEquals(carDtoFromDb.getModel(), carsDto.get(0).getModel());
    }

    @Test
    @DisplayName("Get detail information car from the database")
    @WithMockUser(authorities = {"CUSTOMER"})
    void getCarsDetailInformation_GetCarsFromDB_ReturnCarDto() throws Exception {
        MvcResult mvcResult = mockMvc.perform(
                        get("/cars/" + CAR_ID)
                                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        CarDto actualCar = objectMapper.readValue(mvcResult.getResponse().getContentAsString(), CarDto.class);

        assertNotNull(actualCar);
        assertEquals(carDtoFromDb.getBrand(), actualCar.getBrand());
        assertEquals(carDtoFromDb.getModel(), actualCar.getModel());
        assertEquals(carDtoFromDb.getTypeCar(), actualCar.getTypeCar());
        assertEquals(carDtoFromDb.getInventory(), actualCar.getInventory());
        assertEquals(carDtoFromDb.getDailyFee().doubleValue(), actualCar.getDailyFee().doubleValue());
    }

    @Test
    @DisplayName("Get incorrect id car from the database")
    @WithMockUser(authorities = {"CUSTOMER"})
    void getCarsDetailInformation_InCorrectId_ReturnExceptionMessage() throws Exception {
        MvcResult mvcResult = mockMvc.perform(
                        get("/cars/" + INCORRECT_CAR_ID)
                                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andReturn();

        String exception = mvcResult.getResponse().getContentAsString();

        assertEquals("Cant find car by id: " + INCORRECT_CAR_ID, exception);
    }

    @Test
    @DisplayName("Verify addNewCar() method works")
    @WithMockUser(authorities = {"MANAGER"})
    @Sql(scripts = {
            "classpath:db/car/remove_car_after_create.sql"
    }, executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    void addNewCar_CreateNewCarDto_ReturnCarDto() throws Exception {
        String jsonNewCarDto = objectMapper.writeValueAsString(newCarDto);

        MvcResult mvcResult = mockMvc.perform(
                        post("/cars")
                                .content(jsonNewCarDto)
                                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andReturn();

        CarDto carDtoActual = objectMapper.readValue(mvcResult.getResponse().getContentAsString(), CarDto.class);

        assertNotNull(carDtoActual);
        assertEquals(newCarDto.getBrand(), carDtoActual.getBrand());
        assertEquals(newCarDto.getModel(), carDtoActual.getModel());
        assertEquals(newCarDto.getTypeCar(), carDtoActual.getTypeCar());
        assertEquals(newCarDto.getInventory(), carDtoActual.getInventory());
        assertEquals(newCarDto.getDailyFee().doubleValue(), carDtoActual.getDailyFee().doubleValue());
    }

    @Test
    @DisplayName("Update Car Inventory")
    @WithMockUser(authorities = {"MANAGER"})
    void updateCarInventory_UpdateInventoryCarsFromDB_ReturnCarDto() throws Exception {
        String jsonInventory = objectMapper.writeValueAsString(NEW_INVENTORY);

        MvcResult mvcResult = mockMvc.perform(
                        put("/cars/" + CAR_ID)
                                .content(jsonInventory)
                                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        CarDto carDtoActual = objectMapper.readValue(mvcResult.getResponse().getContentAsString(), CarDto.class);

        assertNotNull(carDtoActual);
        assertEquals(carDtoFromDb.getBrand(), carDtoActual.getBrand());
        assertEquals(carDtoFromDb.getModel(), carDtoActual.getModel());
        assertEquals(carDtoFromDb.getTypeCar(), carDtoActual.getTypeCar());
        assertEquals(NEW_INVENTORY, carDtoActual.getInventory());
        assertEquals(carDtoFromDb.getDailyFee().doubleValue(), carDtoActual.getDailyFee().doubleValue());
    }

    @Test
    @DisplayName("Update Car negative inventory")
    @WithMockUser(authorities = {"MANAGER"})
    void updateCarInventory_NegativeInventory_ReturnException() throws Exception {
        String jsonInventory = objectMapper.writeValueAsString(NEGATIVE_INVENTORY);

        MvcResult mvcResult = mockMvc.perform(
                        put("/cars/" + CAR_ID)
                                .content(jsonInventory)
                                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isConflict())
                .andReturn();

        String exception = mvcResult.getResponse().getContentAsString();

        assertEquals("There are currently no available " + carDtoFromDb.getModel() + " cars for rent.", exception);
    }

    @Test
    @WithMockUser(authorities = "MANAGER")
    @DisplayName("Deleting a car if the id is correct, returns status 204 No Content")
    @Sql(scripts = {
            "classpath:db/car/return_car_after_delete.sql"
    }, executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    void deleteCar_CorrectId_Status204() throws Exception {
        MvcResult mvcResult = mockMvc.perform(
                        delete("/cars/" + CAR_ID)
                                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent())
                .andReturn();
    }
}
