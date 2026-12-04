package mate.carsharing.service;

import mate.carsharing.testdata.CarTestData;
import mate.carsharing.dto.car.CarDto;
import mate.carsharing.dto.car.CreateNewCarDto;
import mate.carsharing.exception.EntityNotFoundException;
import mate.carsharing.exception.NegativeInventoryException;
import mate.carsharing.mapper.CarMapper;
import mate.carsharing.model.Car;
import mate.carsharing.repository.CarRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CarServiceTest {
    private static final Long NON_EXISTING_CAR_ID = 100L;
    private static final Long CAR_ID = 1L;
    private static final Integer CAR_INVENTORY = 1;
    private static final Integer NEGATIVE_CAR_INVENTORY = -1;

    @Mock
    private CarRepository carRepository;
    @Mock
    private CarMapper carMapper;
    @InjectMocks
    private CarServiceImpl carService;

    private Car car;
    private CarDto carDto;
    private CreateNewCarDto newCarDto;

    @BeforeEach
    void setUp() {
        car = CarTestData.getCar();
        carDto = CarTestData.getCarDto();
        newCarDto = CarTestData.getNewCarDto();
    }

    @Test
    @DisplayName("Verify findAllCars() method works")
    public void findAllCars_ValidPageable_ReturnAllCars() {
        Pageable pageable = PageRequest.of(0, 10);
        List<Car> cars = List.of(car);
        Page<Car> carPage = new PageImpl<>(cars, pageable, cars.size());

        when(carRepository.findAll(pageable)).thenReturn(carPage);
        when(carMapper.toCarDto(car)).thenReturn(carDto);

        Page<CarDto> carDtoPage = carService.findAllCars(pageable);

        assertThat(carDtoPage).hasSize(1);
        assertThat(carDtoPage.toList().get(0)).isEqualTo(carDto);

        verify(carRepository).findAll(pageable);
        verify(carMapper).toCarDto(car);
        verifyNoMoreInteractions(carRepository, carMapper);
    }

    @Test
    @DisplayName("Verify findCarById() method work")
    public void findCarById_ExistingCarId_ReturnCar() {
        when(carRepository.findById(CAR_ID)).thenReturn(Optional.of(car));

        Car carById = carService.findCarById(CAR_ID);

        assertNotNull(carById);
        assertEquals(carById, car);

        verify(carRepository).findById(CAR_ID);
        verifyNoMoreInteractions(carRepository);
    }

    @Test
    @DisplayName("Verify findCarById() method exception")
    public void findCarById_NonExistingCarId_ShouldException() {
        when(carRepository.findById(NON_EXISTING_CAR_ID)).thenReturn(Optional.empty());

        Exception exception = assertThrows(EntityNotFoundException.class, () -> carService.findCarById(NON_EXISTING_CAR_ID));

        String expected = "Cant find car by id: " + NON_EXISTING_CAR_ID;

        assertEquals(expected, exception.getMessage());

        verify(carRepository).findById(NON_EXISTING_CAR_ID);
        verifyNoMoreInteractions(carRepository);
    }

    @Test
    @DisplayName("Verify getCarsDetailInformation() method work")
    public void getCarsDetailInformation_ExistingCarId_ReturnCarDto() {
        when(carRepository.findById(CAR_ID)).thenReturn(Optional.of(car));
        when(carMapper.toCarDto(car)).thenReturn(carDto);

        CarDto carDtoById = carService.getCarsDetailInformation(CAR_ID);

        assertNotNull(carDtoById);
        assertEquals(carDto, carDtoById);

        verify(carRepository).findById(CAR_ID);
        verify(carMapper).toCarDto(car);
        verifyNoMoreInteractions(carRepository);
    }

    @Test
    @DisplayName("Verify createNewCar() method works")
    public void createNewCar_ValidCreateNewCarDto_ReturnCarDto() {
        when(carMapper.toCarFromCreate(newCarDto)).thenReturn(car);
        when(carRepository.save(car)).thenReturn(car);
        when(carMapper.toCarDto(car)).thenReturn(carDto);

        CarDto saveCarDto = carService.createNewCar(newCarDto);

        assertNotNull(saveCarDto);
        assertEquals(carDto, saveCarDto);

        verify(carMapper).toCarFromCreate(newCarDto);
        verify(carRepository).save(car);
        verify(carMapper).toCarDto(car);
        verifyNoMoreInteractions(carRepository, carMapper);
    }

    @Test
    @DisplayName("Verify updateCar() method works")
    public void updateCar_ExistingCarId_ReturnUpdateCarDto() {
        when(carRepository.findById(CAR_ID)).thenReturn(Optional.of(car));
        when(carRepository.save(car)).thenReturn(car);
        when(carMapper.toCarDto(car)).thenReturn(carDto);

        CarDto updateCarDto = carService.updateCar(CAR_ID, CAR_INVENTORY);

        assertNotNull(updateCarDto);
        assertEquals(carDto, updateCarDto);

        verify(carRepository).findById(CAR_ID);
        verify(carMapper).updateCar(car, CAR_INVENTORY);
        verify(carRepository).save(car);
        verify(carMapper).toCarDto(car);
        verifyNoMoreInteractions(carRepository, carMapper);
    }

    @Test
    @DisplayName("Verify updateCar() method exception")
    public void updateCar_NegativeInventory_ShouldException() {
        when(carRepository.findById(CAR_ID)).thenReturn(Optional.of(car));

        Exception exception = assertThrows(NegativeInventoryException.class, () -> carService.updateCar(CAR_ID, NEGATIVE_CAR_INVENTORY));

        String expected = "There are currently no available " + car.getModel() + " cars for rent.";

        assertEquals(expected, exception.getMessage());

        verify(carRepository).findById(CAR_ID);
        verifyNoMoreInteractions(carRepository, carMapper);
    }

    @Test
    @DisplayName("Verify deleteCarById() method works")
    public void deleteCarById_ValidId_ShouldCallRepositoryDelete() {
        carService.deleteCarById(CAR_ID);

        verify(carRepository).deleteById(CAR_ID);
        verifyNoMoreInteractions(carRepository, carMapper);
    }

}
