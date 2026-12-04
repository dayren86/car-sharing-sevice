package mate.carsharing.service;

import mate.carsharing.dto.rental.RentalCreteDto;
import mate.carsharing.dto.rental.RentalDto;
import mate.carsharing.exception.EntityNotFoundException;
import mate.carsharing.exception.NegativeInventoryException;
import mate.carsharing.exception.RentalCompletedException;
import mate.carsharing.mapper.RentalMapper;
import mate.carsharing.model.Car;
import mate.carsharing.model.Rental;
import mate.carsharing.model.User;
import mate.carsharing.repository.RentalRepository;
import mate.carsharing.telegram.TelegramNotificationService;
import mate.carsharing.testdata.CarTestData;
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
public class RentalServiceTest {
    private static final int RENTAL_MESSAGE_REPEAT = 3;

    @Mock
    private UserService userService;
    @Mock
    private CarService carService;
    @Mock
    private TelegramNotificationService telegramNotificationService;
    @Mock
    private RentalRepository rentalRepository;
    @Mock
    private RentalMapper rentalMapper;
    @InjectMocks
    private RentalServiceImpl rentalService;

    private Rental rental;
    private Rental rentalCompleted;
    private RentalDto rentalDto;
    private RentalCreteDto rentalCreteDto;
    private List<Rental> rentalList;
    private Car car;
    private Car carNegativeInventory;
    private User user;
    private User userIsActiveRental;

    @BeforeEach
    void setUp() {
        rental = RentalTestData.getRental();
        rentalCompleted = RentalTestData.getCompleadRental();
        rentalDto = RentalTestData.getRentalDto();
        rentalCreteDto = RentalTestData.getRentalCreateDto();
        rentalList = RentalTestData.getListRental();
        car = CarTestData.getCar();
        carNegativeInventory = CarTestData.getCarNegativeInventory();
        user = UserTestData.getUser();
        userIsActiveRental = UserTestData.getUserIsActiveRental();
    }

    @Test
    @DisplayName("Verify createNewRental() returns valid RentalDto")
    public void createNewRental_ValidPageable_ReturnRentalDto() {
        when(userService.findUserById(1L)).thenReturn(user);
        when(carService.findCarById(1L)).thenReturn(car);
        when(rentalMapper.createNewRental(eq(user),
                eq(car),
                any(LocalDateTime.class),
                any(LocalDateTime.class))).thenReturn(rental);
        when(rentalMapper.toDto(rental)).thenReturn(rentalDto);

        RentalDto newRental = rentalService.createNewRental(user, rentalCreteDto);

        assertNotNull(newRental);
        assertEquals(rentalDto, newRental);

        verify(carService, times(1)).updateCar(1L, 4);
        verify(rentalRepository, times(1)).save(rental);
        verify(telegramNotificationService, times(1))
                .sendNotification(eq(user.getTelegramId()), any(String.class));
        verifyNoMoreInteractions(carService, rentalRepository, telegramNotificationService);
    }

    @Test
    @DisplayName("Verify createNewRental() rental completed exception")
    public void createNewRental_rentalIsActive_ShouldException() {
        when(userService.findUserById(1L)).thenReturn(userIsActiveRental);
        when(carService.findCarById(1L)).thenReturn(car);

        Exception exception = assertThrows(RentalCompletedException.class, () -> rentalService.createNewRental(userIsActiveRental, rentalCreteDto));

        String expected = "You already have an active rental. You can rent only 1 car at a time";

        assertEquals(expected, exception.getMessage());

        verify(userService).findUserById(1L);
        verifyNoMoreInteractions(userService);
    }

    @Test
    @DisplayName("Verify createNewRental() negative inventory exception")
    public void createNewRental_negativeInventory_ShouldException() {
        when(userService.findUserById(1L)).thenReturn(user);
        when(carService.findCarById(1L)).thenReturn(carNegativeInventory);

        Exception exception = assertThrows(NegativeInventoryException.class, () -> rentalService.createNewRental(userIsActiveRental, rentalCreteDto));

        String expected = "It is impossible to rent a car, it is not available.";

        assertEquals(expected, exception.getMessage());

        verify(userService).findUserById(1L);
        verify(carService).findCarById(1L);
        verifyNoMoreInteractions(userService, carService);
    }

    @Test
    @DisplayName("Verify getAllRentalsByUser() returns list of RentalDto for specific user")
    public void getAllRentalsByUser_ValidUser_ReturnsListOfRentalDto() {
        when(rentalRepository.findAllByUserId(user.getId())).thenReturn(rentalList);
        when(rentalMapper.toDto(any(Rental.class)))
                .thenReturn(rentalDto);

        List<RentalDto> actualRentals = rentalService.getAllRentalsByUser(user);

        assertNotNull(actualRentals);
        assertEquals(2, actualRentals.size());
        assertEquals(rentalDto, actualRentals.get(0));
    }

    @Test
    @DisplayName("Verify setReturnDate() successfully closes an active rental")
    public void setReturnDate_ValidActiveRental_ReturnsValidRentalDto() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(rentalMapper.toDto(rental)).thenReturn(rentalDto);

        RentalDto actualDto = rentalService.setReturnDate(1L);

        assertNotNull(actualDto);
        verify(carService).updateCar(1L, 6);
        verify(rentalRepository, times(1)).save(rental);
    }

    @Test
    @DisplayName("Verify setReturnDate() rental completed exception" )
    public void setReturnDate_RentalAlreadyClosed_ShouldException() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rentalCompleted));

        Exception exception = assertThrows(RentalCompletedException.class, () -> rentalService.setReturnDate(1L));

        String expected = "Rental completed";

        assertEquals(expected, exception.getMessage());
        verify(rentalRepository).findById(1L);
        verifyNoMoreInteractions(rentalRepository);
    }

    @Test
    @DisplayName("Verify checkOverdueRentals() sends notifications for all overdue rentals")
    public void checkOverdueRentals_validData() {
        LocalDateTime now = LocalDateTime.now();
        when(rentalRepository.findOverdueRentals(now, now.minusHours(RENTAL_MESSAGE_REPEAT)))
                .thenReturn(rentalList);

        when(rentalMapper.toDto(any(Rental.class))).thenReturn(rentalDto);

        rentalService.checkOverdueRentals(now, RENTAL_MESSAGE_REPEAT);

        verify(telegramNotificationService)
                .sendNotification(eq(11111L), any(String.class));
        verify(telegramNotificationService)
                .sendNotification(eq(22222L), any(String.class));
    }

    @Test
    @DisplayName("Verify getActualRentalByUser() returns valid Rental for given telegramId")
    public void getActualRentalByUser_ValidTelegramId_ReturnsRental() {
        long telegramId = 1112L;
        when(rentalRepository.findLastRentalByUserTelegramId(telegramId))
                .thenReturn(rental);

        Rental actualRental = rentalService.getActualRentalByUser(telegramId);

        assertNotNull(actualRental);

        verify(rentalRepository)
                .findLastRentalByUserTelegramId(telegramId);
    }

    @Test
    @DisplayName("Verify findRentalById( rental completed exception")
    public void findRentalById_invalidId_ShouldException() {
        when(rentalRepository.findById(1000L)).thenReturn(Optional.empty());

        Exception exception = assertThrows(EntityNotFoundException.class, () -> rentalService.findRentalById(1000L));

        String expected = "Can't find rental";

        assertEquals(expected, exception.getMessage());

        verify(rentalRepository).findById(1000L);
        verifyNoMoreInteractions(rentalRepository);
    }
}
